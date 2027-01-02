package com.arduia.expense.storage.mapping

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import com.arduia.expense.storage.repository.ME_ID
import com.arduia.expense.storage.db.Split_row as SplitRow

/** The rows of one split, in the order of its people; a person's share is their participant ID. */
internal fun List<SplitRow>.toSharedCost(): SharedCost {
    val split = first()
    val currency = CurrencyCode(split.currency_code)
    val shares =
        mapNotNull { row ->
            row.share_cents?.let { ParticipantId(row.share_id) to Money(Amount(it), currency) }
        }.toMap()
    return SharedCost(
        id = SharedCostId(split.id),
        title = split.title,
        total = Money(Amount(split.total_cents), currency),
        participants =
            map {
                val separateKey = it.person_key.takeIf(PersonKey::isSeparate)
                Participant(ParticipantId(it.share_id), it.person_name, it.person_id, it.is_friend, separateKey)
            },
        splitStrategy = if (split.is_equal == 1L) SplitStrategy.EqualSplit else SplitStrategy.CustomSplit(shares),
        recordedAtEpochMillis = split.recorded_at,
        isArchived = split.is_archived == 1L,
        recordAsTransaction = split.record_as_transaction == 1L,
        payerId = firstOrNull { it.is_payer == 1L }?.let { ParticipantId(it.share_id) },
        settledParticipantIds = filter { it.is_paid == 1L }.map { ParticipantId(it.share_id) }.toSet(),
        eventId = split.plan_id?.let { EventId(it) },
        paidCents = mapNotNull { row -> row.paid_cents?.let { ParticipantId(row.share_id) to it } }.toMap(),
    )
}

private val JSON_STRING = Regex("\"((?:[^\"\\\\]|\\\\.)*)\"")

internal fun parseIdArrayJson(json: String): List<String> {
    val matches = JSON_STRING.findAll(json)
    return matches.map { unescapeJsonString(it.groupValues[1]) }.toList()
}

internal fun Set<ParticipantId>.toIdArrayJson(): String {
    val quoted = map { "\"${escapeJsonString(it.value)}\"" }
    return quoted.joinToString(",", "[", "]")
}

private val PAID_ENTRY = Regex("\"((?:[^\"\\\\]|\\\\.)*)\":(\\d+)")

internal fun parsePaidJson(json: String): Map<ParticipantId, Long> =
    PAID_ENTRY
        .findAll(json)
        .mapNotNull { match ->
            match.groupValues[2].toLongOrNull()?.let { ParticipantId(unescapeJsonString(match.groupValues[1])) to it }
        }.toMap()

internal fun Map<ParticipantId, Long>.toPaidJson(): String {
    val entries = entries.joinToString(",") { (id, cents) -> "\"${escapeJsonString(id.value)}\":$cents" }
    return if (isEmpty()) "" else "{$entries}"
}

private const val FRIEND_FLAG = "\"friend\":true"

internal fun parseParticipantsJson(json: String): List<Participant> {
    if (json.isEmpty() || json == "[]") return emptyList()

    val items = mutableListOf<Participant>()
    var i = 1
    while (i < json.length - 1) {
        val objectStart = json.indexOf('{', i)
        if (objectStart == -1) break

        val objectEnd = json.indexOf('}', objectStart) + 1
        val objectStr = json.substring(objectStart, objectEnd)

        val id = extractJsonString(objectStr, "id")
        val name = extractJsonString(objectStr, "name")

        if (id != null && name != null) {
            items.add(
                Participant(
                    id = ParticipantId(id),
                    name = name,
                    separateKey = extractJsonString(objectStr, "key")?.takeIf(PersonKey::isSeparate),
                    personId = extractJsonString(objectStr, "person"),
                    isFriend = FRIEND_FLAG in objectStr,
                ),
            )
        }

        i = objectEnd + 1
    }
    return items
}

internal fun parseStrategyJson(json: String?): SplitStrategy {
    if (json.isNullOrEmpty() || !json.contains("\"type\":\"custom\"")) {
        return SplitStrategy.EqualSplit
    }
    return SplitStrategy.CustomSplit(parseSharesJson(json))
}

