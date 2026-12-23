package com.arduia.expense.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** REQ-HOME-4 R19, C19 and belief 8: Home's words stay calm, complete and free of names in every language. */
class HomeWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private val keys = Regex("^(home_|customize_|shortcut_|money_|quick_access_)")

    private fun values(locale: String): Map<String, String> =
        Regex("<(string|plurals) name=\"([^\"]+)\"[^>]*>(.*?)</\\1>", RegexOption.DOT_MATCHES_ALL)
            .findAll(File(root, "app/src/main/res/values$locale/strings.xml").readText())
            .associate { it.groupValues[2] to it.groupValues[3] }
            .filterKeys { keys.containsMatchIn(it) }

    private val locales = listOf("", "-th", "-my", "-cn", "-de", "-ru")

    @Test
    fun everyHomeTextExistsInEveryLanguage() {
        val english = values("").keys
        locales.drop(1).forEach { assertEquals("values$it", emptySet<String>(), english - values(it).keys) }
    }

    @Test
    fun noTextBlamesOrAlarms() {
        val banned =
            mapOf(
                "" to Regex("\\b(debtor|overspent|failed|warning|must|bad|delinquent)\\b", RegexOption.IGNORE_CASE),
                "-th" to Regex("ลูกหนี้|ล้มเหลว|ทวงหนี้"),
                "-my" to Regex("ကြွေးမြီဆိုး"),
            )
        banned.forEach { (locale, words) ->
            val offenders = values(locale).filterValues { words.containsMatchIn(it) }
            assertTrue("values$locale: $offenders", offenders.isEmpty())
        }
    }

    /** A loan or split on Home says what it is; only the time is filled in, never a name. */
    @Test
    fun c19_loanAndSplitRowsHaveNoRoomForAName() {
        locales.forEach { locale ->
            val texts = values(locale)
            listOf("home_row_loan", "home_row_split").forEach {
                assertTrue("values$locale $it", "%" !in texts.getValue(it))
            }
            listOf("home_row_lent", "home_row_borrowed", "home_row_share").forEach {
                assertEquals("values$locale $it", 1, Regex("%\\d\\\$s").findAll(texts.getValue(it)).count())
            }
        }
    }
}
