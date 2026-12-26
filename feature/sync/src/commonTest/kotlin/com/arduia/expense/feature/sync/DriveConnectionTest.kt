package com.arduia.expense.feature.sync

import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import com.arduia.expense.feature.sync.profile.FakeAccess
import com.arduia.expense.feature.sync.profile.FakeAccounts
import com.arduia.expense.feature.sync.profile.FakeLegacy
import com.arduia.expense.feature.sync.profile.StoredGoogleAccount
import com.arduia.expense.feature.sync.profile.driveConnection
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** REQ-SYNC-2 R1, R14, R15: one account, taken over from earlier versions, never shown before it is read. */
@OptIn(ExperimentalCoroutinesApi::class)
class DriveConnectionTest {
    private val access = FakeAccess()
    private val accounts = FakeAccounts()
    private val legacy = FakeLegacy()
    private val online = MutableStateFlow(true)
    private var dropped = 0
    private var kept = 0
    private val old = StoredGoogleAccount("maya@example.com", "1001", copyOn = true, checked = true, converted = false)

    private fun test(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) { block() }

    private fun TestScope.connection() =
        backgroundScope.driveConnection(
            access,
            accounts,
            online,
            legacy = legacy,
            settings = RecordSettings(onKept = { kept++ }, onDropped = { dropped++ }),
        )

    private val DriveConnection.records get() = account?.recordsOn

    // C14
    @Test
    fun sameAddressInBoth_keepsBothChoices() =
        test {
            accounts.stored = old
            legacy.stored = "Maya@Example.com"
            val connection = connection()
            assertEquals(true, connection.records)
            assertEquals(true, connection.account?.copyOn)
            assertEquals(1, kept, "automatic sync keeps its switches")
            assertEquals(0, dropped)
            assertNull(legacy.stored)
            assertEquals(connection.account, accounts.stored)
        }

    // C15
    @Test
    fun anotherAddress_keepsTheProfileAccount_withRecordsOff() =
        test {
            accounts.stored = old
            legacy.stored = "other@example.com"
            val connection = connection()
            assertEquals("maya@example.com", connection.account?.email)
            assertEquals(false, connection.records)
            assertEquals(1, dropped)
            assertNull(legacy.stored)
        }

    // C16
    @Test
    fun onlyRecordsConnected_isSignedOut() =
        test {
            legacy.stored = "maya@example.com"
            assertEquals(DriveConnectionState.SignedOut(), connection().state.value)
            assertEquals(1, dropped)
            assertNull(legacy.stored)
        }

    @Test
    fun onlyTheProfile_hasRecordsOff_andIsConverted() =
        test {
            accounts.stored = old
            assertEquals(false, connection().records)
            assertTrue(accounts.stored!!.converted)
            assertEquals(1, dropped, "a later connection starts with today's settings")
        }

    @Test
    fun oldConnectionNotReadable_decidesNothing_andIsTriedAgain() =
        test {
            accounts.stored = old
            legacy.stored = "maya@example.com"
            legacy.readFails = true
            assertEquals(false, connection().records)
            assertFalse(accounts.stored!!.converted)
            assertEquals(0, legacy.clears)

            legacy.readFails = false
            assertEquals(true, connection().records)
        }

    @Test
    fun interruptedConversion_neverTurnsRecordsOnLater() =
        test {
            accounts.stored = old.copy(converted = true)
            legacy.stored = "maya@example.com"
            assertEquals(false, connection().records)
            assertNull(legacy.stored)
        }

    @Test
    fun choiceNotKeptByThePhone_leavesTheOldConnectionForNextTime() =
        test {
            accounts.stored = old
            accounts.writeFails = true
            legacy.stored = "maya@example.com"
            connection()
            assertEquals("maya@example.com", legacy.stored)
        }

    // C17 / T1
    @Test
    fun start_saysLoading_thenTheAccount_neverSignedOut() =
        test {
            accounts.stored = old
            accounts.readGate = CompletableDeferred()
            val connection = connection()
            val seen = mutableListOf<DriveConnectionState>()
            backgroundScope.launch { connection.state.toList(seen) }
            accounts.readGate?.complete(Unit)
            assertEquals(2, seen.size)
            assertEquals(DriveConnectionState.Loading, seen.first())
            assertIs<DriveConnectionState.SignedIn>(seen.last())
        }

    // C12
    @Test
    fun withoutGoogle_isUnavailable_andTouchesNothing() =
        test {
            legacy.stored = "maya@example.com"
            val connection = backgroundScope.driveConnection(FakeAccess(available = false), accounts, legacy = legacy)
            assertEquals(DriveConnectionState.Unavailable, connection.state.value)
            assertFalse(connection.recordsOn())
            assertEquals(0, legacy.clears)
        }

    @Test
    fun access_isAskedForTheAccount_andNotWithoutAConnection() =
        test {
            accounts.stored = old
            val connection = connection()
            assertIs<DriveAccessResult.Granted>(connection.access(mayAsk = false))
            assertEquals(listOf<String?>("maya@example.com"), access.emails)
            online.value = false
            assertEquals(DriveAccessResult.Offline, connection.access(mayAsk = true))
            assertEquals(1, access.asked.size)
        }

    @Test
    fun twoQuestions_areAskedOneAfterTheOther() =
        test {
            accounts.stored = old
            access.askGate = CompletableDeferred()
            val connection = connection()
            backgroundScope.launch { connection.access(mayAsk = true) }
            backgroundScope.launch { connection.access(mayAsk = false) }
            assertEquals(listOf(true), access.asked)
            access.askGate?.complete(Unit)
            assertEquals(listOf(true, false), access.asked)
        }

    @Test
    fun signInThatIsNotKept_isTold() =
        test {
            accounts.writeFails = true
            val connection = connection()
            assertNull(connection.signIn(keepProfile = true))
            assertEquals(DriveConnectionState.SignedOut(problem = GoogleSignInProblem.NOT_KEPT), connection.state.value)
        }

    @Test
    fun forget_clearsAccountAndGooglesHint() =
        test {
            accounts.stored = old
            val connection = connection()
            connection.forget()
            assertNull(accounts.stored)
            assertTrue(access.forgotten)
            assertEquals(DriveConnectionState.SignedOut(), connection.state.value)
        }
}
