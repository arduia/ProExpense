package com.arduia.expense.ui.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** REQ-SYNC-2 R8, R9: says what is kept where and what happens next, and never frightens. */
class GoogleDriveWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private fun strings(path: String): Map<String, String> =
        Regex("<string name=\"([^\"]+)\"[^>]*>(.*?)</string>")
            .findAll(File(root, path).readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    private fun drive(locale: String) = strings("feature/sync/src/androidMain/res/values$locale/strings.xml")

    @Test
    fun everyLanguageHasEveryString() {
        val english = drive("").keys
        assertTrue(english.size > 60)
        listOf("-th", "-my").forEach { assertEquals(it, english, drive(it).keys) }
    }

    // A dropped or added placeholder would crash or lose the time or the address.
    @Test
    fun everyLanguageKeepsThePlaceholders() {
        val holder = Regex("%\\d\\$[sd]")
        val english = drive("")
        listOf("-th", "-my").forEach { locale ->
            drive(locale).forEach { (key, text) ->
                assertEquals("$locale $key", holder.find(english, key), holder.find(mapOf(key to text), key))
            }
        }
    }

    private fun Regex.find(
        texts: Map<String, String>,
        key: String,
    ) = findAll(texts.getValue(key)).map { it.value }.toSet()

    // R8: no two causes share their words.
    @Test
    fun everyCause_hasItsOwnWords() {
        val keys = listOf("access", "no_connection", "refused", "newer", "unreadable", "paused", "not_yet")
        listOf("", "-th", "-my").forEach { locale ->
            val texts = keys.map { drive(locale).getValue("drive_line_$it") }
            assertEquals(texts.size, texts.toSet().size)
        }
    }

    // R9: removing says what stays, for the phone and for Drive.
    @Test
    fun removing_saysWhatStays() {
        val text = drive("")
        val removal = text.getValue("drive_remove_body")
        assertTrue("stays on this phone" in removal && "already in Drive stay there" in removal)
        assertTrue("stays there" in text.getValue("drive_nothing_sent"))
        assertTrue("Google could still open it" in text.getValue("drive_folder_note"))
    }

    @Test
    fun noPromiseItCannotKeep_andNoHarshWords() {
        val words = "only you can|nobody|no one can|100%|delete|disconnect|unsafe|error|denied|failed|expired|token"
        val banned = Regex(words, RegexOption.IGNORE_CASE)
        // Leaving a copy behind that nobody can open does delete it, and must say so.
        val honest = setOf("drive_pin_forgot_body", "drive_pin_start_new")
        val offenders = drive("").filter { (key, text) -> key !in honest && banned.containsMatchIn(text) }
        assertTrue(offenders.toString(), offenders.isEmpty())
    }

    // REQ-SYNC-3 R17: a question, and what stays is said before what goes.
    @Test
    fun sameExpense_asks_andSaysWhatGoes() {
        listOf(
            "",
            "-th",
            "-my",
        ).forEach { locale -> assertTrue(locale, drive(locale).getValue("same_title").endsWith("?")) }
        val text = drive("")
        assertTrue("later entry" in text.getValue("same_note") && "all your phones" in text.getValue("same_note"))
        assertTrue(text.filterKeys { it.startsWith("same_") }.values.none { "duplicate" in it.lowercase() })
    }

    // The screen has one name everywhere (REQ-SYNC-2 R1).
    @Test
    fun theOldNameIsGone() {
        listOf("", "-cn", "-ru", "-th", "-my", "-de").forEach { locale ->
            val pointer = strings("app/src/main/res/values$locale/strings.xml").getValue("data_security_drive_pointer")
            assertTrue(locale, "Google Drive" in pointer && "Google Drive Sync" !in pointer)
        }
    }
}
