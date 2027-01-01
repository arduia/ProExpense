package com.arduia.expense.feature.sharedcost.ui.preview

import com.arduia.expense.feature.sharedcost.SharedCostSplitLogic
import com.arduia.expense.feature.sharedcost.SharedSplitMode
import com.arduia.expense.ui.design.FriendOption

data class SharedCostParticipantUi(
    val name: String,
    val shareLabel: String,
    val friend: FriendOption? = null,
    /** False while the person still has a "Person N" name. */
    val named: Boolean = true,
    /** A friend, or somebody who can be added; null shows neither icon (REQ-SHC-3 R2). */
    val isFriend: Boolean? = null,
    /** Their share of a saved split. */
    val shareId: String? = null,
)

data class SharedCostUiState(
    val rawTotal: String = "",
    val note: String = "",
    val peopleCount: Int = 2,
    val mode: SharedSplitMode = SharedSplitMode.Equal,
    val participants: List<SharedCostParticipantUi> = emptyList(),
    val shareRaws: List<String> = emptyList(),
    val recordAsTransaction: Boolean = false,
    val isArchived: Boolean = false,
    val payerIndex: Int = 0,
    val settledIndices: Set<Int> = emptySet(),
    val eventId: String? = null,
    val recordedAtEpochMillis: Long? = null,
    /** While one person is being added nobody else can be. */
    val canAddFriend: Boolean = true,
)

/** Who paid the bill and who has paid back — the People ledger's inputs (R12). */
data class SplitPeopleUi(
    val payerIndex: Int = 0,
    val settledIndices: Set<Int> = emptySet(),
    val eventId: String? = null,
    val friendIndices: Set<Int> = emptySet(),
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

val previewSplitFriends =
    listOf(
        FriendOption("ben", "Ben", "B", avatarIndex = 0),
        FriendOption("carlos", "Carlos", "C"),
        FriendOption("dee", "Dee", "D", avatarIndex = 5),
        FriendOption("mia", "Mia", "M", avatarIndex = 9),
        FriendOption("nilar", "Nilar", "N"),
        FriendOption("koko", "Ko Ko", "K"),
        FriendOption("zed", "Zed", "Z"),
    )

/** People with [names] and [shares]; a name found in [previewSplitFriends] gets that friend's picture. */
fun previewSplitPeople(
    names: List<String>,
    shares: List<String>,
    saved: Boolean = false,
): List<SharedCostParticipantUi> =
    names.mapIndexed { index, name ->
        val friend = previewSplitFriends.firstOrNull { it.name == name }
        val named = !name.startsWith("Person ")
        SharedCostParticipantUi(
            name = name,
            shareLabel = SharedCostSplitLogic.formatShareRaw(shares[index]),
            friend = friend,
            named = named,
            isFriend = (friend != null).takeIf { index > 0 && (named || saved) },
        )
    }

fun previewSplitState(
    rawTotal: String = "120",
    names: List<String> = listOf("You", "Ben", "Carlos", "Dee"),
    mode: SharedSplitMode = SharedSplitMode.Equal,
    shares: List<String> = SharedCostSplitLogic.evenShareRaws(names.size, rawTotal),
    note: String = "Dinner at Nobu",
    saved: Boolean = false,
): SharedCostUiState =
    SharedCostUiState(
        rawTotal = rawTotal,
        note = note,
        peopleCount = names.size,
        mode = mode,
        participants = previewSplitPeople(names, shares, saved),
        shareRaws = shares,
    )

val previewSplitUnnamed = previewSplitState(names = SharedCostSplitLogic.defaultNames(4))

/** Ben is a friend, Mira is not, Person 4 has no name yet. */
val previewSplitMixed = previewSplitState(names = listOf("You", "Ben", "Mira", "Person 4"))

val previewSplitMixedSaved = previewSplitState(names = listOf("You", "Ben", "Mira", "Person 4"), saved = true)

val previewSplitLongest =
    previewSplitState(
        rawTotal = "999999999.99",
        names = listOf("You", "Ben", "Wolfeschlegelsteinhausenbergerdorff", "Person 4"),
    )

val previewSplitCustom =
    previewSplitState(mode = SharedSplitMode.Custom, shares = listOf("45", "25", "25", "25"))

val previewSplitCustomOff =
    previewSplitState(mode = SharedSplitMode.Custom, shares = listOf("45", "25", "25", "15"))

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

val previewArchivedSummary = previewSplitState(note = "Ski weekend").copy(isArchived = true)
