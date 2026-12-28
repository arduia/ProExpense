package com.arduia.expense.storage.migration

import app.cash.sqldelight.db.SqlDriver
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.storage.mapping.parseParticipantsJson
import com.arduia.expense.storage.repository.RowIds

/**
 * Every friend and every typed name becomes a person. A name without a friend gets its ID from the name, so all
 * phones make the same one. Leaves `old_person_id` (any old spelling or key to its person) for the rest of the move,
 * and `old_plan_person_id`, where the key "me" means the user.
 */
internal class SchemaSevenPeople(
    private val driver: SqlDriver,
) {
    private class Known(
        val id: String,
        val changedAt: Long,
        var mergedInto: String? = null,
    )

    private val byKey = mutableMapOf<String, Known>()
    private val spellings = mutableMapOf<String, String>()

    fun move() {
        friends()
        driver.exec("INSERT INTO person(id, name, changed_at) VALUES ('$ME_PERSON', 'You', $OLDEST)")
        typedNames()
        aliases()
        writePeople()
        driver.exec(
            "INSERT INTO person_photo(person_id, jpeg) SELECT friend_id, jpeg FROM old_friend_photo " +
                "WHERE friend_id IN (SELECT id FROM person)",
        )
        writeIds()
    }

    private fun friends() =
        driver
            .rows("SELECT id, name_key, updated_at FROM old_friend") { Triple(it.text(0), it.text(1), it.number(2)) }
            .forEach { (id, key, updatedAt) -> byKey[PersonKey.of(key)] = Known(id, maxOf(updatedAt, OLDEST)) }

    // Oldest first, so the newest spelling is the one that stays.
    private fun typedNames() {
        val keys =
            driver.rows(
                """
                SELECT person_key FROM old_settlement
                UNION SELECT person_key FROM old_plan_person
                UNION SELECT person_key FROM old_plan_fund_entry
                UNION SELECT key_a FROM old_person_alias
                UNION SELECT key_b FROM old_person_alias
                """,
            ) { it.text(0) }
        keys.forEach(::meet)
        val loans = driver.rows("SELECT person_name, recorded_at FROM old_debt_record") { it.text(0) to it.number(1) }
        val splits =
            driver
                .rows("SELECT participants_json, recorded_at FROM old_shared_cost") { it.text(0) to it.number(1) }
                .flatMap { (json, at) -> parseParticipantsJson(json).drop(1).map { it.name to at } }
        (loans + splits).sortedBy { it.second }.forEach { meet(it.first) }
    }

    private fun meet(name: String) {
        val key = PersonKey.of(name)
        spellings[name] = key
        spellings[key] = key
        if (byKey[key] == null) byKey[key] = Known(RowIds.personNamed(key), OLDEST)
        newest[key] = name.trim()
    }

    private val newest = mutableMapOf<String, String>()

    @Suppress("MagicNumber")
    private fun aliases() =
        driver
            .rows("SELECT key_a, key_b, is_same_person, updated_at FROM old_person_alias ORDER BY key_a, key_b") {
                Alias(it.text(0), it.text(1), it.number(2) == 1L, maxOf(it.number(3), OLDEST))
            }.forEach { alias ->
                val a = byKey.getValue(PersonKey.of(alias.keyA))
                val b = byKey.getValue(PersonKey.of(alias.keyB))
                if (alias.isSame) {
                    val roots = setOf(rootOf(a), rootOf(b)).sortedBy { it.id }
                    if (roots.size == 2) roots.last().mergedInto = roots.first().id
                } else if (a.id != b.id) {
                    driver.exec(
                        "INSERT INTO person_distinct(id, person_a, person_b, changed_at) VALUES (?, ?, ?, ?)",
                        RowIds.distinct(a.id, b.id),
                        minOf(a.id, b.id),
                        maxOf(a.id, b.id),
                        alias.answeredAt,
                    )
                }
            }

    private fun rootOf(person: Known): Known {
        var root = person
        while (true) root = byKey.values.firstOrNull { it.id == root.mergedInto } ?: return root
    }

    private fun writePeople() {
        byKey.forEach { (key, person) ->
            val typed = newest[key] ?: key
            val inserted =
                """
                INSERT INTO person(id, name, name_key, is_friend, avatar_index, phone, email, note, merged_into, changed_at)
                SELECT f.id, f.name, f.name_key, 1, f.avatar_index, f.phone, f.email, f.note, ?, ? FROM old_friend f WHERE f.id = ?
                """
            driver.exec(inserted, person.mergedInto, person.changedAt, person.id)
            driver.exec(
                "INSERT OR IGNORE INTO person(id, name, name_key, merged_into, changed_at) VALUES (?, ?, ?, ?, ?)",
                person.id,
                typed,
                key,
                person.mergedInto,
                person.changedAt,
            )
        }
    }

    private fun writeIds() {
        driver.exec("CREATE TABLE old_person_id (name TEXT NOT NULL PRIMARY KEY, person_id TEXT NOT NULL)")
        spellings.forEach { (name, key) ->
            driver.exec("INSERT INTO old_person_id VALUES (?, ?)", name, byKey.getValue(key).id)
        }
        driver.exec("CREATE TABLE old_plan_person_id (name TEXT NOT NULL PRIMARY KEY, person_id TEXT NOT NULL)")
        driver.exec(
            "INSERT INTO old_plan_person_id SELECT name, person_id FROM old_person_id WHERE name <> '$ME_PERSON'",
        )
        driver.exec("INSERT INTO old_plan_person_id VALUES ('$ME_PERSON', '$ME_PERSON')")
    }

    private class Alias(
        val keyA: String,
        val keyB: String,
        val isSame: Boolean,
        val answeredAt: Long,
    )
}
