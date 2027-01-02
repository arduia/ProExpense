package com.arduia.expense.feature.sharedcost.ui

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.feature.sharedcost.SharedCostFriendSlots
import com.arduia.expense.feature.sharedcost.SharedCostSplitLogic
import com.arduia.expense.feature.sharedcost.SharedSplitMode
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostParticipantUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostUiState
import com.arduia.expense.ui.design.FriendOption

/** The words a person without a name gets, in the user's language. */
internal data class DefaultNames(
    val template: String,
    val firstPerson: String,
)

/** The split being made, edited or viewed. The total and count typed on the total step live beside it. */
internal data class SharedCostDraft(
    val rawTotal: String = "",
    val note: String = "",
    val peopleCount: Int = SharedCostSplitLogic.MIN_PEOPLE,
    val mode: SharedSplitMode = SharedSplitMode.Equal,
    // Friends are held as their tag, so two of one name stay apart.
    // Empty until withPeople() fills it: a default here would freeze the names in English.
    val names: List<String> = emptyList(),
    val customShareRaws: List<String> = emptyList(),
    // Off by default (US-SHC-4): a split counts toward the user's spend only when they opt in.
    val recordAsTransaction: Boolean = false,
    val payerIndex: Int = 0,
    val settledIndices: Set<Int> = emptySet(),
    val eventId: String? = null,
) {
    fun toUiState(
        currencySymbol: String,
        defaults: DefaultNames,
        friendNamed: (String) -> FriendOption?,
    ): SharedCostUiState {
        val participants =
            SharedCostSplitLogic
                .buildParticipants(
                    rawTotal = rawTotal,
                    peopleCount = peopleCount,
                    mode = mode,
                    names = SharedCostSplitLogic.resolveNames(names, peopleCount, defaults.template, defaults.firstPerson),
                    customShareRaws = customShareRaws,
                    currencySymbol = currencySymbol,
                    nameTemplate = defaults.template,
                ).mapIndexed { index, (tag, share) ->
                    SharedCostParticipantUi(
                        name = PersonKey.nameIn(tag),
                        tag = tag,
                        shareLabel = share,
                        friend = if (index == 0) null else friendNamed(tag),
                        named = !SharedCostFriendSlots.isUnnamed(tag, index, defaults.template),
                    )
                }
        return SharedCostUiState(
            rawTotal = rawTotal,
            note = note,
            peopleCount = peopleCount,
            mode = mode,
            participants = participants,
            shareRaws = customShareRaws,
            recordAsTransaction = recordAsTransaction,
            payerIndex = payerIndex,
            settledIndices = settledIndices,
            eventId = eventId,
        )
    }

    /** Keeps the shares set by hand; only fills in what is missing. */
    fun withPeople(defaults: DefaultNames): SharedCostDraft =
        copy(
            names = SharedCostSplitLogic.syncNames(names, peopleCount, defaults.template, defaults.firstPerson),
            customShareRaws = SharedCostSplitLogic.syncCustomShares(customShareRaws, peopleCount, rawTotal),
        )

    /** Another total or count splits evenly again, and nobody who left stays payer or paid back. */
    fun splitAgain(
        defaults: DefaultNames,
        rawTotal: String = this.rawTotal,
        peopleCount: Int = this.peopleCount,
    ): SharedCostDraft {
        val payer = SharedCostSplitLogic.clampPayer(payerIndex, peopleCount)
        return copy(
            rawTotal = rawTotal,
            peopleCount = peopleCount,
            names = SharedCostSplitLogic.syncNames(names, peopleCount, defaults.template, defaults.firstPerson),
            customShareRaws = SharedCostSplitLogic.evenShareRaws(peopleCount, rawTotal),
            payerIndex = payer,
            settledIndices = SharedCostSplitLogic.clampSettled(settledIndices, payer, peopleCount),
        )
    }

    /** Next on the total step: shares set by hand survive only when neither figure changed. */
    fun withEntry(
        rawTotal: String,
        peopleCount: Int,
        defaults: DefaultNames,
    ): SharedCostDraft {
        val sameTotal = SharedCostSplitLogic.totalCents(rawTotal) == SharedCostSplitLogic.totalCents(this.rawTotal)
        return if (sameTotal && peopleCount == names.size) {
            withPeople(defaults)
        } else {
            splitAgain(defaults, rawTotal, peopleCount)
        }
    }

    fun withFriends(
        ticked: List<String>,
        unticked: Set<String>,
        defaults: DefaultNames,
    ): SharedCostDraft {
        val current = withPeople(defaults)
        val slots = SharedCostFriendSlots.apply(current.names, ticked, unticked, defaults.template)
        val payer = if (payerIndex in slots.cleared) 0 else payerIndex
        val next =
            current.copy(
                names = slots.names,
                payerIndex = payer,
                settledIndices = settledIndices - slots.cleared - payer,
            )
        return if (slots.names.size == peopleCount) next else next.splitAgain(defaults, peopleCount = slots.names.size)
    }

    fun withName(
        index: Int,
        name: String,
        defaults: DefaultNames,
    ): SharedCostDraft {
        val current = withPeople(defaults)
        return current.copy(names = current.names.mapIndexed { i, old -> if (i == index) name else old })
    }

    fun withShare(
        index: Int,
        transform: (String) -> String,
        defaults: DefaultNames,
    ): SharedCostDraft {
        val current = withPeople(defaults)
        return current.copy(
            customShareRaws = current.customShareRaws.mapIndexed { i, old -> if (i == index) transform(old) else old },
        )
    }

    fun withPayer(index: Int): SharedCostDraft = copy(payerIndex = index, settledIndices = settledIndices - index)

    fun withSettledToggled(index: Int): SharedCostDraft =
        copy(settledIndices = if (index in settledIndices) settledIndices - index else settledIndices + index)
}

