package com.arduia.expense.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// REQ-LOG-2 "Wording": every tax text exists in every language of its file, keeps its placeholders, never sounds
// like advice or an obligation, and a setting that was not saved never sounds like a loss.
class TaxWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }

    private val sources =
        listOf(
            "app/src/main/res" to listOf("values-th", "values-my", "values-cn", "values-de", "values-ru"),
            "feature/logging/src/androidMain/res" to listOf("values-th", "values-my"),
            "feature/history/src/androidMain/res" to listOf("values-th", "values-my"),
        )
    private val taxText = Regex("<string name=\"((?:more_|journal_)?tax(?:_[a-z_]+)?)\">(.*?)</string>")
    private val placeholder = Regex("%\\d\\$[sd]")
    private val sameInEveryLanguage = setOf("tax_sheet_percent")

    @Test
    fun everyTaxText_isTranslated_withTheSamePlaceholders() {
        sources.forEach { (folder, languages) ->
            val english = texts("$folder/values")
            assertTrue(folder, english.isNotEmpty())
            languages.forEach { assertTranslated(english, "$folder/$it") }
        }
    }

    private fun assertTranslated(
        english: Map<String, String>,
        folder: String,
    ) {
        val translated = texts(folder)
        english.forEach { (key, text) ->
            val other = translated[key].orEmpty()
            assertTrue("$folder $key", other.isNotBlank())
            if (key !in sameInEveryLanguage) assertNotEquals("$folder $key", text, other)
            assertTrue("$folder $key: $other", placeholders(text) == placeholders(other))
        }
    }

    @Test
    fun taxTexts_areNeitherAdviceNorAlarm() {
        val banned =
            Regex("lost|deleted|fatal|error|failed|must|deduct|refund|claim|owe|due|invalid", RegexOption.IGNORE_CASE)
        sources.flatMap { (folder, _) -> texts("$folder/values").entries }.forEach { (key, text) ->
            assertFalse("$key: $text", banned.containsMatchIn(text))
        }
    }

    private fun placeholders(text: String) =
        placeholder
            .findAll(text)
            .map { it.value }
            .sorted()
            .toList()

    private fun texts(folder: String): Map<String, String> =
        taxText
            .findAll(File(root, "$folder/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }
}
