package com.arduia.expense.storage.repository

import com.arduia.expense.data.AccountFile
import com.arduia.expense.data.AndroidKeyVault
import com.arduia.expense.data.CardKind
import com.arduia.expense.data.CardProfile
import com.arduia.expense.data.CardText
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.ReadCard
import com.arduia.expense.data.Result
import com.arduia.expense.data.SealedPlace
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FriendLinkState
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.storage.migration.rows
import com.arduia.expense.storage.migration.text
import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val MINUTE = 60_000L
private const val DAY = 24 * 60 * MINUTE

private class InMemory : SealedPlace {
    private var bytes: ByteArray? = null

    override fun read() = bytes

    override fun write(plain: ByteArray): Boolean {
        bytes = plain
        return true
    }

    override fun clear() {
        bytes = null
    }
}

/** Real keys and seals; two or three phones that only meet through what they show each other. */
class SqlDelightConnectRepositoryTest {
    private var time = 1_796_500_000_000L

    private inner class Phone(
        name: String,
    ) {
        val full = FullPhone()
        val vault = AndroidKeyVault(InMemory(), Unconfined)
        val accounts = SqlDelightAccountRepository(full.database, vault, Unconfined) { time }
        val connect = SqlDelightConnectRepository(full.database, vault, accounts, Unconfined, { time })
        var profile = CardProfile(name, avatarIndex = 4)

        suspend fun code(
            forFriend: String? = null,
            kind: CardKind = CardKind.CODE,
        ) = value(connect.ownCard(profile, kind, forFriend))

        suspend fun file(forFriend: String? = null) = code(forFriend, CardKind.FILE)

        suspend fun scan(bytes: ByteArray) = value(connect.read(bytes, isScanned = true))

        suspend fun open(bytes: ByteArray) = value(connect.read(bytes, isScanned = false))

        suspend fun accept(
            read: ReadCard,
            friend: String? = null,
            signedIn: Boolean = false,
        ) = value(connect.connect(assertIs<ReadCard.Friend>(read).card, friend, signedIn))

        suspend fun links() = connect.observe().first()

        suspend fun friends() = value(full.storage.friendRepository.getAll())

        fun typed(
            id: String,
            name: String = "Ken",
        ) = full.database.writeFriend(id, FriendDraft(name))

        suspend fun lend(
            id: String,
            name: String = "Ken",
        ) = value(
            full.storage.loanRepository.upsert(
                Loan(LoanId(id), name, Money(Amount(500), CurrencyCode("USD")), LoanDirection.OWED_TO_ME),
            ),
        )
    }

    private val maya = Phone("Maya")
    private val ken = Phone("Ken")

    // C25, C30: nobody needs a network
    @Test
    fun bothScanEachOther() =
        runTest {
            val first = maya.accept(maya.scan(ken.code()))
            assertEquals(FriendLinkState.WAITING, first.state)
            assertTrue(first.isConfirmed)
            val friend = maya.friends().single()
            assertEquals("Ken" to 4, friend.name to friend.avatarIndex)
            val second = ken.accept(ken.scan(maya.code(first.friendId)))
            assertEquals(FriendLinkState.CONNECTED, second.state)
            assertIs<ReadCard.AlreadyConnected>(maya.scan(ken.code(second.friendId)))
            assertEquals(FriendLinkState.CONNECTED, maya.links().single().state)
        }

    @Test
    fun theUserCanSayThatTheFriendScanned() =
        runTest {
            val link = maya.accept(maya.scan(ken.code()))
            value(maya.connect.markScanned(link.friendId, isUserSignedIn = false))
            assertEquals(FriendLinkState.CONNECTED, maya.links().single().state)
        }

    // C28: a loan written down before Ken was ever saved as a friend is still Ken's
    @Test
    fun somebodyOnlyALoanNames_isOffered() =
        runTest {
            maya.lend("1")
            val read = assertIs<ReadCard.Friend>(maya.scan(ken.code()))
            val link = maya.accept(read, read.suggestedFriendId)
            assertEquals(PersonKey.of("Ken"), link.personKey)
            assertEquals(1, maya.friends().size)
        }

    // C26, C31
    @Test
    fun anOldCodeOrFileIsRefused() =
        runTest {
            val code = ken.code()
            val file = ken.file()
            time += 2 * MINUTE
            assertIs<ReadCard.Friend>(maya.scan(code))
            time += MINUTE
            assertEquals(ReadCard.TooOld("Ken", CardKind.CODE), maya.scan(code))
            assertEquals(ReadCard.TooOld("Ken", CardKind.CODE), maya.open(code))
            time += 6 * DAY
            assertIs<ReadCard.Friend>(maya.open(file))
            time += 2 * DAY
            assertEquals(ReadCard.TooOld("Ken", CardKind.FILE), maya.open(file))
            assertEquals(emptyList(), maya.links())
            assertEquals(emptyList(), maya.friends())
        }

