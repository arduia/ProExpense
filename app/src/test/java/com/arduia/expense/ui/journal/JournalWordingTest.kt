package com.arduia.expense.ui.journal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** REQ-HIS-2 wording: calm, never blaming, and present in every language. */
class JournalWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }

    private fun values(
        module: String,
        locale: String,
    ): Map<String, String> {
        val file = File(root, "$module/res/values$locale/strings.xml")
        return Regex("<(string|plurals) name=\"([^\"]+)\"[^>]*>(.*?)</\\1>", RegexOption.DOT_MATCHES_ALL)
            .findAll(file.readText())
            .associate { it.groupValues[2] to it.groupValues[3] }
    }

    private fun journal(locale: String) = values("feature/history/src/androidMain", locale)

    private fun arguments(text: String) = Regex("%\\d+\\$[sd]").findAll(text).map { it.value }.toSet()

    @Test
    fun everyJournalStringExistsInThaiAndBurmese_withTheSameArguments() {
        val english = journal("")
        listOf("-th", "-my").forEach { locale ->
            val translated = journal(locale)
            assertEquals("values$locale", english.keys, translated.keys)
            english.forEach { (key, text) ->
                assertEquals("values$locale $key", arguments(text), arguments(translated.getValue(key)))
            }
        }
    }

    @Test
    fun undoWordsExistInEveryAppLanguage() {
        listOf("", "-cn", "-de", "-my", "-ru", "-th").forEach { locale ->
            val strings = values("app/src/main", locale)
            listOf("home_undo", "home_entry_deleted_named", "home_undo_failed").forEach { key ->
                assertTrue("values$locale is missing $key", key in strings)
            }
        }
        // "Delete again" is what the Burmese once said for Undo.
        assertTrue(!values("app/src/main", "-my").getValue("home_undo").contains("ဖျက်"))
    }

    @Test
    fun messages_neverBlameOrAlarm() {
        val alarming = Regex("\\b(error|failed|invalid|lost|wrong)\\b", RegexOption.IGNORE_CASE)
        val offenders = journal("").filterValues { alarming.containsMatchIn(it) }
        assertTrue("$offenders", offenders.isEmpty())
    }

    // REQ-HIS-3 R11: the delete question says what goes and what stays, and names an income as one.
    @Test
    fun deletingSaysWhatStays_inEveryLanguage() {
        listOf("", "-th", "-my").forEach { locale ->
            val strings = journal(locale)
            listOf("journal_delete_body", "journal_delete_plan_stays", "journal_delete_repeat_stops").forEach { key ->
                assertTrue("values$locale is missing $key", strings[key].orEmpty().isNotBlank())
            }
            assertTrue(strings["journal_delete_title"] != strings["journal_delete_income_title"])
        }
    }
}
