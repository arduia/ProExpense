package com.arduia.expense.ui.more

import android.content.Context
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.feature.onboarding.R
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastKind

/** The profile is safe on the phone; only its Drive copy is missing (REQ-ONB-2 R25). */
internal fun copyMissedToast(
    context: Context,
    copy: ProfileCopyStatus,
): ProToastData =
    if (copy == ProfileCopyStatus.OFFLINE) {
        ProToastData(ProToastKind.Note, context.getString(R.string.google_profile_missed_offline))
    } else {
        ProToastData(ProToastKind.Problem, context.getString(R.string.google_profile_missed))
    }
