package com.arduia.expense.feature.plan.ui

import com.arduia.expense.feature.plan.R
import com.arduia.expense.ui.design.ProIconGlyph

/** The three plan types with the glyph and names the hub, the empty state and setup show for each. */
enum class PlanKind(
    val glyph: ProIconGlyph,
    val nameRes: Int,
    val pillRes: Int,
    val bodyRes: Int,
) {
    Event(ProIconGlyph.Calendar, R.string.plan_type_event, R.string.plan_type_event, R.string.plans_empty_event_body),
    Trip(ProIconGlyph.Plane, R.string.plan_type_trip, R.string.plan_type_trip, R.string.plans_empty_trip_body),
    Group(ProIconGlyph.People, R.string.plan_type_group, R.string.plan_pill_group, R.string.plans_empty_group_body),
    ;

    companion object {
        fun of(
            isTrip: Boolean,
            isGroup: Boolean,
        ): PlanKind =
            when {
                isGroup -> Group
                isTrip -> Trip
                else -> Event
            }
    }
}
