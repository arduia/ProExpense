package com.arduia.expense.ui.home

import androidx.compose.runtime.saveable.SaverScope
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.shell.ShellGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** US-HOME-3 Scenarios 2 and 4 (REQ-HOME-6 R1–R3, R9; C1–C4, C6–C8, C20): when the invitation shows, and when never. */
class FirstExpenseInviteTest {
    private val home =
        InvitePlace(ShellGate.Shell, HomeNavTab.Home, isTabOnTop = true, isFirstDay = true, isOtherDialogOpen = false)

    private fun setUp(google: GoogleProfileState = GoogleProfileState.SignedOut()): FirstExpenseInvite {
        val invite = FirstExpenseInvite()
        invite.onSetUp(google)
        return invite
    }

    @Test
    fun c1_afterASetupOnThisPhone_itShowsOnHome() {
        val withoutDrive =
            listOf(
                GoogleProfileState.Unavailable,
                GoogleProfileState.SignedOut(),
                GoogleProfileState.SignedOut(signingIn = true),
            )
        withoutDrive.forEach { assertTrue("$it", setUp(it).isShown(home)) }
    }

    @Test
    fun c2_c3_whoSignedInToGoogle_isNeverAsked() {
        ProfileCopyStatus.entries.forEach {
            assertFalse("$it", setUp(GoogleProfileState.SignedIn("maya@example.com", it)).isShown(home))
        }
    }

    @Test
    fun c4_aNotebookWithEntries_endsIt_forGood() {
        val invite = setUp()
        invite.onChange(isNotebookEmpty = null, isWriting = false)
        assertTrue(invite.isShown(home))
        invite.onChange(isNotebookEmpty = false, isWriting = false)
        assertFalse(invite.isShown(home))
        invite.onChange(isNotebookEmpty = true, isWriting = false)
        assertFalse(invite.isShown(home))
    }

    @Test
    fun whoOpenedTheKeypadThemselves_isNotAskedAfterwards() {
        val invite = setUp()
        invite.onChange(isNotebookEmpty = true, isWriting = true)
        invite.onChange(isNotebookEmpty = true, isWriting = false)
        assertFalse(invite.isShown(home))
    }

    @Test
    fun c8_withoutASetup_anEmptyHomeAsksNothing() = assertFalse(FirstExpenseInvite().isShown(home))

    // Every place it must stay away from, one at a time.
    @Test
    fun r9_neverBeforeTheEntriesAreRead_overTheLock_orOverSomethingElse() {
        val invite = setUp()
        ShellGate.entries.filter { it != ShellGate.Shell }.forEach {
            assertFalse("$it", invite.isShown(home.copy(gate = it)))
        }
        HomeNavTab.entries.filter { it != HomeNavTab.Home }.forEach {
            assertFalse("$it", invite.isShown(home.copy(tab = it)))
        }
        assertFalse(invite.isShown(home.copy(isFirstDay = false)))
        assertFalse(invite.isShown(home.copy(isTabOnTop = false)))
        assertFalse(invite.isShown(home.copy(isOtherDialogOpen = true)))
        assertTrue(invite.isShown(home))
    }

    @Test
    fun c6_c20_onceEnded_onlyANewSetupBringsItBack() {
        val invite = setUp()
        invite.end()
        assertFalse(invite.isShown(home))
        invite.onSetUp(GoogleProfileState.SignedOut())
        assertTrue(invite.isShown(home))
    }

    @Test
    fun c18_aRotationKeepsIt() {
        listOf(true, false).forEach { armed ->
            val saved = with(FirstExpenseInvite.Saver) { SaverScope { true }.save(FirstExpenseInvite(armed)) }
            assertEquals(armed, FirstExpenseInvite.Saver.restore(saved!!)!!.isArmed)
        }
    }
}
