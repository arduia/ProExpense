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
        val areaKeys = Regex("^(people_|loan_person_|friends_|friend_)")
        forbidden.forEach { (locale, word) ->
            val offenders =
                values("feature/loan", locale)
                    .filterKeys { areaKeys.containsMatchIn(it) }
                    .filterValues { word.containsMatchIn(it) }
            assertTrue("feature/loan$locale still says the old word: ${offenders.keys}", offenders.isEmpty())
        }
    }

    @Test
    fun syncRowSaysFriends() {
        forbidden.forEach { (locale, word) ->
            val sync = values("feature/sync", locale)["sync_item_people"].orEmpty()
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
                values("feature/loan", locale)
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
            val have = values("feature/loan", locale)
            keys.forEach { assertTrue("values$locale missing $it", have[it].orEmpty().isNotBlank()) }
        }
    }

    // REQ-SHC-3: the questions and the group are there in every language, and adding somebody has no Undo.
    @Test
    fun peopleOfSplits_haveWordsInEveryLanguage() {
        val keys = Regex("^(from_splits_|friends_(bills|same|use|already|bill)_?)")
        val english = values("feature/loan", "").filterKeys(keys::containsMatchIn)
        assertTrue("found ${english.size}", english.size > 15)
        listOf("-th", "-my").forEach { locale ->
            val have = values("feature/loan", locale)
            english.forEach { (key, text) ->
                assertTrue("values$locale missing $key", have[key].orEmpty().isNotBlank())
                listOf("%1\$s", "%2\$s").forEach {
                    assertTrue("values$locale $key: $it", (it in text) == (it in have.getValue(key)))
                }
            }
        }
    }

    // REQ-PRD-3 R26: a friend's picture is never called the user's own.
    @Test
    fun croppingAFriendsPicture_neverSaysYour() {
        mapOf(
            "" to Regex("\\byour?\\b", RegexOption.IGNORE_CASE),
            "-th" to Regex("ของคุณ"),
            "-my" to Regex("သင့်"),
        ).forEach { (locale, own) ->
            val strings = values("shared", locale)
            listOf("picture_crop_friend_title", "picture_crop_friend_spoken").forEach { key ->
                val text = strings[key].orEmpty()
                assertTrue("values$locale $key: $text", text.isNotBlank() && !own.containsMatchIn(text))
            }
        }
    }
}
