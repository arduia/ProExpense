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
        // Online mode says that nothing is disconnected.
        val honest =
            setOf(
                "drive_pin_forgot_body",
                "drive_pin_start_new",
                "cloud_online_mode_off",
                // Deleting the copy is for good, and is called so (REQ-MORE-5 R15).
                "drive_delete_copy",
                "drive_copy_gone_title",
            )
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

    // The screen has one name everywhere (REQ-SYNC-3 R38), and what Google keeps is still called Google Drive.
    @Test
    fun theScreenHasOneName() {
        listOf("", "-th", "-my").forEach { locale ->
            val text = drive(locale)
            val name = text.getValue("drive_title")
            assertTrue(locale, name != "Google Drive" && name in text.getValue("drive_pin_forgot_body"))
            assertTrue(locale, "Google Drive" in text.getValue("drive_account_line"))
        }
    }

    // REQ-SYNC-3 R36, R37: one step is left and nothing is wrong; Home and More say it in the same words.
    @Test
    fun theReminder_isCalm_andTheSameOnHomeAndMore() {
        listOf("", "-th", "-my").forEach { locale ->
            val app = strings("app/src/main/res/values$locale/strings.xml")
            val sync = drive(locale)
            assertEquals(sync.getValue("cloud_pin_required"), app.getValue("home_drive_pin_message"))
            assertEquals(sync.getValue("cloud_enter_pin"), app.getValue("home_drive_pin_action"))
        }
        val harsh = Regex("lost|locked|blocked|must|warning|failed|!", RegexOption.IGNORE_CASE)
        drive("").filterKeys { it.startsWith("cloud_") }.forEach { (key, text) ->
            assertTrue(key, !harsh.containsMatchIn(text))
        }
    }

    @Test
    fun thePrivacyNote_namesTheScreen_inEveryLanguage() {
        listOf("", "-cn", "-ru", "-th", "-my", "-de").forEach { locale ->
            val note = strings("app/src/main/res/values$locale/strings.xml").getValue("more_privacy_note")
            val name = if (locale == "-th") drive("-th").getValue("drive_title") else "Cloud sync"
            assertTrue(locale, name in note)
        }
    }

    // REQ-SYNC-4 R16, R20: every state has its own words, and none sounds as if records were lost.
    @Test
    fun theStatusCard_isCalm_andItsStatesDiffer() {
        listOf("", "-th", "-my").forEach { locale ->
            val titles = drive(locale).filterKeys { it.startsWith("drive_status_") && it.endsWith("_title") }.values
            assertEquals(locale, titles.size, titles.toSet().size)
            val signs = drive(locale).filterKeys { it.startsWith("cloud_sign_") }.values
            assertEquals(locale, signs.size, signs.toSet().size)
        }
        val harsh = Regex("locked|blocked|must|warning|danger|at risk|!", RegexOption.IGNORE_CASE)
        drive("").filterKeys { it.startsWith("drive_status_") }.forEach { (key, text) ->
            assertTrue(key, !harsh.containsMatchIn(text))
            assertTrue(key, "lost" !in text || "phone is lost" in text)
        }
        assertTrue("Drive PIN" in drive("").getValue("drive_status_synced_pin"))
    }
}
