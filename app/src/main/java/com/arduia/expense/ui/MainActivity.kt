package com.arduia.expense.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.arduia.expense.BuildConfig
import com.arduia.expense.ExpenseApplication
import com.arduia.expense.R
import com.arduia.expense.data.Result
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.data.ThemeRepository
import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.feature.notifications.NotificationIntents
import com.arduia.expense.storage.repository.LaunchThemeStore
import com.arduia.expense.storage.repository.peekLanguageTag
import com.arduia.expense.ui.connect.OpenContactActivity
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.splash.LaunchSplash
import com.arduia.expense.ui.splash.handOverTo
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.koin.compose.koinInject
import java.util.Locale

class MainActivity : FragmentActivity() {
    private var pendingDestination by mutableStateOf<NotificationDestination?>(null)
    private var pendingContact by mutableStateOf<Uri?>(null)

    // MainActivity is a plain FragmentActivity, not AppCompatActivity, so AppCompatDelegate's
    // per-app-language API won't auto-recreate it with the stored locale — wrapping the base
    // Context here (the same technique the OS itself uses) is the reliable, API-24+-safe fix.
    // Reads SharedPreferences directly (not through Koin/the suspend repository) since this runs
    // before ExpenseApplication.ensureStarted() / DI is available.
    override fun attachBaseContext(newBase: Context) {
        val languageTag = peekLanguageTag(newBase) ?: AppLanguage.DEFAULT.tag
        super.attachBaseContext(newBase.withLocale(languageTag))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val isRecreation = savedInstanceState != null
        // Before Android 12 the first window follows the phone; from here on it is the saved theme.
        setTheme(LaunchThemeStore.peek(this).splashTheme() ?: R.style.Theme_Splash)
        val systemSplash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // A screen that is only built anew has no launch window, and one asked for would flash.
        val launch = if (isRecreation) LaunchSplash.recreated() else LaunchSplash.launched(isWarm = wasShown)
        if (!isRecreation) systemSplash.handOverTo(launch, window)
        wasShown = true
        pendingDestination = NotificationIntents.launchDestination(intent, isRecreation = isRecreation)
        if (!isRecreation) pendingContact = OpenContactActivity.contactIn(intent, packageName)
        (application as ExpenseApplication).ensureStarted()
        enableEdgeToEdge()
        // Every screen shows financial data (amounts, PIN entry) — block screenshots/screen
        // recording and hide content in the recents/app-switcher thumbnail (US-AUTH privacy).
        // Disabled on the dev flavor so screenshots/screen recording work during development.
        if (!BuildConfig.FLAVOR.equals("dev", ignoreCase = true)) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }
        setContent {
            ThemedExpenseApp(
                onLanguageChanged = { recreate() },
                pendingDestination = pendingDestination,
                onDestinationHandled = { pendingDestination = null },
                pendingContact = pendingContact,
                onContactTaken = { pendingContact = null },
                onStartedOver = { startActivity(Intent.makeRestartActivityTask(componentName)) },
                launch = launch,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        (application as ExpenseApplication).onAppShown()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        NotificationIntents.destinationFrom(intent)?.let { pendingDestination = it }
        OpenContactActivity.contactIn(intent, packageName)?.let { pendingContact = it }
    }

    private companion object {
        /** The splash was shown since the process started, so the next launch goes on without it. */
        var wasShown = false
    }
}

/** Null follows the phone. The names are kept by Android across updates; see theme.xml. */
private fun ThemeMode.splashTheme(): Int? =
    when (this) {
        ThemeMode.LIGHT -> R.style.Theme_Splash_Light
        ThemeMode.DARK -> R.style.Theme_Splash_Dark
        ThemeMode.SYSTEM -> null
    }

/** So that the next launch window already has the theme: the app's copy, and Android's own from Android 12. */
private fun Activity.keepLaunchTheme(mode: ThemeMode) {
    LaunchThemeStore.save(this, mode)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        splashScreen.setSplashScreenTheme(mode.splashTheme() ?: Resources.ID_NULL)
    }
}

private fun Context.withLocale(languageTag: String): Context {
    val locale = Locale.forLanguageTag(languageTag)
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    return createConfigurationContext(config)
}

/**
 * Resolves the user's Light/Dark/System theme choice here, above [ExpenseApp] — the picker lives
 * deep inside More, but `darkTheme` has to be decided at the [ProExpenseTheme] root that wraps
 * the whole tree (US-MORE-3: applies immediately, no restart).
 */
@Composable
private fun ThemedExpenseApp(
    onLanguageChanged: () -> Unit,
    pendingDestination: NotificationDestination?,
    onDestinationHandled: () -> Unit,
    pendingContact: Uri?,
    onContactTaken: () -> Unit,
    onStartedOver: () -> Unit,
    launch: LaunchSplash,
) {
    val themeRepository: ThemeRepository = koinInject()
    val activity = checkNotNull(LocalActivity.current)
    // The copy of the launch window, so the first frame matches it; System on a fresh install (US-MORE-3).
    var themeMode by remember { mutableStateOf(LaunchThemeStore.peek(activity)) }

    LaunchedEffect(Unit) {
        when (val result = themeRepository.getThemeMode()) {
            is Result.Success -> {
                themeMode = result.data
                activity.keepLaunchTheme(result.data)
            }
            is Result.Error -> Unit
        }
    }

    val darkTheme =
        when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
        }

    val friendRepository: com.arduia.expense.data.FriendRepository = koinInject()
    // Another loader after a photo changed, also on another phone, so that the pictures on screen are read again.
    val photoVersion by remember(friendRepository) { friendRepository.observePhotoVersion() }.collectAsState(0L)
    val photoSource = remember(friendRepository, photoVersion) { FriendPhotoSource(friendRepository) }

    ProExpenseTheme(darkTheme = darkTheme) {
        com.arduia.expense.ui.design.ProProvideFriendPhotos(photoSource) {
            ExpenseApp(
                onThemeModeChanged = {
                    themeMode = it
                    activity.keepLaunchTheme(it)
                },
                // The language is already persisted by the caller before this fires (see MoreFlow /
                // FirstLaunchFlow) — attachBaseContext() re-reads it fresh on recreate().
                onLanguageChanged = onLanguageChanged,
                pendingDestination = pendingDestination,
                onDestinationHandled = onDestinationHandled,
                pendingContact = pendingContact,
                onContactTaken = onContactTaken,
                onStartedOver = onStartedOver,
                launch = launch,
            )
        }
    }
}
