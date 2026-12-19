package com.arduia.expense.feature.plan

enum class PlanTone { ON_TRACK, WARNING, DANGER }

/** PC3 — Left, ratio, tone and percent of a limit; a plan without a limit has no progress. */
data class PlanProgress(
    val spentCents: Long,
    val limitCents: Long,
    val leftCents: Long,
    val ratio: Double,
    val tone: PlanTone,
    val percent: Int,
    val exceeded: Boolean,
)

fun computePlanProgress(
    spentCents: Long,
    limitCents: Long?,
): PlanProgress? {
    if (limitCents == null || limitCents <= 0) return null
    val ratio = spentCents.toDouble() / limitCents
    val exceeded = spentCents > limitCents
    val tone =
        when {
            ratio <= 1.0 -> PlanTone.ON_TRACK
            ratio <= 1.1 -> PlanTone.WARNING
            else -> PlanTone.DANGER
        }
    val percent =
        if (exceeded) {
            ((spentCents * 100 + limitCents - 1) / limitCents).toInt()
        } else {
            (spentCents * 100 / limitCents).toInt()
        }
    return PlanProgress(spentCents, limitCents, limitCents - spentCents, ratio, tone, percent, exceeded)
}
