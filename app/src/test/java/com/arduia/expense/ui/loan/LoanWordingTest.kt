package com.arduia.expense.ui.loan

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// REQ-LOAN-1: money between friends is a loan everywhere the user reads; no text calls it a debt.
class LoanWordingTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }

    private val banned =
        mapOf(
            "values" to Regex("debt", RegexOption.IGNORE_CASE),
            "values-th" to Regex("หนี้"),
            "values-my" to Regex("အကြွေး"),
            "values-de" to Regex("Schulden\\b"),
            "values-ru" to Regex("долг", RegexOption.IGNORE_CASE),
            "values-cn" to Regex("债"),
        )

    private val modules: List<File> =
        listOf(File(root, "app/src/main/res"), File(root, "shared/src/androidMain/res")) +
            File(root, "feature").listFiles().orEmpty().map { File(it, "src/androidMain/res") }

    @Test
    fun noTextInAnyLanguageSaysDebt() {
        banned.forEach { (folder, word) ->
            val files = modules.map { File(it, "$folder/strings.xml") }.filter(File::exists)
            assertTrue("no $folder texts were found", files.isNotEmpty())
            val offenders = files.flatMap { file -> texts(file).filter { word.containsMatchIn(it) } }
            assertTrue("$folder still says it: $offenders", offenders.isEmpty())
        }
    }

    /** String, plural and array texts, without their keys: a key is never read by the user. */
    private fun texts(file: File): List<String> =
        Regex("<(string|item)\\b[^>]*>(.*?)</\\1>", RegexOption.DOT_MATCHES_ALL)
            .findAll(file.readText())
            .map { it.groupValues[2] }
            .toList()
}