    @Test
    fun aCodeFromAPhoneWhoseClockIsFarAheadIsRefused() =
        runTest {
            time += 3 * MINUTE
            val code = ken.code()
            time -= 3 * MINUTE
            assertIs<ReadCard.TooOld>(maya.scan(code))
        }

    // C27: every single byte counts
    @Test
    fun aChangedForeignOrOwnCodeIsRefused() =
        runTest {
            val code = ken.code()
            code.indices.forEach { at ->
                val changed = code.copyOf().also { it[at] = (it[at] + 1).toByte() }
                val read = maya.scan(changed)
                assertTrue(read == ReadCard.NotTrusted || read == ReadCard.NewerVersion, "byte $at was not checked")
            }
            assertEquals(ReadCard.NotTrusted, maya.scan("https://example.com".encodeToByteArray()))
            assertEquals(ReadCard.Own, maya.scan(maya.code()))
            assertEquals(emptyList(), maya.links())
        }

    // C38: whatever is shown, sent, exported or stored in the open
    @Test
    fun theSecretKeyIsFoundNowhere() =
        runTest {
            val link = maya.accept(maya.scan(ken.code()))
            ken.typed("saved", "Aiko")
            val secret = ken.vault.secretKeys()!!
            val spellings =
                listOf(secret.signing, secret.agreement).flatMap { key ->
                    listOf(
                        key.decodeToString(),
                        key.joinToString("") { "%02x".format(it) },
                        Base64.encode(key),
                        Base64.UrlSafe.encode(key),
                        Base64.encode(key).trimEnd('='),
                        Base64.UrlSafe.encode(key).trimEnd('='),
                    )
                }
            val open =
                listOf(ken.code(), ken.file(), maya.code(link.friendId)).flatMap {
                    listOf(it.decodeToString(), CardText.encode(it), it.joinToString("") { byte -> "%02x".format(byte) })
                } +
                    value(
                        ken.full.storage.importExportRepository
                            .exportGrouped(),
                    ).values +
                    ken.full.everythingStored() + maya.full.everythingStored() +
                    secret.toString()
            assertTrue(open.any { "Aiko" in it })
            spellings.forEach { spelling ->
                assertEquals(emptyList(), open.filter { spelling.uppercase() in it.uppercase() })
            }
        }

    private fun FullPhone.everythingStored(): List<String> =
        driver
            .rows("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'") { it.text(0) }
            .flatMap { table ->
                val columns = driver.rows("SELECT name FROM pragma_table_info('$table')") { it.text(0) }
                driver.rows("SELECT ${columns.joinToString(" || ' | ' || ") { "quote($it)" }} FROM $table") { it.text(0) }
            }

    // C28
    @Test
    fun aSavedFriendIsSuggestedAndKeepsTheirRecords() =
        runTest {
            maya.typed("k1")
            maya.lend("loan")
            val read = assertIs<ReadCard.Friend>(maya.scan(ken.code()))
            assertEquals("k1", read.suggestedFriendId)
            val link = maya.accept(read, "k1")
            assertEquals("k1" to "ken", link.friendId to link.personKey)
            assertEquals(listOf("k1"), maya.friends().map { it.id })
            assertEquals(
                1,
                value(
                    maya.full.storage.friendRepository
                        .recordCount("k1"),
                ),
            )
        }

    @Test
    fun whatTheUserTypedAboutTheFriendStays() =
        runTest {
            maya.full.database.writeFriend("k1", FriendDraft("Kenny", avatarIndex = 1, email = "old@example.com"))
            ken.profile = ken.profile.copy(email = "ken@example.com")
            maya.accept(maya.scan(ken.code()), "k1")
            val friend = maya.friends().single()
            assertEquals(Triple("Kenny", 1, "old@example.com"), Triple(friend.name, friend.avatarIndex, friend.email))
        }

