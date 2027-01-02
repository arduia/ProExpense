package com.arduia.expense.ui.more

import com.arduia.expense.data.AccountCloud
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.CalendarStartRepository
import com.arduia.expense.data.DefaultCategoryRepository
import com.arduia.expense.data.GoogleProfile
import com.arduia.expense.data.LocaleRepository
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.TaxSettingsRepository
import com.arduia.expense.data.ThemeRepository
import com.arduia.expense.feature.auth.DisablePinUseCase
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.feature.auth.VerifyPinUseCase
import com.arduia.expense.feature.currency.CurrencyRepository
import com.arduia.expense.feature.currency.SaveHomeCurrencyUseCase
import com.arduia.expense.feature.notifications.NotificationSettingsStore
import com.arduia.expense.feature.notifications.NotificationsController
import com.arduia.expense.feature.notifications.PushRegistration
import com.arduia.expense.feature.notifications.ReminderScheduler
import com.arduia.expense.feature.notifications.ReminderStore
import com.arduia.expense.feature.notifications.RemindersController
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.testing.FakeAccountCloud
import com.arduia.expense.testing.FakeAccounts
import com.arduia.expense.testing.FakeCalendarStartRepository
import com.arduia.expense.testing.FakeDrivePin
import com.arduia.expense.testing.FakeDuplicates
import com.arduia.expense.testing.FakeGoogleProfile
import com.arduia.expense.testing.fakeGoogleDrive
import io.mockk.mockk
import org.koin.dsl.module

/** Everything [MoreFlow] asks Koin for, as fakes. */
internal fun moreFlowTestModule(
    profile: ProfileRepository = FakeProfileRepository(),
    google: GoogleProfile = FakeGoogleProfile(),
    budget: BudgetRepository = FakeBudgetRepository(),
    drive: GoogleDriveController = fakeGoogleDrive(),
    tax: TaxSettingsRepository = FakeTaxSettingsRepository(),
    appPin: String? = null,
    accounts: AccountRepository = FakeAccounts(),
    accountCloud: AccountCloud = FakeAccountCloud(),
) = module {
    single<AccountRepository> { accounts }
    single<AccountCloud> { accountCloud }
    single<ProfileRepository> { profile }
    single<CurrencyRepository> { FakeCurrencyRepository() }
    single { SaveHomeCurrencyUseCase(get()) }
    single<ThemeRepository> { FakeThemeRepository() }
    single<CalendarStartRepository> { FakeCalendarStartRepository() }
    single<LocaleRepository> { FakeLocaleRepository() }
    single<PinAuthRepository> { FakeGatingPinAuthRepository(pinConfigured = appPin != null, pin = appPin) }
    single { DisablePinUseCase(get()) }
    single { VerifyPinUseCase(get()) }
    single<BudgetRepository> { budget }
    single<TaxSettingsRepository> { tax }
    single<DefaultCategoryRepository> { FakeDefaultCategoryRepository() }
    single { drive }
    single { FakeDrivePin().controller }
    single { FakeDuplicates().controller }
    single<GoogleProfile> { google }
    single<com.arduia.expense.data.ConnectivityModeRepository> { fakeConnectivity }
    single {
        NotificationsController(
            store =
                object : NotificationSettingsStore {
                    override fun isEnabled() = false

                    override fun setEnabled(enabled: Boolean) = Unit
                },
            registration =
                object : PushRegistration {
                    override suspend fun setActive(active: Boolean) = Unit
                },
        )
    }
    single {
        RemindersController(
            store =
                object : ReminderStore {
                    override fun isEnabled() = false

                    override fun setEnabled(enabled: Boolean) = Unit

                    override fun sentMarkers(): Set<String> = emptySet()

                    override fun markSent(markers: Set<String>) = Unit

                    override fun clearSent() = Unit
                },
            scheduler =
                object : ReminderScheduler {
                    override fun setScheduled(scheduled: Boolean) = Unit
                },
            months = mockk(relaxed = true),
        )
    }
}
