package com.arduia.expense.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** REQ-MORE-4: the new texts exist in the app's three complete languages, and stay calm and free of jargon. */
class CalendarStartWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private val keys =
        listOf(
            "week_starts_on",
            "month_starts_on",
            "week_starts_region",
            "week_starts_region_now",
            "week_starts_caption",
            "month_starts_caption",
            "month_starts_this_month",
            "month_starts_short_months",
            "calendar_start_not_saved",
            "more_budget_this_month",
            "more_budget_caption_day",
            "more_budget_caption_last_day",
        )
    private val alarming =
        mapOf(
            "values" to Regex("lost|deleted|error|failed|cycle|period|reset day", RegexOption.IGNORE_CASE),
            "values-th" to Regex("สูญหาย|ถูกลบ|ร้ายแรง|รอบบิล"),
            "values-my" to Regex("ပျောက်|ဖျက်|အမှား"),
            "values-de" to Regex("verloren|gelöscht|Fehler"),
            "values-ru" to Regex("потерян|удал[её]н|ошибк", RegexOption.IGNORE_CASE),
            "values-cn" to Regex("丢失|删除|错误"),
        )

    private fun texts(folder: String): Map<String, String> {
        val file = File(root, "app/src/main/res/$folder/strings.xml").readText()
        return Regex("<string name=\"([^\"]+)\">(.*?)</string>")
            .findAll(file)
            .associate { it.groupValues[1] to it.groupValues[2] }
    }

    @Test
    fun everyTextIsTranslated_calm_andKeepsItsPlaceholders() {
        val english = texts("values")
        val placeholder = Regex("%\\d\\$[sd]")
        alarming.forEach { (folder, words) ->
            val shown = texts(folder)
            keys.forEach { key ->
                val text = shown[key].orEmpty()
                assertTrue("$folder $key", text.isNotBlank())
                assertTrue("$folder $key", folder == "values" || text != english[key])
                assertFalse("$folder $key: $text", words.containsMatchIn(text))
                assertEquals(
                    "$folder $key",
                    placeholder.findAll(english.getValue(key)).map { it.value }.toList(),
                    placeholder.findAll(text).map { it.value }.toList(),
                )
            }
        }
    }
}
