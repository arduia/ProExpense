package com.arduia.expense.feature.sharedcost.ui.preview

import com.arduia.expense.domain.PersonKey
import com.arduia.expense.feature.sharedcost.SharedCostSplitLogic
import com.arduia.expense.feature.sharedcost.SharedSplitMode
import com.arduia.expense.ui.design.FriendOption
import com.arduia.expense.ui.design.ProAvatarFace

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
    /** The name with the key of the friend it belongs to. */
    val tag: String = name,
) {
    val isOpen: Boolean get() = PersonKey.isOpen(tag)
}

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
    /** With [title] made of names: how many people it leaves out. */
    val more: Int = 0,
    val isNamed: Boolean = true,
    val faces: List<ProAvatarFace> = emptyList(),
) {
    /** What the split is called in a question or a message. */
    val fullTitle: String get() = if (more > 0) "$title +$more" else title
}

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

private val previewFaces =
    (
        previewSplitFriends.map { ProAvatarFace(it.name, it.initial, it.avatarIndex) } +
            listOf(
                ProAvatarFace("Kyi", "K", avatarIndex = 7),
                ProAvatarFace("Aye", "A", avatarIndex = 11),
                ProAvatarFace("Lin", "L", avatarIndex = 16),
                ProAvatarFace("Su", "S", avatarIndex = 3),
                ProAvatarFace("Tom", "T"),
                ProAvatarFace("Uma", "U", avatarIndex = 10),
                ProAvatarFace("Vee", "V", avatarIndex = 22),
                ProAvatarFace("Mira", "M"),
            )
    ).associateBy { it.name }

private fun previewFacesOf(vararg names: String) =
    names.map { previewFaces[it] ?: ProAvatarFace(it, it.filter(Char::isDigit), muted = true) }

private fun previewSplit(
    id: String,
    title: String,
    figures: List<String>,
    faces: List<ProAvatarFace>,
): SharedCostHistoryItemUi {
    val (each, date, total) = figures
    return SharedCostHistoryItemUi(id, title, faces.size + 1, each, date, total, faces = faces)
}

val previewSharedHistoryItems =
    listOf(
        previewSplit("1", "Dinner at Nobu", listOf("$60", "May 24", "$240"), previewFacesOf("Ben", "Mira", "Person 4")),
        previewSplit(
            "2",
            "Ben, Dee, Mia",
            listOf("$400", "May 20", "$1,600"),
            previewFacesOf("Ben", "Dee", "Mia"),
        ).copy(isNamed = false),
        previewSplit("3", "Taxi to airport", listOf("$18", "May 18", "$36"), previewFacesOf("Kyi")),
        previewSplit(
            "4",
            "You and 3 others",
            listOf("$12", "May 12", "$48"),
            previewFacesOf("Person 2", "Person 3", "Person 4"),
        ).copy(isNamed = false),
        previewSplit(
            "5",
            "Team lunch at the harbour",
            listOf("$25", "May 8", "$200"),
            previewFacesOf("Aye", "Nilar", "Lin", "Su", "Ko Ko", "Ben", "Mia"),
        ),
    )

val previewArchivedHistoryItems =
    listOf(
        previewSplit(
            "a1",
            "Ski weekend",
            listOf("$90", "Mar 2", "$450"),
            previewFacesOf("Su", "Uma", "Tom", "Vee"),
        ),
        previewSplit(
            "a2",
            "Ben, Mira",
            listOf("$30", "Feb 20", "$120"),
            previewFacesOf("Ben", "Mira", "Person 4"),
        ).copy(more = 1, isNamed = false),
        previewSplit("a3", "Concert tickets", listOf("$64", "Feb 11", "$128"), previewFacesOf("Dee")),
    )

val previewArchivedSummary = previewSplitState(note = "Ski weekend").copy(isArchived = true)
