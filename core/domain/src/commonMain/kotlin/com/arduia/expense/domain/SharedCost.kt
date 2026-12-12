package com.arduia.expense.domain

data class SharedCost(
    val id: SharedCostId,
    val title: String,
    val total: Money,
    val participants: List<Participant>,
    val splitStrategy: SplitStrategy,
    val recordedAtEpochMillis: Long,
    val isArchived: Boolean = false,
    // Off by default (US-SHC-4) — a split is reference data for the group, not automatically the
    // user's own spending; opting in links it to a FinanceRecord the same way Debt's
    // "record as transaction" toggle does.
    val recordAsTransaction: Boolean = false,
    // Null means the user (participant #1) paid; otherwise the participant who fronted the money (R12).
    val payerId: ParticipantId? = null,
    // Participants who have paid their share back to the payer (R12).
    val settledParticipantIds: Set<ParticipantId> = emptySet(),
    val eventId: EventId? = null,
) {
    init {
        require(title.isNotBlank()) { "SharedCost title must not be blank" }
        require(participants.isNotEmpty()) { "SharedCost must have at least one participant" }
        require(participants.map { it.id }.toSet().size == participants.size) {
            "SharedCost participants must have unique ids"
        }
        val ids = participants.map { it.id }.toSet()
        require(payerId == null || payerId in ids) { "SharedCost payer must be a participant" }
        require(ids.containsAll(settledParticipantIds)) { "SharedCost settled ids must be participants" }
        SplitStrategy.resolve(splitStrategy, participants, total)
    }

    fun shares(): Map<ParticipantId, Money> = SplitStrategy.resolve(splitStrategy, participants, total)
}
