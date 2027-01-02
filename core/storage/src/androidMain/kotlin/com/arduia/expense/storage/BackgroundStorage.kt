package com.arduia.expense.storage

import app.cash.sqldelight.Query
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.data.KeyVault
import com.arduia.expense.storage.repository.AppMetaSnapshot
import com.arduia.expense.storage.repository.SqlDelightAccountRepository
import com.arduia.expense.storage.repository.SqlDelightConnectRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import kotlin.coroutines.CoroutineContext

/**
 * A [storage] that is there at once, while its database is opened and updated in the background (REQ-SYNC-3 R35).
 * Reads and writes wait until it is ready without holding a thread, so a screen goes on loading and nothing that
 * was saved is lost; the settings are known earlier, see [SettingsDuringUpdate].
 */
class BackgroundStorage(
    keyValueStore: PlatformKeyValueStore,
    deleteOldCopies: () -> Unit,
    openingDispatcher: CoroutineDispatcher = Dispatchers.IO,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    openDriver: (onUpdate: (AppMetaSnapshot?) -> Unit) -> SqlDriver,
) {
    private val settings = SettingsDuringUpdate(keyValueStore)
    private val work = HeldDispatcher(dispatcher)

    val opener: StorageOpener<SqlDriver> =
        StorageOpener(openingDispatcher) { onUpdate ->
            openDriver { before ->
                onUpdate()
                before?.let(settings::begin)
            }.also {
                settings.end(it)
                work.release()
            }
        }

    val storage: ProExpenseStorage =
        ProExpenseStorage.create(
            driver = LateDriver(opener::open),
            keyValueStore = keyValueStore,
            deleteOldCopies = deleteOldCopies,
            earlySettings = settings,
            dispatcher = work,
        )

    fun accounts(vault: KeyVault) = SqlDelightAccountRepository(storage.database, vault, work)

    fun connections(
        vault: KeyVault,
        accounts: AccountRepository,
    ) = SqlDelightConnectRepository(storage.database, vault, accounts, work)
}

/** Keeps what it is given until [release], then passes everything on to [next] in the same order. */
internal class HeldDispatcher(
    private val next: CoroutineDispatcher,
) : CoroutineDispatcher() {
    private val held = ArrayDeque<Pair<CoroutineContext, Runnable>>()

    @Volatile
    private var isReleased = false

    override fun dispatch(
        context: CoroutineContext,
        block: Runnable,
    ) {
        if (!isReleased) {
            synchronized(held) {
                if (!isReleased) {
                    held += context to block
                    return
                }
            }
        }
        next.dispatch(context, block)
    }

    fun release() =
        synchronized(held) {
            while (held.isNotEmpty()) held.removeFirst().let { (context, block) -> next.dispatch(context, block) }
            isReleased = true
        }
}

/** Screens start listening for changes before the database is open, so the listeners are kept here. */
internal class LateDriver(
    private val driver: () -> SqlDriver,
) : SqlDriver {
    private val listeners = mutableMapOf<String, MutableSet<Query.Listener>>()

    override fun <R> executeQuery(
        identifier: Int?,
        sql: String,
        mapper: (SqlCursor) -> QueryResult<R>,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<R> = driver().executeQuery(identifier, sql, mapper, parameters, binders)

    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> = driver().execute(identifier, sql, parameters, binders)

    override fun newTransaction(): QueryResult<Transacter.Transaction> = driver().newTransaction()

    override fun currentTransaction(): Transacter.Transaction? = driver().currentTransaction()

    override fun addListener(
        vararg queryKeys: String,
        listener: Query.Listener,
    ) = synchronized(listeners) {
        queryKeys.forEach { listeners.getOrPut(it, ::linkedSetOf).add(listener) }
    }

    override fun removeListener(
        vararg queryKeys: String,
        listener: Query.Listener,
    ) = synchronized(listeners) {
        queryKeys.forEach { listeners[it]?.remove(listener) }
    }

    override fun notifyListeners(vararg queryKeys: String) =
        synchronized(listeners) { queryKeys.flatMapTo(linkedSetOf()) { listeners[it].orEmpty() } }
            .forEach { it.queryResultsChanged() }

    override fun close() = driver().close()
}
