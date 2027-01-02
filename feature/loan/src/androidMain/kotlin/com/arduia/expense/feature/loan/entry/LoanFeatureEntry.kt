package com.arduia.expense.feature.loan.entry

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.SameName
import com.arduia.expense.domain.SimilarName
import com.arduia.expense.feature.loan.AggregateLoansUseCase
import com.arduia.expense.feature.loan.AnswerSamePersonUseCase
import com.arduia.expense.feature.loan.CheckLoanConflictUseCase
import com.arduia.expense.feature.loan.CreateLoanUseCase
import com.arduia.expense.feature.loan.DeleteLoanUseCase
import com.arduia.expense.feature.loan.LoanAggregate
import com.arduia.expense.feature.loan.ObservePeopleUseCase
import com.arduia.expense.feature.loan.PeopleData
import com.arduia.expense.feature.loan.SettleLoanUseCase
import com.arduia.expense.feature.loan.UpdateLoanUseCase
import com.arduia.expense.feature.loan.ui.LoanFlow
import com.arduia.expense.feature.loan.ui.preview.LoanListUiState
import com.arduia.expense.feature.loan.ui.preview.LoanRecordUi
import com.arduia.expense.feature.loan.ui.preview.LoanSide
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.connectedOnLabel
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

interface LoanFeatureEntry {
    @Composable
    fun LoanOverlay(
        onDismiss: () -> Unit,
        modifier: Modifier = Modifier,
        homeCurrencySymbol: String = "$",
        initialSelectedRecordId: String? = null,
        deepLinkBackLabel: String? = null,
        onDeepLinkBack: (() -> Unit)? = null,
        /** Opens on the New record form; closing it unsaved goes back to where it was opened from. */
        startWithAdd: Boolean = false,
    )
}

