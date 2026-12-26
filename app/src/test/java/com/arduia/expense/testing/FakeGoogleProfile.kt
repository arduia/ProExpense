package com.arduia.expense.testing

import com.arduia.expense.data.FoundProfile
import com.arduia.expense.data.GoogleProfile
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.data.ProfileCopyStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/** Google as the screens see it; a test moves it from state to state itself. */
internal class FakeGoogleProfile(
    initial: GoogleProfileState = GoogleProfileState.Unavailable,
) : GoogleProfile {
    override val state = MutableStateFlow(initial)
    override val found = MutableStateFlow(FoundProfile())
    override val online = MutableStateFlow(true)
    override val copyMissed = MutableSharedFlow<ProfileCopyStatus>(extraBufferCapacity = 1)
    val signIns = mutableListOf<Boolean>()
    val saves = mutableListOf<ProfileChoices>()
    var turnedOn = 0

    override fun signIn(keepCopy: Boolean) {
        signIns += keepCopy
        state.value = GoogleProfileState.SignedOut(signingIn = true)
    }

    override fun turnOnCopy() {
        turnedOn++
    }

    override fun profileSaved(choices: ProfileChoices) {
        saves += choices
    }

    override fun removeAccount() {
        state.value = GoogleProfileState.SignedOut()
    }
}
