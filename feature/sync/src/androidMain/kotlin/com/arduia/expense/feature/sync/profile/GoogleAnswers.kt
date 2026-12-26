package com.arduia.expense.feature.sync.profile

import com.google.android.gms.common.api.CommonStatusCodes
import kotlin.io.encoding.Base64

internal const val DRIVE_APP_FOLDER_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
internal const val CLIENT_ID_PLACEHOLDER = "REPLACE_WITH_GOOGLE_CLOUD_OAUTH_WEB_CLIENT_ID"

private const val REFUSED_ACCOUNT = "reauth failed"
private val ACCOUNT_ID = Regex("\"sub\"\\s*:\\s*\"(\\d+)\"")

/** Google may sign the user in and still leave Drive out, so the granted list decides, not the token. */
internal fun driveAccessFrom(
    grantedScopes: List<String>,
    token: String?,
): DriveAccessResult =
    when {
        DRIVE_APP_FOLDER_SCOPE !in grantedScopes -> DriveAccessResult.NotGiven
        token.isNullOrBlank() -> DriveAccessResult.Failed
        else -> DriveAccessResult.Granted(token)
    }

/** Play services reports a refused account as a cancel too; only its text tells it from a closed window. */
internal fun signInCancelled(message: CharSequence?): IdentityResult =
    if (message?.contains(REFUSED_ACCOUNT, ignoreCase = true) == true) {
        IdentityResult.Failed
    } else {
        IdentityResult.Cancelled
    }

internal fun driveAccessProblem(statusCode: Int): DriveAccessResult =
    when (statusCode) {
        CommonStatusCodes.NETWORK_ERROR, CommonStatusCodes.TIMEOUT -> DriveAccessResult.Offline
        CommonStatusCodes.CANCELED,
        CommonStatusCodes.SIGN_IN_REQUIRED,
        CommonStatusCodes.RESOLUTION_REQUIRED,
        -> DriveAccessResult.NotGiven
        else -> DriveAccessResult.Failed
    }

/** Google's stable account id from the ID token that Play services handed over on this phone. */
internal fun accountIdFrom(idToken: String): String? {
    val payload = idToken.split(".").getOrNull(1) ?: return null
    val decoder = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)
    val json = runCatching { decoder.decode(payload).decodeToString() }.getOrNull()
    return json?.let { ACCOUNT_ID.find(it) }?.groupValues?.get(1)
}
