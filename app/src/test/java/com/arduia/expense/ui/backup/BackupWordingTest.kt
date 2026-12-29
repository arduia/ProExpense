package com.arduia.expense.ui.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** REQ-IE-2 R11, R14, R20: calm words, one word for one item, and no promise the app's own lock does not keep. */
class BackupWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private fun texts(locale: String): Map<String, String> {
        val file = File(root, "feature/importexport/src/androidMain/res/values$locale/strings.xml").readText()
        val single = Regex("<string name=\"([^\"]+)\"[^>]*>(.*?)</string>").findAll(file)
        val plurals = Regex("<plurals name=\"([^\"]+)\">(.*?)</plurals>", RegexOption.DOT_MATCHES_ALL).findAll(file)
        return (single + plurals).associate { it.groupValues[1] to it.groupValues[2] }
    }

    private val prefixes = listOf("backup_", "restore", "not_restored", "protect_locked", "import_")

    private fun own(locale: String) = texts(locale).filterKeys { key -> prefixes.any(key::startsWith) }

    @Test
    fun everyLanguageHasEveryText_withItsPlaceholders() {
        val holder = Regex("%\\d\\$[sd]")
        val english = own("")
        assertTrue(english.size > 80)
        listOf("-th", "-my").forEach { locale ->
            val translated = own(locale)
            assertEquals(locale, english.keys, translated.keys)
            english.forEach { (key, text) ->
                val expected = holder.findAll(text).map { it.value }.toSet()
                val actual = holder.findAll(translated.getValue(key)).map { it.value }.toSet()
                assertEquals("$locale $key", expected, actual)
            }
        }
    }

    @Test
    fun oneItemIsARecord_andNoWordIsTechnicalOrHarsh() {
        val banned =
            Regex(
                "entr(y|ies)|import|export|csv|json|encrypt|merge|overwrite|invalid|error|corrupt|!",
                RegexOption.IGNORE_CASE,
            )
        assertEquals(emptyMap<String, String>(), own("").filterValues(banned::containsMatchIn))
    }

    // The app's key is in its public source: only a password may be called a protection of one's own.
    @Test
    fun withoutAPassword_nothingIsCalledSafeOrPrivate() {
        val text = own("")
        listOf("backup_file_line", "backup_only_app", "protect_locked_line").forEach { key ->
            assertFalse(key, Regex("safe|secure|private", RegexOption.IGNORE_CASE).containsMatchIn(text.getValue(key)))
        }
        assertTrue("anyone with Pro Expense can" in text.getValue("protect_locked_line"))
    }

    @Test
    fun everyFailure_saysThatNothingChanged() {
        val text = own("")
        listOf("backup_drive_failed", "backup_file_failed").forEach { key ->
            assertTrue(key, text.getValue(key).endsWith("Your data on this phone is unchanged."))
        }
        listOf("restore_unreadable_line", "restore_newer_line").forEach { key ->
            assertTrue(key, text.getValue(key).endsWith("Nothing was changed."))
        }
        listOf("not_restored_failed", "not_restored_stopped").forEach { key ->
            assertTrue(key, text.getValue(key).endsWith("Your records are as they were before."))
        }
    }

    @Test
    fun theTwoTabs_neverReadAlike() {
        listOf("", "-th", "-my").forEach { locale ->
            val text = own(locale)
            assertNotEquals(locale, text["backup_tab_back_up"], text["backup_tab_restore"])
        }
    }
}
