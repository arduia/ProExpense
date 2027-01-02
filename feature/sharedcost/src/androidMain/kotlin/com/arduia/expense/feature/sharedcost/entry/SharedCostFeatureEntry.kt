package com.arduia.expense.feature.sharedcost.entry

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.arduia.expense.data.ConnectRepository
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.SameName
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SplitStrategy
import com.arduia.expense.domain.UnnamedPerson
import com.arduia.expense.feature.sharedcost.ArchiveSharedCostUseCase
import com.arduia.expense.feature.sharedcost.CreateSharedCostUseCase
import com.arduia.expense.feature.sharedcost.DeleteSharedCostUseCase
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.SaveSharedCostInput
import com.arduia.expense.feature.sharedcost.SharedSplitMode
import com.arduia.expense.feature.sharedcost.SplitListTitle
import com.arduia.expense.feature.sharedcost.SplitMode
import com.arduia.expense.feature.sharedcost.UnarchiveSharedCostUseCase
import com.arduia.expense.feature.sharedcost.UpdateSharedCostUseCase
import com.arduia.expense.feature.sharedcost.ui.NewFriendRequest
import com.arduia.expense.feature.sharedcost.ui.SharedCostsFlow
import com.arduia.expense.feature.sharedcost.ui.preview.EventOptionUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostHistoryItemUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostParticipantUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostUiState
import com.arduia.expense.feature.sharedcost.ui.toOption
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProAvatarFace
import com.arduia.expense.ui.design.connectedOnLabel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.util.Locale

interface SharedCostFeatureEntry {
    @Composable
    fun SharedCostsOverlay(
        onDismiss: () -> Unit,
        modifier: Modifier = Modifier,
        homeCurrencySymbol: String = "$",
        homeCurrencyCode: String = "USD",
        initialViewingId: String? = null,
        deepLinkBackLabel: String? = null,
        onDeepLinkBack: (() -> Unit)? = null,
        startAtNewSplit: Boolean = false,
        // Caller (ExpenseApp) already has this from its own long-lived observeAll() collection —
        // seeds this composable's own collector so a Journal/Home deep link into a split that's
        // already loaded skips the Loading placeholder entirely instead of re-waiting on a fresh
        // Flow emission it already has the answer to.
        preloadedSharedCosts: List<SharedCost> = emptyList(),
        eventOptions: List<EventOptionUi> = emptyList(),
        newFriendForm: @Composable (NewFriendRequest) -> Unit = {},
    )
}

