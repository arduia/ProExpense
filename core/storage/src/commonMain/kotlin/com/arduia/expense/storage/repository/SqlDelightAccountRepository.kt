package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.arduia.expense.data.AccountBackup
import com.arduia.expense.data.AccountCopies
import com.arduia.expense.data.AccountFile
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.data.AccountUpload
import com.arduia.expense.data.KeyVault
import com.arduia.expense.data.PublicKeys
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Account
import com.arduia.expense.domain.AccountKey
import com.arduia.expense.domain.AccountNameRules
import com.arduia.expense.domain.PhotoVisibility
import com.arduia.expense.shared.currentEpochMillis
import com.arduia.expense.shared.platformDigestHex
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.Account_key
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.io.encoding.Base64
import com.arduia.expense.storage.db.Account as AccountRow

class SqlDelightAccountRepository(
    private val database: ProExpenseDatabase,
    private val vault: KeyVault,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val now: () -> Long = ::currentEpochMillis,
) : AccountRepository,
    AccountBackup,
    AccountCopies {
    private val q get() = database.accountQueries
    private val making = Mutex()

    override fun observe(): Flow<Account?> =
        combine(
            q.selectAccount().asFlow().mapToOneOrNull(dispatcher),
            q.selectAllKeys().asFlow().mapToList(dispatcher),
        ) { account, keys -> account?.toDomain(keys) }.distinctUntilChanged()

    override suspend fun ensure(): Result<Account> =
        making.withLock {
            withContext(dispatcher) {
                catchingResult {
                    val keys = vault.publicKeys() ?: vault.renew()
                    database.transactionWithResult {
                        // Without its secret key a stored account cannot be proven any more, so it is another one now.
                        if (stored()?.keys.orEmpty().none { it.publicKey == keys.text() }) begin(keys)
                        checkNotNull(stored())
                    }
                }
            }
        }

    override suspend fun startNew(
        keptFrom: String?,
        keptAmounts: String?,
    ): Result<Account> =
        making.withLock {
            withContext(dispatcher) {
                catchingResult {
                    val keys = vault.renew()
                    database.transactionWithResult {
                        begin(keys)
                        q.setKept(keptFrom, keptAmounts)
                        checkNotNull(stored())
                    }
                }
            }
        }

    override suspend fun setAccountName(name: String): Result<Unit> =
        write {
            require(AccountNameRules.check(name) == null) { "Not an account name" }
            q.setAccountName(name.trim().ifEmpty { null }, now())
        }

    override suspend fun setVisible(
        photo: PhotoVisibility,
        isEmailVisible: Boolean,
    ): Result<Unit> =
        write {
            q.setVisible(photo.code(), if (isEmailVisible) 1L else 0L, now())
        }

    override suspend fun export(): String? {
        val secret = vault.secretKeys() ?: return null
        val account = withContext(dispatcher) { stored() } ?: return null
        return SavedAccount(account, secret).render()
    }

    override suspend fun adopt(saved: String): Boolean =
        making.withLock {
            withContext(dispatcher) {
                val read = SavedAccount.parse(saved)?.takeIf { it.account.id == idOf(it.account.keys) }
                if (read == null || !vault.isPossible(read)) return@withContext false
                // The rows first: if it stops here, the next start finds another key and begins a new account.
                database.transaction { store(read.account) }
                vault.replace(read.secret)
            }
        }

    override fun accountIn(files: List<AccountFile>): String? = AccountJoin(vault, files).id

    override suspend fun missing(
        files: List<AccountFile>,
        summary: String?,
    ): AccountUpload? {
        val here = ensure()
        return making.withLock {
            val mine = vault.secretKeys()
            val account = (here as? Result.Success)?.data
            if (mine == null || account == null) return@withLock null
            val join = AccountJoin(vault, files)
            // The cloud lost the account whose first key this phone did not take over yet: it goes on as its own.
            val isOwn = join.id != null || vault.firstKeyIs(account)
            val own = if (isOwn) account else withContext(dispatcher) { restarted() }
            join.missing(own, mine, now(), summary)
        }
    }

    override suspend fun take(files: List<AccountFile>): Boolean =
        making.withLock {
            withContext(dispatcher) {
                val join = AccountJoin(vault, files)
                val merged = join.merged(stored())
                val secret = join.secret
                if (merged == null || secret == null) return@withContext false
                // The rows first: this phone's own key is among them, so a stop here is not a new account.
                database.transaction {
                    store(merged)
                    if (join.holds(merged)) q.setSaved(now())
                }
                vault.publicKeys()?.text() == join.firstKey || vault.replace(secret)
            }
        }

    override suspend fun markUnsaved() {
        withContext(dispatcher) { q.setSaved(null) }
    }

    private suspend fun KeyVault.firstKeyIs(account: Account): Boolean =
        account.keys.any { it.isFirst && it.publicKey == publicKeys()?.text() }

    private suspend fun restarted(): Account {
        val keys = checkNotNull(vault.publicKeys())
        return database.transactionWithResult {
            begin(keys)
            checkNotNull(stored())
        }
    }

    private suspend fun KeyVault.isPossible(saved: SavedAccount): Boolean =
        publicKeysOf(saved.secret)?.text() in saved.account.keys.map { it.publicKey }

    private fun store(account: Account) {
        q.wipeKeys()
        q.wipeAccount()
        q.insertAccount(account.id)
        val changedAt = account.changedAtEpochMillis
        q.setAccountName(account.accountName, changedAt)
        q.setVisible(account.photoVisibility.code(), if (account.isEmailVisible) 1L else 0L, changedAt)
        q.setKept(account.keptFrom, account.keptAmounts)
        account.keys.forEach { key ->
            val isFirst = if (key.isFirst) 1L else 0L
            q.insertKey(key.publicKey, account.id, isFirst, key.addedAtEpochMillis, key.addedSummary, key.proof)
        }
    }

    private suspend fun write(block: () -> Unit): Result<Unit> = withContext(dispatcher) { catchingResult(block) }

    private fun begin(keys: PublicKeys) {
        val first = AccountKey(keys.text(), isFirst = true, addedAtEpochMillis = now())
        store(Account(checkNotNull(idOf(listOf(first))), keys = listOf(first)))
    }

    private fun stored(): Account? = q.selectAccount().executeAsOneOrNull()?.toDomain(q.selectAllKeys().executeAsList())
}

