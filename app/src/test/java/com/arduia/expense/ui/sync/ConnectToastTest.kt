package com.arduia.expense.ui.sync

import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.feature.sync.ConnectProblem
import com.arduia.expense.feature.sync.ui.connectToast
import com.arduia.expense.ui.design.ProToastKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** US-SYNC-1 Scenarios 2 and 4: connecting never ends without a word. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ConnectToastTest {
    private fun toast(problem: ConnectProblem?) = connectToast(RuntimeEnvironment.getApplication(), problem)

    @Test
    fun theUsersOwnChoice_isANote() {
        val closed = toast(ConnectProblem.SignIn(GoogleSignInProblem.CLOSED))
        val noAccess = toast(ConnectProblem.NoAccess)
        assertEquals(listOf(ProToastKind.Note, ProToastKind.Note), listOf(closed.kind, noAccess.kind))
        assertTrue(closed.text != noAccess.text)
    }

    @Test
    fun everyProblem_saysWhatToDo() {
        val problems = GoogleSignInProblem.entries - GoogleSignInProblem.CLOSED
        (problems.map { ConnectProblem.SignIn(it) } + null).forEach {
            val toast = toast(it)
            assertEquals("$it", ProToastKind.Problem, toast.kind)
            assertTrue("$it", "try again" in toast.text)
        }
    }
}
