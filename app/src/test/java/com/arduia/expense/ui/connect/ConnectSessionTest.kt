package com.arduia.expense.ui.connect

import android.net.Uri
import com.arduia.expense.data.CardKind
import com.arduia.expense.data.CardProfile
import com.arduia.expense.data.CardText
import com.arduia.expense.data.CheckedCard
import com.arduia.expense.data.ReadCard
import com.arduia.expense.data.Result
import com.arduia.expense.domain.FriendLinkState
import com.arduia.expense.testing.FakeConnections
import com.arduia.expense.testing.FakeContactFiles
import com.arduia.expense.testing.FakeScanner
import com.arduia.expense.testing.fakeLink
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** REQ-PRD-5 R22-R28, R32: what was scanned or opened, and every step until somebody is connected. */
@OptIn(ExperimentalCoroutinesApi::class)
class ConnectSessionTest {
    private val repository = FakeConnections()
    private val scanner = FakeScanner(ScanResult.Scanned(CardText.encode(byteArrayOf(1, 2, 3))))
    private val files = FakeContactFiles(File("contact")).apply { incoming = byteArrayOf(1) }
    private val uri = mockk<Uri>()
    private val steps = mutableListOf<ConnectStep?>()
    private val events = mutableListOf<ConnectEvent>()

    private fun card(isScanned: Boolean = true) =
        CheckedCard(byteArrayOf(1), CardProfile("Ken"), "ABCD2345EFGH6789", isScanned, knowsUser = false)

    private fun friend(
        suggested: String? = null,
        ended: String? = null,
    ) = Result.Success(ReadCard.Friend(card(), suggested, endedFriendId = ended))

    private fun test(block: suspend TestScope.(ConnectSession) -> Unit) =
        runTest {
            val session = ConnectSession(repository, scanner, files, this)
            val watcher = UnconfinedTestDispatcher(testScheduler)
            val watching =
                listOf(
                    launch(watcher) { session.step.toList(steps) },
                    launch(watcher) { session.events.collect(events::add) },
                )
            block(session)
            watching.forEach { it.cancel() }
        }

    private val seen get() = steps.map { it?.let { step -> step::class.simpleName } }

    @Test
    fun aScannedFriend_isShownOnce_withTheSavedOneOffered() =
        test { session ->
            repository.answer = friend(suggested = "ken")
            session.scan()
            advanceUntilIdle()
            assertEquals(listOf(null, "Found"), seen)
            assertEquals("ken", (session.step.value as ConnectStep.Found).targetId)
            assertEquals(listOf(ConnectEvent.Show), events)
        }

    // R32: a file that opens at once never flashes the page in between.
    @Test
    fun aFastFile_showsNoOpeningPage() =
        test { session ->
            repository.answer = friend()
            session.openFile(uri)
            advanceUntilIdle()
            assertEquals(listOf(null, "Found"), seen)
        }

