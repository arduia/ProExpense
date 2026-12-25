package com.arduia.expense.ui.events

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// Plan core wording: group costs never talk about deleting a friend, and every plan string exists in th and my.
class PlanWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }

    private fun values(locale: String): Map<String, String> {
        val file = File(root, "feature/plan/src/androidMain/res/values$locale/strings.xml")
        return Regex("<string name=\"([^\"]+)\"[^>]*>(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
            .findAll(file.readText())
            .associate { it.groupValues[1] to it.groupValues[2] }
    }

    @Test
    fun groupStringsNeverDeleteOrRemoveAFriend() {
        val banned =
            mapOf(
                "" to Regex("(delete|remove|drop)\\s+(a\\s+|the\\s+)?friend", RegexOption.IGNORE_CASE),
                "-th" to Regex("ลบเพื่อน"),
                "-my" to Regex("သူငယ်ချင်း\\s*ဖျက်"),
            )
        banned.forEach { (locale, pattern) ->
            val groupStrings = values(locale).filterKeys { it.startsWith("group_") }
            val offenders = groupStrings.filterValues { pattern.containsMatchIn(it) }
            assertTrue("values$locale: $offenders", offenders.isEmpty())
        }
    }

    @Test
    fun everyPlanStringExistsInThaiAndBurmese() {
        val prefixes = Regex("^(group_|trip_|plan_|plans_)")
        val english = values("").keys.filter { prefixes.containsMatchIn(it) }.toSet()
        listOf("-th", "-my").forEach { locale ->
            val missing = english - values(locale).keys
            assertTrue("values$locale is missing: $missing", missing.isEmpty())
        }
    }

    @Test
    fun groupSetupAsksForANewFriendNotANewName() {
        val english = values("")
        assertTrue(english["group_new_friend"] == "New friend")
        val offenders =
            english.filter { (key, text) ->
                key.startsWith("group_") &&
                    Regex("new name", RegexOption.IGNORE_CASE).containsMatchIn(text)
            }
        assertTrue("$offenders", offenders.isEmpty())
    }

    // REQ-PLN-5 — a friend in a plan keeps their info; the words never speak of deleting the friend.
    @Test
    fun theBlockedDeleteMessageSpeaksOfTheInfoNeverOfTheFriend() {
        val file = File(root, "feature/loan/src/androidMain/res/values/strings.xml")
        val block = Regex("<plurals name=\"friends_in_plans_body\">.*?</plurals>", RegexOption.DOT_MATCHES_ALL)
        val text = checkNotNull(block.find(file.readText())).value
        val deletesFriend = Regex("(delete|remove|drop)\\s+(this\\s+|the\\s+)?friend", RegexOption.IGNORE_CASE)
        assertTrue(text, text.contains("info"))
        assertTrue(text, !deletesFriend.containsMatchIn(text))
    }

    // REQ-PLN-1 E14–E17 — the popup promises only what it does and never scolds.
    @Test
    fun theConfirmPopupSpeaksCalmlyAndKeepsTheItemsName() {
        val banned = Regex("cannot|can't|can’t|forever|permanent|warning|error|undo", RegexOption.IGNORE_CASE)
        val english = values("").filterKeys { it.startsWith("plan_item_confirm_") }
        assertTrue("$english", english.size >= 12 && english.values.none { banned.containsMatchIn(it) })
        listOf("", "-th", "-my").forEach { locale ->
            assertTrue(locale, "%1\$s" in values(locale).getValue("plan_item_confirm_title"))
        }
    }

    // REQ-PLN-6 — the description says it is optional in every language, and no text about it warns or demands.
    @Test
    fun theDescriptionIsOfferedAsOptionalAndNeverDemanded() {
        val optional = mapOf("" to "optional", "-th" to "ไม่บังคับ", "-my" to "မထည့်လည်းရ")
        val keys = listOf("description_label", "description_placeholder", "section_about", "about_more", "about_less")
        val banned = Regex("must|required|cannot|can.t|error|warning|too long", RegexOption.IGNORE_CASE)
        optional.forEach { (locale, word) ->
            val texts = keys.associateWith { values(locale).getValue("plan_$it") }
            assertTrue("values$locale: $texts", word in texts.getValue("description_label"))
            assertTrue("values$locale: $texts", texts.values.none { it.isBlank() || banned.containsMatchIn(it) })
        }
    }
}
