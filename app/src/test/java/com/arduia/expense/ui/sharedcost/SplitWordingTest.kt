package com.arduia.expense.ui.sharedcost

import com.arduia.expense.feature.sharedcost.SplitListTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** REQ-SHC-1 wording: calm words, and every sentence exists in all three languages with the same values in it. */
class SplitWordingTest {
    private val res =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }
            .resolve("feature/sharedcost/src/androidMain/res")

    private fun strings(locale: String): Map<String, String> =
        Regex("<string name=\"([^\"]+)\"[^>]*>(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
            .findAll(File(res, "values$locale/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    // Older sentences still shown in English; nothing new may join them.
    private val notTranslatedYet =
        setOf(
            "shared_default_person_name",
            "shared_split_just_now",
            "shared_history_empty_action",
            "shared_history_empty_body",
            "shared_history_empty_title",
            "shared_switch_to_equal",
            "shared_per_person_varies",
            "shared_custom_split",
        )

    private fun values(text: String) = Regex("%\\d?\\$?[ds]").findAll(text).map { it.value }.toSortedSet()

    @Test
    fun everyLanguageHasTheSameSentencesAndValues() {
        val english = strings("")
        listOf("-th", "-my").forEach { locale ->
            val translated = strings(locale)
            assertEquals(locale, notTranslatedYet, english.keys - translated.keys)
            translated.forEach { (key, text) ->
                assertEquals("$locale $key", values(english.getValue(key)), values(text))
            }
        }
    }

    // Unticking a friend only takes them out of this split, so nothing may say the friend is removed.
    @Test
    fun friendsAreNeverDescribedAsRemoved() {
        val banned = Regex("\\b(delete|remove|drop|unfriend|kick)\\b", RegexOption.IGNORE_CASE)
        val hits = strings("").filter { (key, text) -> key.startsWith("shared_friend") && banned.containsMatchIn(text) }
        assertTrue("$hits", hits.isEmpty())
    }

    @Test
    fun theReviewStepIsNoLongerMentioned() {
        val old = Regex("\\b(review|summary)\\b", RegexOption.IGNORE_CASE)
        val hits = strings("").filterValues(old::containsMatchIn)
        assertTrue("$hits", hits.isEmpty())
    }

    // REQ-SHC-4 R5: a split saved without a name is known by these texts, so a new wording must join them.
    @Test
    fun everyDefaultNameIsKnown() {
        val titles = listOf("", "-th", "-my").map { strings(it).getValue("shared_split_default_title") }
        assertEquals(SplitListTitle.DEFAULTS, titles.toSet())
    }

    @Test
    fun peopleWithoutNamesAreCountedInEveryLanguage() {
        listOf("", "-th", "-my").forEach { locale ->
            val text = File(res, "values$locale/strings.xml").readText()
            val plural = text.substringAfter("<plurals name=\"shared_you_and_others\">").substringBefore("</plurals>")
            assertTrue(locale, Regex("quantity=\"other\">[^<]*%1\\\$d").containsMatchIn(plural))
        }
    }
}
