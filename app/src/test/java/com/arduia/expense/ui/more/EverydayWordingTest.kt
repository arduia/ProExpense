package com.arduia.expense.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// REQ-UI-6 "Wording": the new texts exist in every language, and a budget that was not saved never sounds lost.
class EverydayWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }

    private val alarming =
        mapOf(
            "values" to Regex("lost|deleted|fatal|error|failed", RegexOption.IGNORE_CASE),
            "values-th" to Regex("สูญหาย|ถูกลบ|ร้ายแรง"),
            "values-my" to Regex("ပျောက်|ဖျက်|အမှား"),
            "values-cn" to Regex("丢失|删除|错误"),
            "values-de" to Regex("verloren|gelöscht|Fehler", RegexOption.IGNORE_CASE),
            "values-ru" to Regex("потерян|удал[её]н|ошибк", RegexOption.IGNORE_CASE),
        )

    @Test
    fun budgetTexts_areInEveryLanguage_andStayCalm() {
        val english = text("app/src/main/res/values", "more_budget_edit")
        alarming.forEach { (folder, word) ->
            val edit = text("app/src/main/res/$folder", "more_budget_edit")
            val notSaved = text("app/src/main/res/$folder", "more_budget_not_saved")
            assertTrue(folder, folder == "values" || edit != english)
            assertFalse("$folder: $notSaved", word.containsMatchIn(notSaved))
        }
    }

    @Test
    fun newLoan_isTranslatedWhereTheLoansScreenIs() {
        val texts =
            listOf("values", "values-th", "values-my").map {
                text("feature/loan/src/androidMain/res/$it", "loan_add_title")
            }
        assertTrue("$texts", texts.toSet().size == texts.size)
    }

    private fun text(
        folder: String,
        key: String,
    ): String =
        Regex("<string name=\"$key\">(.*?)</string>")
            .find(File(root, "$folder/strings.xml").readText())
            ?.groupValues
            ?.get(1)
            .orEmpty()
            .also { assertTrue("$folder has no $key", it.isNotBlank()) }
}
