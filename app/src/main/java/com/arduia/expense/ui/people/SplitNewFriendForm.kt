package com.arduia.expense.ui.people

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.feature.loan.AddFriendRequest
import com.arduia.expense.feature.loan.AddFriendResult
import com.arduia.expense.feature.loan.entry.FriendFormSession
import com.arduia.expense.feature.loan.entry.PeopleFeatureEntry
import com.arduia.expense.feature.loan.entry.couldNotSave
import com.arduia.expense.feature.loan.entry.toToast
import com.arduia.expense.feature.sharedcost.ui.NewFriendRequest

/** Friends belong to another feature than splits, so the app hands a split the sheets that add one (REQ-SHC-3). */
@Composable
internal fun SplitNewFriendForm(
    people: PeopleFeatureEntry,
    session: FriendFormSession,
    request: NewFriendRequest,
    homeCurrency: CurrencyCode,
    homeSymbol: String,
) {
    val context = LocalContext.current
    people.AddFriendFlow(
        session = session,
        request =
            if (request.visible) {
                AddFriendRequest(
                    opening = request.opening,
                    name = request.name,
                    bill = request.bill,
                    friendKeysOnBill = request.friendKeysOnBill,
                    otherKeysOnBill = request.otherKeysOnBill,
                )
            } else {
                null
            },
        onEnd = { result ->
            // In Choose friends the new friend is simply there, chosen; only an icon's tap needs words.
            val isSaid = request.bill != null || result !is AddFriendResult.Added
            if (isSaid) result?.toToast(context)?.let(request.onMessage)
            if (result is AddFriendResult.Added) request.onSaved(result.friend) else request.onClose()
        },
        onFormFailed = { request.onMessage(couldNotSave(context)) },
        homeCurrencySymbol = homeSymbol,
        homeCurrencyCode = homeCurrency.code,
    )
}
