package com.arduia.expense.feature.reports

/** The kinds of file a report can be (REQ-REP-2 R16). */
enum class ReportFormat(
    val ending: String,
) {
    Pdf("pdf"),
    Csv("csv"),
    Picture("png"),
    Text("txt"),
}

enum class ReportPaper { A4, Letter }

enum class ReportOrder { Date, Category, Amount }

enum class ReportPartGroup { Spending, Money, People, PlansAndYear }

/**
 * The twelve things a report can hold (R19), in the order they are written. Names are stored, so Loans is
 * still [Debts].
 */
enum class ReportFilePart(
    val group: ReportPartGroup,
    val holdsNames: Boolean = false,
) {
    Summary(ReportPartGroup.Spending),
    Categories(ReportPartGroup.Spending),
    Biggest(ReportPartGroup.Spending),
    Entries(ReportPartGroup.Spending),
    Income(ReportPartGroup.Money),
    Budget(ReportPartGroup.Money),
    Bills(ReportPartGroup.Money),
    OtherCurrencies(ReportPartGroup.Money),
    Debts(ReportPartGroup.People, holdsNames = true),
    SharedBills(ReportPartGroup.People, holdsNames = true),
    Plans(ReportPartGroup.PlansAndYear),
    Year(ReportPartGroup.PlansAndYear),
    ;

    companion object {
        fun of(group: ReportPartGroup): List<ReportFilePart> = entries.filter { it.group == group }

        /** Nothing with other people's names goes into a file before the user asks for it. */
        val first: Set<ReportFilePart> = entries.filter { !it.holdsNames && it != Year }.toSet()
    }
}

/**
 * Everything the builder remembers (R22). Currencies and categories are kept as what was left out, so a new one
 * is part of the next report without being asked for.
 */
data class ReportOptions(
    val format: ReportFormat = ReportFormat.Pdf,
    val paper: ReportPaper = ReportPaper.A4,
    /** A language tag; null follows the app. */
    val language: String? = null,
    val parts: Set<ReportFilePart> = ReportFilePart.first,
    val withoutCurrencies: Set<String> = emptySet(),
    val withoutCategories: Set<String> = emptySet(),
    /** With one foreign currency alone, the totals follow it unless this says otherwise (R18). */
    val totalsInHome: Boolean = false,
    val showsOriginals: Boolean = true,
    val order: ReportOrder = ReportOrder.Date,
    val hidesNotes: Boolean = false,
    val hidesNames: Boolean = false,
)

/** The choices as one line of text for the phone's settings; anything unreadable gives the first setup. */
object ReportOptionsText {
    private const val VERSION = "1"
    private const val FIELDS = 12
    private const val FIELD = '\n'
    private const val ITEM = '\t'

    fun write(options: ReportOptions): String =
        with(options) {
            listOf(
                VERSION,
                format.name,
                paper.name,
                language.orEmpty(),
                parts.joinToString("$ITEM") { it.name },
                withoutCurrencies.joinToString("$ITEM"),
                withoutCategories.joinToString("$ITEM"),
                totalsInHome.toString(),
                showsOriginals.toString(),
                order.name,
                hidesNotes.toString(),
                hidesNames.toString(),
            ).joinToString("$FIELD")
        }

    fun read(text: String?): ReportOptions {
        val fields = text.orEmpty().split(FIELD)
        if (fields.size != FIELDS || fields.first() != VERSION) return ReportOptions()
        val next = fields.drop(1).iterator()
        val first = ReportOptions()
        return ReportOptions(
            format = next.next().asOneOf(first.format),
            paper = next.next().asOneOf(first.paper),
            language = next.next().ifEmpty { null },
            parts =
                next
                    .next()
                    .items()
                    .mapNotNull { name -> ReportFilePart.entries.firstOrNull { it.name == name } }
                    .toSet(),
            withoutCurrencies = next.next().items(),
            withoutCategories = next.next().items(),
            totalsInHome = next.next().toBoolean(),
            showsOriginals = next.next().toBoolean(),
            order = next.next().asOneOf(first.order),
            hidesNotes = next.next().toBoolean(),
            hidesNames = next.next().toBoolean(),
        )
    }

    private fun String.items(): Set<String> = split(ITEM).filter(String::isNotEmpty).toSet()

    private inline fun <reified T : Enum<T>> String.asOneOf(otherwise: T): T {
        val match = enumValues<T>().firstOrNull { it.name == this }
        return match ?: otherwise
    }
}

/** A file's name without the characters that phones, computers and mail refuse (C19). */
object ReportFileName {
    const val MAX_LENGTH = 80
    private const val REFUSED = "/\\:*?\"<>|"

    /** While typing: a space at the end may still be followed by a word. */
    fun typed(name: String): String = name.filterNot { it in REFUSED || it.isISOControl() }.take(MAX_LENGTH)

    fun clean(name: String): String =
        typed(name)
            .trim()
            .trimStart('.')
            .trimEnd(' ', '.')
}
