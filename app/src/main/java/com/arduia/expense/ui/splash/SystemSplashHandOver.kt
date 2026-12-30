package com.arduia.expense.ui.splash

import androidx.core.splashscreen.SplashScreen

/**
 * Takes Android's view away as soon as the app has drawn: it shows only the background, and until it is
 * removed it lies over the app and catches every touch.
 */
fun SplashScreen.handOverTo(launch: LaunchSplash) {
    setOnExitAnimationListener { provider ->
        provider.remove()
        launch.onSystemGone()
    }
}
