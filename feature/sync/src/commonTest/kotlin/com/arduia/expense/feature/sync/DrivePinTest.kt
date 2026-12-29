package com.arduia.expense.feature.sync

import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncFailureKind
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val PIN = "482913"

/** REQ-SYNC-3 R23–R29: several phones of one account with an optional PIN. */
@OptIn(ExperimentalCoroutinesApi::class)
class DrivePinTest {
    private val drive = FakeDrive()
    private var seed = 1

    private inner class Phone(
        id: String,
        vararg entries: Pair<String, String>,
    ) {
        val rows = FakeRows(id).apply { entries.forEach { (segment, row) -> add(segment, row) } }
        val local = FakeLocalKeys()
        val connectivity = FakeConnectivity()
        val parts = fakeParts(rows, local = local, cipher = FakeCipher(seed++ * 1_000))
        val engine = SyncEngine({ drive }, parts, FakeStatus(), { true }, connectivity) { 1L }
        var clock = 10_000_000_000L
        val pins = DrivePin({ drive }, parts, local, connectivity, { clock }, UnconfinedTestDispatcher())

        suspend fun sync() = engine.sync()

        fun controller(scope: TestScope) =
            DrivePinController(
                scope,
                DrivePin(
                    { drive },
                    parts,
                    local,
                    connectivity,
                    { scope.testScheduler.currentTime },
                    UnconfinedTestDispatcher(scope.testScheduler),
                ),
                parts.keys,
            ) { opened++ }

        var opened = 0
    }

    private fun test(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) { block() }

    private val needsPin = SyncOutcome.Failed(SyncFailureKind.PIN_NEEDED)

    // C30, C31, C32, C37
    @Test
    fun aPin_isAskedOnNewPhonesOnly_andChangesOneSmallFile() =
        test {
            val phone1 = Phone("a", "2026-12" to "lunch")
            val phone2 = Phone("b", "2026-12" to "bus")
            repeat(2) { listOf(phone1, phone2).forEach { it.sync() } }
            drive.uploads.clear()

            assertEquals(DrivePinResult.DONE, phone1.pins.change(PIN, " Old locker "))

            assertEquals(listOf("key-2"), drive.uploads)
            assertEquals(1, drive.names.count { it.startsWith("key-") })
            assertIs<SyncOutcome.Done>(phone2.sync())
            assertEquals(LockInfo(true, "Old locker"), phone2.parts.keys.lock.value)

            val phone3 = Phone("c")
            assertEquals(needsPin, phone3.sync())
            assertTrue(phone3.rows.received.isEmpty())
            assertEquals("Old locker", phone3.pins.hint())
            assertEquals(DrivePinResult.DONE, phone3.pins.open(PIN))
            assertIs<SyncOutcome.Done>(phone3.sync())
            assertEquals(setOf("lunch", "bus"), phone3.rows.received.toSet())

            phone3.pins.change("111222")
            assertIs<SyncOutcome.Done>(phone1.sync())
            val phone4 = Phone("d")
            assertEquals(DrivePinResult.WRONG_PIN, phone4.pins.open(PIN))
            assertEquals(DrivePinResult.DONE, phone4.pins.open("111222"))
            assertTrue(drive.uploads.none { it.length == 32 }, "no record was sent again")
        }

    // C39
    @Test
    fun aForgottenPin_isReplacedOnAPhoneThatStillSyncs() =
        test {
            val phone1 = Phone("a", "2026-12" to "lunch")
            phone1.sync()
            phone1.pins.change(PIN)
            val phone2 = Phone("b")
            assertEquals(needsPin, phone2.sync())

            assertEquals(DrivePinResult.DONE, phone1.pins.change("111222"))
            assertEquals(DrivePinResult.DONE, phone2.pins.open("111222"))
            phone2.sync()
            assertEquals(listOf("lunch"), phone2.rows.received)
        }

