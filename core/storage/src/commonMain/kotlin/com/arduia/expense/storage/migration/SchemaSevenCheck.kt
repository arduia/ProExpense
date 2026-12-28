package com.arduia.expense.storage.migration

import app.cash.sqldelight.db.SqlDriver

/** Every count and every sum per currency must be the same on both sides (REQ-SYNC-3 R21, C27). */
internal class SchemaSevenCheck(
    private val driver: SqlDriver,
) {
    fun compare() {
        money("finance_record", "record", listOf("amount_cents", "home_amount_cents", "tax_cents"), extraKey = "type")
        money("debt_record", "loan", listOf("amount_cents"), extraKey = "direction")
        money("settlement", "settlement", listOf("amount_cents"), extraKey = "direction")
        money("shared_cost", "split", listOf("total_cents"), extraKey = "is_archived")
        money("repeat_rule", "repeat_rule", listOf("amount_cents"), extraKey = "is_active")
        money("plan", "plan", listOf("limit_cents"), extraKey = "status")
        same("category", "SELECT count(*) FROM old_category", "SELECT count(*) FROM category WHERE changed_at > 0")
        same("friend", "SELECT count(*) FROM old_friend", "SELECT count(*) FROM person WHERE is_friend = 1")
        same("photo", "SELECT count(*) FROM old_friend_photo", "SELECT count(*) FROM person_photo")
        planChild("old_plan_item", "plan_item", "expected_cents")
        planChild("old_plan_fund_entry", "plan_fund_entry", "cents")
        planChild("old_trip_category_plan", "plan_budget", "planned_cents")
        planChild("old_plan_rate", "plan_rate", "rate_micros")
        planChild("old_plan_person", "plan_person", "holds_fund")
    }

    fun checkLinks() {
        val broken = driver.rows("PRAGMA foreign_key_check") { it.text(0) }
        check(broken.isEmpty()) { "Links without a target in ${broken.distinct()}" }
    }

    private fun money(
        old: String,
        new: String,
        sums: List<String>,
        extraKey: String,
    ) {
        val columns = (listOf("currency_code", extraKey, "count(*)") + sums.map { "coalesce(sum($it), 0)" }).asOne()
        val groups = "GROUP BY currency_code, $extraKey ORDER BY currency_code, $extraKey"
        same(
            new,
            "SELECT $columns FROM old_$old $groups",
            "SELECT $columns FROM $new WHERE deleted_at IS NULL $groups",
        )
    }

    private fun planChild(
        old: String,
        new: String,
        sum: String,
    ) {
        val columns = listOf("count(*)", "coalesce(sum($sum), 0)").asOne()
        same(new, "SELECT $columns FROM $old WHERE plan_id IN (SELECT id FROM old_plan)", "SELECT $columns FROM $new")
    }

    private fun List<String>.asOne() = joinToString(" || '|' || ")

    private fun same(
        what: String,
        before: String,
        after: String,
    ) = check(read(before) == read(after)) { "The update changed the $what data" }

    private fun read(sql: String): List<String> = driver.rows(sql) { it.text(0) }
}