internal fun SharedCostDraft.toFriendsResult(
    currencySymbol: String,
    defaults: DefaultNames,
): FriendsResultUi =
    FriendsResultUi(
        peopleCount = peopleCount,
        each =
            if (mode == SharedSplitMode.Equal) {
                val cents = SharedCostSplitLogic.shareCents(rawTotal, peopleCount, peopleCount - 1)
                SharedCostSplitLogic.formatCents(cents, currencySymbol)
            } else {
                null
            },
        canAddMore = SharedCostFriendSlots.canAdd(names, defaults.template),
    )

/** Bundle-safe, so the split in progress survives the process being killed (US-SHC-2). */
internal val SharedCostDraftSaver: Saver<SharedCostDraft, Any> =
    listSaver(
        save = { draft ->
            listOf(
                draft.rawTotal,
                draft.note,
                draft.peopleCount,
                draft.mode.name,
                draft.recordAsTransaction,
                draft.payerIndex,
                draft.eventId.orEmpty(),
                ArrayList(draft.names),
                ArrayList(draft.customShareRaws),
                ArrayList(draft.settledIndices),
            )
        },
        restore = { saved ->
            @Suppress("UNCHECKED_CAST")
            SharedCostDraft(
                rawTotal = saved[0] as String,
                note = saved[1] as String,
                peopleCount = saved[2] as Int,
                mode = SharedSplitMode.valueOf(saved[3] as String),
                recordAsTransaction = saved[4] as Boolean,
                payerIndex = saved[5] as Int,
                eventId = (saved[6] as String).ifEmpty { null },
                names = saved[7] as List<String>,
                customShareRaws = saved[8] as List<String>,
                settledIndices = (saved[9] as List<Int>).toSet(),
            )
        },
    )

/**
 * A new split that opens on its details, for previews and tests: [rawTotal] as typed,
 * [peopleCount] within 2–20 (US-SHC-3).
 */
data class SplitPrefill(
    val rawTotal: String,
    val peopleCount: Int,
    val note: String,
)

internal fun SplitPrefill.toDraft(defaults: DefaultNames): SharedCostDraft =
    SharedCostDraft(rawTotal = rawTotal, note = note, peopleCount = peopleCount).withPeople(defaults)

internal fun SharedCostUiState.toDraft(defaults: DefaultNames): SharedCostDraft =
    SharedCostDraft(
        // Stored totals arrive as "120.00"; without the empty fraction the keypad can type on from "120".
        rawTotal = rawTotal.removeSuffix(".00"),
        note = note,
        peopleCount = peopleCount,
        mode = mode,
        // The user has no stored name; every phone shows its own word for them.
        names = listOf(defaults.firstPerson) + participants.drop(1).map { it.tag },
        customShareRaws = shareRaws.map { it.removeSuffix(".00") },
        recordAsTransaction = recordAsTransaction,
        payerIndex = payerIndex,
        settledIndices = settledIndices,
        eventId = eventId,
    ).withPeople(defaults)
