package com.arduia.expense.storage.repository

internal fun splitCsvRecords(content: String): List<String> {
    val records = mutableListOf<String>()
    var current = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < content.length) {
        val c = content[i]
        when {
            inQuotes && c == '"' -> {
                if (i + 1 < content.length && content[i + 1] == '"') {
                    current.append('"').append('"')
                    i++
                } else {
                    inQuotes = false
                    current.append(c)
                }
            }
            !inQuotes && c == '"' -> {
                inQuotes = true
                current.append(c)
            }
            !inQuotes && (c == '\n' || c == '\r') -> {
                if (c == '\r' && i + 1 < content.length && content[i + 1] == '\n') i++
                records.add(current.toString())
                current = StringBuilder()
            }
            else -> current.append(c)
        }
        i++
    }
    if (current.isNotEmpty()) records.add(current.toString())
    return records
}

internal fun parseCsvLine(line: String): List<String> {
    val fields = mutableListOf<String>()
    var current = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < line.length) {
        val c = line[i]
        when {
            // A quote's meaning depends on whether we're already inside a quoted field: two
            // adjacent quotes right after an opening quote is an *empty* field (close
            // immediately), not an escaped literal quote — that only applies once we're
            // already inside content. Conflating the two used to corrupt every row containing
            // an empty field (e.g. no note, no tag — the common case), desyncing every column
            // after it.
            inQuotes && c == '"' -> {
                if (i + 1 < line.length && line[i + 1] == '"') {
                    current.append('"')
                    i++
                } else {
                    inQuotes = false
                }
            }
            !inQuotes && c == '"' -> inQuotes = true
            !inQuotes && c == ',' -> {
                fields.add(current.toString().trim())
                current = StringBuilder()
            }
            else -> current.append(c)
        }
        i++
    }
    // Always emit the trailing field, even when empty — dropping it silently shifted every
    // subsequent row's column count whenever the last field (e.g. home_money_code) was blank.
    fields.add(current.toString().trim())
    return fields
}

internal class ParsedRows<T>(
    val items: List<T>,
    val skipped: Int,
)

/** A table with every field quoted; null is an empty field. */
internal fun csvOf(
    columns: List<String>,
    rows: List<List<Any?>>,
): String =
    (
        listOf(columns.joinToString(",")) +
            rows.map { row -> row.joinToString(",") { "\"${escapeCsvQuotes(it?.toString().orEmpty())}\"" } }
    ).joinToString("\n")

/** By name, so a file with more or fewer columns still opens. A row that cannot be built is counted. */
internal fun <T : Any> parseRows(
    content: String,
    build: (Map<String, String>) -> T,
): ParsedRows<T> {
    val lines = splitCsvRecords(content).filter { it.isNotBlank() }
    if (lines.isEmpty()) return ParsedRows(emptyList(), 0)
    val columns = parseCsvLine(lines.first())
    val rows = lines.drop(1).map { line -> runCatching { build(columns.zip(parseCsvLine(line)).toMap()) }.getOrNull() }
    return ParsedRows(rows.filterNotNull(), rows.count { it == null })
}