internal fun PublicKeys.text(): String = Base64.UrlSafe.encode(signing + agreement)

/** The first signing key decides, so nobody can take the ID of another account. */
internal fun idOf(keys: List<AccountKey>): String? =
    keys
        .singleOrNull { it.isFirst }
        ?.publicKey
        ?.let(::signingKeyIn)
        ?.let(::idOfSigning)

internal fun idOfSigning(key: ByteArray): String = platformDigestHex("SHA-256", Base64.UrlSafe.encode(key))

internal fun signingKeyIn(publicKey: String): ByteArray? =
    try {
        Base64.UrlSafe
            .decode(publicKey)
            .takeIf { it.size == 2 * PublicKeys.KEY_BYTES }
            ?.copyOf(PublicKeys.KEY_BYTES)
    } catch (_: IllegalArgumentException) {
        null
    }

private fun PhotoVisibility.code() = if (this == PhotoVisibility.PUBLIC) PUBLIC else PRIVATE

private const val PUBLIC = "public"
private const val PRIVATE = "private"

private fun AccountRow.toDomain(all: List<Account_key>) =
    Account(
        id = id,
        accountName = account_name,
        photoVisibility = if (photo_visibility == PUBLIC) PhotoVisibility.PUBLIC else PhotoVisibility.PRIVATE,
        isEmailVisible = email_visible == 1L,
        keptFrom = kept_from,
        keptAmounts = kept_amounts,
        changedAtEpochMillis = edited_at,
        savedAtEpochMillis = saved_at,
        keys =
            all.filter { it.account_id == id }.map {
                AccountKey(it.public_key, it.is_first == 1L, it.added_at, it.added_summary, it.proof)
            },
    )
