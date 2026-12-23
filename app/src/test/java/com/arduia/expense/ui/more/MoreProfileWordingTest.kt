package com.arduia.expense.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** REQ-MORE-3 R10: the profile is the user's own note on this device, never an account. */
class MoreProfileWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private fun profileStrings(locale: String): Map<String, String> =
        Regex("<string name=\"(more_profile_[^\"]+)\"[^>]*>(.*?)</string>")
            .findAll(File(root, "app/src/main/res/values$locale/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }
            // The privacy line says there is no account, which is the point.
            .minus("more_profile_subtitle")

    @Test
    fun neverSoundsLikeAnAccount() {
        mapOf(
            "" to Regex("account|sign in|log ?in|user ?name", RegexOption.IGNORE_CASE),
            "-th" to Regex("บัญชี|เข้าสู่ระบบ"),
            "-my" to Regex("အကောင့်|လော့ဂ်"),
            "-de" to Regex("konto|anmeld|benutzername", RegexOption.IGNORE_CASE),
            "-ru" to Regex("аккаунт|уч[её]тн|войти", RegexOption.IGNORE_CASE),
            "-cn" to Regex("账号|账户|登录"),
        ).forEach { (locale, banned) ->
            val offenders = profileStrings(locale).filterValues { banned.containsMatchIn(it) }
            assertTrue("values$locale: $offenders", offenders.isEmpty())
        }
    }

    @Test
    fun everyLanguageHasEveryString() {
        val english = profileStrings("").keys
        assertTrue(english.size >= 9)
        listOf("-th", "-my", "-de", "-ru", "-cn").forEach { assertEquals(it, english, profileStrings(it).keys) }
    }
}
