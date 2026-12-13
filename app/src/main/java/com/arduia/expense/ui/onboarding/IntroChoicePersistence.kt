package com.arduia.expense.ui.onboarding

import com.arduia.expense.data.LocaleRepository
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.data.ThemeRepository
import com.arduia.expense.ui.design.AppLanguage

/** REQ-ONB-1 R20: the intro saves into the same stores as More › Theme and More › Language. */
suspend fun saveIntroTheme(
    themeRepository: ThemeRepository,
    mode: ThemeMode,
) {
    themeRepository.setThemeMode(mode)
}

/** Persists first, then [onSaved] (the Activity recreate re-reads the saved tag). */
suspend fun saveIntroLanguage(
    localeRepository: LocaleRepository,
    language: AppLanguage,
    onSaved: () -> Unit,
) {
    localeRepository.setLanguageTag(language.tag)
    onSaved()
}
