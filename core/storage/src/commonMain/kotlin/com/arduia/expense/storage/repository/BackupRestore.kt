package com.arduia.expense.storage.repository

import com.arduia.expense.data.BackupComparison
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.RestoreSummary
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.shared.currentEpochMillis
import com.arduia.expense.storage.db.ProExpenseDatabase

/** Adds what a backup has and this phone does not, in one transaction (REQ-IE-2 R13 to R16). */
internal class BackupRestore(
    private val database: ProExpenseDatabase,
    private val settings: AppMetaLocalStore?,
    private val profile: AppMetaProfileRepository?,
) {
    fun compare(files: Map<String, String>): BackupComparison {
        val reading = BackupReading(files)
        val all = reading.backup.apartFrom(accountsHere())
        val new = all.without(recordsHere()).contents
        return BackupComparison(new = new, alreadyHere = all.contents - new, unreadable = reading.unreadable)
    }

    /** [beforeEach] runs before each record is written; what it throws rolls everything back. */
    suspend fun restore(
        files: Map<String, String>,
        withSettings: Boolean,
        beforeEach: () -> Unit,
    ): RestoreSummary {
        val all = BackupReading(files).backup.apartFrom(accountsHere())
        return if (withSettings && all.hasSettings && settings != null) {
            restoreWithSettings(all, settings, beforeEach)
        } else {
            database.transactionWithResult { write(all, withSettings = false, beforeEach) }
        }
    }

    private suspend fun restoreWithSettings(
        all: ReadBackup,
        settings: AppMetaLocalStore,
        beforeEach: () -> Unit,
    ): RestoreSummary {
        var summary: RestoreSummary? = null
        var name = ""
        settings.updateWith(
            alongside = {
                all.profile?.picture?.let { profile?.storePicture(it) }
                summary = write(all, withSettings = true, beforeEach)
            },
        ) { old ->
            val new = old.withBackup(all.settings.orEmpty())
            name = all.profile?.name.orEmpty()
            if (name.isBlank()) new else new.copy(displayName = name)
        }
        if (name.isNotBlank()) profile?.nameCommitted(name)
        return checkNotNull(summary)
    }

    /** Compared again here: records can have arrived since the user looked. */
    private fun write(
        all: ReadBackup,
        withSettings: Boolean,
        beforeEach: () -> Unit,
    ): RestoreSummary {
        val new = all.without(recordsHere())

        fun <T> List<T>.each(write: (T) -> Unit) =
            forEach {
                beforeEach()
                write(it)
            }
        // The built-in categories are on every phone, so their order and names count as a setting.
        val builtIn = if (withSettings) all.categories.filterNot { it.isCustom } else emptyList()
        (new.categories + builtIn).distinctBy { it.id }.each(database::writeCategory)
        new.bills.each(database::writeRule)
        // Friends and loans before shared costs, whose people are then known by name (REQ-SHC-3 R18).
        new.friends.each { writeFriend(it, all.photos[it.id]) }
        new.connections.each(database::writeFriendAccount)
        new.loans.each(database::writeLoan)
        database.linkPeople()
        nameFriendsOfOldBackup(new)
        new.sharedCosts.each(database::writeSplit)
        new.paybacks.each(database::writePayback)
        val names = PlanNames(database)
        new.plans.each { writePlan(it.copy(name = names.free(it.name))) }
        writePlanParts(new.planParts, beforeEach)
        // After loans and shared costs, whose own expense the user may have corrected.
        new.expenses.each(database::writeRecord)
        new.fundPayments.each { database.recordQueries.setPaidFromFund(it.recordId, it.planId.value) }
        new.answers.each(database::writeAnswer)
        database.linkPeople()
        database.writeSharing(new.sharing)
        database.repairPlans()
        return RestoreSummary(new.contents, all.contents - new.contents, withSettings)
    }

    private fun writePlan(plan: Plan) {
        val now = currentEpochMillis()
        database.writePlan(
            plan = plan,
            createdAt = plan.createdAtEpochMillis.takeIf { it > 0 } ?: now,
            closedAt = if (plan.status == PlanStatus.CLOSED) plan.closedAtEpochMillis ?: now else null,
        )
    }

    private fun writePlanParts(
        parts: PlanParts,
        beforeEach: () -> Unit,
    ) {
        fun <T> Iterable<T>.each(write: (T) -> Unit) =
            forEach {
                beforeEach()
                write(it)
            }
        parts.items.each(database::writePlanItem)
        parts.people
            .groupBy { it.planId }
            .entries
            .each { (plan, people) -> database.writePlanPeople(plan, people) }
        parts.fund.each(database::writeFundEntry)
        parts.budgets
            .groupBy({ it.first }, { it.second to it.third })
            .entries
            .each { (plan, amounts) -> database.writePlanBudgets(PlanId(plan), amounts.toMap()) }
        parts.rates.each(database::writePlanRate)
    }

    /**
     * A backup from before REQ-SHC-3 does not say who in a split is a friend. Somebody it also names in a payback,
     * an answer or a plan has to be one, or those would no longer meet the split.
     */
    private fun nameFriendsOfOldBackup(new: ReadBackup) {
        val parts = new.planParts
        val named =
            new.paybacks.map { it.personKey } + new.answers.flatMap { listOf(it.keyA, it.keyB) } +
                parts.people.map { it.personKey } + parts.fund.map { it.personKey }
        val keys = named.mapTo(mutableSetOf()) { PersonKey.of(it) }
        val people = People(database)
        new.sharedCosts
            .sortedBy { it.recordedAtEpochMillis }
            .flatMap { it.participants.drop(1) }
            .filter { it.personId == null && !it.isFriend && PersonKey.of(it.name) in keys }
            .forEach { database.personQueries.markFriend(people.idOf(it.name)) }
    }

    /** Somebody already named in a loan or a plan becomes the friend. */
    private fun writeFriend(
        row: FriendRow,
        photo: ByteArray?,
    ) {
        val people = database.personQueries
        val id = people.findByKey(row.key).executeAsOneOrNull()?.id ?: randomId()
        database.writeFriend(id, FriendDraft(row.name, row.avatarIndex, row.phone, row.email, row.note), row.key)
        photo?.let { people.upsertPhoto(id, it) }
    }

    private fun accountsHere(): Map<String, String> =
        database.friendAccountQueries
            .selectAll()
            .executeAsList()
            .associate { it.person_key to it.account_id }

    private fun recordsHere(): RecordsHere {
        val here = database.restoreQueries
        return RecordsHere(
            categories = here.selectCategoryIds().executeAsList().toSet(),
            bills = here.selectRuleIds().executeAsList().toSet(),
            loans = here.selectLoanIds().executeAsList().toSet(),
            sharedCosts = here.selectSplitIds().executeAsList().toSet(),
            paybacks = here.selectSettlementIds().executeAsList().toSet(),
            plans = here.selectPlanIds().executeAsList().toSet(),
            friendKeys =
                database.personQueries
                    .selectAllFriends()
                    .executeAsList()
                    .mapTo(mutableSetOf()) { it.name_key },
            expenses = here.selectRecordIds().executeAsList().toSet(),
            answeredPairs = database.answers().mapTo(mutableSetOf()) { it.pair() },
            received =
                database.receivedCostQueries
                    .selectAll()
                    .executeAsList()
                    .mapTo(mutableSetOf()) { it.id },
        )
    }
}

/** Another plan may have the name by now; a number keeps both. */
private class PlanNames(
    database: ProExpenseDatabase,
) {
    private val taken =
        database.planQueries
            .selectAllPlans()
            .executeAsList()
            .mapTo(mutableSetOf()) { it.name_key }

    fun free(name: String): String {
        val names = sequenceOf(name) + generateSequence(2) { it + 1 }.map { "${name.trim()} ($it)" }
        return names.first { taken.add(it.trim().lowercase()) }
    }
}
