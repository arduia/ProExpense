package com.arduia.expense.feature.plan

import com.arduia.expense.domain.Amount
import com.arduia.expense.feature.plan.ui.groupcosts.GroupCreateRequest

internal fun fundOf(
    request: GroupCreateRequest,
    keys: List<String>,
): Map<String, Long> =
    request.friends.zip(keys).associate { (f, k) ->
        k to (Amount.parseOrNull(request.fundRaws[f.key].orEmpty())?.valueInCents ?: 0L)
    }
