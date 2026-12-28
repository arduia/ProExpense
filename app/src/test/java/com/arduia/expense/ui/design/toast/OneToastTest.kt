package com.arduia.expense.ui.design.toast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** REQ-UI-5 R1, R3: every screen shows the one shared toast, and what failed is always a Problem. */
class OneToastTest {
    private val sources: Map<String, String> =
        listOf("../app/src/main", "../feature", "../shared/src")
            .flatMap { File(it).walkTopDown().onEnter(::isMainSource).toList() }
            .filter { it.extension == "kt" }
            .associate { it.name to it.readText() }

    private fun isMainSource(dir: File) = dir.name != "build" && !dir.name.endsWith("Test")

    @Test
    fun r1_noOtherToastExists() {
        val others = listOf("android.widget.Toast", "SnackbarHost", "Snackbar(")
        val found = sources.filterValues { text -> others.any { it in text } }.keys
        assertEquals(emptySet<String>(), found)
    }

    @Test
    fun r1_theseHostsShowIt() {
        val hosts = sources.filter { (name, text) -> "ProToastHost(" in text && name != "ToastHost.kt" }.keys
        assertEquals(
            setOf(
                "ExpenseApp.kt",
                "HomeToasts.kt",
                "QuickAccessScreen.kt",
                "MoreFlow.kt",
                "MoreBudgetScreen.kt",
                "MoreTaxScreen.kt",
                "PeopleFeatureEntry.kt",
                "JournalFlow.kt",
                "JournalDetailScreen.kt",
                "EventsFlow.kt",
                "QuickLogFlow.kt",
                "SharedCostsFlow.kt",
                "GoogleDriveFlow.kt",
                "DuplicateHost.kt",
                "DrivePinHost.kt",
                "ExportSettingsFlow.kt",
                "ReportHandover.kt",
                "DownloadSheet.kt",
            ),
            hosts,
        )
    }

    @Test
    fun r3_failuresAreProblems_andBlockedPermissionsAreNotes() {
        val wrong =
            sources.flatMap { (name, text) ->
                TOAST
                    .findAll(text)
                    .filter { match ->
                        val (kind, message) = match.destructured
                        val expected =
                            when {
                                FAILURE.containsMatchIn(message) -> "Problem"
                                "permission_denied" in message || "up_to_date" in message -> "Note"
                                else -> null
                            }
                        expected != null && kind != expected
                    }.map { "$name: ${it.value}" }
            }
        assertEquals(emptyList<String>(), wrong)
        assertTrue(sources.values.sumOf { TOAST.findAll(it).count() } > 15)
    }

    private companion object {
        val TOAST = Regex("""ProToastData\(\s*(?:kind = )?ProToastKind\.(\w+),\s*(?:text = )?([^,)]+)""")
        val FAILURE = Regex("fail|error", RegexOption.IGNORE_CASE)
    }
}
