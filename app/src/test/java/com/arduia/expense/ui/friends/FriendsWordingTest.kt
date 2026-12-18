package com.arduia.expense.ui.friends

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// REQ-PRD-1 -> REQ-PRD-3 R1 / US-PPL-5: the Friends area never says "People" or "Person" in any shipped language.
class FriendsWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }

    private fun values(
        module: String,
        locale: String,
    ): Map<String, String> {
        val source = if (module == "app") "main" else "androidMain"
        val file = File(root, "$module/src/$source/res/values$locale/strings.xml")
        if (!file.exists()) return emptyMap()
        val text = file.readText()
        return Regex("<string name=\"([^\"]+)\"[^>]*>(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
            .findAll(text)
            .associate { it.groupValues[1] to it.groupValues[2] }
    }

    private val forbidden =
        mapOf(
            "" to Regex("\\b(people|person)\\b", RegexOption.IGNORE_CASE),
            "-th" to Regex("ผู้คน|บุคคล"),
            "-my" to Regex("လူများ|လူ(?!များ)\\s"),
        )

    @Test
    fun friendsAreaStringsAvoidTheOldWordInEveryLanguage() {
        val areaKeys = Regex("^(people_|debt_person_|friends_|friend_)")
        forbidden.forEach { (locale, word) ->
            val offenders =
                values("feature/debt", locale)
                    .filterKeys { areaKeys.containsMatchIn(it) }
                    .filterValues { word.containsMatchIn(it) }
            assertTrue("feature/debt$locale still says the old word: ${offenders.keys}", offenders.isEmpty())
        }
    }

    @Test
    fun homeAndSyncRowsSayFriends() {
        forbidden.forEach { (locale, word) ->
            val home = values("app", locale)["home_people_title"].orEmpty()
            val sync = values("feature/sync", locale)["sync_item_people"].orEmpty()
            assertTrue("home title missing", home.isNotBlank() || locale == "-my" || locale == "-th")
            assertTrue("home card title$locale: $home", !word.containsMatchIn(home))
            assertTrue("sync item$locale: $sync", !word.containsMatchIn(sync))
        }
    }

    // REQ-PRD-3 R6, R21: removing saved details never reads as deleting a person.
    @Test
    fun removalWordingNeverDeletesAFriend() {
        val banned =
            mapOf(
                "" to Regex("(delete|remove)\\s+(a\\s+|the\\s+)?friend", RegexOption.IGNORE_CASE),
                "-th" to Regex("ลบเพื่อน"),
                "-my" to Regex("သူငယ်ချင်း\\s*ဖျက်"),
            )
        banned.forEach { (locale, pattern) ->
            val offenders =
                values("feature/debt", locale)
                    .filterKeys { it.startsWith("friends_") }
                    .filterValues { pattern.containsMatchIn(it) }
            assertTrue("values$locale: $offenders", offenders.isEmpty())
        }
    }

    @Test
    fun contactInfoStringsExistInEveryLanguage() {
        val keys =
            listOf(
                "friends_info_cd",
                "friends_info_title",
                "friends_info_hint",
                "friends_info_empty",
                "friends_info_add",
                "friends_info_edit",
            )
        listOf("", "-th", "-my").forEach { locale ->
            val have = values("feature/debt", locale)
            keys.forEach { assertTrue("values$locale missing $it", have[it].orEmpty().isNotBlank()) }
        }
    }
}
