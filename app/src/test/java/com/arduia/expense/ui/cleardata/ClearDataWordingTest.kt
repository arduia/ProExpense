package com.arduia.expense.ui.cleardata

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** REQ-MORE-5: calm words in every language, that say what goes, what stays and how to get it back. */
class ClearDataWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    /** With the parts of plurals, each under its own name. */
    private fun texts(
        module: String,
        locale: String,
    ): Map<String, String> {
        val file = File(root, "feature/$module/src/androidMain/res/values$locale/strings.xml").readText()
        val single = Regex("<string name=\"([^\"]+)\"[^>]*>(.*?)</string>").findAll(file)
        val plurals =
            Regex("<plurals name=\"([^\"]+)\">(.*?)</plurals>", RegexOption.DOT_MATCHES_ALL).findAll(file)
        val other = Regex("<item quantity=\"other\">(.*?)</item>")
        return single.associate { it.groupValues[1] to it.groupValues[2] } +
            plurals.associate { it.groupValues[1] to other.find(it.groupValues[2])!!.groupValues[1] }
    }

    private val prefixes = listOf("clear_", "save_", "protect_", "drive_copy_", "import_", "amount_", "pin_clear_", "pin_drive_copy_")

    private fun own(locale: String) =
        (texts("importexport", locale) + texts("auth", locale))
            .filterKeys { key -> prefixes.any(key::startsWith) }

    @Test
    fun everyLanguageHasEveryText_withItsPlaceholders() {
        val holder = Regex("%\\d\\$[sd]")
        val english = own("")
        assertTrue(english.size > 120)
        listOf("-th", "-my").forEach { locale ->
            val translated = own(locale)
            assertEquals(locale, english.keys, translated.keys)
            english.forEach { (key, text) ->
                val expected = holder.findAll(text).map { it.value }.toSet()
                assertEquals("$locale $key", expected, holder.findAll(translated.getValue(key)).map { it.value }.toSet())
            }
        }
    }

    // Clearing the phone never sounds like loss; only what is in Drive is "deleted", because that is for good.
    @Test
    fun theWordsAreCalm() {
        val harsh = Regex("lost|lose |erase|wipe|destroy|permanent|fatal|error|warning|forever|!", RegexOption.IGNORE_CASE)
        assertEquals(emptyMap<String, String>(), own("").filterValues(harsh::containsMatchIn))
        val deletes = own("").filterValues { "delete" in it.lowercase() }.keys
        val aboutDrive = listOf("drive_copy_", "clear_cloud_", "import_cloud_")
        assertTrue(deletes.toString(), deletes.all { key -> aboutDrive.any(key::startsWith) || "drive_copy_" in key })
        deletes.filter { it.startsWith("clear_cloud_") }.forEach { key ->
            assertTrue(key, "for good" in own("").getValue(key))
        }
    }

    @Test
    fun beforeTheLastTap_itSaysWhatStaysAndHowToGetItBack() {
        val text = own("")
        assertTrue("at least one place" in text.getValue("save_needed"))
        assertEquals("To get it back", text["clear_get_back"])
        assertTrue("Nothing was removed" in text.getValue("clear_failed"))
        listOf("save_drive_failed", "save_file_failed").forEach { key ->
            assertTrue(key, text.getValue(key).endsWith("Nothing was removed."))
        }
        assertTrue("stay on your phones" in text.getValue("drive_copy_ask_line"))
        assertTrue("for good" in text.getValue("drive_copy_ask_line"))
        assertTrue("for good" in text.getValue("import_cloud_ask_line"))
        assertTrue("on this phone stay" in text.getValue("import_cloud_ask_line"))
        assertTrue("backup there stays" in text.getValue("clear_cloud_for_good_backup"))
    }

    // Two buttons of one question never read alike, in any language.
    @Test
    fun theWayOut_isNeverTheSameWordAsGoingOn() {
        listOf("", "-th", "-my").forEach { locale ->
            val text = own(locale)
            assertTrue(locale, text["clear_keep"] != text["clear_action"] && text["clear_keep"] != text["clear_start_over"])
            assertTrue(locale, text["drive_copy_keep"] != text["drive_copy_delete"])
            assertTrue(locale, text["import_cloud_ask_no"] != text["import_cloud_ask_yes"])
        }
    }
}