    // C33
    @Test
    fun expensesAddedBeforeThePin_waitOnThePhone_andFollowAfterIt() =
        test {
            val phone1 = Phone("a", "2026-12" to "lunch")
            phone1.sync()
            phone1.pins.change(PIN)
            val phone2 = Phone("b", "2026-12" to "own")
            phone2.sync()
            assertEquals(1, drive.segmentIds.size)

            phone2.pins.open(PIN)
            phone2.sync()
            phone1.sync()

            assertEquals(listOf("lunch"), phone2.rows.received)
            assertEquals(listOf("own"), phone1.rows.received)
        }

    // C38
    @Test
    fun withThePinOff_signingInIsEnoughAgain() =
        test {
            val phone1 = Phone("a", "2026-12" to "lunch")
            phone1.sync()
            phone1.pins.change(PIN)
            phone1.pins.change(null)

            val phone2 = Phone("b")
            assertIs<SyncOutcome.Done>(phone2.sync())
            assertEquals(LockInfo(false, null), phone2.parts.keys.lock.value)
        }

    // C35
    @Test
    fun aHintWithThePin_isRefused_howeverItIsWritten() =
        test {
            val phone = Phone("a", "2026-12" to "lunch")
            phone.sync()
            listOf("My PIN is $PIN", "48 29-13", "๔๘๒๙๑๓").forEach {
                assertEquals(DrivePinResult.HINT_HAS_PIN, phone.pins.change(PIN, it), it)
            }
            assertEquals(listOf("key-1"), drive.names.filter { it.startsWith("key") })

            phone.pins.change(PIN, "Old locker")
            assertEquals(DrivePinResult.HINT_HAS_PIN, phone.pins.changeHint("it is 0$PIN"))
            assertEquals(DrivePinResult.DONE, phone.pins.changeHint("Locker of 1998"))

            val phone2 = Phone("b")
            assertEquals("Locker of 1998", phone2.pins.hint())
            assertEquals(DrivePinResult.DONE, phone2.pins.open(PIN))
        }

    // R27
    @Test
    fun fiveWrongTries_startAWait_thatDoubles_andStopsAtOneHour() =
        test {
            val phone1 = Phone("a", "2026-12" to "lunch")
            phone1.sync()
            phone1.pins.change(PIN)
            val phone2 = Phone("b")
            val waits =
                List(14) {
                    phone2.pins.open("000000")
                    phone2.pins.waitMillis() / 1_000
                }

            assertEquals(listOf<Long>(0, 0, 0, 0, 30, 60, 120, 240, 480, 960, 1920, 3600, 3600, 3600), waits)
            phone2.clock = 5_000_000_000
            assertEquals(3_600_000, phone2.pins.waitMillis())
            phone2.clock += 3_600_000
            assertEquals(0, phone2.pins.waitMillis(), "a clock set back does not lock the phone for days")
            phone2.pins.open(PIN)
            assertEquals(0, phone2.pins.waitMillis())
        }

    @Test
    fun noConnection_isNoTry_andNothingIsOn() =
        test {
            val phone1 = Phone("a", "2026-12" to "lunch")
            phone1.sync()
            drive.listError = Result.Error("x", DriveOfflineException())
            assertEquals(DrivePinResult.OFFLINE, phone1.pins.change(PIN))
            assertEquals(
                false,
                phone1.parts.keys.lock.value
                    ?.hasPin,
            )
            assertEquals(DrivePinResult.OFFLINE, phone1.pins.open("000000"))
            assertEquals(PinTries(), phone1.local.kept)

            drive.listError = null
            phone1.connectivity.setOffline(true)
            assertEquals(DrivePinResult.OFFLINE, phone1.pins.change(PIN))
        }

    // C40
    @Test
    fun aForgottenPin_canBeLeftBehindWithANewCopy_andTheProfileStays() =
        test {
            val phone1 = Phone("a", "2026-12" to "lunch")
            phone1.sync()
            phone1.pins.change(PIN)
            drive.put("profile.enc", "profile")
            drive.uploadLarge("backup.zip", byteArrayOf(1), BackupMark(records = 1, hasPassword = false))
            val phone2 = Phone("b", "2026-12" to "own")
            phone2.sync()

            assertEquals(DrivePinResult.DONE, phone2.pins.startNew())
            assertIs<SyncOutcome.Done>(phone2.sync())

            assertEquals("profile", drive.text("profile.enc"))
            // REQ-MORE-5 R27: the user's own backup is not part of the copy.
            assertEquals("\u0001", drive.text("backup.zip"))
            assertEquals(1, drive.segmentIds.size)
            // The lost phone turns up again: nothing of it is missing in the new copy.
            phone1.sync()
            phone2.sync()
            assertEquals(listOf("lunch"), phone2.rows.received)
        }

