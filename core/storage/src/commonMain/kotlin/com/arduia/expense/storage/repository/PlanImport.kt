package com.arduia.expense.storage.repository

import com.arduia.expense.data.BackupEntries
import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId

/** Brings the plans of a backup back, with everything inside them. */
internal class PlanImport(
    private val plans: PlanRepository,
    private val items: PlanItemRepository?,
    private val groups: PlanGroupRepository?,
    private val tally: ImportTally,
) {
    suspend fun import(files: Map<String, String>) {
        files[BackupEntries.PLANS]?.let { importPlans(it) }
        items?.let { repo ->
            files.rows("plan_items.csv", PlanCsv::parseItems).forEach { tally.add("plan_items.csv", repo.upsert(it)) }
        }
        groups?.let { importGroup(it, files) }
        val categories = files.rows("plan_categories.csv", PlanCsv::parseCategories)
        categories.groupBy({ it.first }, { it.second to it.third }).forEach { (plan, amounts) ->
            tally.add("plan_categories.csv", plans.setTripCategoryPlans(PlanId(plan), amounts.toMap()))
        }
        files.rows("plan_rates.csv", PlanCsv::parseRates).forEach { tally.add("plan_rates.csv", plans.setRate(it)) }
    }

    private suspend fun importPlans(csv: String) {
        val parsed = PlanCsv.parsePlans(csv)
        tally.skip(parsed.skipped)
        val hasDescription = PlanCsv.hasDescription(csv)
        parsed.items.forEach { plan ->
            val here = (plans.getById(plan.id) as? Result.Success)?.data
            // A file older than descriptions says nothing about them, so a plan already here keeps its own.
            val described = if (hasDescription) plan else plan.copy(description = here?.description)
            tally.add(BackupEntries.PLANS, plans.upsert(described.copy(name = freeName(plan))))
        }
    }

    /** Another plan may have the name by now; a number keeps both. */
    private suspend fun freeName(plan: Plan): String {
        val others = (plans.getAll() as? Result.Success)?.data.orEmpty().filter { it.id != plan.id }
        val taken = others.map { it.name.trim().lowercase() }.toSet()
        val names = sequenceOf(plan.name) + generateSequence(2) { it + 1 }.map { "${plan.name.trim()} ($it)" }
        return names.first { it.trim().lowercase() !in taken }
    }

    private suspend fun importGroup(
        repo: PlanGroupRepository,
        files: Map<String, String>,
    ) {
        files.rows("plan_people.csv", PlanCsv::parsePeople).groupBy { it.planId }.forEach { (id, people) ->
            tally.add("plan_people.csv", repo.setPeople(id, people))
        }
        files.rows("plan_fund.csv", PlanCsv::parseFund).forEach { tally.add("plan_fund.csv", repo.addFundEntry(it)) }
        files.rows("plan_fund_payments.csv", PlanCsv::parseFundPayments).forEach {
            tally.add("plan_fund_payments.csv", repo.addFundPayment(it))
        }
    }

    private fun <T> Map<String, String>.rows(
        file: String,
        parse: (String) -> PlanCsv.Parsed<T>,
    ): List<T> {
        val parsed = this[file]?.let(parse) ?: return emptyList()
        tally.skip(parsed.skipped)
        return parsed.items
    }
}
