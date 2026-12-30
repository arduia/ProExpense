package com.arduia.expense.ui.splash

import android.view.Window
import androidx.core.splashscreen.SplashScreen

/**
 * Takes Android's view away as soon as the app has drawn: it shows only the background, and until it is
 * removed it lies over the app and catches every touch.
 */
fun SplashScreen.handOverTo(
    launch: LaunchSplash,
    window: Window,
) {
    setOnExitAnimationListener { provider ->
        // From Android 12 removing the view also resets the bar icons to those of the theme.
        window.keepingBarIcons { provider.remove() }
        launch.onSystemGone()
    }
}
