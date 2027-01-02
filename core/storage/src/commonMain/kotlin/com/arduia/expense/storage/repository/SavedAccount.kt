package com.arduia.expense.storage.repository

import com.arduia.expense.data.SecretKeys
import com.arduia.expense.domain.Account
import com.arduia.expense.domain.AccountKey
import com.arduia.expense.domain.AccountNameRules
import com.arduia.expense.domain.PhotoVisibility
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64

/** The account with its secret key, as it is written into something that is locked. */
internal class SavedAccount(
    val account: Account,
    val secret: SecretKeys,
) {
    fun render(): String =
        JsonObject(
            mapOf(
                "version" to JsonPrimitive(VERSION),
                "id" to JsonPrimitive(account.id),
                "name" to JsonPrimitive(account.accountName),
                "photo_public" to JsonPrimitive(account.photoVisibility == PhotoVisibility.PUBLIC),
                "email_visible" to JsonPrimitive(account.isEmailVisible),
                "changed_at" to JsonPrimitive(account.changedAtEpochMillis),
                "signing" to JsonPrimitive(Base64.UrlSafe.encode(secret.signing)),
                "agreement" to JsonPrimitive(Base64.UrlSafe.encode(secret.agreement)),
                "keys" to JsonArray(account.keys.map(::keyOf)),
            ),
        ).toString()

    private fun keyOf(key: AccountKey) =
        JsonObject(
            mapOf(
                "key" to JsonPrimitive(key.publicKey),
                "first" to JsonPrimitive(key.isFirst),
                "added_at" to JsonPrimitive(key.addedAtEpochMillis),
                "summary" to JsonPrimitive(key.addedSummary),
                "proof" to JsonPrimitive(key.proof),
            ),
        )

    companion object {
        private const val VERSION = 1

        /** Null for anything that is not complete, and for a newer version. */
        fun parse(text: String): SavedAccount? =
            try {
                val saved = Json.parseToJsonElement(text).jsonObject
                if (saved.text("version")?.toIntOrNull() == VERSION) read(saved) else null
            } catch (_: IllegalArgumentException) {
                null
            }

        private fun read(saved: JsonObject): SavedAccount {
            val isPublic = saved.text("photo_public").toBoolean()
            val account =
                Account(
                    id = requireNotNull(saved.text("id")),
                    accountName = saved.text("name")?.takeIf { AccountNameRules.check(it) == null },
                    photoVisibility = if (isPublic) PhotoVisibility.PUBLIC else PhotoVisibility.PRIVATE,
                    isEmailVisible = saved.text("email_visible").toBoolean(),
                    keys = requireNotNull(saved["keys"]).jsonArray.map { readKey(it.jsonObject) },
                    changedAtEpochMillis = saved.text("changed_at")?.toLongOrNull() ?: 0,
                )
            return SavedAccount(account, SecretKeys(saved.bytes("signing"), saved.bytes("agreement")))
        }

        private fun readKey(key: JsonObject) =
            AccountKey(
                publicKey = requireNotNull(key.text("key")),
                isFirst = key.text("first").toBoolean(),
                addedAtEpochMillis = requireNotNull(key.text("added_at")).toLong(),
                addedSummary = key.text("summary"),
                proof = key.text("proof"),
            )

        private fun JsonObject.text(name: String): String? = get(name)?.jsonPrimitive?.contentOrNull

        private fun JsonObject.bytes(name: String) = Base64.UrlSafe.decode(requireNotNull(text(name)))
    }
}