internal class SharedCostFeatureEntryImpl : SharedCostFeatureEntry {
    @Composable
    override fun SharedCostsOverlay(
        onDismiss: () -> Unit,
        modifier: Modifier,
        homeCurrencySymbol: String,
        homeCurrencyCode: String,
        initialViewingId: String?,
        deepLinkBackLabel: String?,
        onDeepLinkBack: (() -> Unit)?,
        startAtNewSplit: Boolean,
        preloadedSharedCosts: List<SharedCost>,
        eventOptions: List<EventOptionUi>,
        newFriendForm: @Composable (NewFriendRequest) -> Unit,
    ) {
        val scope = rememberCoroutineScope()
        val sharedCostRepository: SharedCostRepository = koinInject()
        val friendRepository: FriendRepository = koinInject()
        // Null until the first emission, so the split never claims there are no friends while they load.
        val friends by
            remember(friendRepository) { friendRepository.observeAll().map<List<Friend>, List<Friend>?> { it } }
                .collectAsState(initial = null)
        val connectRepository: ConnectRepository = koinInject()
        val links by remember(connectRepository) { connectRepository.observe() }.collectAsState(initial = emptyList())
        val resources = LocalContext.current.resources
        val sameNameCaptions =
            SameName.connectedDays(friends.orEmpty(), links).mapValues { connectedOnLabel(resources, it.value) }
        val createSharedCost: CreateSharedCostUseCase = koinInject()
        val updateSharedCost: UpdateSharedCostUseCase = koinInject()
        val deleteSharedCost: DeleteSharedCostUseCase = koinInject()
        val archiveSharedCost: ArchiveSharedCostUseCase = koinInject()
        val unarchiveSharedCost: UnarchiveSharedCostUseCase = koinInject()
        val variesLabel = stringResource(R.string.shared_per_person_varies)

        // null (not emptyList()) until the first Flow emission arrives, so the history list
        // doesn't flash "No splits yet" before real data has had a chance to load. Seeded from
        // preloadedSharedCosts when the caller already has it — this composable's own
        // observeAll() still takes over on the very next emission, so it stays live either way.
        val sharedCostsOrNull by
            sharedCostRepository
                .observeAllIncludingArchived()
                .collectAsState(initial = preloadedSharedCosts.ifEmpty { null })
        // The rows show who is in a split, so they wait for the friends too.
        val isLoading = sharedCostsOrNull == null || friends == null
        val sharedCosts = sharedCostsOrNull.orEmpty()

        // One stream feeds both lists, so archive/restore moves a split between them in a single
        // emission — it is never in neither list and "empty" never flashes (TD-SHC-1, D1).
        val (archivedCosts, activeCosts) = sharedCosts.partition { it.isArchived }
        val friendsByKey = friends.orEmpty().associateBy { it.key }
        val history =
            activeCosts
                .sortedByDescending { it.recordedAtEpochMillis }
                .map { it.toHistoryItemUi(homeCurrencySymbol, variesLabel, friendsByKey) }
        val archivedHistory =
            archivedCosts
                .sortedByDescending { it.recordedAtEpochMillis }
                .map { it.toHistoryItemUi(homeCurrencySymbol, variesLabel, friendsByKey) }
        val sharedCostDetails = sharedCosts.associate { it.id.value to it.toUiState(homeCurrencySymbol) }

        SharedCostsFlow(
            onDismiss = onDismiss,
            friends = friends,
            recentFriendKeys =
                sharedCosts
                    .sortedByDescending { it.recordedAtEpochMillis }
                    .flatMap { cost -> cost.participants.drop(1).map { it.personKey } }
                    .distinct(),
            sameNameCaptions = sameNameCaptions,
            history = history,
            archivedHistory = archivedHistory,
            isLoading = isLoading,
            sharedCostDetails = sharedCostDetails,
            onSaveSplit = { title, rawTotal, mode, names, customShareRaws, recordAsTransaction, people ->
                scope.launch {
                    createSharedCost(
                        SaveSharedCostInput(
                            title,
                            rawTotal,
                            mode.toSplitMode(),
                            names,
                            customShareRaws,
                            recordAsTransaction,
                            payerIndex = people.payerIndex,
                            settledIndices = people.settledIndices,
                            eventId = people.eventId,
                            friendIndices = people.friendIndices,
                        ),
                        currencyCode = homeCurrencyCode,
                    )
                }
            },
            onUpdateSplit = onUpdateSplit@{ id, title, rawTotal, mode, names, shareRaws, recordAsTransaction, people ->
                val existing = sharedCosts.find { it.id.value == id } ?: return@onUpdateSplit
                scope.launch {
                    updateSharedCost(
                        existing,
                        SaveSharedCostInput(
                            title,
                            rawTotal,
                            mode.toSplitMode(),
                            names,
                            shareRaws,
                            recordAsTransaction,
                            payerIndex = people.payerIndex,
                            settledIndices = people.settledIndices,
                            eventId = people.eventId,
                            friendIndices = people.friendIndices,
                        ),
                        currencyCode = homeCurrencyCode,
                    )
                }
            },
            eventOptions = eventOptions,
            newFriendForm = newFriendForm,
            onDeleteSplit = { id ->
                scope.launch { deleteSharedCost(id) }
            },
            onArchiveSplit = { id ->
                scope.launch { archiveSharedCost(id) }
            },
            onUnarchiveSplit = { id ->
                scope.launch { unarchiveSharedCost(id) }
            },
            savedToastMessage = stringResource(R.string.shared_split_saved_toast),
            modifier = modifier,
            homeCurrencySymbol = homeCurrencySymbol,
            homeCurrencyCode = homeCurrencyCode,
            initialViewingId = initialViewingId,
            deepLinkBackLabel = deepLinkBackLabel,
            onDeepLinkBack = onDeepLinkBack,
            startAtNewSplit = startAtNewSplit,
        )
    }
}

