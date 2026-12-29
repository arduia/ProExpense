package com.arduia.expense.ui.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** US-ONB-1 Scenarios 9 and 10, US-ONB-2, US-ONB-3 Scenario 6: the intro's words in every language. */
class IntroWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private fun strings(locale: String): Map<String, String> =
        Regex("<string name=\"([^\"]+)\"[^>]*>(.*?)</string>")
            .findAll(File(root, "feature/onboarding/src/androidMain/res/values$locale/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    @Test
    fun theNewWords_areInEveryLanguage_andTranslated() {
        val keys =
            listOf(
                "onboarding_lifetime_free",
                "onboarding_reports_subtitle",
                "onboarding_theme_system",
                "onboarding_theme_light",
                "onboarding_theme_dark",
                "onboarding_language_title",
                "onboarding_language_button",
                "profile_setup_later",
            )
        listOf("-th", "-my").forEach { locale ->
            keys.forEach { key ->
                val text = strings(locale).getValue(key)
                assertTrue("$locale $key", text.isNotBlank() && text != strings("").getValue(key))
            }
            assertTrue("%1\$s" in strings(locale).getValue("onboarding_language_button"))
        }
    }

    /** R28: the core is free for good, which is not a promise that everything ever added will be. */
    @Test
    fun r28_theFreeLine_speaksOfTheCoreFeatures() {
        assertEquals(
            "Core features are lifetime free. No ads.",
            strings("").getValue("onboarding_lifetime_free"),
        )
    }

    @Test
    fun r27_noSkipIsLeft() {
        listOf("", "-th", "-my").forEach { assertTrue(it, "skip" !in strings(it)) }
    }
}
