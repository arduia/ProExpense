package com.arduia.expense.ui.people

import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import com.arduia.expense.storage.ProExpenseStorage
import java.util.Calendar

/** An even bill the user paid, or [payer] did. Friends among [people] are named in [friends]. */
@Suppress("LongParameterList")
internal suspend fun ProExpenseStorage.bill(
    title: String,
    dollars: Long,
    people: List<String>,
    daysAgo: Int = 1,
    friends: Set<String> = emptySet(),
    payer: Int = 0,
) {
    val time = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
    val participants =
        (listOf("You") + people).mapIndexed { i, name ->
            Participant(ParticipantId("$title-$i"), name, isFriend = name in friends)
        }
    val saved =
        sharedCostRepository.update(
            SharedCost(
                id = SharedCostId(title),
                title = title,
                total = Money(Amount(dollars * CENTS), CurrencyCode("USD")),
                participants = participants,
                splitStrategy = SplitStrategy.EqualSplit,
                recordedAtEpochMillis = time.timeInMillis,
                payerId = participants[payer].id.takeIf { payer > 0 },
            ),
        )
    check(saved is Result.Success) { "$saved" }
}

private const val CENTS = 100L
