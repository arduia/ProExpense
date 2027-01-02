package com.arduia.expense

import android.app.Application
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.SignOut
import com.arduia.expense.data.StartOver
import com.arduia.expense.di.appModule
import com.arduia.expense.di.connectModule
import com.arduia.expense.di.personalDataModule
import com.arduia.expense.feature.auth.di.authModule
import com.arduia.expense.feature.categories.di.categoriesModule
import com.arduia.expense.feature.currency.di.currencyModule
import com.arduia.expense.feature.history.di.historyModule
import com.arduia.expense.feature.importexport.ExportFileWriter
import com.arduia.expense.feature.importexport.di.importExportModule
import com.arduia.expense.feature.importexport.di.importExportPlatformModule
import com.arduia.expense.feature.loan.di.loanModule
import com.arduia.expense.feature.loan.di.loanPlatformModule
import com.arduia.expense.feature.logging.di.loggingModule
import com.arduia.expense.feature.notifications.di.notificationsModule
import com.arduia.expense.feature.notifications.di.notificationsPlatformModule
import com.arduia.expense.feature.onboarding.di.onboardingModule
import com.arduia.expense.feature.plan.di.planModule
import com.arduia.expense.feature.reports.di.reportsModule
import com.arduia.expense.feature.reports.di.reportsPlatformModule
import com.arduia.expense.feature.sharedcost.di.sharedCostModule
import com.arduia.expense.feature.sync.AutoSyncCoordinator
import com.arduia.expense.feature.sync.StartsOnDemand
import com.arduia.expense.feature.sync.di.syncModule
import com.arduia.expense.feature.sync.di.syncPlatformModule
import com.arduia.expense.storage.BackgroundStorage
import com.arduia.expense.storage.ProExpenseStorage
import com.arduia.expense.storage.StorageState
import com.arduia.expense.storage.di.storageModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.context.startKoin

class ExpenseApplication :
    Application(),
    StartsOnDemand,
    KoinComponent {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false

    /**
     * Started lazily by the UI entry point or a worker, not [onCreate]: it opens the SQLCipher database and touches the
     * Android Keystore, which are unavailable on the plain JVM used by Robolectric/screenshot tests. Seeding,
     * repairs and sync wait until the database is open and updated (REQ-SYNC-3 R35).
     */
    @Synchronized
    override fun ensureStarted() {
        if (started) return
        started = true
        startKoin {
            androidContext(this@ExpenseApplication)
            modules(
                storageModule,
                loggingModule,
                historyModule,
                currencyModule,
                authModule,
                planModule,
                reportsModule,
                reportsPlatformModule,
                loanModule,
                loanPlatformModule,
                sharedCostModule,
                categoriesModule,
                importExportModule,
                importExportPlatformModule,
                syncModule,
                syncPlatformModule,
                onboardingModule,
                notificationsModule,
                notificationsPlatformModule,
                appModule,
                personalDataModule,
                connectModule,
            )
        }
        val opener = get<BackgroundStorage>().opener
        opener.start()
        appScope.launch {
            opener.state.first { it == StorageState.Ready }
            onStorageReady()
        }
    }

    /** The app came to the front; its process may have been there for days (REQ-SYNC-3 R44). */
    fun onAppShown() {
        appScope.launch {
            val isReady = get<BackgroundStorage>().opener.state.value == StorageState.Ready
            if (isReady && !get<StartOver>().isUnfinished && !get<SignOut>().isUnfinished) get<AutoSyncCoordinator>().onAppOpen()
        }
    }

    private suspend fun onStorageReady() =
        coroutineScope {
            // Before anything is written or sent: a Start over that was interrupted ends first (REQ-MORE-5 R11).
            get<StartOver>().finish()
            get<SignOut>().finish()
            ExportFileWriter.deleteLeftovers(this@ExpenseApplication)
            launch { get<ProExpenseStorage>().seedDefaultCategories() }
            launch { get<AccountRepository>().ensure() }
            launch { get<FriendRepository>().linkAll() }
            launch { get<PlanRepository>().repair() }
            val autoSync = get<AutoSyncCoordinator>()
            autoSync.start()
            launch { autoSync.onAppOpen() }
        }
}
