package com.arduia.expense.feature.importexport

import com.arduia.expense.data.CloudCheck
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
    private val cloudFiles = FakeCloudFiles()
    private val clearing = FakeClearing(data.log)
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
        return ClearDataSession(scope, data, copy, startOver, clearing, BackupCheck(scope, data, export, cloud, files, cloudFiles))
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

    // C11: the app finds out that it was set up only after the clearing has ended.
    @Test
    fun leavingMore_keepsTheResultOfStartOver_andEndsAnythingElse() =
        test {
            mark.isSet = true
            session.finishInterrupted()
            session.leave()
            assertEquals(ClearStep.DONE, now.step)
            assertTrue(now.isStartingOver)
            session.close()

            choose(DataKind.LOANS)
            session.leave()
            assertFalse(now.isOpen)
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
            val drive = DriveCopySession(scope, cloud, BackupCheck(scope, data, export, cloud, files, cloudFiles))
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

    private fun saveInTheCloud() {
        session.next(hasPin = false)
        session.backup.saveFile(BackupPlace.CLOUD)
        session.backup.makeFile("secret")
        session.next(hasPin = false)
        assertEquals(ClearStep.CONFIRM, now.step)
    }

    private fun toLastStepWithCloud(vararg kinds: DataKind) {
        choose(*kinds)
        session.setClearCloud(true)
        assertTrue(now.cloudChoice.isOn)
        saveInTheCloud()
        data.log.clear()
        seen.clear()
    }

    private fun missing(need: CloudNeed) = CloudCheck.NotPossible(need)

    // R22: Review, Off → Switch on
    @Test
    fun turningTheCloudOn_waitsForTheCheck() =
        test {
            choose()
            assertEquals(CloudChoice(), now.cloudChoice)
            clearing.hold = CompletableDeferred()
            session.setClearCloud(true)
            assertTrue(now.cloudChoice.isChecking)
            session.next(hasPin = false)
            assertEquals(ClearStep.REVIEW, now.step)
            assertFalse(session.backup.state.value.isClearingCloud)
            clearing.hold?.complete(Unit)
            assertEquals(CloudChoice(isOn = true, otherPhones = listOf("Galaxy A54")), now.cloudChoice)
            assertTrue(session.backup.state.value.isClearingCloud)
        }

    // Review, Checking → Switch off, back
    @Test
    fun aLateAnswer_doesNotTurnItOnAgain() =
        test {
            listOf({ session.setClearCloud(false) }, session::back).forEach { leave ->
                choose()
                val hold = CompletableDeferred<Unit>().also { clearing.hold = it }
                session.setClearCloud(true)
                leave()
                seen.clear()
                hold.complete(Unit)
                assertEquals(CloudChoice(), now.cloudChoice)
                assertTrue(seen.none { it.cloudChoice.isOn })
                assertFalse(session.backup.state.value.isClearingCloud)
                session.close()
            }
        }

    // R22, R26
    @Test
    fun whatStandsInTheWay_turnsItOff_andIsShown() =
        test {
            choose(DataKind.EXPENSES)
            val problems =
                listOf(CloudCheck.Damaged, CloudCheck.Failed, missing(CloudNeed.RECORDS), missing(CloudNeed.APP_UPDATE))
            problems.forEach {
                clearing.check = it
                session.setClearCloud(true)
                assertEquals(CloudChoice(problem = it), now.cloudChoice)
                assertFalse(session.backup.state.value.isClearingCloud)
            }
        }

    // Without synced records there is still the profile.
    @Test
    fun startOver_withoutRecordsInTheCloud_canClearItToo() =
        test {
            clearing.check = missing(CloudNeed.RECORDS)
            toLastStepWithCloud()
            session.clear()
            assertEquals(ClearStep.DONE, now.step)
        }

    // Review, On → Connection lost, and back again
    @Test
    fun aLostConnection_turnsItOff_untilItIsBack() =
        test {
            choose()
            session.setClearCloud(true)
            cloud.place.value = CloudPlace.SignedIn("maya@example.com", CloudNeed.CONNECTION)
            assertEquals(CloudChoice(problem = missing(CloudNeed.CONNECTION)), now.cloudChoice)
            session.back()
            session.review(isStartOver = true)
            assertEquals(CloudChoice(problem = missing(CloudNeed.CONNECTION)), now.cloudChoice)
            cloud.place.value = CloudPlace.SignedIn("maya@example.com")
            assertEquals(CloudChoice(), now.cloudChoice)
            session.setClearCloud(true)
            cloud.place.value = CloudPlace.SignedOut()
            assertEquals(CloudChoice(), now.cloudChoice)
        }

    // C24
    @Test
    fun turnedOff_nothingOfItIsDone() =
        test {
            choose(DataKind.EXPENSES)
            session.setClearCloud(true)
            session.setClearCloud(false)
            data.log.clear()
            session.next(hasPin = false)
            session.backup.saveInCloud()
            session.next(hasPin = false)
            session.clear()
            assertEquals(listOf("sync off", "clear EXPENSES"), data.log)
            assertEquals(null, now.cloudResult)
        }

    // R23, R28, C22
    @Test
    fun startOver_clearsTheCloudFirst() =
        test {
            toLastStepWithCloud()
            clearing.hold = CompletableDeferred()
            session.clear()
            assertTrue(now.isClearingCloud)
            assertTrue(session.snapshot().isEmpty())
            clearing.hold?.complete(Unit)
            assertEquals(ClearStep.DONE, now.step)
            assertEquals(listOf("prepare", "clear the cloud", "signed out", "clear all", "stores"), data.log)
            assertEquals(CloudResult.CLEARED, now.cloudResult)
            assertTrue(now.places.isCloudFile && now.places.hasCloudFilePassword)
            assertEquals("maya@example.com", now.places.email)
            // The end, or "Clearing" without the cloud, never comes before the cloud has ended.
            assertTrue(seen.none { it.isClearingCloud && it.cloudResult != null })
            assertTrue(seen.none { it.step == ClearStep.DONE && it.cloudResult != CloudResult.CLEARED })
        }

    // R28, C28
    @Test
    fun theCloudFails_thisPhoneKeepsEverything_andTryingAgainEndsIt() =
        test {
            toLastStepWithCloud()
            clearing.check = missing(CloudNeed.CONNECTION)
            session.clear()
            assertEquals(ClearStep.FAILED to CloudResult.FAILED, now.step to now.cloudResult)
            clearing.check = CloudCheck.Ready()
            clearing.deletion = CloudDeletion.NOT_FINISHED
            session.clear()
            assertEquals(ClearStep.FAILED to CloudResult.PARTLY, now.step to now.cloudResult)
            // A part is gone, also when the next try does not even reach it.
            clearing.deletion = CloudDeletion.OFFLINE
            session.clear()
            assertEquals(CloudResult.PARTLY, now.cloudResult)
            clearing.check = missing(CloudNeed.CONNECTION)
            session.clear()
            assertEquals(CloudResult.PARTLY, now.cloudResult)
            assertTrue(data.log.none { it == "signed out" || it == "clear all" })
            assertTrue(now.places.isCloudFile)

            clearing.check = CloudCheck.Ready()
            clearing.deletion = CloudDeletion.DONE
            session.clear()
            assertEquals(ClearStep.DONE, now.step)
            assertTrue(now.places.isCloudFile)
        }

    // The cloud is not cleared twice when only this phone failed.
    @Test
    fun thisPhoneFails_afterTheCloud_onlyThisPhoneIsTriedAgain() =
        test {
            toLastStepWithCloud()
            data.error = Result.Error("x")
            session.clear()
            assertEquals(ClearStep.FAILED to CloudResult.CLEARED, now.step to now.cloudResult)
            data.error = null
            data.log.clear()
            session.clear()
            assertEquals(listOf("signed out", "clear all", "stores"), data.log)
        }

    // R24, C23
    @Test
    fun some_areClearedHere_thenSent_andSyncStaysOn() =
        test {
            toLastStepWithCloud(DataKind.EXPENSES)
            session.clear()
            assertEquals(listOf("prepare", "clear EXPENSES, in the cloud too", "send"), data.log)
            assertEquals(ClearStep.DONE to CloudResult.CLEARED, now.step to now.cloudResult)
            assertTrue(copy.on)
            assertTrue(seen.none { it.step == ClearStep.DONE && it.cloudResult == null })
        }

    // R28, C29
    @Test
    fun some_withoutAConnection_theCloudFollows() =
        test {
            toLastStepWithCloud(DataKind.EXPENSES)
            clearing.check = missing(CloudNeed.CONNECTION)
            clearing.isSent = false
            session.clear()
            assertEquals(ClearStep.DONE to CloudResult.LATER, now.step to now.cloudResult)
        }

    // R26, C27: an entry of another phone that came with the last check is not in the backup yet.
    @Test
    fun whatArrivesWithTheLastCheck_leadsBackToSaving() =
        test {
            listOf(emptyArray(), arrayOf(DataKind.EXPENSES)).forEach { kinds ->
                toLastStepWithCloud(*kinds)
                clearing.whilePreparing = data::change
                session.clear()
                assertEquals(ClearStep.SAVE, now.step)
                assertTrue(session.backup.state.value.isChanged)
                assertFalse(now.isClearingCloud)
                assertEquals(listOf("prepare"), data.log)
                clearing.whilePreparing = {}
                session.close()
            }
        }

    @Test
    fun afterARestart_theChoiceIsStillThere_butNotAnUnfinishedCheck() =
        test {
            toLastStepWithCloud(DataKind.LOANS)
            val second = session(CoroutineScope(UnconfinedTestDispatcher(testScheduler)))
            second.restore(session.snapshot())
            assertEquals(CloudChoice(isOn = true, otherPhones = listOf("Galaxy A54")), second.state.value.cloudChoice)
            assertTrue(second.backup.state.value.isSaved)
            second.close()

            session.close()
            choose(DataKind.LOANS)
            session.setClearCloud(true)
            second.restore(session.snapshot())
            assertEquals(ClearStep.REVIEW, second.state.value.step)
            assertFalse(second.state.value.cloudChoice.isOn)
            assertFalse(second.backup.state.value.isClearingCloud)
            second.close()
        }
}
