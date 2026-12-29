package com.arduia.expense.feature.onboarding.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.defaultCurrencyOptions
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition

enum class FirstLaunchStep {
    Onboarding,
    ProfileSetup,
}

/** The name, picture and Google side of the profile step, which the app holds so nothing typed is lost. */
class ProfileSetupDraft(
    val name: String = "",
    val nameLocked: Boolean = false,
    val picture: ProfileSetupPicture = ProfileSetupPicture(),
    val google: GoogleProfileUi = GoogleProfileUi(),
    /** The home currency Drive remembered; the user's own pick always wins. */
    val suggestedCurrency: String? = null,
    val actions: ProfileSetupActions = ProfileSetupActions(),
)

private const val DEFAULT_CURRENCY = "USD"

@Composable
fun FirstLaunchFlow(
    profile: ProfileSetupDraft,
    onComplete: (currencyCode: String) -> Unit,
    modifier: Modifier = Modifier,
    language: AppLanguage = AppLanguage.DEFAULT,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit = {},
) {
    var stepName by rememberSaveable { mutableStateOf(FirstLaunchStep.Onboarding.name) }
    var chosenCurrency by rememberSaveable { mutableStateOf<String?>(null) }
    var showCurrencySheet by rememberSaveable { mutableStateOf(false) }
    var currencySearchQuery by rememberSaveable { mutableStateOf("") }

    val step = FirstLaunchStep.valueOf(stepName)

    val suggestedCurrency = profile.suggestedCurrency?.takeIf { code -> defaultCurrencyOptions.any { it.code == code } }
    val selectedCurrencyCode = chosenCurrency ?: suggestedCurrency ?: DEFAULT_CURRENCY

    val profileState =
        ProfileSetupState(
            name = profile.name,
            nameLocked = profile.nameLocked,
            picture = profile.picture,
            google = profile.google,
            selectedCurrencyCode = selectedCurrencyCode,
            showCurrencySheet = showCurrencySheet,
            currencySearchQuery = currencySearchQuery,
        )

    val steps = rememberSaveableStateHolder()
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    // REQ-UI-2 R4: Get started pushes the profile step like any other forward move.
    AnimatedContent(
        targetState = step,
        transitionSpec = {
            motion.stepTransition(
                fromIndex = initialState.ordinal,
                toIndex = targetState.ordinal,
                reduceMotion = reduceMotion,
                rtl = rtl,
            )
        },
        label = "firstLaunchStep",
    ) { target ->
        // Keeps the slide and everything saveable on the step that is left, so Back finds it again (R36).
        steps.SaveableStateProvider(target.name) {
            when (target) {
                FirstLaunchStep.Onboarding -> {
                    OnboardingScreenContent(
                        modifier = modifier,
                        onGetStarted = { stepName = FirstLaunchStep.ProfileSetup.name },
                        language = language,
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        onLanguageChange = onLanguageChange,
                    )
                }
                FirstLaunchStep.ProfileSetup -> {
                    AskForDrivePin(profileState)
                    ProfileSetupScreenContent(
                        modifier = modifier,
                        state = profileState,
                        actions =
                            ProfileSetupActions(
                                onNameChange = profile.actions.onNameChange,
                                onOpenPicker = profile.actions.onOpenPicker,
                                onClosePicker = profile.actions.onClosePicker,
                                onPickPhoto = profile.actions.onPickPhoto,
                                onPickAvatar = profile.actions.onPickAvatar,
                                onRemovePicture = profile.actions.onRemovePicture,
                                onEditName = profile.actions.onEditName,
                                crop = profile.actions.crop,
                                onCurrencySelected = { chosenCurrency = it },
                                onOpenCurrencySheet = { showCurrencySheet = true },
                                onCloseCurrencySheet = {
                                    showCurrencySheet = false
                                    currencySearchQuery = ""
                                },
                                onCurrencySearchChange = { currencySearchQuery = it },
                                onStartTracking = { onComplete(selectedCurrencyCode) },
                                onBack = { stepName = FirstLaunchStep.Onboarding.name },
                            ),
                    )
                }
            }
        }
    }
}

/** Opens the Drive PIN page once by itself, as soon as nothing else is open; after that the card offers it. */
@Composable
private fun AskForDrivePin(state: ProfileSetupState) {
    val focus = LocalFocusManager.current
    var isAsked by rememberSaveable { mutableStateOf(false) }
    val isNeeded = (state.google.state as? GoogleProfileState.SignedIn)?.records == ProfileCopyStatus.PIN_NEEDED
    val isCovered = state.showCurrencySheet || state.picture.pickerOpen || state.picture.crop != null
    LaunchedEffect(isNeeded, isCovered) {
        if (!isNeeded) {
            isAsked = false
        } else if (!isAsked && !isCovered) {
            isAsked = true
            focus.clearFocus()
            state.google.actions.onEnterPin()
        }
    }
}

@Preview(
    name = "First launch — onboarding",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun FirstLaunchOnboardingPreview() {
    ProExpenseTheme {
        FirstLaunchFlow(profile = ProfileSetupDraft(), onComplete = {})
    }
}

@Preview(
    name = "First launch — profile name",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun FirstLaunchProfilePreview() {
    ProExpenseTheme {
        ProfileSetupScreenContent(
            state = ProfileSetupState(name = "Maya"),
            actions = ProfileSetupActions(),
        )
    }
}
