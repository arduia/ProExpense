package com.arduia.expense.feature.plan.ui.detail

import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.feature.plan.ui.events.previewEventItems
import com.arduia.expense.ui.design.EventBudgetTone
import com.arduia.expense.ui.design.ProInfoPillTone

internal const val PREVIEW_ABOUT =
    "Riverside Hall, 12 Lake Road. Ceremony at 3 pm, dinner at 6 pm. Booking ref 4471, ask for Nina. " +
        "Parking is behind the hall, gate code 20B."

internal const val PREVIEW_ABOUT_LONG =
    "Riverside Hall, 12 Lake Road.\nCeremony at 3 pm, dinner at 6 pm, music until midnight.\n" +
        "Booking ref 4471, ask for Nina.\nParking is behind the hall, gate code 20B. The hall " +
        "opens at 10 am for decorations and must be empty by 1 am.\nFlowers arrive at 11 from Rose " +
        "& Co, already paid. The cake needs a cold room, the kitchen is on the left after the " +
        "stairs.\nBring the guest list, the speaker cable and the small table lamps. Two guests " +
        "need a ramp, use the side door on the garden side. Taxi: ask the desk."

val previewExpenses =
    listOf(
        PlanExpenseUi("e1", "Catering", "food", "For Catering", ProInfoPillTone.Info, "Jun 4", "$850"),
        PlanExpenseUi("e2", "Venue deposit", "home", "For Venue", ProInfoPillTone.Info, "May 20", "$790"),
        PlanExpenseUi(
            id = "e3",
            title = "Street food",
            categoryId = "food",
            pill = "No rate",
            pillTone = ProInfoPillTone.Warning,
            meta = "May 14",
            amount = "฿1,000",
            secondAmount = "Not counted",
        ),
    )

val previewSummaries =
    listOf(
        PlanSummaryUi.Ring(
            "Left to spend",
            "$360",
            82,
            EventBudgetTone.OnTrack,
            "$1,640 spent of $2,000",
            "2 of 3 must-haves bought",
        ),
        PlanSummaryUi.Ring(
            "Over by",
            "$120",
            106,
            EventBudgetTone.OverBudget,
            "$2,120 spent of $2,000",
            "New expenses add to the overspend.",
            "Raise limit",
        ),
        PlanSummaryUi.Pace(
            "You can spend",
            "$95",
            "a day for 13 days",
            "On pace",
            false,
            0.38f,
            "$760 spent of $2,000",
            "$1,240 left",
        ),
        PlanSummaryUi.Plain("Spent in 3 days", "$760", "$240 a day on average", canSetBudget = true),
        PlanSummaryUi.Final(
            "$20 under",
            false,
            "$380 spent of $400",
            listOf(PlanTileUi("Expenses", "4"), PlanTileUi("Biggest", "$220"), PlanTileUi("A day", "$190")),
        ),
    )

val previewDays =
    PlanDaysUi(
        dailyBudget = "Daily budget $133",
        rows =
            listOf(
                PlanDayUi("Today, May 14", "3 expenses", "$240", 1f, true),
                PlanDayUi("May 13", "2 expenses", "$120", 0.9f, false),
                PlanDayUi("May 12", "1 expense", "$60", 0.45f, false),
                PlanDayUi("May 11", "1 expense", "$40", 0.3f, false),
            ),
        before = "$40",
    )

val previewCategories =
    PlanCategoriesUi(
        canEdit = true,
        rows =
            listOf(
                PlanCategoryUi("Stay", "$360 of $900", 0.4f),
                PlanCategoryUi("Food", "$420 of $400", 1f, over = true),
            ),
        notPlanned = "$190",
    )

val previewFunds =
    listOf(
        PlanFundUi("Shared fund, held by you", "$150 left", false, 0.5f, "$300 put in · $150 paid out", false),
        PlanFundUi("Shared fund", "$0 left", false, 0f, "$0 put in · $0 paid out", true),
    )

val previewFriends =
    listOf(
        PlanFriendUi("me", "You", true, "Holds the fund", "$100"),
        PlanFriendUi("su", "Su", false, "Friend", "$100"),
    )

val previewEventPage =
    PlanPageUi(
        id = "p1",
        title = "John’s wedding",
        kind = PlanKind.Event,
        closed = false,
        meta = "Event · Jun 4 – Jun 6",
        summary = previewSummaries[0],
        items = previewEventItems,
        expenses = previewExpenses.take(2),
    )

val previewTripPage =
    PlanPageUi(
        id = "p2",
        title = "Chiang Mai",
        kind = PlanKind.Trip,
        closed = false,
        meta = "Trip · day 3 of 15",
        summary = previewSummaries[2],
        notCounted = "1 expense not counted",
        days = previewDays,
        categories = previewCategories,
        expenses = previewExpenses,
    )

val previewGroupPage =
    PlanPageUi(
        id = "p3",
        title = "Beach weekend",
        kind = PlanKind.Group,
        closed = false,
        meta = "Group cost · Jun 6 – Jun 8",
        summary = previewSummaries[0],
        fund = previewFunds[0],
        friends = previewFriends,
        expenses = previewExpenses.take(2),
    )

val previewClosedPage =
    previewEventPage.copy(
        title = "Birthday party",
        closed = true,
        meta = "Event · Apr 27 – Apr 28",
        summary = previewSummaries[4],
    )

val previewFundHistory =
    FundHistoryUi(
        left = "$150",
        short = false,
        totals = "$300 put in · $150 paid out",
        empty = false,
        rows =
            listOf(
                FundRowUi.Paid(
                    PlanExpenseUi(
                        "e9",
                        "Seafood dinner",
                        "food",
                        null,
                        ProInfoPillTone.Info,
                        "Paid from the fund · Jun 7",
                        "-$150",
                    ),
                ),
                FundRowUi.PutIn("f1", "Su", "Jun 5", "$100"),
                FundRowUi.PutIn("f2", "Min", "Jun 5", "$100"),
            ),
    )
