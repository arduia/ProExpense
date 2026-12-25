package com.arduia.expense.feature.sharedcost

import com.arduia.expense.ui.design.AmountInput
import kotlin.math.roundToLong

enum class SharedSplitMode {
    Equal,
    Custom,
}

object SharedCostSplitLogic {
    const val MIN_PEOPLE = 2
    const val MAX_PEOPLE = 20

    internal const val DEFAULT_NAME_TEMPLATE = "Person %1\$d"

    // The splitter is always participant #1 by default — naming them "You" rather than
    // "Person 1" makes clear the split belongs to them, not a template placeholder.
    private const val DEFAULT_FIRST_PERSON_NAME = "You"

    fun totalCents(rawTotal: String): Long {
        val value = AmountInput.numericValue(rawTotal) ?: 0.0
        return (value * 100).roundToLong()
    }

    fun canSave(rawTotal: String): Boolean = AmountInput.canProceed(rawTotal)

    fun equalShareCents(
        rawTotal: String,
        peopleCount: Int,
    ): Long {
        if (peopleCount <= 0) return 0L
        return totalCents(rawTotal) / peopleCount
    }

    /** One person's equal share: everyone pays the rounded-down share and the first person
     *  ("You", index 0) also takes the remainder cents, so shares always sum to the total. */
    fun shareCents(
        rawTotal: String,
        peopleCount: Int,
        index: Int,
    ): Long {
        if (peopleCount <= 0) return 0L
        val base = equalShareCents(rawTotal, peopleCount)
        return if (index == 0) base + totalCents(rawTotal) % peopleCount else base
    }

    // Delegates to AmountInput.formatMoney: full 2-digit fraction when there is one, dropped
    // entirely when zero ("$30" not "$30.00") — the rule for every *settled* amount display in
    // this feature. Live-typing fields echo raw digits via AmountInput.formatDisplay instead.
    fun formatCents(
        cents: Long,
        currencySymbol: String = "$",
    ): String = AmountInput.formatMoney(cents, currencySymbol)

    fun formatRawTotal(
        rawTotal: String,
        currencySymbol: String = "$",
    ): String = formatCents(totalCents(rawTotal), currencySymbol)

    /**
     * [nameTemplate] is a `%1$d`-style format string (from `R.string.shared_default_person_name`
     * at real call sites) — defaults to the English fallback only for contexts with no Android
     * resources available (tests, previews). Substituted manually because `String.format` is
     * JVM-only and this must run on iOS. [firstPersonName] (from
     * `R.string.shared_default_person_you` at real call sites) always wins for participant #1 —
     * the split belongs to the splitter, so they default to "You" rather than a "Person 1"
     * placeholder.
     */
    fun defaultParticipantName(
        index: Int,
        nameTemplate: String = DEFAULT_NAME_TEMPLATE,
        firstPersonName: String = DEFAULT_FIRST_PERSON_NAME,
    ): String =
        if (index == 1) {
            firstPersonName
        } else {
            nameTemplate.replace("%1\$d", index.toString()).replace("%d", index.toString())
        }

    fun defaultNames(
        count: Int,
        nameTemplate: String = DEFAULT_NAME_TEMPLATE,
        firstPersonName: String = DEFAULT_FIRST_PERSON_NAME,
    ): List<String> = (1..count).map { defaultParticipantName(it, nameTemplate, firstPersonName) }

    fun previewNames(count: Int): List<String> =
        when (count) {
            4 -> listOf("Aiko", "Ben", "Carlos", "Dee")
            else -> defaultNames(count)
        }

    fun syncNames(
        current: List<String>,
        count: Int,
        nameTemplate: String = DEFAULT_NAME_TEMPLATE,
        firstPersonName: String = DEFAULT_FIRST_PERSON_NAME,
    ): List<String> {
        if (current.size == count) return current
        return (0 until count).map { index ->
            current.getOrNull(index) ?: defaultParticipantName(index + 1, nameTemplate, firstPersonName)
        }
    }

    /** Save-time normalization: a cleared (blank) name falls back to its "Person N" default
     *  ("You" for participant #1). */
    fun resolveNames(
        current: List<String>,
        count: Int,
        nameTemplate: String = DEFAULT_NAME_TEMPLATE,
        firstPersonName: String = DEFAULT_FIRST_PERSON_NAME,
    ): List<String> =
        syncNames(current, count, nameTemplate, firstPersonName).mapIndexed { index, name ->
            name.trim().ifEmpty { defaultParticipantName(index + 1, nameTemplate, firstPersonName) }
        }

    // Built from whole cents: Double.toString turns large shares into "1.0E7", which no field can read back.
    private fun equalShareRaw(
        count: Int,
        rawTotal: String,
        index: Int = 1,
    ): String {
        val cents = shareCents(rawTotal, count.coerceAtLeast(1), index)
        val fraction = cents % 100
        return if (fraction == 0L) "${cents / 100}" else "${cents / 100}.${fraction.toString().padStart(2, '0')}"
    }

    fun syncCustomShares(
        current: List<String>,
        count: Int,
        rawTotal: String,
    ): List<String> {
        if (current.size == count) return current
        return (0 until count).map { index ->
            current.getOrNull(index) ?: equalShareRaw(count, rawTotal, index)
        }
    }

    /** Always recomputes an even split across [count] people, discarding any previously-set
     *  custom values — the people-count +/- stepper re-splits evenly on every tap, for both
     *  Equal (already automatic) and Custom (otherwise frozen at old per-person values) modes. */
    fun evenShareRaws(
        count: Int,
        rawTotal: String,
    ): List<String> = List(count) { index -> equalShareRaw(count, rawTotal, index) }

    /** When the payer is no longer in the split, "You" paid (REQ-SHC-1 P16). */
    fun clampPayer(
        payerIndex: Int,
        count: Int,
    ): Int = if (payerIndex in 0 until count) payerIndex else 0

    /** Only people still in the split, other than the payer, can have paid back (REQ-SHC-1 P16). */
    fun clampSettled(
        settled: Set<Int>,
        payerIndex: Int,
        count: Int,
    ): Set<Int> = settled.filter { it in 0 until count && it != payerIndex }.toSet()

    /** Sum of the custom per-person shares, in cents — used to show whether a Custom split
     *  "matches" the total or still diverges from it. Shares are never auto-rebalanced, so this
     *  can legitimately land above or below [totalCents]. */
    fun customShareSumCents(customShareRaws: List<String>): Long = customShareRaws.sumOf { totalCents(it) }

    fun formatShareRaw(
        rawShare: String,
        currencySymbol: String = "$",
    ): String = formatCents(totalCents(rawShare), currencySymbol)

    fun buildParticipants(
        rawTotal: String,
        peopleCount: Int,
        mode: SharedSplitMode,
        names: List<String>,
        customShareRaws: List<String>,
        currencySymbol: String = "$",
        nameTemplate: String = DEFAULT_NAME_TEMPLATE,
    ): List<Pair<String, String>> {
        val resolvedNames = syncNames(names, peopleCount, nameTemplate)
        return resolvedNames.mapIndexed { index, name ->
            val shareLabel =
                when (mode) {
                    SharedSplitMode.Equal -> formatCents(shareCents(rawTotal, peopleCount, index), currencySymbol)
                    SharedSplitMode.Custom ->
                        formatShareRaw(
                            customShareRaws.getOrElse(index) {
                                (shareCents(rawTotal, peopleCount, index) / 100).toString()
                            },
                            currencySymbol,
                        )
                }
            name to shareLabel
        }
    }
}
