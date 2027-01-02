package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.data.CardKind
import com.arduia.expense.data.CardProfile
import com.arduia.expense.data.CardText
import com.arduia.expense.data.CheckedCard
import com.arduia.expense.data.ConnectRepository
import com.arduia.expense.data.ContactCard
import com.arduia.expense.data.ContactCardFormat
import com.arduia.expense.data.FormerKey
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.KeyVault
import com.arduia.expense.data.OpenedCard
import com.arduia.expense.data.PublicKeys
import com.arduia.expense.data.ReadCard
import com.arduia.expense.data.Result
import com.arduia.expense.domain.AccountKey
import com.arduia.expense.domain.FriendLink
import com.arduia.expense.domain.FriendLinkState
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.shared.currentEpochMillis
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.Friend_account_row
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.io.encoding.Base64

class SqlDelightConnectRepository(
    private val database: ProExpenseDatabase,
    private val vault: KeyVault,
    private val accounts: AccountRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val now: () -> Long = ::currentEpochMillis,
    private val newId: () -> String = ::randomId,
) : ConnectRepository {
    private val links get() = database.friendAccountQueries
    private val people get() = database.personQueries

    override fun observe(): Flow<List<FriendLink>> =
        links
            .selectAll()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.map { it.toDomain() } }
            .distinctUntilChanged()

    override suspend fun ownCard(
        profile: CardProfile,
        kind: CardKind,
        forFriendId: String?,
    ): Result<ByteArray> =
        when (val account = accounts.ensure()) {
            is Result.Error -> account
            is Result.Success ->
                withContext(dispatcher) {
                    catchingResult {
                        val keys = checkNotNull(vault.publicKeys()) { "No account key" }
                        val friend = forFriendId?.let { links.selectByPerson(it).executeAsOneOrNull() }
                        val former = account.data.keys.filter { it.publicKey != keys.text() }
                        val body =
                            ContactCardFormat.render(
                                ContactCard(
                                    kind = kind,
                                    profile = profile,
                                    madeAtEpochMillis = now(),
                                    keys = keys,
                                    knows = friend?.account_id?.let(::beginningOf),
                                    formerKeys = former.mapNotNull(::formerKey).takeLast(formerCount(kind)),
                                ),
                            )
                        body + checkNotNull(vault.sign(body)) { "No account key" }
                    }
                }
        }

    override suspend fun read(
        bytes: ByteArray,
        isScanned: Boolean,
    ): Result<ReadCard> =
        withContext(dispatcher) {
            catchingResult {
                when (val opened = ContactCardFormat.open(bytes)) {
                    OpenedCard.Newer -> ReadCard.NewerVersion
                    OpenedCard.Unusable -> ReadCard.NotTrusted
                    is OpenedCard.Card ->
                        if (vault.isSignedBy(opened.card.keys.signing, opened.sealed, opened.signature)) {
                            check(opened.card, bytes, isScanned)
                        } else {
                            ReadCard.NotTrusted
                        }
                }
            }
        }

    private suspend fun check(
        card: ContactCard,
        bytes: ByteArray,
        isScanned: Boolean,
    ): ReadCard {
        val own = ownIds()
        val id = idOf(card.keys)
        val age = now() - card.madeAtEpochMillis
        val checked =
            CheckedCard(
                bytes = bytes,
                profile = card.profile,
                accountId = id,
                isScanned = isScanned && card.kind == CardKind.CODE,
                knowsUser = card.knows != null && own.any { beginningOf(it)?.contentEquals(card.knows) == true },
            )
        return when {
            id in own -> ReadCard.Own
            age > lifeOf(card.kind) || age < -aheadOf(card.kind) -> ReadCard.TooOld(card.profile.name, card.kind)
            else -> database.transactionWithResult { place(checked, formerIds(card, id)) }
        }
    }

    /** Who of the saved friends this is; a friend who is connected already becomes more certain. */
    private fun place(
        card: CheckedCard,
        former: List<String>,
    ): ReadCard {
        val known = (listOf(card.accountId) + former).firstNotNullOfOrNull { links.selectByAccount(it).executeAsOneOrNull() }
        if (known != null && known.state != LINK_ENDED) {
            write(known, card)
            return ReadCard.AlreadyConnected(known.id, known.person_key, known.person_name)
        }
        if (known != null) {
            if (known.account_id != card.accountId) write(known, card)
            return ReadCard.Friend(card, endedFriendId = known.id)
        }
        // Somebody only a loan or a split names has to be offered too, or they would become a second person.
        database.linkPeople()
        val taken = links.selectAll().executeAsList()
        val name = PersonKey.of(card.profile.name)
        val takenIds = taken.map { it.id }.toSet()
        val suggested =
            people.selectAllFriends().executeAsList().firstOrNull { it.name_key == name && it.id !in takenIds }
        return ReadCard.Friend(
            card = card,
            suggestedFriendId = suggested?.id,
            isAnotherOfThisName = taken.any { it.state != LINK_ENDED && PersonKey.of(it.person_name) == name },
        )
    }

    override suspend fun connect(
        card: CheckedCard,
        friendId: String?,
        isUserSignedIn: Boolean,
    ): Result<FriendLink> =
        withContext(dispatcher) {
            catchingResult {
                database.transactionWithResult {
                    val known = links.selectByAccount(card.accountId).executeAsOneOrNull()
                    val id = known?.id ?: friendFor(card, friendId)
                    if (known == null || known.state == LINK_ENDED) {
                        links.upsertLink(
                            id = id,
                            account_id = card.accountId,
                            card = CardText.encode(card.bytes),
                            card_address = null,
                            state = if (card.knowsUser) LINK_CONNECTED else LINK_WAITING,
                            is_confirmed = flag(card.isScanned || known?.is_confirmed == 1L),
                            knows_address = flag(card.knowsUser && isUserSignedIn),
                            connected_at = known?.connected_at ?: now(),
                            connected_by = if (card.isScanned) BY_CODE else BY_FILE,
                        )
                        fillFrom(card.profile, id)
                    }
                    links.selectByPerson(id).executeAsOne().toDomain()
                }
            }
        }

    /** The chosen friend, or a new one. One name may then be there twice, so the second gets a key of their own. */
    private fun friendFor(
        card: CheckedCard,
        friendId: String?,
    ): String {
        if (friendId != null) {
            check(links.selectByPerson(friendId).executeAsOneOrNull() == null) { "This friend has another account" }
            people.selectFriend(friendId).executeAsOne()
            return friendId
        }
        val name = card.profile.name
        val isFree = people.findByKey(PersonKey.of(name)).executeAsOneOrNull() == null
        val id = newId()
        val key = if (isFree) PersonKey.of(name) else PersonKey.ofAccount(name, card.accountId)
        database.writeFriend(id, FriendDraft(name = name), key)
        return id
    }

    /** Only what the user has not filled in themselves. */
    private fun fillFrom(
        profile: CardProfile,
        id: String,
    ) {
        val friend = people.selectFriend(id).executeAsOne()
        val hasPicture = friend.has_photo || friend.avatar_index != null
        val avatar = if (hasPicture) friend.avatar_index?.toInt() else profile.avatarIndex
        val draft = FriendDraft(friend.name, avatar, friend.phone, friend.email ?: profile.email, friend.note)
        database.writeFriend(id, draft, friend.name_key)
    }

    private fun write(
        known: Friend_account_row,
        card: CheckedCard,
    ) = links.upsertLink(
        id = known.id,
        account_id = card.accountId,
        card = CardText.encode(card.bytes),
        card_address = known.card_address,
        state = if (known.state == LINK_WAITING && card.knowsUser) LINK_CONNECTED else known.state,
        is_confirmed = flag(known.is_confirmed == 1L || card.isScanned),
        knows_address = known.knows_address,
        connected_at = known.connected_at,
        connected_by = known.connected_by,
    )

    override suspend fun markScanned(
        friendId: String,
        isUserSignedIn: Boolean,
    ): Result<Unit> =
        change {
            val link = links.selectByPerson(friendId).executeAsOne()
            if (link.state == LINK_WAITING) links.setState(LINK_CONNECTED, friendId)
            if (isUserSignedIn) links.setKnows(friendId)
        }

    override suspend fun markSent(friendId: String): Result<Unit> = change { links.setKnows(friendId) }

    override suspend fun end(friendId: String): Result<Unit> = change { links.setState(LINK_ENDED, friendId) }

    override suspend fun connectAgain(friendId: String): Result<Unit> =
        change {
            val link = links.selectByPerson(friendId).executeAsOne()
            if (link.state == LINK_ENDED) links.setState(LINK_CONNECTED, friendId)
        }

    private suspend fun change(block: () -> Unit): Result<Unit> =
        withContext(dispatcher) { catchingResult { database.transaction { block() } } }

    /** Also those of keys that joined the account: a code made before the user signed in is still their own. */
    private suspend fun ownIds(): Set<String> {
        val signing =
            database.accountQueries
                .selectAllKeys()
                .executeAsList()
                .mapNotNull { signingKeyIn(it.public_key) }
        val here = vault.publicKeys()?.signing
        return (signing + listOfNotNull(here)).map(::idOfSigning).toSet()
    }

    private fun formerKey(key: AccountKey): FormerKey? {
        val proof = key.proof?.substringAfter(AccountJoin.SEPARATOR, "")?.let(::decoded) ?: return null
        val keys = decoded(key.publicKey) ?: return null
        return FormerKey(keys, proof).takeIf {
            keys.size == 2 * PublicKeys.KEY_BYTES && proof.size == ContactCardFormat.SIGNATURE_BYTES
        }
    }

    /** The accounts that became part of this one, as their own keys prove. */
    private fun formerIds(
        card: ContactCard,
        id: String,
    ): List<String> =
        card.formerKeys.mapNotNull { former ->
            val signing = former.keys.copyOf(PublicKeys.KEY_BYTES)
            val about = joinProofText(id, card.keys.text(), Base64.UrlSafe.encode(former.keys))
            if (vault.isSignedBy(signing, about, former.proof)) idOfSigning(signing) else null
        }

    private fun Friend_account_row.toDomain() =
        FriendLink(
            friendId = id,
            personKey = person_key,
            accountId = account_id,
            state = FriendLinkState.entries.getOrElse(state.toInt()) { FriendLinkState.CONNECTED },
            isConfirmed = is_confirmed == 1L,
            knowsProfile = knows_address == 1L,
            connectedAtEpochMillis = connected_at,
            isByCode = connected_by == BY_CODE,
            isSignedIn = profileIn(card)?.isSignedIn == true,
        )

    private fun profileIn(card: String?): CardProfile? =
        card
            ?.let(CardText::decode)
            ?.let { ContactCardFormat.open(it) as? OpenedCard.Card }
            ?.card
            ?.profile

    private companion object {
        const val LINK_WAITING = 0L
        const val LINK_CONNECTED = 1L
        const val BY_CODE = 0L
        const val BY_FILE = 1L
        const val MINUTE = 60_000L
        const val DAY = 24 * 60 * MINUTE

        /** REQ-PRD-6 R1: one code for everybody the user meets on a day. */
        const val CODE_LIFE = DAY
        const val FILE_LIFE = 7 * DAY

        fun lifeOf(kind: CardKind) = if (kind == CardKind.CODE) CODE_LIFE else FILE_LIFE

        /** The two phones' clocks differ. */
        fun aheadOf(kind: CardKind) = if (kind == CardKind.CODE) CODE_LIFE else DAY

        fun formerCount(kind: CardKind) = if (kind == CardKind.CODE) 1 else ContactCardFormat.FORMER_MAX

        fun flag(isOn: Boolean) = if (isOn) 1L else 0L

        fun idOf(keys: PublicKeys) = idOfSigning(keys.signing)

        fun beginningOf(accountId: String): ByteArray? =
            accountId
                .take(2 * ContactCardFormat.KNOWN_BYTES)
                .chunked(2)
                .map { it.toIntOrNull(radix = 16)?.toByte() ?: return null }
                .toByteArray()

        fun decoded(text: String): ByteArray? =
            try {
                Base64.UrlSafe.decode(text)
            } catch (_: IllegalArgumentException) {
                null
            }
    }
}
