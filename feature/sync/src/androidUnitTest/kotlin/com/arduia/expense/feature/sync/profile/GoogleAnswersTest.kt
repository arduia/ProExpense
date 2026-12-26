package com.arduia.expense.feature.sync.profile

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.arduia.expense.data.GoogleSignInProblem
import com.google.android.gms.common.api.CommonStatusCodes
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** REQ-ONB-2 R4: every answer Google can give to the Drive permission. */
class GoogleAnswersTest {
    @Test
    fun granted_needsTheDriveScopeItself() {
        assertEquals("t", assertIs<DriveAccessResult.Granted>(driveAccessFrom(listOf("openid", DRIVE_APP_FOLDER_SCOPE), "t")).token)
        assertIs<DriveAccessResult.NotGiven>(driveAccessFrom(listOf("openid", "email"), "t"))
        assertIs<DriveAccessResult.NotGiven>(driveAccessFrom(emptyList(), null))
        assertIs<DriveAccessResult.Failed>(driveAccessFrom(listOf(DRIVE_APP_FOLDER_SCOPE), null))
    }

    @Test
    fun problems_areToldApart() {
        assertIs<DriveAccessResult.Offline>(driveAccessProblem(CommonStatusCodes.NETWORK_ERROR))
        assertIs<DriveAccessResult.NotGiven>(driveAccessProblem(CommonStatusCodes.CANCELED))
        assertIs<DriveAccessResult.NotGiven>(driveAccessProblem(CommonStatusCodes.RESOLUTION_REQUIRED))
        assertIs<DriveAccessResult.Failed>(driveAccessProblem(CommonStatusCodes.DEVELOPER_ERROR))
    }

    /** US-ONB-6 Scenarios 12 and 13. */
    @Test
    fun everyAnswerFromTheSignInWindow_hasItsOwnProblem() {
        val answers =
            listOf(
                GetCredentialCancellationException("[16] Account reauth failed.") to GoogleSignInProblem.FAILED,
                GetCredentialCancellationException("activity is cancelled by the user.") to GoogleSignInProblem.CLOSED,
                GetCredentialCancellationException("[16] Cancelled by user.") to GoogleSignInProblem.CLOSED,
                GetCredentialCancellationException(null) to GoogleSignInProblem.CLOSED,
                GetCredentialInterruptedException() to GoogleSignInProblem.CLOSED,
                NoCredentialException() to GoogleSignInProblem.NO_ACCOUNT,
                GetCredentialProviderConfigurationException() to GoogleSignInProblem.PLAY_SERVICES,
                GetCredentialUnsupportedException() to GoogleSignInProblem.PLAY_SERVICES,
                GetCredentialUnknownException("[7] Network error.") to GoogleSignInProblem.OFFLINE,
                GetCredentialUnknownException() to GoogleSignInProblem.FAILED,
            )
        answers.forEach { (error, problem) -> assertEquals(problem, signInProblem(error), "$error") }
    }

    @Test
    fun accountId_comesFromTheTokenPayload() {
        val payload = Base64.UrlSafe.encode("""{"iss":"x","sub":"10769150350006150715113082367"}""".encodeToByteArray())
        assertEquals("10769150350006150715113082367", accountIdFrom("h.$payload.s"))
        assertEquals("10769150350006150715113082367", accountIdFrom("h.${payload.trimEnd('=')}.s"))
        assertNull(accountIdFrom("h.%%%.s"))
        assertNull(accountIdFrom("nothing"))
    }
}
