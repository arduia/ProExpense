package com.arduia.expense.ui.splash

import android.graphics.Color
import android.view.View
import android.view.ViewPropertyAnimator
import androidx.compose.ui.geometry.Rect
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreenViewProvider
import com.arduia.expense.ui.theme.ProMotion

/** The launch icons draw the 192 wide mark image in a canvas of 288. */
private const val MARK_SHARE_OF_ICON = 192f / 288f

/**
 * Lets Android's drawing finish, then moves its mark onto the app's own and takes the view away. The view
 * must always be removed: until then it lies over the app and catches every touch.
 */
fun SplashScreen.handOverTo(
    launch: LaunchSplash,
    motion: ProMotion,
    reduceMotion: () -> Boolean,
) {
    setOnExitAnimationListener { provider ->
        launch.onSystemFound()
        val rest = remainingMillis(provider, System.currentTimeMillis())
        provider.view.postDelayed({ provider.moveMark(launch, motion, reduceMotion()) }, rest)
    }
}

private fun SplashScreenViewProvider.moveMark(
    launch: LaunchSplash,
    motion: ProMotion,
    reduceMotion: Boolean,
) {
    val icon = iconOrNull()
    val target = launch.markBounds
    val canMove = icon != null && target != null && !reduceMotion
    if (!launch.onSystemExit(canMove) || icon == null || target == null) return remove()
    // The app's splash needs a frame to leave its own mark out before this ground lets it through.
    view.postOnAnimation {
        view.postOnAnimation {
            view.setBackgroundColor(Color.TRANSPARENT)
            icon.moveOnto(target, motion).withEndAction {
                launch.onMarkArrived()
                view.postOnAnimation { view.postOnAnimation(::remove) }
            }
        }
    }
}

/** Launched from a notification and by some launchers, Android has a splash without a mark. */
private fun SplashScreenViewProvider.iconOrNull(): View? {
    val icon = runCatching { iconView }.getOrNull()
    return icon?.takeIf { it.width > 0 && it.height > 0 }
}

private fun View.moveOnto(
    mark: Rect,
    motion: ProMotion,
): ViewPropertyAnimator {
    val scale = mark.width / (width * MARK_SHARE_OF_ICON)
    val place = IntArray(2).also(::getLocationInWindow)
    return animate()
        .translationXBy(mark.center.x - place[0] - width / 2f)
        .translationYBy(mark.center.y - place[1] - height / 2f)
        .scaleX(scale)
        .scaleY(scale)
        .setDuration(motion.screenDurationMillis.toLong())
        .setInterpolator { motion.standardEasing.transform(it) }
}

/** What is left of Android's drawing; nothing before Android 12, where the mark is still. */
internal fun remainingMillis(
    startMillis: Long,
    durationMillis: Long,
    nowMillis: Long,
): Long =
    if (startMillis <= 0L || durationMillis <= 0L) {
        0L
    } else {
        (startMillis + durationMillis - nowMillis).coerceIn(0L, durationMillis)
    }

private fun remainingMillis(
    provider: SplashScreenViewProvider,
    nowMillis: Long,
): Long = remainingMillis(provider.iconAnimationStartMillis, provider.iconAnimationDurationMillis, nowMillis)
