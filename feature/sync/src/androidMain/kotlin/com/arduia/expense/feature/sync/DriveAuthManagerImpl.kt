package com.arduia.expense.feature.sync

import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.data.Result
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import com.arduia.expense.feature.sync.profile.GoogleAccess
import com.arduia.expense.feature.sync.profile.IdentityResult

/**
 * Record sync's connection (US-SYNC-1): who is signed in, then Google's Drive permission, both through the
 * one [GoogleAccess] the profile uses too. Needs an OAuth web client ID (docs/google_sign_in.md) and a phone
 * with Google Play services, so the real screens are checked by hand.
 */
class DriveAuthManagerImpl(
    private val access: GoogleAccess,
    private val tokenStore: EncryptedSyncTokenStore,
) : DriveAuthManager {
    override suspend fun signIn(): Result<DriveAccount> =
        when (val who = access.identify()) {
            is IdentityResult.Success -> connect(who.identity.email)
            is IdentityResult.Stopped -> stopped(ConnectProblem.SignIn(who.problem))
        }

    private suspend fun connect(email: String): Result<DriveAccount> =
        when (val answer = access.driveAccess(email, mayAsk = true)) {
            is DriveAccessResult.Granted -> {
                tokenStore.writeAccessToken(answer.token)
                Result.Success(DriveAccount(email))
            }
            // Declining leaves no partial state: nothing was stored (US-SYNC-1 Scenario 2).
            DriveAccessResult.NotGiven -> stopped(ConnectProblem.NoAccess)
            DriveAccessResult.Offline -> stopped(ConnectProblem.SignIn(GoogleSignInProblem.OFFLINE))
            DriveAccessResult.Failed -> stopped(ConnectProblem.SignIn(GoogleSignInProblem.FAILED))
        }

    override suspend fun signOut(): Result<Unit> {
        tokenStore.clear()
        return Result.Success(Unit)
    }

    private fun stopped(problem: ConnectProblem): Result<DriveAccount> {
        val cause = DriveConnectException(problem)
        return Result.Error(cause.message.orEmpty(), cause)
    }
}
