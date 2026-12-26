package com.arduia.expense.ui.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** REQ-ONB-2 R3, R13: says what is kept where, promises no more than is true, and never frightens. */
class GoogleWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private fun strings(locale: String): Map<String, String> =
        Regex("<string name=\"(google_profile_[^\"]+|profile_picture_[^\"]+)\"[^>]*>(.*?)</string>")
            .findAll(File(root, "feature/onboarding/src/androidMain/res/values$locale/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    /** The sign-in's own words, the same in setup, Your profile and Google Drive. */
    private fun signIn(locale: String): Map<String, String> =
        Regex("<string name=\"(google_[^\"]+)\"[^>]*>(.*?)</string>")
            .findAll(File(root, "shared/src/androidMain/res/values$locale/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    @Test
    fun everyLanguageHasEveryString() {
        val english = strings("").keys
        assertTrue(english.size + signIn("").size >= 35)
        listOf("-th", "-my").forEach {
            assertEquals(it, english, strings(it).keys)
            assertEquals(it, signIn("").keys, signIn(it).keys)
        }
    }

    @Test
    fun theCopyIsDescribedHonestly() {
        val text = strings("")
        assertTrue("encrypted" in text.getValue("google_profile_copy_line"))
        assertTrue("Google could still open it" in text.getValue("google_profile_copy_on"))
        assertTrue("expenses are never included" in text.getValue("google_profile_copy_on"))
    }

    /** US-ONB-6 Scenario 12: Google hides the reason, so the text names the most likely fix in every language. */
    @Test
    fun aFailedSignIn_suggestsCheckingTheConnection() {
        assertTrue("Check your internet or VPN" in signIn("").getValue("google_sign_in_failed"))
        listOf("-th", "-my").forEach { assertTrue(it, "VPN" in signIn(it).getValue("google_sign_in_failed")) }
    }

    /** US-ONB-6 Scenario 13: a message says what to do next, and no two problems share one. */
    @Test
    fun everyProblem_hasItsOwnWords() {
        val keys = listOf("closed", "unreachable", "no_account", "play_services", "not_kept", "sign_in_failed")
        listOf("", "-th", "-my").forEach { locale ->
            val texts = keys.map { signIn(locale).getValue("google_$it") }
            assertEquals(texts.size, texts.toSet().size)
        }
        val english = strings("")
        keys.drop(1).forEach { assertTrue(it, "try again" in signIn("").getValue("google_$it")) }
        assertTrue("try again" !in signIn("").getValue("google_closed"))
        listOf("missed", "missed_offline").forEach {
            assertTrue(it, english.getValue("google_profile_$it").startsWith("Saved on this phone"))
        }
    }

    @Test
    fun noPromiseItCannotKeep_andNoHarshWords() {
        val words = "only you can|nobody|no one can|100%|delete|sync|records|unsafe|error|denied"
        val banned = Regex(words, RegexOption.IGNORE_CASE)
        val offenders = (strings("") + signIn("")).filterValues { banned.containsMatchIn(it) }
        assertTrue(offenders.toString(), offenders.isEmpty())
    }
}
