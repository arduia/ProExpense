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
    val signIns = mutableListOf<Pair<Boolean, Boolean>>()
    val saves = mutableListOf<ProfileChoices>()
    var tries = 0

    /** What to keep each time: the profile, the records. */
    override fun signIn(
        keepProfile: Boolean,
        keepRecords: Boolean,
    ) {
        signIns += keepProfile to keepRecords
        state.value = GoogleProfileState.SignedOut(signingIn = true)
    }

    override fun tryAgain() {
        tries++
    }

    override fun profileSaved(choices: ProfileChoices) {
        saves += choices
    }
}
