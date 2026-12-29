package com.arduia.expense.feature.importexport

import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.PersonalDataStore
import com.arduia.expense.data.Result
import com.arduia.expense.data.StartOver
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** REQ-MORE-5 R1 to R14: the way from the choice to the result, with everything shown in between. */
@OptIn(ExperimentalCoroutinesApi::class)
class ClearDataSessionTest {
    private val data = FakePhoneData()
    private val copy = FakeRecordsCopy(data.log)
    private val cloud = FakeCloudBackup()
    private val files = FakeBackupFiles()
    private val mark = FakeMark()
    private val seen = mutableListOf<ClearDataState>()
    private lateinit var session: ClearDataSession

    private fun test(block: suspend TestScope.() -> Unit) =
        runTest(UnconfinedTestDispatcher()) {
            val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
            session = session(scope)
            scope.launch { session.state.toList(seen) }
            block()
            scope.cancel()
        }

    private fun session(scope: CoroutineScope): ClearDataSession {
        val export = ExportGroupedDataUseCase(FakeImportExportRepository())
        val startOver = StartOver(data, copy, listOf(PersonalDataStore { data.log += "stores" }), mark)
        return ClearDataSession(scope, data, copy, startOver, BackupCheck(scope, data, export, cloud, files))
    }

    private val now get() = session.state.value

    private fun choose(vararg kinds: DataKind) {
        session.open()
        kinds.forEach(session::toggle)
        session.review(isStartOver = kinds.isEmpty())
    }

    private fun toLastStep(vararg kinds: DataKind) {
        choose(*kinds)
        session.next(hasPin = false)
        session.backup.saveInCloud()
        session.next(hasPin = false)
        assertEquals(ClearStep.CONFIRM, now.step)
    }

    // R1
    @Test
    fun opening_showsNothingRecordedOnlyWhenItIsKnown() =
        test {
            data.amounts.value = null
            session.open()
            assertEquals(null, now.amounts)
            assertFalse(now.isNothingRecorded)
            session.review(isStartOver = true)
            assertEquals(ClearStep.CHOOSE, now.step)
            data.amounts.value = SOME
            assertTrue(now.chosen.isEmpty())
            assertTrue(seen.none { it.isNothingRecorded })
        }

    // R1
    @Test
    fun onlyWhatIsThere_canBeChosen() =
        test {
            session.open()
            session.toggle(DataKind.PLANS)
            session.review(isStartOver = false)
            assertEquals(ClearStep.CHOOSE, now.step)
            session.toggle(DataKind.LOANS)
            assertEquals(setOf(DataKind.LOANS), now.kinds)
            session.review(isStartOver = false)
            assertEquals(ClearStep.REVIEW, now.step)
        }

    // C3
    @Test
    fun beforeSaving_thereIsNoWayOn() =
        test {
            choose(DataKind.EXPENSES)
            session.next(hasPin = false)
            session.next(hasPin = false)
            assertEquals(ClearStep.SAVE, now.step)
            session.clear()
            assertEquals(ClearStep.SAVE, now.step)
            assertTrue(data.log.isEmpty())
        }

    // C1
    @Test
    fun some_syncGoesOff_thenOnlyTheChosenKindsGo() =
        test {
            toLastStep(DataKind.EXPENSES, DataKind.LOANS)
            seen.clear()
            data.hold = CompletableDeferred()
            session.clear()
            assertEquals(ClearStep.WORKING, now.step)
            session.back()
            session.close()
            assertEquals(ClearStep.WORKING, now.step)
            data.hold?.complete(Unit)
            assertEquals(ClearStep.DONE, now.step)
            assertEquals(listOf("sync off", "clear EXPENSES, LOANS"), data.log)
            assertEquals(412, now.removed[DataKind.EXPENSES])
            assertEquals("maya@example.com", now.places.email)
            assertEquals(null, now.places.fileName)
            assertFalse(now.isStartingOver)
            assertTrue(seen.none { it.step == ClearStep.DONE && it.removed[DataKind.EXPENSES] != 412 })
            session.back()
            assertFalse(now.isOpen)
        }

    // R10
    @Test
    fun withAPin_itComesBeforeTheLastStep() =
        test {
            choose(DataKind.LOANS)
            session.next(hasPin = true)
            session.backup.saveInCloud()
            session.next(hasPin = true)
            assertEquals(ClearStep.PIN, now.step)
            session.clear()
            assertEquals(ClearStep.PIN, now.step)
            session.back()
            assertEquals(ClearStep.SAVE, now.step)
            assertTrue(session.backup.state.value.isSaved)
            session.next(hasPin = true)
            session.pinVerified()
            assertEquals(ClearStep.CONFIRM, now.step)
        }

    // C6
    @Test
    fun aChangeBeforeTheLastTap_leadsBackToSaving() =
        test {
            toLastStep(DataKind.LOANS)
            data.change()
            session.clear()
            assertEquals(ClearStep.SAVE, now.step)
            assertTrue(session.backup.state.value.isChanged)
            assertTrue(data.log.isEmpty())
        }

    // C8
    @Test
    fun withNothingRecorded_startOverNeedsNoSave() =
        test {
            data.amounts.value = DataAmounts()
            choose()
            session.next(hasPin = false)
            assertEquals(ClearStep.CONFIRM, now.step)
            session.back()
            assertEquals(ClearStep.REVIEW, now.step)
            session.next(hasPin = false)
            session.clear()
            assertEquals(ClearStep.DONE, now.step)
            assertEquals(listOf("signed out", "clear all", "stores"), data.log)
        }

