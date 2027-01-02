package com.arduia.expense.storage.repository

import com.arduia.expense.data.BackupContents
import com.arduia.expense.data.BackupEntries
import com.arduia.expense.domain.Category
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.FundPayment
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SharedCost

/** What belongs to a plan and comes back only together with it. */
internal data class PlanParts(
    val items: List<PlanItem>,
    val people: List<PlanPerson>,
    val fund: List<FundEntry>,
    /** Plan ID, category ID, planned cents. */
    val budgets: List<Triple<String, String, Long>>,
    val rates: List<PlanRate>,
)

/** The files of a backup, read once and before anything is written. */
internal data class ReadBackup(
    val categories: List<Category>,
    val bills: List<RepeatRule>,
    val loans: List<Loan>,
    val sharedCosts: List<SharedCost>,
    val paybacks: List<Settlement>,
    val plans: List<Plan>,
    val planParts: PlanParts,
    val friends: List<FriendRow>,
    /** By the friend ID in the backup. */
    val photos: Map<String, ByteArray>,
    val expenses: List<FinanceRecord>,
    val fundPayments: List<FundPayment>,
    val answers: List<PersonAlias>,
    val connections: List<FriendAccountRow>,
    val sharing: SavedSharing,
    val settings: Map<String, String>?,
    val profile: SavedProfile?,
    val hasSettings: Boolean,
) {
    val contents: BackupContents
        get() =
            BackupContents(
                expenses = expenses.size,
                repeatingBills = bills.count { it.isActive },
                plans = plans.size,
                loans = loans.size,
                sharedCosts = sharedCosts.size + paybacks.size + sharing.received.size,
                friends = friends.size,
                categories = categories.count { it.isCustom },
                hasSettings = hasSettings,
            )

    /**
     * A friend who is connected with another account than the one of the same name [here] is somebody else, so
     * everything that names them gets a key of its own before it is compared or written (by key: account ID).
     */
    fun apartFrom(here: Map<String, String>): ReadBackup {
        val names = friends.associate { it.key to it.name }
        val keys =
            connections
                .filter { here[it.personKey] != null && here[it.personKey] != it.accountId }
                .mapNotNull { link -> names[link.personKey]?.let { link.personKey to PersonKey.ofAccount(it, link.accountId) } }
                .toMap()
        if (keys.isEmpty()) return this

        fun of(key: String) = keys[key] ?: key
        return copy(
            loans = loans.map { it.copy(separateKey = keys[it.personKey] ?: it.separateKey) },
            sharedCosts =
                sharedCosts.map { cost ->
                    val people = cost.participants.map { it.copy(separateKey = keys[it.personKey] ?: it.separateKey) }
                    cost.copy(participants = people)
                },
            paybacks = paybacks.map { it.copy(personKey = of(it.personKey)) },
            planParts =
                planParts.copy(
                    people = planParts.people.map { it.copy(personKey = of(it.personKey)) },
                    fund = planParts.fund.map { it.copy(personKey = of(it.personKey)) },
                ),
            friends = friends.map { it.copy(separateKey = keys[it.key] ?: it.separateKey) },
            answers = answers.map { it.copy(keyA = of(it.keyA), keyB = of(it.keyB)) },
            connections = connections.map { it.copy(personKey = of(it.personKey)) },
            sharing = sharing.withKeys(::of),
        )
    }

    /** Only what is not [here]; a plan on this phone keeps its own content, its missing expenses are new. */
    fun without(here: RecordsHere): ReadBackup {
        val newPlans = plans.filter { it.id.value !in here.plans }
        val planIds = newPlans.mapTo(mutableSetOf()) { it.id.value }
        val newExpenses = expenses.filter { it.id.value !in here.expenses }
        val expenseIds = newExpenses.mapTo(mutableSetOf()) { it.id.value }
        return copy(
            categories = categories.filter { it.id.value !in here.categories },
            bills = bills.filter { it.id.value !in here.bills },
            loans = loans.filter { it.id.value !in here.loans },
            sharedCosts = sharedCosts.filter { it.id.value !in here.sharedCosts },
            paybacks = paybacks.filter { it.id !in here.paybacks },
            plans = newPlans,
            planParts = planParts.of(planIds),
            friends = friends.filter { it.key !in here.friendKeys },
            expenses = newExpenses,
            fundPayments = fundPayments.filter { it.recordId in expenseIds },
            answers = answers.filter { it.pair() !in here.answeredPairs },
            sharing = sharing.receivedWithout(here.received),
        )
    }

    private fun PlanParts.of(plans: Set<String>) =
        PlanParts(
            items = items.filter { it.planId.value in plans },
            people = people.filter { it.planId.value in plans },
            fund = fund.filter { it.planId.value in plans },
            budgets = budgets.filter { it.first in plans },
            rates = rates.filter { it.planId.value in plans },
        )
}

