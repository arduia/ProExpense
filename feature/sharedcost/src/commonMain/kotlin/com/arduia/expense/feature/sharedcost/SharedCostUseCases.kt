package com.arduia.expense.feature.sharedcost

import com.arduia.expense.data.SharedCostInput
import com.arduia.expense.data.SharedCostRepository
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

enum class SplitMode { EQUAL, CUSTOM }

/** Raw, platform-agnostic form values for creating or editing a shared cost split. */
data class SaveSharedCostInput(
    val title: String,
    val rawTotal: String,
    val mode: SplitMode,
    // A friend who shares their name with another one is given as their tag.
    val participantNames: List<String>,
    val customShareRaws: List<String>,
    val recordAsTransaction: Boolean = false,
    // Index into participantNames of who paid; 0 is the user. Out of range means the user paid (R12).
    val payerIndex: Int = 0,
    // Indices of participants who have paid their share back (R12); the payer is never in it.
    val settledIndices: Set<Int> = emptySet(),
    val eventId: String? = null,
    // Indices of participants who are friends; everybody else belongs to this split only (REQ-SHC-3 R1, R7).
    val friendIndices: Set<Int> = emptySet(),
)

private class PeopleFields(
    val payerId: ParticipantId?,
    val settledIds: Set<ParticipantId>,
    val eventId: EventId?,
)

private fun peopleFields(
    input: SaveSharedCostInput,
    participants: List<Participant>,
): PeopleFields {
    val payer = participants.getOrNull(input.payerIndex)?.takeIf { input.payerIndex > 0 }
    val settled =
        input.settledIndices
            .mapNotNull { participants.getOrNull(it) }
            .filter { it.id != payer?.id }
            .map { it.id }
            .toSet()
    return PeopleFields(payer?.id, settled, input.eventId?.takeIf { it.isNotBlank() }?.let { EventId(it) })
}

private fun buildSplitStrategy(
    input: SaveSharedCostInput,
    participants: List<Participant>,
    total: Money,
): SplitStrategy =
    when (input.mode) {
        SplitMode.EQUAL -> SplitStrategy.EqualSplit
        SplitMode.CUSTOM -> {
            // Shares are stored exactly as entered — they need not sum to the total, which remains
            // the stored source of truth (US-SHC-2/US-SHC-4). Never rebalance a participant's share.
            val shares =
                participants
                    .mapIndexed { index, participant ->
                        val raw = input.customShareRaws.getOrElse(index) { "0" }
                        val cents = (Amount.parseOrNull(raw) ?: Amount(0L)).valueInCents.coerceAtLeast(0)
                        participant.id to Money(Amount(cents), total.currency)
                    }.toMap()
            SplitStrategy.CustomSplit(shares)
        }
    }

// Edits keep the id at each position so the payer and settled people recorded against it stay valid.
private fun buildParticipants(
    input: SaveSharedCostInput,
    nowEpochMillis: Long,
    existing: List<Participant> = emptyList(),
): List<Participant> =
    input.participantNames.mapIndexed { index, tag ->
        val name = PersonKey.nameIn(tag)
        val before = existing.getOrNull(index)
        val id = before?.id ?: ParticipantId(name.trim().lowercase() + "-" + index + "-" + nowEpochMillis)
        val isFriend = index in input.friendIndices
        // A friend is found by name; a friend's own record must not be renamed by another name typed here.
        Participant(
            id,
            name,
            personId = before?.personId?.takeIf { !isFriend && !before.isFriend },
            isFriend = isFriend,
            separateKey = PersonKey.separateIn(tag).takeIf { isFriend },
        )
    }

/** Validates and creates a new shared-cost split (design plan §SharedCostViewModel). */
class CreateSharedCostUseCase(
    private val sharedCostRepository: SharedCostRepository,
    private val nowEpochMillis: () -> Long,
) {
    suspend operator fun invoke(
        input: SaveSharedCostInput,
        currencyCode: String = "USD",
    ): Boolean {
        val totalAmount = Amount.parseOrNull(input.rawTotal) ?: return false
        val total = Money(totalAmount, CurrencyCode(currencyCode))
        val now = nowEpochMillis()
        val participants = buildParticipants(input, now)
        val splitStrategy = buildSplitStrategy(input, participants, total)
        val people = peopleFields(input, participants)
        sharedCostRepository.create(
            SharedCostInput(
                title = input.title,
                total = total,
                participants = participants,
                splitStrategy = splitStrategy,
                recordedAtEpochMillis = now,
                recordAsTransaction = input.recordAsTransaction,
                payerId = people.payerId,
                settledParticipantIds = people.settledIds,
                eventId = people.eventId,
            ),
        )
        return true
    }
}

/** Validates and applies edits to an existing shared-cost split. */
class UpdateSharedCostUseCase(
    private val sharedCostRepository: SharedCostRepository,
    private val nowEpochMillis: () -> Long,
) {
    suspend operator fun invoke(
        existing: SharedCost,
        input: SaveSharedCostInput,
        currencyCode: String = "USD",
    ): Boolean {
        val totalAmount = Amount.parseOrNull(input.rawTotal) ?: return false
        val total = Money(totalAmount, CurrencyCode(currencyCode))
        val participants = buildParticipants(input, nowEpochMillis(), existing.participants)
        val splitStrategy = buildSplitStrategy(input, participants, total)
        val people = peopleFields(input, participants)
        sharedCostRepository.update(
            existing.copy(
                title = input.title,
                total = total,
                participants = participants,
                splitStrategy = splitStrategy,
                recordAsTransaction = input.recordAsTransaction,
                payerId = people.payerId,
                settledParticipantIds = people.settledIds,
                eventId = people.eventId,
            ),
        )
        return true
    }
}

class DeleteSharedCostUseCase(
    private val sharedCostRepository: SharedCostRepository,
) {
    suspend operator fun invoke(id: String) {
        sharedCostRepository.delete(SharedCostId(id))
    }
}

class ArchiveSharedCostUseCase(
    private val sharedCostRepository: SharedCostRepository,
) {
    suspend operator fun invoke(id: String) {
        sharedCostRepository.archive(SharedCostId(id))
    }
}

class UnarchiveSharedCostUseCase(
    private val sharedCostRepository: SharedCostRepository,
) {
    suspend operator fun invoke(id: String) {
        sharedCostRepository.unarchive(SharedCostId(id))
    }
}