internal class LoanFeatureEntryImpl : LoanFeatureEntry {
    @Composable
    override fun LoanOverlay(
        onDismiss: () -> Unit,
        modifier: Modifier,
        homeCurrencySymbol: String,
        initialSelectedRecordId: String?,
        deepLinkBackLabel: String?,
        onDeepLinkBack: (() -> Unit)?,
        startWithAdd: Boolean,
    ) {
        val scope = rememberCoroutineScope()
        val loanRepository: LoanRepository = koinInject()
        val aggregateLoans: AggregateLoansUseCase = koinInject()
        val createLoan: CreateLoanUseCase = koinInject()
        val updateLoan: UpdateLoanUseCase = koinInject()
        val deleteLoan: DeleteLoanUseCase = koinInject()
        val settleLoan: SettleLoanUseCase = koinInject()
        val checkLoanConflict: CheckLoanConflictUseCase = koinInject()
        val observePeople: ObservePeopleUseCase = koinInject()
        val resources = LocalContext.current.resources
        val answerSame: AnswerSamePersonUseCase = koinInject()
        val friendRepository: FriendRepository = koinInject()
        val friends by remember(friendRepository) { friendRepository.observeAll() }.collectAsState(initial = emptyList())
        val people by remember(observePeople) { observePeople() }.collectAsState(initial = null)

        // null (not emptyList()) until the first Flow emission arrives, so the summary card
        // doesn't flash "$0 · 0 active" before real data has had a chance to load.
        val loansOrNull by loanRepository.observeAll().collectAsState(initial = null)
        val isLoading = loansOrNull == null
        val loans = loansOrNull.orEmpty()

        val lentState = aggregateLoans(loans, LoanDirection.OWED_TO_ME).toUiState(LoanSide.Lent, homeCurrencySymbol, isLoading)
        val oweState = aggregateLoans(loans, LoanDirection.I_OWE).toUiState(LoanSide.Owe, homeCurrencySymbol, isLoading)

        LoanFlow(
            onDismiss = onDismiss,
            lentState = lentState,
            oweState = oweState,
            friends = friends,
            sameNameCaptions = people?.sameNameCaptions(resources).orEmpty(),
            recentFriendKeys =
                loans
                    .sortedByDescending { it.recordedAtEpochMillis }
                    .map { it.personKey }
                    .distinct(),
            onSaveRecord = { side, person, amountRaw, dueEpochMillis, note, recordAsTransaction ->
                val direction = if (side == LoanSide.Lent) LoanDirection.OWED_TO_ME else LoanDirection.I_OWE
                scope.launch {
                    friendRepository.ensurePerson(person)
                    createLoan(
                        person,
                        amountRaw,
                        direction,
                        dueEpochMillis = dueEpochMillis,
                        note = note,
                        recordAsTransaction = recordAsTransaction,
                    )
                }
            },
            onUpdateRecord = { id, person, amountRaw, dueEpochMillis, note, recordAsTransaction ->
                val loan = loans.firstOrNull { it.id.value == id }
                if (loan != null) {
                    scope.launch {
                        friendRepository.ensurePerson(person)
                        updateLoan(loan, person, amountRaw, dueEpochMillis, note, recordAsTransaction)
                    }
                }
            },
            onDeleteRecord = { id ->
                scope.launch { deleteLoan(id) }
            },
            onSettleRecord = { id ->
                val loan = loans.firstOrNull { it.id.value == id }
                if (loan != null) {
                    scope.launch { settleLoan(loan) }
                }
            },
            onCheckConflict = { person, side ->
                val direction = if (side == LoanSide.Lent) LoanDirection.OWED_TO_ME else LoanDirection.I_OWE
                checkLoanConflict(person, direction)
            },
            findSimilarPerson = { typed ->
                people?.let { d ->
                    val keys =
                        d.ledger
                            .people()
                            .filter { it.isFriend }
                            .map { it.personKey }
                            .distinct()
                    SimilarName.closeTo(typed, keys, d.answeredPairKeys)?.let { key ->
                        d.ledger
                            .people()
                            .first { it.personKey == key }
                            .displayName
                    }
                }
            },
            onAnswerSamePerson = { typed, existing, same ->
                scope.launch { answerSame(PersonKey.of(typed), PersonKey.of(existing), same) }
            },
            initialSelectedRecordId = initialSelectedRecordId,
            deepLinkBackLabel = deepLinkBackLabel,
            onDeepLinkBack = onDeepLinkBack,
            startWithAdd = startWithAdd,
            modifier = modifier,
        )
    }
}

object LoanFeatureUi : LoanFeatureEntry by LoanFeatureEntryImpl()

/** A friend with a key of their own is saved already; anybody else is saved under the name. */
private suspend fun FriendRepository.ensurePerson(tag: String) {
    if (!PersonKey.isSeparate(tag)) ensure(tag.trim())
}

private fun PeopleData.sameNameCaptions(resources: Resources): Map<String, String> =
    SameName.connectedDays(friends, links).mapValues { connectedOnLabel(resources, it.value) }

private fun LoanAggregate.toUiState(
    side: LoanSide,
    currencySymbol: String,
    isLoading: Boolean,
): LoanListUiState =
    LoanListUiState(
        side = side,
        netLabel = AmountInput.formatMoney(netCents, currencySymbol),
        activeCount = active.size,
        active = active.map { it.toRecordUi(settled = false, currencySymbol = currencySymbol) },
        settled = settled.map { it.toRecordUi(settled = true, currencySymbol = currencySymbol) },
        isLoading = isLoading,
    )

private fun Loan.toRecordUi(
    settled: Boolean,
    currencySymbol: String,
): LoanRecordUi =
    LoanRecordUi(
        id = id.value,
        name = personName,
        person = PersonKey.tagged(personName, personKey),
        dateLabel = dueEpochMillis?.let { PlatformDateFormatter.shortDateLabel(it) } ?: "No due date",
        amountLabel = AmountInput.formatMoney(money.amount.valueInCents, currencySymbol),
        subtitle = note,
        settled = settled,
        amountCents = money.amount.valueInCents,
        dueEpochMillis = dueEpochMillis,
        recordedAtEpochMillis = recordedAtEpochMillis,
        recordAsTransaction = recordAsTransaction,
    )