    // C41
    @Test
    fun twoPinsAtOnce_oneOfThemCounts_andBothPhonesGoOn() =
        test {
            val phone1 = Phone("a", "2026-12" to "lunch")
            val phone2 = Phone("b", "2026-12" to "bus")
            repeat(2) { listOf(phone1, phone2).forEach { it.sync() } }
            var isOpen = true
            drive.beforeUpload = {
                if (isOpen) {
                    isOpen = false
                    phone2.pins.change("222222")
                }
            }
            phone1.pins.change("111111")

            repeat(2) { listOf(phone1, phone2).forEach { assertIs<SyncOutcome.Done>(it.sync()) } }
            val phone3 = Phone("c")
            assertEquals(1, listOf("111111", "222222").count { phone3.pins.open(it) == DrivePinResult.DONE })
        }

    // --- The screens (state matrix) ---

    private suspend fun TestScope.locked(
        hint: String = "",
        block: suspend (Phone, DrivePinController, MutableList<DrivePinEntryState>) -> Unit,
    ) {
        Phone("a", "2026-12" to "lunch").let {
            it.sync()
            it.pins.change(PIN, hint)
        }
        val phone = Phone("b")
        val controller = phone.controller(this)
        val seen = mutableListOf<DrivePinEntryState>()
        val job = launch { controller.entry.toList(seen) }
        controller.startEntry()
        block(phone, controller, seen)
        job.cancel()
    }

    private fun DrivePinController.enter(pin: String) = pin.forEach { enterDigit(it.digitToInt()) }

    // C34: "wrong" only after the check has ended.
    @Test
    fun entering_isCheckedAfterTheSixthDigit_andWrongShowsTheHint() =
        test {
            locked("Old locker") { phone, controller, seen ->
                assertFalse(controller.entry.value.isHintShown)
                drive.listGate = null
                var gate: CompletableDeferred<Unit>? = CompletableDeferred()
                drive.beforeDownload = { gate?.await() }
                controller.enter("000000")
                assertEquals(PinEntryPhase.CHECKING, controller.entry.value.phase)
                controller.enterDigit(1)
                assertEquals(6, controller.entry.value.digits)
                gate?.complete(Unit)
                gate = null

                val wrong = DrivePinEntryState(0, PinEntryPhase.WRONG, hint = "Old locker", isHintShown = true)
                assertEquals(wrong, controller.entry.value)
                controller.enter(PIN)
                assertEquals(1, phone.opened)
                val phases = seen.map { it.phase.name }.filterIndexed { i, it -> i == 0 || it != seen[i - 1].phase.name }
                assertEquals(
                    listOf("TYPING", "CHECKING", "WRONG", "TYPING", "CHECKING", "OPEN"),
                    phases,
                )
            }
        }

    // C36
    @Test
    fun theWait_countsDown_andGoesOnAfterTheAppWasClosed() =
        test {
            locked { phone, controller, _ ->
                repeat(5) { controller.enter("000000") }
                assertEquals(PinEntryPhase.WAITING to 30, controller.entry.value.let { it.phase to it.waitSeconds })
                controller.enterDigit(1)
                assertEquals(0, controller.entry.value.digits)

                testScheduler.advanceTimeBy(10_001)
                val again = phone.controller(this)
                again.startEntry()
                assertEquals(PinEntryPhase.WAITING to 20, again.entry.value.let { it.phase to it.waitSeconds })
                testScheduler.advanceTimeBy(20_001)
                assertEquals(PinEntryPhase.TYPING, again.entry.value.phase)
                assertEquals(PinEntryPhase.TYPING, controller.entry.value.phase)
            }
        }

