package com.arduia.expense.storage.migration

import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import com.arduia.expense.domain.DEFAULT_CATEGORIES
import com.arduia.expense.storage.mapping.customShares
import com.arduia.expense.storage.mapping.parseIdArrayJson
import com.arduia.expense.storage.mapping.parseParticipantsJson
import com.arduia.expense.storage.mapping.parseStrategyJson
import com.arduia.expense.storage.mapping.toCode
import com.arduia.expense.storage.repository.ANY_CATEGORY
import com.arduia.expense.storage.repository.RowIds

/**
 * The second half of `6.sqm`: moves every row of version 6 into the tables of version 7, compares both sides
 * and drops the old tables. It runs inside the driver's upgrade transaction, so an exception keeps the old
 * database as it was. No row may be written with `changed_at = 0`, or it would count as edited just now.
 */
internal val SchemaSeven = AfterVersion(afterVersion = 6) { SchemaSevenMigration(it).run() }

@Suppress("TooManyFunctions")
private class SchemaSevenMigration(
    private val driver: SqlDriver,
) {
    fun run() {
        // iOS opens with foreign keys on; the rows may then arrive in any order.
        driver.exec("PRAGMA defer_foreign_keys = ON")
        moveCategories()
        SchemaSevenPeople(driver).move()
        movePlans()
        moveSettlements()
        moveLoans()
        moveSplits()
        moveRules()
        moveRecords()
        movePlanChildren()
        moveDeletions()
        driver.exec("UPDATE sync_clock SET seen = max(seen, (${newestStamp()}))")
        SchemaSevenCheck(driver).compare()
        dropOldTables()
        SchemaSevenCheck(driver).checkLinks()
    }

    // The built-in categories as every install has them lose to a renamed or moved one from another phone.
    private fun moveCategories() {
        driver.exec(
            """
            INSERT INTO category(id, name, is_custom, sort_order, icon_id, color_id, type, changed_at)
            SELECT id, name, is_custom, sort_order, icon_id, color_id, type, $CHANGED_BEFORE FROM old_category
            """,
        )
        DEFAULT_CATEGORIES.forEachIndexed { index, category ->
            driver.exec(
                """
                UPDATE category SET changed_at = $OLDEST
                WHERE id = ? AND name = ? AND sort_order = ? AND type = ? AND is_custom = 0 AND icon_id = '' AND color_id = ''
                """,
                category.id.value,
                category.name,
                index.toLong(),
                category.type.toCode(),
            )
        }
        // A deleted category is still named by what was logged with it.
        driver.exec(
            """
            INSERT OR IGNORE INTO category(id, changed_at)
            SELECT category_id, -1 FROM (
                SELECT category_id FROM old_finance_record
                UNION SELECT category_id FROM old_repeat_rule
                UNION SELECT category_id FROM old_trip_category_plan
                UNION SELECT category_id FROM old_plan_item WHERE category_id IS NOT NULL
            )
            """,
        )
    }

    private fun movePlans() =
        driver.exec(
            """
            INSERT INTO plan(id, name, name_key, plan_type, start_date, end_date, currency_code, limit_cents,
                trip_currency_code, status, is_archived, description, created_at, closed_at, changed_at)
            SELECT id, name, name_key, plan_type, start_date, end_date, currency_code, limit_cents,
                trip_currency_code, status, is_archived, description, created_at, closed_at, max(updated_at, $OLDEST)
            FROM old_plan
            """,
        )

    private fun moveSettlements() =
        driver.exec(
            """
            INSERT INTO settlement(id, person_id, amount_cents, currency_code, direction, recorded_at, note,
                changed_at, sync_month)
            SELECT s.id, p.person_id, s.amount_cents, s.currency_code, s.direction, s.recorded_at, s.note,
                max(s.updated_at, $OLDEST), ${month("s.recorded_at")}
            FROM old_settlement s JOIN old_person_id p ON p.name = s.person_key
            """,
        )

    private fun moveLoans() =
        driver.exec(
            """
            INSERT INTO loan(id, person_id, amount_cents, currency_code, direction, due_at, is_settled,
                record_as_transaction, recorded_at, note, changed_at, sync_month)
            SELECT d.id, p.person_id, d.amount_cents, d.currency_code, d.direction, d.due_epoch_millis, d.is_settled,
                d.record_as_transaction, d.recorded_at, d.note, max(d.updated_at, $OLDEST), ${month("d.recorded_at")}
            FROM old_debt_record d JOIN old_person_id p ON p.name = d.person_name
            """,
        )

    private fun moveSplits() {
        driver.exec(
            """
            INSERT INTO split(id, plan_id, title, total_cents, currency_code, is_equal, is_archived,
                record_as_transaction, recorded_at, changed_at, sync_month)
            SELECT c.id, (SELECT id FROM old_plan WHERE old_plan.id = c.event_id), c.title, c.total_cents, c.currency_code,
                coalesce(c.custom_shares_json, '') NOT LIKE '%"type":"custom"%', c.is_archived,
                c.record_as_transaction, c.recorded_at, max(c.updated_at, $OLDEST), ${month("c.recorded_at")}
            FROM old_shared_cost c
            """,
        )
        val people = driver.rows("SELECT name, person_id FROM old_person_id") { it.text(0) to it.text(1) }.toMap()
        driver
            .rows(
                """
                SELECT id, participants_json, custom_shares_json, payer_participant_id, settled_participant_ids_json
                FROM old_shared_cost
                """,
            ) { it.toOldSplit() }
            .forEach { moveShares(it, people) }
    }

    private fun moveShares(
        split: OldSplit,
        people: Map<String, String>,
    ) {
        val shares = parseStrategyJson(split.sharesJson).customShares()
        val paid = parseIdArrayJson(split.settledJson).toSet()
        val seen = mutableMapOf<String, Int>()
        parseParticipantsJson(split.participantsJson).forEachIndexed { position, participant ->
            val personId = if (position == 0) ME_PERSON else people.getValue(participant.name)
            val repeat = seen[personId] ?: 0
            seen[personId] = repeat + 1
            driver.exec(
                """
                INSERT INTO split_share(id, split_id, person_id, position, share_cents, is_payer, is_paid,
                    changed_at, sync_month)
                SELECT ?, id, ?, ?, ?, ?, ?, changed_at, sync_month FROM split WHERE id = ?
                """,
                RowIds.splitShare(split.id, personId, repeat),
                personId,
                position.toLong(),
                shares[participant.id]?.amount?.valueInCents,
                if (participant.id.value == split.payerId) 1L else 0L,
                if (participant.id.value in paid) 1L else 0L,
                split.id,
            )
        }
    }

    private fun moveRules() =
        driver.exec(
            """
            INSERT INTO repeat_rule(id, source_record_id, category_id, amount_cents, currency_code, note, frequency,
                anchor_day, anchor_month, next_due_epoch_day, is_active, changed_at)
            SELECT id, source_record_id, category_id, amount_cents, currency_code, note, frequency,
                anchor_day, anchor_month, next_due_epoch_day, is_active, max(updated_at, $OLDEST)
            FROM old_repeat_rule
            """,
        )

    private fun moveRecords() =
        driver.exec(
            """
            INSERT INTO record(id, type, amount_cents, currency_code, home_amount_cents, home_currency_code, category_id,
                plan_id, plan_only, loan_id, split_id, paid_from_fund, wallet_id, tax_cents, tax_basis_points,
                recorded_at, note, changed_at, sync_month)
            SELECT r.id, r.type, r.amount_cents, r.currency_code, r.home_amount_cents, r.home_currency_code, r.category_id,
                p.id, p.id IS NOT NULL AND r.tag_type = 'PLAN_ONLY', d.id, c.id, f.record_id IS NOT NULL,
                r.wallet_id, r.tax_cents, r.tax_basis_points,
                r.recorded_at, r.note, max(r.updated_at, $OLDEST), ${month("r.recorded_at")}
            FROM old_finance_record r
            LEFT JOIN old_plan p ON r.tag_type IN ('PLAN', 'PLAN_ONLY') AND p.id = r.tag_id
            LEFT JOIN old_debt_record d ON r.tag_type = 'DEBT' AND d.id = r.tag_id
            LEFT JOIN old_shared_cost c ON r.tag_type = 'SHARED_COST' AND c.id = r.tag_id
            LEFT JOIN old_plan_fund_payment f ON f.record_id = r.id AND f.plan_id = p.id
            """,
        )

    private fun movePlanChildren() {
        driver.exec(
            """
            INSERT INTO plan_item(id, plan_id, title, priority, expected_cents, bought, record_id, category_id, position,
                changed_at)
            SELECT i.id, i.plan_id, i.title, i.priority, i.expected_cents, i.bought,
                (SELECT id FROM old_finance_record WHERE old_finance_record.id = i.linked_record_id), i.category_id,
                i.position, plan.changed_at
            FROM old_plan_item i JOIN plan ON plan.id = i.plan_id
            """,
        )
        driver.exec(
            """
            INSERT INTO plan_fund_entry(id, plan_id, person_id, settlement_id, cents, created_at, changed_at)
            SELECT e.id, e.plan_id, p.person_id, (SELECT id FROM settlement WHERE settlement.id = e.settlement_id),
                e.cents, e.created_at, plan.changed_at
            FROM old_plan_fund_entry e JOIN plan ON plan.id = e.plan_id JOIN old_plan_person_id p ON p.name = e.person_key
            """,
        )
        driver
            .rows(
                """
                SELECT m.plan_id, p.person_id, m.holds_fund
                FROM old_plan_person m JOIN old_plan_person_id p ON p.name = m.person_key
                """,
            ) { Triple(it.text(0), it.text(1), it.number(2)) }
            .forEach { (planId, personId, holdsFund) ->
                driver.exec(
                    """
                    INSERT INTO plan_person(id, plan_id, person_id, holds_fund, changed_at)
                    SELECT ?, id, ?, ?, changed_at FROM plan WHERE id = ?
                    """,
                    RowIds.planPerson(planId, personId),
                    personId,
                    holdsFund,
                    planId,
                )
            }
        moveBudgetsAndRates()
    }

    private fun moveBudgetsAndRates() {
        driver
            .rows("SELECT plan_id, category_id, planned_cents FROM old_trip_category_plan") {
                Triple(it.text(0), it.text(1), it.number(2))
            }.forEach { (planId, categoryId, cents) ->
                driver.exec(
                    """
                    INSERT INTO plan_budget(id, plan_id, category_id, planned_cents, changed_at)
                    SELECT ?, id, ?, ?, changed_at FROM plan WHERE id = ?
                    """,
                    RowIds.planBudget(planId, categoryId),
                    categoryId,
                    cents,
                    planId,
                )
            }
        driver
            .rows("SELECT plan_id, currency_code, rate_micros FROM old_plan_rate") {
                Triple(it.text(0), it.text(1), it.number(2))
            }.forEach { (planId, currency, rate) ->
                driver.exec(
                    """
                    INSERT INTO plan_rate(id, plan_id, currency_code, rate_micros, changed_at)
                    SELECT ?, id, ?, ?, changed_at FROM plan WHERE id = ?
                    """,
                    RowIds.planRate(planId, currency),
                    currency,
                    rate,
                    planId,
                )
            }
    }

    // A deletion becomes the row itself with a deletion mark, so an old copy in Drive cannot bring it back.
    private fun moveDeletions() {
        driver.exec("INSERT OR IGNORE INTO category(id, changed_at) VALUES ('$ANY_CATEGORY', -1)")
        driver.exec(
            """
            INSERT OR IGNORE INTO record(id, category_id, changed_at, deleted_at, sync_month)
            SELECT id, '$ANY_CATEGORY', max(deleted_at, $OLDEST), max(deleted_at, $OLDEST), year_month
            FROM old_finance_record_tombstone
            """,
        )
        listOf("DEBT" to "loan", "SETTLEMENT" to "settlement").forEach { (kind, table) ->
            driver.exec(
                """
                INSERT OR IGNORE INTO $table(id, person_id, changed_at, deleted_at)
                SELECT id, '$ME_PERSON', max(deleted_at, $OLDEST), max(deleted_at, $OLDEST)
                FROM old_people_tombstone WHERE kind = '$kind'
                """,
            )
        }
        listOf("FRIEND" to "person", "PLAN" to "plan", "SHARED_COST" to "split").forEach { (kind, table) ->
            driver.exec(
                """
                INSERT OR IGNORE INTO $table(id, changed_at, deleted_at)
                SELECT id, max(deleted_at, $OLDEST), max(deleted_at, $OLDEST)
                FROM old_people_tombstone WHERE kind = '$kind'
                """,
            )
        }
    }

    private fun newestStamp() =
        "SELECT max(at) FROM (" +
            listOf("record", "loan", "split", "settlement", "person", "plan", "repeat_rule")
                .joinToString(" UNION ALL ") { "SELECT max(changed_at) AS at FROM $it" } + ")"

    private fun dropOldTables() =
        driver
            .rows("SELECT name FROM sqlite_master WHERE type = 'table' AND name LIKE 'old!_%' ESCAPE '!'") {
                it.text(0)
            }.sortedBy { it != "old_friend_photo" }
            .forEach { driver.exec("DROP TABLE $it") }

    private fun month(column: String) = "CASE WHEN $column > 0 THEN strftime('%Y-%m', $column / 1000, 'unixepoch') END"
}

private class OldSplit(
    val id: String,
    val participantsJson: String,
    val sharesJson: String?,
    val payerId: String?,
    val settledJson: String,
)

@Suppress("MagicNumber")
private fun SqlCursor.toOldSplit() = OldSplit(text(0), text(1), getString(2), getString(3), text(4))

internal const val ME_PERSON = "me"

/** Loses to every real change. */
internal const val OLDEST = 1L
private const val CHANGED_BEFORE = 2L