private fun parseSharesJson(json: String): Map<ParticipantId, Money> {
    val sharesKeyIndex = json.indexOf("\"shares\"")
    val sharesObjectStart = if (sharesKeyIndex == -1) -1 else json.indexOf('{', sharesKeyIndex)
    if (sharesObjectStart == -1) {
        return emptyMap()
    }
    val sharesObjectEnd = findMatchingBrace(json, sharesObjectStart)
    return parseShareEntries(json.substring(sharesObjectStart + 1, sharesObjectEnd))
}

private fun parseShareEntries(sharesBody: String): Map<ParticipantId, Money> {
    val shares = mutableMapOf<ParticipantId, Money>()
    var i = 0
    while (i < sharesBody.length) {
        val entry = parseShareEntry(sharesBody, i) ?: break
        shares[entry.id] = entry.money
        i = entry.nextIndex
    }
    return shares
}

private class ShareEntry(
    val id: ParticipantId,
    val money: Money,
    val nextIndex: Int,
)

/**
 * One `"<id>":{"cents":N,"code":"..."}` entry starting at or after [from] — the value object is
 * brace-matched (not `indexOf('}')`), or a shares map with 2+ entries (every real split — min is
 * 2 people) truncates at the first entry's own closing brace instead of the outer map's.
 */
private fun parseShareEntry(
    sharesBody: String,
    from: Int,
): ShareEntry? {
    val keyStart = sharesBody.indexOf('"', from)
    val keyEnd = if (keyStart == -1) -1 else sharesBody.indexOf('"', keyStart + 1)
    val valueStart = if (keyEnd == -1) -1 else sharesBody.indexOf('{', keyEnd)
    if (valueStart == -1) {
        return null
    }
    val valueEnd = findMatchingBrace(sharesBody, valueStart)
    val valueJson = sharesBody.substring(valueStart, valueEnd + 1)
    val cents = extractJsonNumber(valueJson, "cents")
    val code = extractJsonString(valueJson, "code")
    return if (cents == null || code == null) {
        null
    } else {
        val participantId = unescapeJsonString(sharesBody.substring(keyStart + 1, keyEnd))
        ShareEntry(ParticipantId(participantId), Money(Amount(cents), CurrencyCode(code)), valueEnd + 1)
    }
}

/** Depth-aware scan for the `}` that closes the `{` at [openIndex] — a plain `indexOf('}')` stops
 *  at the first nested object's own closing brace instead of the outer object's. */
private fun findMatchingBrace(
    json: String,
    openIndex: Int,
): Int {
    var depth = 0
    for (idx in openIndex until json.length) {
        when (json[idx]) {
            '{' -> depth++
            '}' -> {
                depth--
                if (depth == 0) return idx
            }
        }
    }
    return json.length - 1
}

internal fun List<Participant>.toParticipantsJson(): String {
    if (isEmpty()) return "[]"
    return "[" +
        joinToString(",") { participant ->
            // A friend is found by name on another phone; only somebody who is not one needs to be told apart.
            val person =
                participant.personId
                    ?.takeIf {
                        !participant.isFriend && it != ME_ID
                    }?.let { ""","person":"${escapeJsonString(it)}"""" }
                    .orEmpty()
            val key = participant.separateKey?.let { ""","key":"${escapeJsonString(it)}"""" }.orEmpty()
            val friend = if (participant.isFriend) ",$FRIEND_FLAG" else ""
            """{"id":"${participant.id.value}","name":"${escapeJsonString(participant.name)}"$person$friend$key}"""
        } + "]"
}

internal fun SplitStrategy.toStrategyJson(): String? =
    when (this) {
        is SplitStrategy.EqualSplit -> null
        is SplitStrategy.CustomSplit -> {
            val sharesJson =
                shares.entries.joinToString(",") { (participantId, money) ->
                    val cents = money.amount.valueInCents
                    """"${participantId.value}":{"cents":$cents,"code":"${money.currency.code}"}"""
                }
            """{"type":"custom","shares":{$sharesJson}}"""
        }
    }

internal fun SplitStrategy.customShares(): Map<ParticipantId, Money> {
    val custom = this as? SplitStrategy.CustomSplit
    return custom?.shares.orEmpty()
}
