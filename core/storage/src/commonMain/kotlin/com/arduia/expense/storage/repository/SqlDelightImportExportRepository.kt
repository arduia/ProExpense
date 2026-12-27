package com.arduia.expense.storage.repository

import com.arduia.expense.data.ExportFormat
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.ImportExportRepository
import com.arduia.expense.data.ImportSummary
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.PhotoChange
import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.RepeatRuleRepository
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
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.domain.withUsableTax
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.mapping.escapeJsonString
import com.arduia.expense.storage.mapping.extractJsonNumber
import com.arduia.expense.storage.mapping.extractJsonString
import com.arduia.expense.storage.mapping.extractNestedNumber
import com.arduia.expense.storage.mapping.extractNestedString
import com.arduia.expense.storage.mapping.toIncludedTax
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class SqlDelightImportExportRepository(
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
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ImportExportRepository {
    override suspend fun exportAll(format: ExportFormat): Result<String> =
        withContext(dispatcher) {
            val allResult = financeRecordRepository.getAll()
            catchingResult {
                val records =
                    when (allResult) {
                        is Result.Success -> allResult.data
                        is Result.Error -> throw Exception(allResult.message, allResult.cause)
                    }
                when (format) {
                    ExportFormat.CSV -> toCsv(records)
                    ExportFormat.JSON -> toJson(records)
                }
            }
        }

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
                    put("expenses.csv", toCsv(records))
                    put("debts.csv", PeopleCsv.loansToCsv(loans))
                    put("shared_costs.csv", PeopleCsv.sharedCostsToCsv(sharedCosts))
                    settlements?.let { put("settlements.csv", PeopleCsv.settlementsToCsv(it)) }
                    aliases?.let { put("person_aliases.csv", PeopleCsv.aliasesToCsv(it)) }
                    repeatRules?.let { put("repeat_rules.csv", repeatRulesToCsv(it)) }
                    exportPlans()?.let { putAll(it) }
                    friendRepository?.let { repo ->
                        val friends = unwrap(repo.getAll())
                        put("friends.csv", FriendCsv.toCsv(friends))
                        val photos =
                            friends
                                .filter { it.hasPhoto }
                                .mapNotNull { f ->
                                    unwrap(repo.photo(f.id))?.let {
                                        f.id to
                                            it
                                    }
                                }.toMap()
                        if (photos.isNotEmpty()) put("friend_photos.csv", FriendCsv.photosToCsv(photos))
                    }
                }
            }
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
            "plans.csv" to PlanCsv.plansToCsv(plans),
            "plan_items.csv" to PlanCsv.itemsToCsv(items),
            "plan_people.csv" to PlanCsv.peopleToCsv(people),
            "plan_fund.csv" to PlanCsv.fundToCsv(fund),
            "plan_fund_payments.csv" to PlanCsv.fundPaymentsToCsv(payments),
            "plan_categories.csv" to PlanCsv.categoriesToCsv(categories),
            "plan_rates.csv" to PlanCsv.ratesToCsv(rates),
        )
    }

    private suspend fun importPlans(
        files: Map<String, String>,
        tally: (Boolean) -> Unit,
    ): Int {
        val plans = planRepository ?: return 0
        var skipped = 0
        files["plans.csv"]?.let { csv ->
            val parsed = PlanCsv.parsePlans(csv)
            skipped += parsed.skipped
            val hasDescription = PlanCsv.hasDescription(csv)
            parsed.items.forEach { plan ->
                // A file older than descriptions says nothing about them, so a plan already here keeps its own.
                val saved =
                    if (hasDescription) {
                        plan
                    } else {
                        plan.copy(description = unwrap(plans.getById(plan.id))?.description)
                    }
                tally(plans.upsert(saved) is Result.Success)
            }
        }
        planItemRepository?.let { repo ->
            files["plan_items.csv"]?.let { csv ->
                val parsed = PlanCsv.parseItems(csv)
                skipped += parsed.skipped
                parsed.items.forEach { tally(repo.upsert(it) is Result.Success) }
            }
        }
        planGroupRepository?.let { repo ->
            files["plan_people.csv"]?.let { csv ->
                val parsed = PlanCsv.parsePeople(csv)
                skipped += parsed.skipped
                parsed.items.groupBy { it.planId }.forEach { (id, list) ->
                    tally(repo.setPeople(id, list) is Result.Success)
                }
            }
            files["plan_fund.csv"]?.let { csv ->
                val parsed = PlanCsv.parseFund(csv)
                skipped += parsed.skipped
                parsed.items.forEach { tally(repo.addFundEntry(it) is Result.Success) }
            }
            files["plan_fund_payments.csv"]?.let { csv ->
                val parsed = PlanCsv.parseFundPayments(csv)
                skipped += parsed.skipped
                parsed.items.forEach { tally(repo.addFundPayment(it) is Result.Success) }
            }
        }
        files["plan_categories.csv"]?.let { csv ->
            val parsed = PlanCsv.parseCategories(csv)
            skipped += parsed.skipped
            parsed.items.groupBy({ it.first }, { it.second to it.third }).forEach { (id, pairs) ->
                tally(plans.setTripCategoryPlans(PlanId(id), pairs.toMap()) is Result.Success)
            }
        }
        files["plan_rates.csv"]?.let { csv ->
            val parsed = PlanCsv.parseRates(csv)
            skipped += parsed.skipped
            parsed.items.forEach { tally(plans.setRate(it) is Result.Success) }
        }
        return skipped
    }

    private fun repeatRulesToCsv(rules: List<RepeatRule>): String {
        val header =
            "id,source_record_id,amount_cents,currency_code,category_id,note,frequency,anchor_day,anchor_month," +
                "next_due_epoch_day,active"
        val rows =
            rules.map { rule ->
                listOf(
                    rule.id.value,
                    rule.sourceRecordId?.value.orEmpty(),
                    rule.money.amount.valueInCents,
                    rule.money.currency.code,
                    rule.categoryId.value,
                    escapeQuotes(rule.note.orEmpty()),
                    rule.frequency.name,
                    rule.anchorDay,
                    rule.anchorMonth ?: "",
                    rule.nextDueEpochDay,
                    rule.isActive,
                ).joinToString(",") { "\"$it\"" }
            }
        return (listOf(header) + rows).joinToString("\n")
    }

    override suspend fun importPeopleData(files: Map<String, String>): Result<ImportSummary> =
        withContext(dispatcher) {
            catchingResult {
                var imported = 0
                var skipped = 0

                fun tally(ok: Boolean) = if (ok) imported++ else skipped++
                files["debts.csv"]?.let { csv ->
                    PeopleCsv.parseLoans(csv).forEach { tally(loanRepository.upsert(it) is Result.Success) }
                }
                files["shared_costs.csv"]?.let { csv ->
                    val parsed = PeopleCsv.parseSharedCosts(csv)
                    skipped += parsed.skipped
                    parsed.items.forEach { tally(sharedCostRepository.update(it) is Result.Success) }
                }
                files["settlements.csv"]?.let { csv ->
                    PeopleCsv.parseSettlements(csv).forEach {
                        tally(settlementRepository?.record(it) is Result.Success)
                    }
                }
                files["person_aliases.csv"]?.let { csv ->
                    PeopleCsv.parseAliases(csv).forEach { tally(personAliasRepository?.answer(it) is Result.Success) }
                }
                skipped += importPlans(files, ::tally)
                friendRepository?.let { repo ->
                    val photos = files["friend_photos.csv"]?.let { FriendCsv.parsePhotos(it) }.orEmpty()
                    files["friends.csv"]?.let { csv ->
                        val known = unwrap(repo.getAll()).associateBy { it.key }
                        FriendCsv.parse(csv).forEach { row ->
                            val draft = FriendDraft(row.name, row.avatarIndex, row.phone, row.email, row.note)
                            val photo = photos[row.id]
                            val existing = known[PersonKey.of(row.name)]
                            val saved =
                                if (existing == null) {
                                    repo.create(draft, photo)
                                } else {
                                    repo.update(
                                        existing.id,
                                        draft,
                                        if (photo !=
                                            null
                                        ) {
                                            PhotoChange.Set(photo)
                                        } else {
                                            PhotoChange.Keep
                                        },
                                    )
                                }
                            tally(saved is Result.Success && saved.data is FriendSaveResult.Saved)
                        }
                    }
                    repo.linkAll()
                }
                planRepository?.repair()
                ImportSummary(imported, skipped)
            }
        }

    private fun <T> unwrap(result: Result<T>): T =
        when (result) {
            is Result.Success -> result.data
            is Result.Error -> throw Exception(result.message, result.cause)
        }

    override suspend fun importFrom(
        content: String,
        format: ExportFormat,
    ): Result<ImportSummary> =
        withContext(dispatcher) {
            catchingResult {
                val records =
                    when (format) {
                        ExportFormat.CSV -> parseCsv(content)
                        ExportFormat.JSON -> parseJson(content)
                    }

                var importedCount = 0
                var skippedCount = 0

                for (record in records) {
                    val result = financeRecordRepository.upsert(record)
                    if (result is Result.Success) {
                        importedCount++
                    } else {
                        skippedCount++
                    }
                }

                ImportSummary(importedCount, skippedCount)
            }
        }

    override suspend fun previewImport(
        content: String,
        format: ExportFormat,
    ): Result<List<FinanceRecord>> =
        withContext(dispatcher) {
            catchingResult {
                when (format) {
                    ExportFormat.CSV -> parseCsv(content)
                    ExportFormat.JSON -> parseJson(content)
                }
            }
        }

    private fun toCsv(records: List<FinanceRecord>): String = expensesToCsv(records)

    private fun toJson(records: List<FinanceRecord>): String {
        val jsonRecords =
            records.map { record ->
                val linkJson = buildLinkJson(record.link)
                val note = record.note?.let { escapeJsonString(it) } ?: ""

                val money = record.money
                val moneyJson = """"money":{"cents":${money.amount.valueInCents},"code":"${money.currency.code}"}"""
                val home = record.homeCurrencyMoney
                val homeJson = """"homeMoney":{"cents":${home.amount.valueInCents},"code":"${home.currency.code}"}"""
                val ids = """"id":"${record.id.value}","categoryId":"${record.categoryId.value}""""
                val head = """$ids,$moneyJson,$homeJson,"type":"${record.type.name}","""
                val tail = """"note":"$note","recordedAtEpochMillis":${record.recordedAtEpochMillis},"link":$linkJson"""
                val tax = record.tax?.let(::buildTaxJson).orEmpty()
                "{$head$tail$tax}"
            }
        return "[" + jsonRecords.joinToString(",") + "]"
    }

    private fun buildTaxJson(tax: IncludedTax): String {
        val percent = tax.percent?.let { ""","percent":"$it"""" }.orEmpty()
        return ""","tax":{"cents":${tax.amount.valueInCents}$percent}"""
    }

    private fun buildLinkJson(link: RecordLink): String =
        when {
            link is RecordLink.ToPlan -> """{"type":"${exportLinkParts(link).first}","id":"${link.planId.value}"}"""
            link is RecordLink.ToLoan -> """{"type":"DEBT","id":"${link.loanId.value}"}"""
            link is RecordLink.ToSharedCost -> """{"type":"SHARED_COST","id":"${link.sharedCostId.value}"}"""
            else -> """{"type":"NONE"}"""
        }

    private fun parseCsv(content: String): List<FinanceRecord> = parseExpensesCsv(content)

    private fun parseJson(content: String): List<FinanceRecord> {
        val records = mutableListOf<FinanceRecord>()

        var i = content.indexOf('[')
        if (i == -1) return emptyList()
        i++

        while (i < content.length) {
            val start = content.indexOf('{', i)
            if (start == -1) break

            var braceCount = 0
            var end = start
            while (end < content.length) {
                when (content[end]) {
                    '{' -> braceCount++
                    '}' -> {
                        braceCount--
                        if (braceCount == 0) break
                    }
                }
                end++
            }

            if (end >= content.length) break

            try {
                val jsonObj = content.substring(start, end + 1)
                val record = parseJsonRecord(jsonObj)
                if (record != null) {
                    records.add(record)
                }
            } catch (e: Exception) {
                // Skip malformed records
            }

            i = end + 1
        }

        return records
    }

    private fun parseJsonRecord(json: String): FinanceRecord? {
        return try {
            val id = extractJsonString(json, "id") ?: return null
            val moneyCents = extractNestedNumber(json, "money", "cents") ?: return null
            val moneyCode = extractNestedString(json, "money", "code") ?: return null
            val categoryId = extractJsonString(json, "categoryId") ?: return null
            val type = extractJsonString(json, "type") ?: return null
            val note = extractJsonString(json, "note")
            val recordedAt = extractJsonNumber(json, "recordedAtEpochMillis") ?: return null

            // Older exports predate multi-currency and never wrote a homeMoney object — home money
            // then equals money, matching the CSV importer's same fallback.
            val homeMoneyCents = extractNestedNumber(json, "homeMoney", "cents") ?: moneyCents
            val homeMoneyCode = extractNestedString(json, "homeMoney", "code") ?: moneyCode

            val linkType = extractNestedString(json, "link", "type") ?: "NONE"
            val linkId = extractNestedString(json, "link", "id")
            val link =
                when (linkType) {
                    "PLAN" -> RecordLink.ToPlan(PlanId(linkId ?: ""))
                    "PLAN_ONLY" -> RecordLink.ToPlan(PlanId(linkId ?: ""), personal = false)
                    "DEBT" -> RecordLink.ToLoan(LoanId(linkId ?: ""))
                    "SHARED_COST" -> RecordLink.ToSharedCost(SharedCostId(linkId ?: ""))
                    else -> RecordLink.None
                }

            FinanceRecord(
                id = RecordId(id),
                money = Money(Amount(moneyCents), CurrencyCode(moneyCode)),
                homeCurrencyMoney = Money(Amount(homeMoneyCents), CurrencyCode(homeMoneyCode)),
                categoryId = CategoryId(categoryId),
                type = RecordType.valueOf(type),
                note = if (note.isNullOrEmpty()) null else note,
                recordedAtEpochMillis = recordedAt,
                link = link,
                tax =
                    parseExportTax(
                        extractNestedNumber(json, "tax", "cents")?.toString(),
                        extractNestedString(json, "tax", "percent"),
                    ),
            ).withUsableTax()
        } catch (e: Exception) {
            null
        }
    }

    private fun escapeQuotes(str: String): String = str.replace("\"", "\"\"")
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
    // Every field is written quoted (see toCsv), so a note containing a literal newline is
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
