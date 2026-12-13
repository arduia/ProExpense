package com.arduia.expense.feature.sharedcost.ui.preview

import com.arduia.expense.feature.sharedcost.SharedCostSplitLogic
import com.arduia.expense.feature.sharedcost.SharedSplitMode

data class SharedCostParticipantUi(
    val name: String,
    val shareLabel: String,
)

data class SharedCostUiState(
    val rawTotal: String = "",
    val note: String = "",
    val peopleCount: Int = 2,
    val mode: SharedSplitMode = SharedSplitMode.Equal,
    val participants: List<SharedCostParticipantUi> = emptyList(),
    val showZeroValidation: Boolean = false,
    val shareRaws: List<String> = emptyList(),
    val amountConfirmed: Boolean = false,
    val recordAsTransaction: Boolean = false,
    val isArchived: Boolean = false,
    val payerIndex: Int = 0,
    val settledIndices: Set<Int> = emptySet(),
    val eventId: String? = null,
)

/** Who paid the bill and who has paid back — the People ledger's inputs (R12). */
data class SplitPeopleUi(
    val payerIndex: Int = 0,
    val settledIndices: Set<Int> = emptySet(),
    val eventId: String? = null,
)

/** An open event a split can be logged to (REQ-PRD-2 R7); [meta] is "dates · spent". */
data class EventOptionUi(
    val id: String,
    val name: String,
    val meta: String,
)

data class SharedCostHistoryItemUi(
    val id: String,
    val title: String,
    val peopleCount: Int,
    val perPersonLabel: String,
    val dateLabel: String,
    val totalLabel: String,
)

private fun buildParticipants(
    rawTotal: String,
    peopleCount: Int,
    names: List<String>,
): List<SharedCostParticipantUi> =
    names.mapIndexed { index, name ->
        SharedCostParticipantUi(
            name = name,
            shareLabel =
                SharedCostSplitLogic.formatCents(
                    SharedCostSplitLogic.shareCents(rawTotal, peopleCount, index),
                ),
        )
    }

val previewSharedInputEqual =
    SharedCostUiState(
        rawTotal = "120",
        note = "Dinner at Nobu",
        peopleCount = 4,
        mode = SharedSplitMode.Equal,
        participants =
            buildParticipants(
                rawTotal = "120",
                peopleCount = 4,
                names = SharedCostSplitLogic.previewNames(4),
            ),
    )

val previewSharedSummary =
    SharedCostUiState(
        rawTotal = "240",
        note = "Dinner at Nobu",
        peopleCount = 4,
        mode = SharedSplitMode.Equal,
        participants =
            listOf(
                SharedCostParticipantUi("Aiko", "$60"),
                SharedCostParticipantUi("Kenji", "$60"),
                SharedCostParticipantUi("Sora", "$60"),
                SharedCostParticipantUi("You", "$60"),
            ),
        shareRaws = listOf("60", "60", "60", "60"),
    )

val previewSharedSummaryCustom =
    SharedCostUiState(
        rawTotal = "240",
        note = "Dinner at Nobu",
        peopleCount = 4,
        mode = SharedSplitMode.Custom,
        participants =
            listOf(
                SharedCostParticipantUi("Aiko", "$80"),
                SharedCostParticipantUi("Kenji", "$60"),
                SharedCostParticipantUi("Sora", "$50"),
                SharedCostParticipantUi("You", "$50"),
            ),
        shareRaws = listOf("80", "60", "50", "50"),
    )

val previewSharedInputConfirmed =
    SharedCostUiState(
        rawTotal = "120",
        note = "Dinner at Nobu",
        peopleCount = 4,
        mode = SharedSplitMode.Equal,
        participants =
            buildParticipants(
                rawTotal = "120",
                peopleCount = 4,
                names = SharedCostSplitLogic.previewNames(4),
            ),
        amountConfirmed = true,
    )

val previewSharedZeroValidation =
    SharedCostUiState(
        rawTotal = "0",
        showZeroValidation = true,
    )

val previewSharedCustomLimits =
    SharedCostUiState(
        rawTotal = "240",
        peopleCount = 20,
        mode = SharedSplitMode.Custom,
        participants =
            listOf(
                SharedCostParticipantUi("Person 1", "$80"),
                SharedCostParticipantUi("Person 2", "$60"),
                SharedCostParticipantUi("Person 3", "$100"),
            ),
        shareRaws = listOf("80", "60", "100"),
    )

val previewSharedEditPersonEqual =
    listOf(
        SharedCostParticipantUi("Aiko", "$30.00"),
        SharedCostParticipantUi("Ben", "$30.00"),
        SharedCostParticipantUi("Carlos", "$30.00"),
        SharedCostParticipantUi("Dee", "$30.00"),
    )

val previewSharedEditPersonCustom =
    listOf(
        SharedCostParticipantUi("Aiko", "$30"),
        SharedCostParticipantUi("Ben", "$25"),
        SharedCostParticipantUi("Carlos", "$40"),
        SharedCostParticipantUi("Dee", "$25"),
    )

val previewSharedHistoryItems =
    listOf(
        SharedCostHistoryItemUi(
            id = "1",
            title = "Dinner at Nobu",
            peopleCount = 4,
            perPersonLabel = "$60",
            dateLabel = "May 24",
            totalLabel = "$240",
        ),
        SharedCostHistoryItemUi(
            id = "2",
            title = "Airbnb · Bali",
            peopleCount = 3,
            perPersonLabel = "$400",
            dateLabel = "May 20",
            totalLabel = "$1,200",
        ),
        SharedCostHistoryItemUi(
            id = "3",
            title = "Taxi to airport",
            peopleCount = 2,
            perPersonLabel = "$18",
            dateLabel = "May 18",
            totalLabel = "$36",
        ),
    )

val previewArchivedHistoryItems =
    listOf(
        SharedCostHistoryItemUi(
            id = "a1",
            title = "Ski weekend",
            peopleCount = 5,
            perPersonLabel = "$90",
            dateLabel = "Mar 02",
            totalLabel = "$450",
        ),
        SharedCostHistoryItemUi(
            id = "a2",
            title = "Concert tickets",
            peopleCount = 2,
            perPersonLabel = "$64",
            dateLabel = "Feb 11",
            totalLabel = "$128",
        ),
    )

val previewArchivedSummary = previewSharedSummary.copy(note = "Ski weekend", isArchived = true)
