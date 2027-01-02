package com.arduia.expense.ui.preview

import com.arduia.expense.data.AmountsText
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.SignInQuestion
import com.arduia.expense.data.UnsentEntries
import com.arduia.expense.domain.Account
import com.arduia.expense.domain.AccountKey
import com.arduia.expense.ui.account.AccountStatus
import com.arduia.expense.ui.account.AccountUi
import com.arduia.expense.ui.more.ProfilePictureUi

private const val NOV_12 = 1_762_920_000_000L
private const val JAN_2 = 1_767_326_400_000L
private const val JAN_5 = 1_767_585_600_000L

internal val previewRecorded =
    DataAmounts(
        kinds = mapOf(DataKind.EXPENSES to 3),
        friends = 1,
        firstExpenseAt = JAN_2,
        lastExpenseAt = JAN_5,
    )

internal val previewUnsent =
    UnsentEntries(changes = 3, amounts = DataAmounts(mapOf(DataKind.EXPENSES to 2, DataKind.LOANS to 1)))

private val firstKey = AccountKey("first", isFirst = true, addedAtEpochMillis = NOV_12)

internal val previewAccount =
    AccountUi(
        name = "Ken",
        account = Account(id = "c7f42a9d3e810b56", keys = listOf(firstKey)),
        isSignedIn = false,
        isGoogleOffered = true,
        status = AccountStatus.ONLY_HERE,
    )

internal val previewAccountSignedIn =
    previewAccount.copy(
        picture = ProfilePictureUi(avatarIndex = 3),
        account = previewAccount.account?.copy(savedAtEpochMillis = JAN_5),
        isSignedIn = true,
        email = "ken@example.com",
        status = AccountStatus.KEPT,
    )

internal val previewAccountAdded =
    previewAccountSignedIn.copy(
        account =
            previewAccountSignedIn.account?.copy(
                keys =
                    listOf(
                        firstKey,
                        AccountKey("second", isFirst = false, JAN_5, addedSummary = AmountsText.write(previewRecorded)),
                    ),
            ),
    )

internal val previewQuestion = SignInQuestion.Add("Ken", previewRecorded)