    // C10
    @Test
    fun anError_saysThatNothingWasRemoved_andCanBeTriedAgain() =
        test {
            toLastStep(DataKind.LOANS)
            data.error = Result.Error("x")
            session.clear()
            assertEquals(ClearStep.FAILED, now.step)
            // Clearing turned records off itself; that does not undo the save.
            cloud.place.value = CloudPlace.SignedIn("maya@example.com", need = CloudNeed.RECORDS)
            data.error = null
            session.clear()
            assertEquals(ClearStep.DONE, now.step)
            assertEquals("maya@example.com", now.places.email)
        }

    // C2
    @Test
    fun startOver_isShownOverTheWholeApp_andKeepsWhereTheBackupIs() =
        test {
            session.open()
            session.review(isStartOver = true)
            session.next(hasPin = false)
            session.backup.makeFile("secret")
            session.backup.placeChosen("content://place")
            session.next(hasPin = false)
            assertFalse(now.isStartingOver)
            session.clear()
            assertEquals(ClearStep.DONE, now.step)
            assertTrue(now.isStartingOver)
            assertEquals("a.zip", now.places.fileName)
            assertTrue(now.places.hasFilePassword)
            assertEquals(null, now.places.email)
            assertFalse(mark.isSet)
        }

    // C10
    @Test
    fun aFailedStartOver_stillKnowsTheBackup() =
        test {
            toLastStep()
            data.error = Result.Error("x")
            session.clear()
            cloud.place.value = CloudPlace.SignedOut()
            data.error = null
            session.clear()
            assertEquals(ClearStep.DONE, now.step)
            assertEquals("maya@example.com", now.places.email)
        }

    // C11
    @Test
    fun anInterruptedStartOver_isFinishedFirst() =
        test {
            mark.isSet = true
            data.hold = CompletableDeferred()
            assertTrue(session.isUnfinished)
            session.finishInterrupted()
            session.finishInterrupted()
            assertEquals(ClearStep.WORKING, now.step)
            assertTrue(now.isStartingOver)
            data.hold?.complete(Unit)
            assertEquals(ClearStep.DONE, now.step)
            assertEquals(listOf("signed out", "clear all", "stores"), data.log)
        }

    @Test
    fun afterARestart_theStepAndTheSaveAreStillThere() =
        test {
            toLastStep(DataKind.LOANS)
            val kept = session.snapshot()
            val second = session(CoroutineScope(UnconfinedTestDispatcher(testScheduler)))
            second.restore(kept)
            assertEquals(ClearStep.CONFIRM, second.state.value.step)
            assertEquals(setOf(DataKind.LOANS), second.state.value.kinds)
            assertTrue(second.backup.state.value.isSaved)
            second.close()
        }

    @Test
    fun aRestartDuringStartOver_showsWhatReallyHappened() =
        test {
            toLastStep()
            data.hold = CompletableDeferred()
            session.clear()
            val kept = session.snapshot()
            val second = session(CoroutineScope(UnconfinedTestDispatcher(testScheduler)))
            mark.isSet = false
            second.restore(kept)
            assertEquals(ClearStep.FAILED, second.state.value.step)
        }

    @Test
    fun keepMyData_leavesEverythingAsItWas() =
        test {
            toLastStep(DataKind.LOANS)
            session.close()
            assertEquals(ClearDataState(), now)
            assertTrue(data.log.isEmpty())
            session.open()
            assertFalse(session.backup.state.value.isSaved)
        }

    // R15, C15
    @Test
    fun deletingTheDriveCopy_needsAFile_thePin_andAQuestion() =
        test {
            val export = ExportGroupedDataUseCase(FakeImportExportRepository())
            val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
            val drive = DriveCopySession(scope, cloud, BackupCheck(scope, data, export, cloud, files))
            val steps = mutableListOf<DriveCopyStep>()
            scope.launch { drive.state.collect { if (it.isOpen) steps += it.step } }
            drive.open()
            assertEquals(listOf("Pixel 7"), drive.state.value.otherPhones)
            drive.backup.saveInCloud()
            drive.ask(hasPin = true)
            assertEquals(DriveCopyStep.READY, drive.state.value.step)
            drive.backup.makeFile("")
            drive.backup.placeChosen("content://place")
            drive.ask(hasPin = true)
            assertEquals(DriveCopyStep.PIN, drive.state.value.step)
            drive.delete()
            assertEquals(0, cloud.deletions)
            drive.pinVerified()
            cloud.deletion = CloudDeletion.NOT_FINISHED
            cloud.hold = CompletableDeferred()
            steps.clear()
            drive.delete()
            drive.back()
            assertEquals(listOf(DriveCopyStep.WORKING), steps)
            cloud.hold?.complete(Unit)
            assertEquals(DriveCopyStep.NOT_FINISHED, drive.state.value.step)
            cloud.deletion = CloudDeletion.DONE
            drive.delete()
            assertEquals(DriveCopyStep.DONE, drive.state.value.step)
            drive.back()
            assertFalse(drive.state.value.isOpen)
            drive.open()
            drive.backup.makeFile("")
            drive.backup.placeChosen("content://place")
            drive.ask(hasPin = false)
            data.change()
            drive.delete()
            assertEquals(DriveCopyStep.READY, drive.state.value.step)
            assertEquals(2, cloud.deletions)
            scope.cancel()
        }
}