    @Test
    fun enteringWithoutAConnection_saysSo_andIsNotCounted() =
        test {
            locked { phone, controller, _ ->
                drive.listError = Result.Error("x", DriveOfflineException())
                controller.enter(PIN)
                assertEquals(PinEntryPhase.OFFLINE, controller.entry.value.phase)
                assertEquals(PinTries(), phone.local.kept)
                drive.listError = null
                controller.enter(PIN)
                assertEquals(PinEntryPhase.OPEN, controller.entry.value.phase)
            }
        }

    @Test
    fun adding_asksTwice_thenForAHint_andIsOnOnlyWhenDriveHasIt() =
        test {
            val phone = Phone("a", "2026-12" to "lunch")
            phone.sync()
            val controller = phone.controller(this)
            val seen = mutableListOf<DrivePinSetupState>()
            val done = mutableListOf<DrivePinDone>()
            val jobs = listOf(launch { controller.setup.toList(seen) }, launch { controller.done.toList(done) })
            controller.startSetup()

            fun type(pin: String) = pin.forEach { controller.chooseDigit(it.digitToInt()) }
            type(PIN)
            assertEquals(DrivePinSetupState(PinSetupStep.REPEAT), controller.setup.value)
            type("482914")
            assertEquals(DrivePinSetupState(PinSetupStep.REPEAT, isDifferent = true), controller.setup.value)
            type(PIN)
            controller.setHint("It is $PIN")
            controller.save()
            assertTrue(controller.setup.value.isHintRefused)
            controller.setHint("Old locker")
            assertFalse(controller.setup.value.isHintRefused)

            drive.uploadError = Result.Error("x", DriveOfflineException())
            controller.save()
            val offline = DrivePinSetupState(PinSetupStep.HINT, hint = "Old locker", saving = PinSaving.OFFLINE)
            assertEquals(offline, controller.setup.value)
            assertTrue(done.isEmpty())
            drive.uploadError = null
            val gate = CompletableDeferred<Unit>()
            drive.beforeUpload = { gate.await() }
            controller.save()
            assertEquals(PinSaving.SAVING, controller.setup.value.saving)
            assertTrue(controller.setupBack(), "back waits")
            assertEquals(
                false,
                phone.parts.keys.lock.value
                    ?.hasPin,
            )
            gate.complete(Unit)

            assertEquals(listOf(DrivePinDone.ON), done)
            assertEquals(LockInfo(true, "Old locker"), phone.parts.keys.lock.value)
            jobs.forEach { it.cancel() }
        }

    @Test
    fun back_goesOneStepBack_andLeavesFromTheFirst() =
        test {
            val phone = Phone("a", "2026-12" to "lunch")
            phone.sync()
            val controller = phone.controller(this)
            controller.startSetup()
            repeat(2) { PIN.forEach { controller.chooseDigit(it.digitToInt()) } }
            assertEquals(PinSetupStep.HINT, controller.setup.value.step)
            assertTrue(controller.setupBack())
            assertEquals(PinSetupStep.REPEAT, controller.setup.value.step)
            assertTrue(controller.setupBack())
            assertEquals(PinSetupStep.CHOOSE, controller.setup.value.step)
            assertFalse(controller.setupBack())

            controller.startSetup(isHintOnly = true)
            assertFalse(controller.setupBack())
        }

    @Test
    fun turningOff_isDoneOnlyWhenDriveHasIt() =
        test {
            val phone = Phone("a", "2026-12" to "lunch")
            phone.sync()
            phone.pins.change(PIN)
            val controller = phone.controller(this)
            drive.uploadError = Result.Error("x", DriveOfflineException())
            controller.turnOff()
            assertEquals(PinSaving.OFFLINE, controller.answer.value)
            assertEquals(
                true,
                phone.parts.keys.lock.value
                    ?.hasPin,
            )
            controller.leaveQuestion()
            assertEquals(PinSaving.NONE, controller.answer.value)

            drive.uploadError = null
            controller.turnOff()
            assertEquals(
                false,
                phone.parts.keys.lock.value
                    ?.hasPin,
            )
        }
}
