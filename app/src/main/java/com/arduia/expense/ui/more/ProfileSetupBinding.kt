package com.arduia.expense.ui.more

import com.arduia.expense.data.FoundProfile
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.feature.onboarding.ui.GoogleProfileUi
import com.arduia.expense.feature.onboarding.ui.ProfileSetupActions
import com.arduia.expense.feature.onboarding.ui.ProfileSetupDraft
import com.arduia.expense.feature.onboarding.ui.ProfileSetupPicture

/** The profile step draws the same draft that Your profile edits later. */
internal fun ProfileEditor.toSetupDraft(
    state: ProfileEditorState,
    google: GoogleProfileUi,
    found: FoundProfile,
): ProfileSetupDraft =
    ProfileSetupDraft(
        name = state.name,
        nameLocked = state.isNameLocked(google.state is GoogleProfileState.SignedIn),
        picture =
            ProfileSetupPicture(
                avatarIndex = state.picture.avatarIndex,
                photo = state.picture.photo,
                processing = state.processing,
                pickerOpen = state.pickerOpen,
                refused = state.photoRefused,
                crop = state.crop,
            ),
        google = google,
        suggestedCurrency = found.currencyCode,
        actions =
            ProfileSetupActions(
                onNameChange = ::setName,
                onOpenPicker = ::openPicker,
                onClosePicker = ::closePicker,
                onPickPhoto = { launchPhotoPicker() },
                onPickAvatar = ::pickAvatar,
                onRemovePicture = ::removePicture,
                onEditName = ::unlockName,
                crop = cropActions(),
            ),
    )
