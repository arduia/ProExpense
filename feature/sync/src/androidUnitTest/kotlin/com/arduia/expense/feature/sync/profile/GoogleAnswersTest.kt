package com.arduia.expense.feature.sync.profile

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

    /** US-ONB-6 Scenario 12. */
    @Test
    fun refusedAccount_isAFailure_butAClosedWindowIsNot() {
        assertIs<IdentityResult.Failed>(signInCancelled("[16] Account reauth failed."))
        assertIs<IdentityResult.Cancelled>(signInCancelled("activity is cancelled by the user."))
        assertIs<IdentityResult.Cancelled>(signInCancelled("[16] Cancelled by user."))
        assertIs<IdentityResult.Cancelled>(signInCancelled(null))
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
