package com.arduia.expense.ui.onboarding

import com.arduia.expense.data.LocaleRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.data.ThemeRepository
import com.arduia.expense.ui.design.AppLanguage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** US-ONB-1 Scenario 7 / REQ-ONB-1 R20, C13: the intro writes into the More stores, language before recreate. */
class IntroChoicePersistenceTest {
    private class FakeTheme : ThemeRepository {
        var mode: ThemeMode? = null

        override suspend fun getThemeMode(): Result<ThemeMode> = Result.Success(mode ?: ThemeMode.SYSTEM)

        override suspend fun setThemeMode(mode: ThemeMode): Result<Unit> {
            this.mode = mode
            return Result.Success(Unit)
        }
    }

    private class FakeLocale(
        val events: MutableList<String>,
    ) : LocaleRepository {
        override suspend fun getLanguageTag(): Result<String> = Result.Success("")

        override suspend fun setLanguageTag(languageTag: String): Result<Unit> {
            events += "saved:$languageTag"
            return Result.Success(Unit)
        }
    }

    @Test
    fun theme_isSavedInTheMoreStore() =
        runTest {
            val repo = FakeTheme()
            saveIntroTheme(repo, ThemeMode.DARK)
            assertEquals(ThemeMode.DARK, repo.mode)
        }

    @Test
    fun language_isSavedBeforeTheScreenRecreates() =
        runTest {
            val events = mutableListOf<String>()
            saveIntroLanguage(FakeLocale(events), AppLanguage.THAI) { events += "recreate" }
            assertEquals(listOf("saved:th", "recreate"), events)
        }

    @Test
    fun shortCodes_matchTheLanguageTags() {
        assertEquals(listOf("EN", "MY", "TH"), AppLanguage.entries.map { it.shortCode })
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag(""))
    }
}
