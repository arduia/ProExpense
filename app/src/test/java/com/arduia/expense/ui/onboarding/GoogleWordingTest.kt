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

    @Test
    fun everyLanguageHasEveryString() {
        val english = strings("").keys
        assertTrue(english.size >= 35)
        listOf("-th", "-my").forEach { assertEquals(it, english, strings(it).keys) }
    }

    @Test
    fun theCopyIsDescribedHonestly() {
        val text = strings("")
        assertTrue("encrypted" in text.getValue("google_profile_copy_line"))
        assertTrue("Google could still open it" in text.getValue("google_profile_copy_on"))
        assertTrue("expenses are never included" in text.getValue("google_profile_copy_on"))
        val removal = text.getValue("google_profile_remove_body")
        assertTrue("stay on this phone" in removal && "stays there too" in removal)
    }

    @Test
    fun noPromiseItCannotKeep_andNoHarshWords() {
        val words = "only you can|nobody|no one can|100%|delete|sync|records|unsafe|error|denied"
        val banned = Regex(words, RegexOption.IGNORE_CASE)
        val offenders = strings("").filterValues { banned.containsMatchIn(it) }
        assertTrue(offenders.toString(), offenders.isEmpty())
    }
}
