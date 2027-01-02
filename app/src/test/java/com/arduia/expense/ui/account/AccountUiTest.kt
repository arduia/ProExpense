package com.arduia.expense.ui.account

import com.arduia.expense.data.AccountKept
import com.arduia.expense.domain.Account
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.ui.more.ProfilePictureUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** REQ-PRD-5 R2: what Your account says about how well the account is kept. */
class AccountUiTest {
    private val on = DriveItem(on = true, line = DriveLine.DONE)
    private val off = DriveItem(on = false, line = DriveLine.NONE)

    private fun ui(
        drive: GoogleDriveUiState,
        kept: AccountKept? = null,
    ) = accountUi(" Ken ", ProfilePictureUi(), Account("c7"), kept, drive)

    private fun signedIn(isOn: Boolean = true) = GoogleDriveUiState.SignedIn("ken@example.com", if (isOn) on else off, off)

    @Test
    fun beforeTheAccountIsRead_nothingIsSaid() {
        val ui = ui(GoogleDriveUiState.Loading, AccountKept.OFF)
        assertNull(ui.isSignedIn)
        assertNull(ui.status)
        assertFalse(ui.isGoogleOffered)
        assertEquals("Ken", ui.name)
    }

    @Test
    fun withoutSignIn_itIsOnlyHere() {
        assertEquals(AccountStatus.ONLY_HERE, ui(GoogleDriveUiState.SignedOut()).status)
        assertEquals(true, ui(GoogleDriveUiState.SignedOut()).isGoogleOffered)
        assertEquals(AccountStatus.ONLY_HERE, ui(GoogleDriveUiState.Unavailable).status)
        assertEquals(false, ui(GoogleDriveUiState.Unavailable).isGoogleOffered)
    }

    @Test
    fun signedIn_everyAnswerHasItsStatus() {
        val expected =
            mapOf(
                null to AccountStatus.LOOKING,
                AccountKept.LOOKING to AccountStatus.LOOKING,
                AccountKept.OFF to AccountStatus.LOOKING,
                AccountKept.SAVED to AccountStatus.KEPT,
                AccountKept.NO_ACCESS to AccountStatus.NO_ACCESS,
                AccountKept.PIN_NEEDED to AccountStatus.PIN_NEEDED,
                AccountKept.WAITING to AccountStatus.OFFLINE,
                AccountKept.FAILED to AccountStatus.FAILED,
            )
        assertEquals(AccountKept.entries.toSet(), expected.keys.filterNotNull().toSet())
        expected.forEach { (kept, status) -> assertEquals("$kept", status, ui(signedIn(), kept).status) }
        assertEquals(AccountStatus.NOT_KEPT, ui(signedIn(isOn = false), AccountKept.OFF).status)
    }

    // State matrix: signing in never passes "Only on this phone" before the cloud answered.
    @Test
    fun signingIn_neverSaysOnlyHereAgain() {
        val steps = listOf(AccountKept.OFF, AccountKept.LOOKING, AccountKept.SAVED).map { ui(signedIn(), it).status }
        assertEquals(listOf(AccountStatus.LOOKING, AccountStatus.LOOKING, AccountStatus.KEPT), steps)
    }
}