    // The name of the file may be shown, but that it is Ken only after the seal was checked.
    @Test
    fun aSlowFile_saysOpening_andNothingMore_untilItWasChecked() =
        test { session ->
            repository.answer = friend()
            repository.gate = CompletableDeferred()
            session.openFile(uri)
            advanceTimeBy(299)
            runCurrent()
            assertEquals(listOf(null), seen)
            advanceTimeBy(60_000)
            assertEquals(listOf(null, ConnectStep.Opening("Ken")), steps)
            repository.gate?.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf(null, "Opening", "Found"), seen)
        }

    @Test
    fun aFileThatCannotBeRead_isNotTrusted() =
        test { session ->
            files.incoming = null
            session.openFile(uri)
            advanceUntilIdle()
            assertEquals(ConnectStep.Ended(ReadCard.NotTrusted, isFile = true), session.step.value)
        }

    @Test
    fun anAnswerThatFailed_isNotCalledAForgery() =
        test { session ->
            repository.answer = Result.Error("busy")
            session.scan()
            advanceUntilIdle()
            assertEquals(ConnectStep.Ended(null, isFile = false), session.step.value)
        }

    @Test
    fun leavingWhileAFileIsRead_opensNothingLater() =
        test { session ->
            files.gate = CompletableDeferred()
            session.openFile(uri)
            advanceTimeBy(1_000)
            session.close()
            files.gate?.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf(null, "Opening", null), seen)
            assertEquals(1, events.size)
        }

    @Test
    fun aScannerThatFails_isNotOfferedAgain() =
        test { session ->
            scanner.answer = ScanResult.Failed
            session.scan()
            advanceUntilIdle()
            assertFalse(session.canScan.value)
            assertEquals(listOf<ConnectEvent>(ConnectEvent.CannotScan), events)
            assertNull(session.step.value)
        }

    @Test
    fun aClosedScanner_changesNothing() =
        test { session ->
            scanner.answer = ScanResult.Closed
            session.scan()
            advanceUntilIdle()
            assertTrue(events.isEmpty())
            assertTrue(session.canScan.value)
        }

    // R24: from a friend's page that friend is meant, unless they have another account already.
    @Test
    fun startedFromAFriend_offersThatFriend() =
        test { session ->
            repository.answer = friend(suggested = "other")
            session.startFrom("min")
            session.scan()
            advanceUntilIdle()
            assertEquals("min", (session.step.value as ConnectStep.Found).targetId)
        }

    @Test
    fun startedFromAConnectedFriend_doesNotOfferThem() =
        test { session ->
            repository.links.value = listOf(fakeLink("min"))
            repository.answer = friend()
            session.startFrom("min")
            session.scan()
            advanceUntilIdle()
            assertNull((session.step.value as ConnectStep.Found).targetId)
        }

    @Test
    fun anEndedFriend_canOnlyBeThatFriend() =
        test { session ->
            repository.answer = friend(ended = "ken")
            session.startFrom("min")
            session.scan()
            advanceUntilIdle()
            val step = session.step.value as ConnectStep.Found
            assertEquals("ken", step.targetId)
            assertTrue(step.isFixed)
        }

    @Test
    fun theOfferedFriendStaysOffered_whenANewOneIsChosen() =
        test { session ->
            repository.answer = friend(suggested = "ken")
            session.scan()
            advanceUntilIdle()
            session.choose(null)
            var step = session.step.value as ConnectStep.Found
            assertNull(step.targetId)
            assertEquals("ken", step.offeredId)
            session.openList()
            session.choose("min")
            step = session.step.value as ConnectStep.Found
            assertEquals("min", step.targetId)
            assertFalse(step.isChoosing)
        }

    @Test
    fun connectTappedTwice_connectsOnce() =
        test { session ->
            repository.answer = friend(suggested = "ken")
            session.startFrom("ken")
            session.scan()
            advanceUntilIdle()
            session.connect()
            session.connect()
            advanceUntilIdle()
            assertEquals(listOf<String?>("ken"), repository.connectedWith)
            val done = events.last() as ConnectEvent.Connected
            assertEquals("ken", done.startedFromId)
            assertEquals(FriendLinkState.WAITING, done.link.state)
        }

    @Test
    fun aConnectionThatCouldNotBeSaved_isSaid_andCanBeTriedAgain() =
        test { session ->
            repository.answer = friend()
            session.scan()
            advanceUntilIdle()
            repository.isFailing = true
            session.connect()
            advanceUntilIdle()
            val step = session.step.value as ConnectStep.Found
            assertTrue(step.hasFailed)
            assertFalse(step.isConnecting)
            repository.isFailing = false
            session.connect()
            advanceUntilIdle()
            assertTrue(events.last() is ConnectEvent.Connected)
        }

    @Test
    fun theFileIsMadeOnce_alsoWhenTheShellAsksToo() =
        test { session ->
            session.profile = CardProfile("Maya")
            session.openSend(null)
            session.prepareWaitingFile()
            advanceUntilIdle()
            assertEquals(listOf("Maya"), files.written)
            assertEquals(
                "Maya.proexpense",
                session.sending.value
                    ?.file
                    ?.name,
            )
        }

    @Test
    fun withoutAName_theFileWaits() =
        test { session ->
            session.openSend(null)
            advanceUntilIdle()
            assertTrue(files.written.isEmpty())
            session.profile = CardProfile("Maya")
            session.prepareWaitingFile()
            advanceUntilIdle()
            assertEquals(listOf("Maya"), files.written)
        }

    @Test
    fun aFileWithoutRoom_isSaid_andTriedAgain() =
        test { session ->
            session.profile = CardProfile("Maya")
            files.hasRoom = false
            session.openSend(null)
            advanceUntilIdle()
            assertEquals(true, session.sending.value?.hasFailed)
            files.hasRoom = true
            session.prepareFile()
            advanceUntilIdle()
            assertEquals(false, session.sending.value?.hasFailed)
        }

    // R28: the friend counts as told only once an app was chosen for the new profile.
    @Test
    fun theFriendIsTold_onlyWhenAnAppWasChosen() =
        test { session ->
            repository.links.value = listOf(fakeLink("ken", knowsProfile = false))
            session.profile = CardProfile("Maya", isSignedIn = true)
            session.openSend("ken")
            advanceUntilIdle()
            session.chooseApp()
            advanceUntilIdle()
            assertFalse(
                repository.links.value
                    .single()
                    .knowsProfile,
            )
            files.onChosen?.invoke()
            advanceUntilIdle()
            assertTrue(
                repository.links.value
                    .single()
                    .knowsProfile,
            )
            assertNull(session.sending.value)
        }

    @Test
    fun aFileScannedAsACode_isStillCalledAFile() {
        val step = ConnectStep.Ended(ReadCard.TooOld("Ken", CardKind.FILE), isFile = false)
        val shown = connectUi(step, null, canScan = true, resources = mockk())
        assertEquals(ConnectUi.Refused(ConnectRefusal.TOO_OLD, isFile = true, "Ken"), shown)
    }
}