/** What this phone shows; a deleted record is not here (REQ-IE-2 R14). */
internal class RecordsHere(
    val categories: Set<String>,
    val bills: Set<String>,
    val loans: Set<String>,
    val sharedCosts: Set<String>,
    val paybacks: Set<String>,
    val plans: Set<String>,
    val friendKeys: Set<String>,
    val expenses: Set<String>,
    val answeredPairs: Set<Set<String>>,
    val received: Set<String>,
)

internal fun PersonAlias.pair(): Set<String> = setOf(PersonKey.of(keyA), PersonKey.of(keyB))

/** Reads [files] and counts the rows that cannot be read, by the kind they belong to. */
internal class BackupReading(
    private val files: Map<String, String>,
) {
    var unreadable = BackupContents()
        private set

    val backup: ReadBackup = read()

    private fun read(): ReadBackup {
        val categories = CategoryCsv.parse(text(BackupEntries.CATEGORIES))
        val bills = RepeatRuleCsv.parse(text(BackupEntries.REPEATING_BILLS))
        val loans = counted(BackupEntries.LOANS, PeopleCsv::parseLoans)
        val sharedCosts = PeopleCsv.parseSharedCosts(text(BackupEntries.SHARED_COSTS))
        val paybacks = counted(BackupEntries.PAYBACKS, PeopleCsv::parseSettlements)
        val plans = PlanCsv.parsePlans(text(BackupEntries.PLANS))
        val inPlans = PlanFiles(files)
        val friends = counted(BackupEntries.FRIENDS, FriendCsv::parse)
        val photos = counted("friend_photos.csv") { FriendCsv.parsePhotos(it).toList() }
        val answers = counted("person_aliases.csv", PeopleCsv::parseAliases)
        val expenses = counted(BackupEntries.EXPENSES, ::parseExpensesCsv)
        unreadable =
            BackupContents(
                expenses = expenses.skipped,
                repeatingBills = bills.skipped,
                plans = plans.skipped + inPlans.skipped,
                loans = loans.skipped,
                sharedCosts = sharedCosts.skipped + paybacks.skipped,
                friends = friends.skipped + photos.skipped + answers.skipped,
                categories = categories.skipped,
            )
        return ReadBackup(
            categories = categories.items.distinctBy { it.id },
            bills = bills.items.distinctBy { it.id },
            loans = loans.items.distinctBy { it.id },
            sharedCosts = sharedCosts.items.distinctBy { it.id },
            paybacks = paybacks.items.distinctBy { it.id },
            plans = plans.items.distinctBy { it.id },
            planParts = inPlans.parts,
            friends = friends.items.distinctBy { it.key },
            photos = photos.items.toMap(),
            expenses = expenses.items.distinctBy { it.id },
            fundPayments = inPlans.payments,
            answers = answers.items,
            connections = FriendAccountCsv.parse(text(BackupEntries.FRIEND_ACCOUNTS)),
            sharing = SharingCsv.read(files),
            settings = files[BackupEntries.SETTINGS]?.let(SettingsCsv::parse),
            profile = files[BackupEntries.PROFILE]?.let(ProfileCsv::parse),
            hasSettings = files.keys.any { it in BackupEntries.SETTINGS_AND_PROFILE },
        )
    }

    private fun text(file: String) = files[file].orEmpty()

    /** For the readers that leave a broken row out without a word. */
    private fun <T> counted(
        file: String,
        parse: (String) -> List<T>,
    ): ParsedRows<T> {
        val text = text(file)
        val items = parse(text)
        val rows = splitCsvRecords(text).drop(1).count { it.isNotBlank() }
        return ParsedRows(items, rows - items.size)
    }
}

private class PlanFiles(
    private val files: Map<String, String>,
) {
    var skipped = 0
        private set

    val parts =
        PlanParts(
            items = rows("plan_items.csv", PlanCsv::parseItems),
            people = rows("plan_people.csv", PlanCsv::parsePeople),
            fund = rows("plan_fund.csv", PlanCsv::parseFund),
            budgets = rows("plan_categories.csv", PlanCsv::parseCategories),
            rates = rows("plan_rates.csv", PlanCsv::parseRates),
        )

    val payments: List<FundPayment> = rows("plan_fund_payments.csv", PlanCsv::parseFundPayments)

    private fun <T> rows(
        file: String,
        parse: (String) -> PlanCsv.Parsed<T>,
    ): List<T> {
        val parsed = parse(files[file].orEmpty())
        skipped += parsed.skipped
        return parsed.items
    }
}
