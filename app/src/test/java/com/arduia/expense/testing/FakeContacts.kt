package com.arduia.expense.testing

import android.content.Context
import android.net.Uri
import com.arduia.expense.data.AndroidKeyVault
import com.arduia.expense.data.CardKind
import com.arduia.expense.data.CardProfile
import com.arduia.expense.data.CardText
import com.arduia.expense.data.Result
import com.arduia.expense.storage.repository.SqlDelightAccountRepository
import com.arduia.expense.storage.repository.SqlDelightConnectRepository
import com.arduia.expense.ui.connect.CodeScanner
import com.arduia.expense.ui.connect.ContactFiles
import com.arduia.expense.ui.connect.ScanResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import java.io.File

internal class FakeScanner(
    var answer: ScanResult = ScanResult.Closed,
) : CodeScanner {
    var isThere = true

    override fun isAvailable() = isThere

    /** Holds the answer back while the camera is open. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun scan(): ScanResult {
        gate?.await()
        return answer
    }
}

internal class FakeContactFiles(
    private val folder: File,
) : ContactFiles {
    var incoming: ByteArray? = null
    var incomingName: String? = "Ken.proexpense"

    /** Holds the reading back, as a slow cloud app does. */
    var gate: CompletableDeferred<Unit>? = null
    var hasRoom = true
    val written = mutableListOf<String>()
    var onChosen: (() -> Unit)? = null

    override suspend fun write(
        name: String,
        bytes: ByteArray,
    ): File? {
        written += name
        return File(folder, "$name.proexpense").takeIf { hasRoom }
    }

    override fun send(
        file: File,
        onChosen: () -> Unit,
    ) {
        this.onChosen = onChosen
    }

    override suspend fun nameOf(uri: Uri) = incomingName

    override suspend fun read(uri: Uri): ByteArray? {
        gate?.await()
        return incoming
    }
}

/** The phone of a friend, with its own database and keys; it only meets the app through what it shows. */
internal class FriendsPhone(
    context: Context,
    private val name: String,
    private val avatarIndex: Int? = 4,
    /** A phone whose clock is behind makes cards that are old already. */
    clock: () -> Long = System::currentTimeMillis,
) {
    private val storage = plainStorage(context, "phone of $name ${System.nanoTime()}")
    private val vault = AndroidKeyVault(MemoryPlace())
    private val accounts = SqlDelightAccountRepository(storage.database, vault, now = clock)
    private val connections = SqlDelightConnectRepository(storage.database, vault, accounts, now = clock)

    private fun card(kind: CardKind): ByteArray =
        runBlocking { (connections.ownCard(CardProfile(name, avatarIndex), kind) as Result.Success).data }

    fun code() = ScanResult.Scanned(CardText.encode(card(CardKind.CODE)))

    fun file() = card(CardKind.FILE)
}
