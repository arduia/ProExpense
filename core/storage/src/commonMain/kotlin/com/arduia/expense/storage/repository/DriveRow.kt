package com.arduia.expense.storage.repository

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** One row in a Drive file: `["record",{"id":"…","changed_at":1,…}]`. Fields that hold their default are left out. */
internal class DriveRow(
    val table: String,
    val fields: Map<String, JsonElement>,
) {
    val id: String = requireNotNull(text("id")) { "A row without an ID" }
    val changedAt: Long = requireNotNull(number("changed_at")) { "A row without a change time" }
    val changedBy: String = text("changed_by").orEmpty()
    val isDeleted: Boolean get() = number("deleted_at") != null

    fun text(name: String): String? = fields[name]?.jsonPrimitive?.contentOrNull

    fun number(name: String): Long? {
        val value = fields[name]?.takeIf { it != JsonNull } ?: return null
        return requireNotNull(value.jsonPrimitive.longOrNull) { "Not a number" }
    }

    fun render(): String = JsonArray(listOf(JsonPrimitive(table), JsonObject(fields))).toString()

    companion object {
        fun parse(line: String): DriveRow {
            val (table, fields) = Json.parseToJsonElement(line).jsonArray
            return DriveRow(table.jsonPrimitive.content, fields.jsonObject)
        }

        fun parseFields(text: String?): Map<String, JsonElement> =
            text
                ?.let { Json.parseToJsonElement(it).jsonObject }
                .orEmpty()
    }
}

internal fun jsonOf(value: Any?): JsonElement =
    when (value) {
        is Long -> JsonPrimitive(value)
        is String -> JsonPrimitive(value)
        else -> JsonNull
    }
