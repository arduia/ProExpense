package com.arduia.expense.feature.importexport

import com.arduia.expense.data.ExportFormat
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.io.inputstream.ZipInputStream
import java.io.InputStream

/**
 * Reads the expenses file out of an exported zip so the exported file round-trips through import
 * without manual extraction (US-IE-2). Both `expenses.csv` (the grouped-CSV export) and
 * `expenses.json` (the JSON export option) are recognized — the other per-type CSVs are reference
 * exports without an import path — except the people files (loans, splits, settlements, aliases),
 * which ride along so a backup restores them (REQ-PRD-1 R23).
 */
object ImportZipReader {
    sealed interface ZipRead {
        data class Success(
            val content: String,
            val format: ExportFormat,
            val peopleFiles: Map<String, String> = emptyMap(),
        ) : ZipRead

        data class NewerVersion(
            val version: Int,
        ) : ZipRead

        object NeedsPassword : ZipRead

        object NoExpensesCsv : ZipRead

        object Unreadable : ZipRead
    }

    const val FORMAT_ENTRY = "format.json"

    /** The backup format this app writes; a missing [FORMAT_ENTRY] means version 1, an unreadable one is refused. */
    const val FORMAT_VERSION = 3

    fun formatJson(): String = "{\"version\":$FORMAT_VERSION}"

    private val VERSION_FIELD = Regex("\"version\"\\s*:\\s*(\\d+)")

    private const val EXPENSES_CSV_ENTRY = "expenses.csv"
    private const val EXPENSES_JSON_ENTRY = "expenses.json"
    private val PEOPLE_ENTRIES =
        setOf("debts.csv", "shared_costs.csv", "settlements.csv", "person_aliases.csv", "friends.csv", "friend_photos.csv")

    fun readExpensesCsv(
        inputStream: InputStream,
        password: String? = null,
    ): ZipRead =
        try {
            ZipInputStream(inputStream, password?.takeIf { it.isNotBlank() }?.toCharArray()).use { zip ->
                var expenses: Pair<String, ExportFormat>? = null
                val people = mutableMapOf<String, String>()
                var version = 1
                var entry = zip.nextEntry
                while (entry != null) {
                    val fileName = entry.fileName.substringAfterLast('/')
                    val format =
                        when (fileName) {
                            EXPENSES_CSV_ENTRY -> ExportFormat.CSV
                            EXPENSES_JSON_ENTRY -> ExportFormat.JSON
                            else -> null
                        }
                    if (fileName == FORMAT_ENTRY) {
                        val text = zip.readBytes().toString(Charsets.UTF_8)
                        version = VERSION_FIELD
                            .find(text)
                            ?.groupValues
                            ?.get(1)
                            ?.toIntOrNull() ?: return ZipRead.Unreadable
                    } else if (format != null) {
                        expenses = zip.readBytes().toString(Charsets.UTF_8) to format
                    } else if (fileName in PEOPLE_ENTRIES) {
                        people[fileName] = zip.readBytes().toString(Charsets.UTF_8)
                    }
                    entry = zip.nextEntry
                }
                if (version > FORMAT_VERSION) return ZipRead.NewerVersion(version)
                expenses?.let { ZipRead.Success(it.first, it.second, people) } ?: ZipRead.NoExpensesCsv
            }
        } catch (e: ZipException) {
            // Missing password surfaces as a generic ZipException, not Type.WRONG_PASSWORD
            val passwordProblem =
                e.type == ZipException.Type.WRONG_PASSWORD ||
                    e.message?.contains("password", ignoreCase = true) == true
            if (passwordProblem) ZipRead.NeedsPassword else ZipRead.Unreadable
        } catch (e: Exception) {
            ZipRead.Unreadable
        }
}
