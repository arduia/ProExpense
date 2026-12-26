package com.arduia.expense.feature.sync.profile

import android.accounts.Account
import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.concurrent.ExecutionException
import kotlin.coroutines.resume

/**
 * Sign-in through Credential Manager and Google's Drive permission through the Authorization API. Nothing
 * about the account or a token is ever logged. A screen that is destroyed while Google is asking counts as
 * no answer, so nothing waits forever.
 */
class PlayGoogleAccess(
    private val context: Context,
    private val foreground: ForegroundActivity,
    private val serverClientId: String,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val main: CoroutineDispatcher = Dispatchers.Main,
) : GoogleAccess {
    private val credentials by lazy { CredentialManager.create(context) }

    override val available: Boolean
        get() =
            serverClientId.isNotBlank() &&
                serverClientId != CLIENT_ID_PLACEHOLDER &&
                GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

    override suspend fun identify(): IdentityResult =
        withContext(main) {
            val activity = foreground.current
            if (activity == null) {
                IdentityResult.Cancelled
            } else {
                activity.untilDestroyed { askWho(activity) } ?: IdentityResult.Cancelled
            }
        }

    override suspend fun driveAccess(
        email: String?,
        mayAsk: Boolean,
    ): DriveAccessResult =
        withContext(main) {
            val activity = foreground.current.takeIf { mayAsk }
            try {
                val result = authorize(email)
                val consent = result.pendingIntent
                when {
                    !result.hasResolution() -> result.answer()
                    consent == null || activity == null -> DriveAccessResult.NotGiven
                    else -> {
                        val data = activity.untilDestroyed { ask(activity, consent) }
                        data?.let(::answerFrom) ?: DriveAccessResult.NotGiven
                    }
                }
            } catch (e: ApiException) {
                driveAccessProblem(e.statusCode)
            } catch (_: ExecutionException) {
                DriveAccessResult.Failed
            }
        }

    override suspend fun discard(token: String) {
        val request = ClearTokenRequest.builder().setToken(token).build()
        withContext(io) { runCatching { Tasks.await(Identity.getAuthorizationClient(context).clearToken(request)) } }
    }

    override suspend fun forgetSignIn() {
        try {
            credentials.clearCredentialState(ClearCredentialStateRequest())
        } catch (_: ClearCredentialException) {
            // The account is already forgotten in the app; Google's own hint is only a convenience.
        }
    }

    private suspend fun askWho(activity: ComponentActivity): IdentityResult {
        val option = GetSignInWithGoogleOption.Builder(serverClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val credential = credentials.getCredential(activity, request).credential
            val isGoogle =
                credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            if (isGoogle) GoogleIdTokenCredential.createFrom(credential.data).toIdentity() else IdentityResult.Failed
        } catch (e: GetCredentialCancellationException) {
            signInCancelled(e.errorMessage)
        } catch (_: GetCredentialException) {
            IdentityResult.Failed
        } catch (_: GoogleIdTokenParsingException) {
            IdentityResult.Failed
        }
    }

    private fun GoogleIdTokenCredential.toIdentity(): IdentityResult {
        val accountId = accountIdFrom(idToken) ?: return IdentityResult.Failed
        return IdentityResult.Success(
            GoogleIdentity(
                email = id,
                id = accountId,
                givenName = givenName,
                displayName = displayName,
                photoUrl = profilePictureUri?.toString(),
            ),
        )
    }

    /** The account is named, so Google cannot answer for another one that is also on the phone. */
    private suspend fun authorize(email: String?): AuthorizationResult {
        val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(DRIVE_APP_FOLDER_SCOPE)))
        if (email != null) request.setAccount(Account(email, GOOGLE_ACCOUNT_TYPE))
        val task = Identity.getAuthorizationClient(context).authorize(request.build())
        return withContext(io) {
            try {
                Tasks.await(task)
            } catch (e: ExecutionException) {
                throw e.cause as? ApiException ?: e
            }
        }
    }

    private fun answerFrom(data: Intent): DriveAccessResult =
        Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data).answer()

    private fun AuthorizationResult.answer(): DriveAccessResult = driveAccessFrom(grantedScopes, accessToken)

    private suspend fun ask(
        activity: ComponentActivity,
        consent: PendingIntent,
    ): Intent? =
        suspendCancellableCoroutine { waiting ->
            var launcher: ActivityResultLauncher<IntentSenderRequest>? = null
            launcher =
                activity.activityResultRegistry.register(
                    "$CONSENT_KEY${System.nanoTime()}",
                    ActivityResultContracts.StartIntentSenderForResult(),
                ) { result ->
                    launcher?.unregister()
                    if (waiting.isActive) waiting.resume(result.data.takeIf { result.resultCode == Activity.RESULT_OK })
                }
            waiting.invokeOnCancellation { launcher.unregister() }
            launcher.launch(IntentSenderRequest.Builder(consent.intentSender).build())
        }

    private companion object {
        const val GOOGLE_ACCOUNT_TYPE = "com.google"
        const val CONSENT_KEY = "google_drive_permission_"
    }
}
