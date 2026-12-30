package com.arduia.expense.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** REQ-HOME-6 R1, R6 and belief 8: an offer in every language, never an order, a question or a warning. */
class FirstExpenseWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private val locales = listOf("", "-th", "-my", "-cn", "-de", "-ru")

    private fun values(locale: String): Map<String, String> =
        Regex("<string name=\"(first_(?:expense|income)_\\w+)\">(.*?)</string>")
            .findAll(File(root, "app/src/main/res/values$locale/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    @Test
    fun theApprovedEnglish() =
        assertEquals(
            mapOf(
                "first_expense_title" to "Your notebook is ready",
                "first_expense_body" to "Your last expense today, a clear picture by the end of the month.",
                "first_expense_action" to "Try last expense",
                "first_expense_saved" to "First expense saved",
                "first_income_saved" to "First income saved",
            ),
            values(""),
        )

    @Test
    fun everyLanguageHasItsOwnText() =
        locales.drop(1).forEach { locale ->
            assertEquals("values$locale", values("").keys, values(locale).keys)
            values(locale).forEach { (key, text) -> assertTrue("$locale $key", text != values("")[key]) }
        }

    @Test
    fun noTextAsks_orders_orShouts() {
        val words = "must|should|need|don.t forget|müssen|должны"
        val asking = Regex("[?!？！]|\\b($words)\\b|ต้อง|อย่าลืม", RegexOption.IGNORE_CASE)
        locales.forEach { locale ->
            val offenders = values(locale).filterValues { asking.containsMatchIn(it) }
            assertTrue("values$locale: $offenders", offenders.isEmpty())
        }
    }
}
