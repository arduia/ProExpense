package com.arduia.expense.ui.home

import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.feature.sync.UserNeed
import com.arduia.expense.ui.preview.HomeTransactionItem

/** What the main card can ask for (REQ-HOME-4 R4, R7–R9, R28). Defaults do nothing, for previews. */
interface HomeCardActions {
    fun onSelectLabel(id: String) = Unit

    fun onOpenBudget() = Unit

    fun onRetry() = Unit

    fun onOpenPlan(planId: String) = Unit

    fun onAddToPlan(
        planId: String,
        currency: CurrencyCode,
    ) = Unit
}

/** What Home's rows can ask for: bills, today's entries. */
interface HomeRowActions {
    fun onLogDue(ruleId: String) = Unit

    fun onSkipDue(ruleId: String) = Unit

    fun onOpenEntry(item: HomeTransactionItem) = Unit

    fun onSeeAllToday() = Unit

    fun onLogAgain(recordId: String) = Unit

    fun onEditRecord(recordId: String) = Unit

    fun onDeleteRecord(recordId: String) = Unit
}

/** What the page around the sections can ask for. */
interface HomePageActions {
    fun onNotifications() = Unit

    fun onSetUpPin() = Unit

    fun onDismissPinBanner() = Unit

    fun onShortcut(shortcut: HomeShortcut) = Unit

    fun onCustomize() = Unit

    fun onLogFirstExpense() = Unit

    fun onEnterDrivePin() = Unit

    fun onCloseDrivePinCard() = Unit

    /** Sends what waits. */
    fun onSyncNow() = Unit

    fun onOpenCloudSync() = Unit
}

/** A tap on the cloud: syncs when it can, otherwise leads to what is missing (REQ-SYNC-4 R9 to R12). */
internal fun HomePageActions.onCloudTap(status: CloudStatus) =
    when (status) {
        CloudStatus.Unknown, CloudStatus.Syncing -> Unit
        CloudStatus.Synced, is CloudStatus.Waiting -> onSyncNow()
        is CloudStatus.NeedsUser -> if (status.need == UserNeed.PIN) onEnterDrivePin() else onOpenCloudSync()
        is CloudStatus.Off -> onOpenCloudSync()
    }

/** The Drive PIN page belongs to the shell around the tabs, so its opener arrives there. */
internal fun HomePageActions.enteringDrivePin(enterPin: () -> Unit): HomePageActions =
    object : HomePageActions by this {
        override fun onEnterDrivePin() = enterPin()
    }

class HomeActions(
    val card: HomeCardActions = object : HomeCardActions {},
    val rows: HomeRowActions = object : HomeRowActions {},
    val page: HomePageActions = object : HomePageActions {},
)
