package com.arduia.expense.feature.onboarding.entry

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.feature.onboarding.OnboardingCompleteHandoff
import com.arduia.expense.feature.onboarding.ui.FirstLaunchFlow
import com.arduia.expense.ui.design.AppLanguage

interface OnboardingFeatureEntry {
    @Composable
    fun FirstLaunchFlow(
        onComplete: (OnboardingCompleteHandoff) -> Unit,
        modifier: Modifier = Modifier,
        language: AppLanguage = AppLanguage.DEFAULT,
        themeMode: ThemeMode = ThemeMode.SYSTEM,
        onThemeModeChange: (ThemeMode) -> Unit = {},
        onLanguageChange: (AppLanguage) -> Unit = {},
    )
}

internal class OnboardingFeatureEntryImpl : OnboardingFeatureEntry {
    @Composable
    override fun FirstLaunchFlow(
        onComplete: (OnboardingCompleteHandoff) -> Unit,
        modifier: Modifier,
        language: AppLanguage,
        themeMode: ThemeMode,
        onThemeModeChange: (ThemeMode) -> Unit,
        onLanguageChange: (AppLanguage) -> Unit,
    ) {
        com.arduia.expense.feature.onboarding.ui.FirstLaunchFlow(
            onComplete = { name, currencyCode ->
                onComplete(OnboardingCompleteHandoff(profileName = name, currencyCode = currencyCode))
            },
            modifier = modifier,
            language = language,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onLanguageChange = onLanguageChange,
        )
    }
}

object OnboardingFeatureUi : OnboardingFeatureEntry by OnboardingFeatureEntryImpl()
