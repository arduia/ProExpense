package com.arduia.expense.ui.splash

import android.app.Application
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.ContextThemeWrapper
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.R
import com.arduia.expense.ui.theme.ProDarkColors
import com.arduia.expense.ui.theme.ProLightColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.core.splashscreen.R as SplashR

/** US-ONB-5 Scenarios 4 and 6 (REQ-ONB-1 R41, R50, R58, R60; C36, C55, C59): what Android itself draws. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class LaunchThemeResourcesTest {
    private val context: Application = ApplicationProvider.getApplicationContext()

    private fun value(
        theme: Int,
        attr: Int,
    ) = TypedValue().also {
        assertTrue(ContextThemeWrapper(context, theme).theme.resolveAttribute(attr, it, true))
    }

    private fun ground(theme: Int) = value(theme, SplashR.attr.windowSplashScreenBackground).data

    private fun icon(theme: Int) =
        AppCompatResources.getDrawable(context, value(theme, SplashR.attr.windowSplashScreenAnimatedIcon).resourceId)!!

    @Test
    fun c55_ground_isTheColourOfTheSplash() {
        assertEquals(ProLightColors.splashGround.toArgb(), ground(R.style.Theme_Splash_Light))
        assertEquals(ProDarkColors.splashGround.toArgb(), ground(R.style.Theme_Splash_Dark))
    }

    @Test
    fun c7_withoutASavedTheme_theLaunchFollowsThePhone() {
        assertEquals(ProLightColors.splashGround.toArgb(), ground(R.style.Theme_Splash))
    }

    @Test
    @Config(sdk = [33], qualifiers = "night", application = Application::class)
    fun c7_withoutASavedTheme_theLaunchFollowsThePhone_atNight() {
        assertEquals(ProDarkColors.splashGround.toArgb(), ground(R.style.Theme_Splash))
    }

    @Test
    fun c59_theLaunchWindow_hasWhiteStatusIcons() =
        listOf(R.style.Theme_Splash_Light, R.style.Theme_Splash_Dark).forEach { theme ->
            assertEquals(0, value(theme, android.R.attr.windowLightStatusBar).data)
        }

    // C53: no still mark before the app's own splash, on any version.
    @Test
    fun r50_androidShowsNoMark_andTheAppsThemeFollows() = assertNothingIsDrawn()

    @Test
    @Config(sdk = [28], application = Application::class)
    fun r50_androidShowsNoMark_beforeAndroid12() = assertNothingIsDrawn()

    private fun assertNothingIsDrawn() =
        listOf(R.style.Theme_Splash, R.style.Theme_Splash_Light, R.style.Theme_Splash_Dark).forEach { theme ->
            assertEquals(Color.TRANSPARENT, (icon(theme) as GradientDrawable).color?.defaultColor)
            assertEquals(R.style.Theme_ProExpense, value(theme, SplashR.attr.postSplashScreenTheme).resourceId)
        }
}
