package com.arduia.expense.storage.repository

import com.arduia.expense.data.BackupComparison
import com.arduia.expense.data.BackupEntries
import com.arduia.expense.data.CategoryRepository
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.ImportExportRepository
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.data.RestoreSummary
import com.arduia.expense.data.Result
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.FundPayment
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.domain.withUsableTax
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.mapping.toIncludedTax
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class SqlDelightImportExportRepository(
    private val database: ProExpenseDatabase,
    private val financeRecordRepository: FinanceRecordRepository,
    private val loanRepository: LoanRepository,
    private val sharedCostRepository: SharedCostRepository,
    private val repeatRuleRepository: RepeatRuleRepository? = null,
    private val settlementRepository: SettlementRepository? = null,
    private val personAliasRepository: PersonAliasRepository? = null,
    private val friendRepository: FriendRepository? = null,
    private val planRepository: PlanRepository? = null,
    private val planItemRepository: PlanItemRepository? = null,
    private val planGroupRepository: PlanGroupRepository? = null,
    private val categoryRepository: CategoryRepository? = null,
    private val settings: AppMetaLocalStore? = null,
    private val profile: AppMetaProfileRepository? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ImportExportRepository {
    override suspend fun exportGrouped(): Result<Map<String, String>> =
        withContext(dispatcher) {
            catchingResult {
                val records =
                    financeRecordRepository.getAll().let {
                        when (it) {
                            is Result.Success -> it.data
                            is Result.Error -> throw Exception(it.message, it.cause)
                        }
                    }
                val loans =
                    loanRepository.getAll().let {
                        when (it) {
                            is Result.Success -> it.data
                            is Result.Error -> throw Exception(it.message, it.cause)
                        }
                    }
                val sharedCosts =
                    sharedCostRepository.getAll().let {
                        when (it) {
                            is Result.Success -> it.data
                            is Result.Error -> throw Exception(it.message, it.cause)
                        }
                    }
                val repeatRules =
                    repeatRuleRepository?.getAll()?.let {
                        when (it) {
                            is Result.Success -> it.data
                            is Result.Error -> throw Exception(it.message, it.cause)
                        }
                    }
                val settlements = settlementRepository?.getAll()?.let { unwrap(it) }
                val aliases = personAliasRepository?.getAll()?.let { unwrap(it) }
                buildMap {
                    put(BackupEntries.EXPENSES, expensesToCsv(records))
                    categoryRepository?.let { put(BackupEntries.CATEGORIES, CategoryCsv.toCsv(unwrap(it.getAll()))) }
                    put(BackupEntries.LOANS, PeopleCsv.loansToCsv(loans))
                    put(BackupEntries.SHARED_COSTS, PeopleCsv.sharedCostsToCsv(sharedCosts))
                    settlements?.let { put(BackupEntries.PAYBACKS, PeopleCsv.settlementsToCsv(it)) }
                    aliases?.let { put("person_aliases.csv", PeopleCsv.aliasesToCsv(it)) }
                    repeatRules?.let { put(BackupEntries.REPEATING_BILLS, RepeatRuleCsv.toCsv(it)) }
                    exportPlans()?.let { putAll(it) }
                    friendRepository?.let { putAll(exportFriends(it)) }
                    val connections = database.friendAccountQueries.selectAll().executeAsList()
                    if (connections.isNotEmpty()) put(BackupEntries.FRIEND_ACCOUNTS, FriendAccountCsv.toCsv(connections))
                    putAll(SharingCsv.files(database))
                    settings?.let { put(BackupEntries.SETTINGS, SettingsCsv.toCsv(it.read().toBackup())) }
                    profile?.let {
                        val name = unwrap(it.getDisplayName())
                        put(BackupEntries.PROFILE, ProfileCsv.toCsv(name, it.observePicture().first()))
                    }
                }
            }
        }

    private suspend fun exportFriends(repo: FriendRepository): Map<String, String> =
        buildMap {
            val friends = unwrap(repo.getAll())
            put(BackupEntries.FRIENDS, FriendCsv.toCsv(friends))
            val photos =
                friends
                    .filter { it.hasPhoto }
                    .mapNotNull { friend -> unwrap(repo.photo(friend.id))?.let { friend.id to it } }
                    .toMap()
            if (photos.isNotEmpty()) put("friend_photos.csv", FriendCsv.photosToCsv(photos))
        }

    private suspend fun exportPlans(): Map<String, String>? {
        val plans = planRepository?.let { unwrap(it.getAll()) } ?: return null
        val items = mutableListOf<PlanItem>()
        val people = mutableListOf<PlanPerson>()
        val fund = mutableListOf<FundEntry>()
        val payments = mutableListOf<FundPayment>()
        val categories = mutableMapOf<String, Map<String, Long>>()
        val rates = mutableListOf<PlanRate>()
        plans.forEach { p ->
            planItemRepository?.let { items += it.observe(p.id).first() }
            planGroupRepository?.let { g ->
                people += g.observePeople(p.id).first()
                fund += g.observeFund(p.id).first()
                payments += g.observeFundPayments(p.id).first()
            }
            val cats = unwrap(planRepository.getTripCategoryPlans(p.id))
            if (cats.isNotEmpty()) categories[p.id.value] = cats
            rates += unwrap(planRepository.getRates(p.id))
        }
        return mapOf(
            BackupEntries.PLANS to PlanCsv.plansToCsv(plans),
            "plan_items.csv" to PlanCsv.itemsToCsv(items),
            "plan_people.csv" to PlanCsv.peopleToCsv(people),
            "plan_fund.csv" to PlanCsv.fundToCsv(fund),
            "plan_fund_payments.csv" to PlanCsv.fundPaymentsToCsv(payments),
            "plan_categories.csv" to PlanCsv.categoriesToCsv(categories),
            "plan_rates.csv" to PlanCsv.ratesToCsv(rates),
        )
    }

    override suspend fun compare(files: Map<String, String>): Result<BackupComparison> =
        withContext(dispatcher) {
            catchingResult { BackupRestore(database, settings, profile).compare(files) }
        }

    override suspend fun restore(
        files: Map<String, String>,
        withSettings: Boolean,
    ): Result<RestoreSummary> {
        var written: Result<RestoreSummary>? = null
        return try {
            withContext(dispatcher) {
                val caller = currentCoroutineContext()
                catchingResult {
                    BackupRestore(database, settings, profile).restore(files, withSettings) { caller.ensureActive() }
                }.also { written = it }
            }
        } catch (e: CancellationException) {
            // Cancelled after the last record: everything is in, and the caller has to know.
            written ?: throw e
        }
    }

    private fun <T> unwrap(result: Result<T>): T =
        when (result) {
            is Result.Success -> result.data
            is Result.Error -> throw Exception(result.message, result.cause)
        }
}

internal fun expensesToCsv(
    records: List<FinanceRecord>,
    stamps: Map<String, Long>? = null,
): String {
    val header =
        "id,money_cents,money_code,category_id,type,note,recorded_at," +
            "link_type,link_id,home_money_cents,home_money_code" + (if (stamps != null) ",updated_at" else "") +
            ",$TAX_CENTS_COLUMN,$TAX_PERCENT_COLUMN"
    val rows =
        records.map { record ->
            val (linkType, linkId) = exportLinkParts(record.link)

            listOf(
                record.id.value,
                record.money.amount.valueInCents,
                record.money.currency.code,
                record.categoryId.value,
                record.type.name,
                record.note?.let { escapeCsvQuotes(it) } ?: "",
                record.recordedAtEpochMillis,
                linkType,
                linkId,
                record.homeCurrencyMoney.amount.valueInCents,
                record.homeCurrencyMoney.currency.code,
            ).let { if (stamps != null) it + (stamps[record.id.value] ?: 0L) else it }
                .let { if (stamps != null && record.tax == null) it else it + taxFields(record.tax) }
                .joinToString(",") { "\"$it\"" }
        }
    return (listOf(header) + rows).joinToString("\n")
}

internal fun parseExpensesCsv(content: String): List<FinanceRecord> {
    // Every field is written quoted (see expensesToCsv), so a note containing a literal newline is
    // valid CSV — but naively splitting the whole file on "\n" breaks that one quoted record
    // into multiple fragments. splitCsvRecords tracks quote state so only an *unquoted*
    // newline ends a record.
    val lines = splitCsvRecords(content)
    if (lines.size < 2) return emptyList()
    // Read by name: a sync file has updated_at before them, an older file has neither.
    val columns = parseCsvLine(lines.first())
    val taxCents = columns.indexOf(TAX_CENTS_COLUMN)
    val taxPercent = columns.indexOf(TAX_PERCENT_COLUMN)

    val records = mutableListOf<FinanceRecord>()
    for (i in 1 until lines.size) {
        val line = lines[i]
        if (line.isBlank()) continue

        val fields = parseCsvLine(line)
        if (fields.size < 9) continue

        try {
            val link = parseExportLink(fields[7], fields[8])
            val money = Money(Amount(fields[1].toLong()), CurrencyCode(fields[2]))
            // Older exports (9 columns) predate multi-currency — home money always equals money.
            val homeCurrencyMoney =
                if (fields.size >= 11 && fields[9].isNotEmpty() && fields[10].isNotEmpty()) {
                    Money(Amount(fields[9].toLong()), CurrencyCode(fields[10]))
                } else {
                    money
                }
            records.add(
                FinanceRecord(
                    id = RecordId(fields[0]),
                    money = money,
                    homeCurrencyMoney = homeCurrencyMoney,
                    categoryId = CategoryId(fields[3]),
                    type = RecordType.valueOf(fields[4]),
                    note = if (fields[5].isEmpty()) null else fields[5],
                    recordedAtEpochMillis = fields[6].toLong(),
                    link = link,
                    tax = parseExportTax(fields.getOrNull(taxCents), fields.getOrNull(taxPercent)),
                ).withUsableTax(),
            )
        } catch (e: Exception) {
            // Skip malformed records
        }
    }
    return records
}

/** False for a file written before tax existed: it says nothing about the tax of its rows. */
internal fun namesTax(expensesHeader: String): Boolean = TAX_CENTS_COLUMN in parseCsvLine(expensesHeader)

private fun taxFields(tax: IncludedTax?): List<Any> {
    val cents = tax?.amount?.valueInCents
    return listOf(cents ?: "", tax?.percent?.toString() ?: "")
}

private fun parseExportTax(
    cents: String?,
    percent: String?,
): IncludedTax? = toIncludedTax(cents?.toLongOrNull(), percent?.let(TaxPercent::parseOrNull)?.basisPoints?.toLong())

private const val TAX_CENTS_COLUMN = "tax_cents"
private const val TAX_PERCENT_COLUMN = "tax_percent"

internal fun escapeCsvQuotes(str: String): String = str.replace("\"", "\"\"")

internal fun parseExportLink(
    linkType: String,
    linkId: String,
): RecordLink =
    when {
        linkType == "PLAN" && linkId.isNotEmpty() -> RecordLink.ToPlan(PlanId(linkId))
        linkType == "PLAN_ONLY" && linkId.isNotEmpty() -> RecordLink.ToPlan(PlanId(linkId), personal = false)
        linkType == "DEBT" && linkId.isNotEmpty() -> RecordLink.ToLoan(LoanId(linkId))
        linkType == "SHARED_COST" && linkId.isNotEmpty() -> RecordLink.ToSharedCost(SharedCostId(linkId))
        else -> RecordLink.None
    }

internal fun exportLinkParts(link: RecordLink): Pair<String, String> =
    when (link) {
        is RecordLink.ToPlan -> (if (link.personal) "PLAN" else "PLAN_ONLY") to link.planId.value
        is RecordLink.ToLoan -> "DEBT" to link.loanId.value
        is RecordLink.ToSharedCost -> "SHARED_COST" to link.sharedCostId.value
        else -> "" to ""
    }