    // C29, C32
    @Test
    fun anotherKenIsNeverTheConnectedOne() =
        runTest {
            maya.accept(maya.scan(ken.code()))
            val other = Phone("Ken")
            listOf(maya.scan(other.code()), maya.open(other.file())).forEach {
                val read = assertIs<ReadCard.Friend>(it)
                assertTrue(read.isAnotherOfThisName)
                assertEquals(null, read.suggestedFriendId)
            }
            val read = assertIs<ReadCard.Friend>(maya.scan(other.code()))
            val wrong = maya.links().single().friendId
            assertIs<Result.Error>(maya.connect.connect(read.card, wrong, isUserSignedIn = false))
            val second = maya.accept(read)
            assertEquals(PersonKey.ofAccount("Ken", second.accountId), second.personKey)
            maya.lend("loan")
            value(
                maya.full.storage.friendRepository
                    .linkAll(),
            )
            assertEquals(2, maya.friends().size)
            assertEquals(
                2,
                maya
                    .links()
                    .map { it.accountId }
                    .toSet()
                    .size,
            )
            assertEquals(
                0,
                value(
                    maya.full.storage.friendRepository
                        .recordCount(second.friendId),
                ),
            )
        }

    @Test
    fun connectingTwiceGivesOneFriend() =
        runTest {
            val read = maya.scan(ken.code())
            assertEquals(maya.accept(read), maya.accept(read))
            assertEquals(1, maya.friends().size)
        }

    // C40, C43
    @Test
    fun aFileIsLessCertainUntilTheCodeIsScanned() =
        runTest {
            val link = maya.accept(maya.open(ken.file()))
            assertFalse(link.isConfirmed)
            assertFalse(link.isByCode)
            maya.open(ken.file())
            maya.open(ken.code())
            assertFalse(maya.links().single().isConfirmed, "a code that was sent is no meeting")
            maya.scan(ken.file())
            assertFalse(maya.links().single().isConfirmed)
            val before = maya.friends()
            assertEquals(ReadCard.AlreadyConnected(link.friendId, "ken", "Ken"), maya.scan(ken.code()))
            assertTrue(maya.links().single().isConfirmed)
            assertEquals(before, maya.friends())
        }

    // C47
    @Test
    fun anEndedConnectionComesBackWithoutAScan() =
        runTest {
            maya.typed("k1")
            maya.lend("loan")
            val link = maya.accept(maya.scan(ken.code()), "k1")
            value(maya.connect.markScanned("k1", isUserSignedIn = false))
            value(maya.connect.end("k1"))
            assertEquals(FriendLinkState.ENDED, maya.links().single().state)
            value(maya.connect.connectAgain("k1"))
            assertEquals(link.copy(state = FriendLinkState.CONNECTED), maya.links().single())
            assertEquals(
                1,
                value(
                    maya.full.storage.friendRepository
                        .recordCount("k1"),
                ),
            )
        }

    @Test
    fun scanningAnEndedFriendOffersOnlyThatFriend() =
        runTest {
            val link = maya.accept(maya.scan(ken.code()))
            value(maya.connect.end(link.friendId))
            val read = assertIs<ReadCard.Friend>(maya.scan(ken.code()))
            assertEquals(link.friendId, read.endedFriendId)
            assertFalse(read.isAnotherOfThisName)
            assertEquals(FriendLinkState.ENDED, maya.links().single().state)
            assertEquals(link, maya.accept(read))
        }

    // C33: Ken connected while anonymous and then signed in to the account he already had on another phone
    @Test
    fun aFriendFollowsWhenTheAccountJoinedAnother() =
        runTest {
            val link = maya.accept(maya.scan(ken.code()))
            val mine = ken.accept(ken.scan(maya.code(link.friendId)))
            assertTrue(mine.needsProfile(isUserSignedIn = true))
            assertFalse(mine.needsProfile(isUserSignedIn = false))

            val before = ken.code()
            val older = Phone("Ken")
            val saved = checkNotNull(older.accounts.missing(emptyList(), null)).text
            val joined = checkNotNull(ken.accounts.missing(listOf(AccountFile("1", saved)), null)).text
            assertTrue(ken.accounts.take(listOf(AccountFile("1", saved), AccountFile("2", joined))))
            ken.profile = ken.profile.copy(isSignedIn = true)
            assertEquals(ReadCard.Own, ken.scan(before))

            listOf(ken.code(), ken.file(mine.friendId)).forEach {
                assertEquals(link.friendId, assertIs<ReadCard.AlreadyConnected>(maya.open(it)).friendId)
            }
            val now = maya.links().single()
            assertTrue(now.isSignedIn)
            assertEquals(value(older.accounts.ensure()).id, now.accountId)
            value(ken.connect.markSent(mine.friendId))
            assertFalse(ken.links().single().needsProfile(isUserSignedIn = true))
        }
}
