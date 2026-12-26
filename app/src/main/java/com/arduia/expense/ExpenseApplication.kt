package com.arduia.expense

import android.app.Application
import com.arduia.expense.di.appModule
import com.arduia.expense.feature.auth.di.authModule
import com.arduia.expense.feature.categories.di.categoriesModule
import com.arduia.expense.feature.currency.di.currencyModule
import com.arduia.expense.feature.history.di.historyModule
import com.arduia.expense.feature.importexport.di.importExportModule
import com.arduia.expense.feature.loan.di.loanModule
import com.arduia.expense.feature.loan.di.loanPlatformModule
import com.arduia.expense.feature.logging.di.loggingModule
import com.arduia.expense.feature.logging.di.loggingPlatformModule
import com.arduia.expense.feature.notifications.di.notificationsModule
import com.arduia.expense.feature.notifications.di.notificationsPlatformModule
import com.arduia.expense.feature.onboarding.di.onboardingModule
import com.arduia.expense.feature.plan.di.planModule
import com.arduia.expense.feature.reports.di.reportsModule
import com.arduia.expense.feature.reports.di.reportsPlatformModule
import com.arduia.expense.feature.sharedcost.di.sharedCostModule
import com.arduia.expense.feature.sync.di.syncModule
import com.arduia.expense.feature.sync.di.syncPlatformModule
import com.arduia.expense.storage.ProExpenseStorage
import com.arduia.expense.storage.di.storageModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.context.startKoin

class ExpenseApplication :
    Application(),
    KoinComponent {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false

    /**
     * Started lazily from the UI entry point, not [onCreate]. Starting Koin here opens the
     * SQLCipher database and touches the Android Keystore, which is unavailable on the plain JVM
     * used by Robolectric/screenshot tests — eager init there would crash every UI test.
     */
    fun ensureStarted() {
        if (started) return
        started = true
        startKoin {
            androidContext(this@ExpenseApplication)
            modules(
                storageModule,
                loggingModule,
                loggingPlatformModule,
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
                syncModule,
                syncPlatformModule,
                onboardingModule,
                notificationsModule,
                notificationsPlatformModule,
                appModule,
            )
        }
        appScope.launch { get<ProExpenseStorage>().seedDefaultCategories() }
        appScope.launch { get<com.arduia.expense.data.FriendRepository>().linkAll() }
        appScope.launch { get<com.arduia.expense.data.PlanRepository>().repair() }
        get<com.arduia.expense.feature.sync.AutoSyncCoordinator>().start()
        appScope.launch { get<com.arduia.expense.feature.sync.AutoSyncCoordinator>().onAppOpen() }
    }
}
