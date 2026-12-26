package com.arduia.expense.feature.onboarding.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.arduia.expense.data.GoogleProfile
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.GoogleSignInProblem

/** What the Google Drive card and its sheet draw, on the profile step and in Your profile (REQ-ONB-2). */
data class GoogleProfileUi(
    val state: GoogleProfileState = GoogleProfileState.Unavailable,
    val online: Boolean = true,
    val sheetOpen: Boolean = false,
    val keepCopy: Boolean = true,
    val actions: GoogleProfileActions = GoogleProfileActions(),
) {
    val isOffered: Boolean get() = state != GoogleProfileState.Unavailable
}

class GoogleProfileActions(
    val onOpenSheet: () -> Unit = {},
    val onCloseSheet: () -> Unit = {},
    val onKeepCopy: (Boolean) -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onTurnOnCopy: () -> Unit = {},
    val onRemove: () -> Unit = {},
)

@Composable
fun rememberGoogleProfileUi(profile: GoogleProfile): GoogleProfileUi {
    val state by profile.state.collectAsState()
    val online by profile.online.collectAsState()
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    var keepCopy by rememberSaveable { mutableStateOf(true) }
    val isSignedOut = state is GoogleProfileState.SignedOut
    var isMessageSeen by rememberSaveable { mutableStateOf(false) }
    var wasSigningIn by remember { mutableStateOf(false) }
    LaunchedEffect(isSignedOut) { if (!isSignedOut) sheetOpen = false }
    LaunchedEffect(state) {
        val signedOut = state as? GoogleProfileState.SignedOut
        val problem = signedOut?.problem
        // The sheet was closed before Google answered: only something to act on brings it back.
        if (wasSigningIn && problem != null && problem != GoogleSignInProblem.CLOSED) sheetOpen = true
        wasSigningIn = signedOut?.signingIn == true
    }
    return GoogleProfileUi(
        state = if (isMessageSeen) state.withoutProblem() else state,
        online = online,
        sheetOpen = sheetOpen && isSignedOut,
        keepCopy = keepCopy,
        actions =
            GoogleProfileActions(
                onOpenSheet = {
                    isMessageSeen = true
                    sheetOpen = true
                },
                onCloseSheet = { sheetOpen = false },
                onKeepCopy = { keepCopy = it },
                onSignIn = {
                    isMessageSeen = false
                    profile.signIn(keepCopy)
                },
                onTurnOnCopy = profile::turnOnCopy,
                onRemove = profile::removeAccount,
            ),
    )
}

/** An answer from an earlier try is not shown again when the sheet is opened anew. */
private fun GoogleProfileState.withoutProblem(): GoogleProfileState =
    if (this is GoogleProfileState.SignedOut) copy(problem = null) else this