object SharedCostFeatureUi : SharedCostFeatureEntry by SharedCostFeatureEntryImpl()

private fun SharedSplitMode.toSplitMode(): SplitMode =
    when (this) {
        SharedSplitMode.Equal -> SplitMode.EQUAL
        SharedSplitMode.Custom -> SplitMode.CUSTOM
    }

private fun Participant.toFace(friends: Map<String, Friend>): ProAvatarFace {
    val friend = if (isFriend) friends[personKey]?.toOption() else null
    return when {
        friend != null ->
            ProAvatarFace(friend.name, friend.initial, friend.avatarIndex, friend.id.takeIf { friend.hasPhoto })
        UnnamedPerson.matches(name) -> ProAvatarFace(name, name.filter(Char::isDigit), muted = true)
        else -> ProAvatarFace(name, name.trim().take(1).uppercase())
    }
}

@Composable
private fun SharedCost.toHistoryItemUi(
    currencySymbol: String,
    variesLabel: String,
    friends: Map<String, Friend>,
): SharedCostHistoryItemUi {
    val shares = shares()
    val perPersonLabel =
        when (splitStrategy) {
            is SplitStrategy.EqualSplit ->
                AmountInput.formatMoney(
                    shares.values.minOf { it.amount.valueInCents },
                    currencySymbol,
                )
            is SplitStrategy.CustomSplit -> variesLabel
        }
    val others = participants.drop(1)
    val called = SplitListTitle.of(title, others.map { it.name })
    return SharedCostHistoryItemUi(
        id = id.value,
        title =
            when (called) {
                is SplitListTitle.Named -> called.text
                is SplitListTitle.People -> called.names.joinToString()
                is SplitListTitle.Others ->
                    pluralStringResource(R.plurals.shared_you_and_others, called.count, called.count)
            },
        peopleCount = participants.size,
        perPersonLabel = perPersonLabel,
        dateLabel = PlatformDateFormatter.shortDateLabel(recordedAtEpochMillis),
        totalLabel = AmountInput.formatMoney(total.amount.valueInCents, currencySymbol),
        more = (called as? SplitListTitle.People)?.more ?: 0,
        isNamed = called is SplitListTitle.Named,
        faces = others.map { it.toFace(friends) },
    )
}

private fun SharedCost.toUiState(currencySymbol: String): SharedCostUiState {
    val shares = shares()
    return SharedCostUiState(
        rawTotal = String.format(Locale.US, "%.2f", total.amount.valueInCents / 100.0),
        note = title,
        peopleCount = participants.size,
        mode = if (splitStrategy is SplitStrategy.CustomSplit) SharedSplitMode.Custom else SharedSplitMode.Equal,
        participants =
            participants.map { participant ->
                SharedCostParticipantUi(
                    name = participant.name,
                    tag = PersonKey.tagged(participant.name, participant.personKey),
                    shareLabel =
                        AmountInput.formatMoney(shares[participant.id]?.amount?.valueInCents ?: 0L, currencySymbol),
                    isFriend = participant.isFriend,
                    shareId = participant.id.value,
                )
            },
        shareRaws =
            participants.map { participant ->
                String.format(Locale.US, "%.2f", (shares[participant.id]?.amount?.valueInCents ?: 0L) / 100.0)
            },
        recordAsTransaction = recordAsTransaction,
        isArchived = isArchived,
        payerIndex = payerId?.let { id -> participants.indexOfFirst { it.id == id } }?.takeIf { it >= 0 } ?: 0,
        settledIndices =
            participants
                .withIndex()
                .filter { it.value.id in settledParticipantIds }
                .map { it.index }
                .toSet(),
        eventId = eventId?.value,
        recordedAtEpochMillis = recordedAtEpochMillis,
    )
}
