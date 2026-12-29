package com.arduia.expense.ui.splash

import android.app.Application
import android.graphics.drawable.AnimatedVectorDrawable
import android.graphics.drawable.VectorDrawable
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

/** US-ONB-5 Scenarios 4 and 6 (REQ-ONB-1 R32, R38, R39, R41; C28, C34–C36): what Android itself draws. */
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
    fun c28_ground_isTheAppsOwnPaper() {
        assertEquals(ProLightColors.paper.toArgb(), ground(R.style.Theme_Splash_Light))
        assertEquals(ProDarkColors.paper.toArgb(), ground(R.style.Theme_Splash_Dark))
        assertEquals(ProLightColors.brandMark.toArgb(), context.getColor(R.color.splash_mark_light))
        assertEquals(ProDarkColors.brandMark.toArgb(), context.getColor(R.color.splash_mark_dark))
    }

    @Test
    fun c7_withoutASavedTheme_theLaunchFollowsThePhone() {
        assertEquals(ProLightColors.paper.toArgb(), ground(R.style.Theme_Splash))
    }

    @Test
    @Config(sdk = [33], qualifiers = "night", application = Application::class)
    fun c7_withoutASavedTheme_theLaunchFollowsThePhone_atNight() {
        assertEquals(ProDarkColors.paper.toArgb(), ground(R.style.Theme_Splash))
    }

    @Test
    fun c34_theMarkIsDrawnFromAndroid12_inTheTimeTheThemeNames() {
        listOf(R.style.Theme_Splash_Light, R.style.Theme_Splash_Dark).forEach { theme ->
            assertTrue(icon(theme) is AnimatedVectorDrawable)
            assertEquals(600, value(theme, SplashR.attr.windowSplashScreenAnimationDuration).data)
            assertEquals(R.style.Theme_ProExpense, value(theme, SplashR.attr.postSplashScreenTheme).resourceId)
        }
    }

    @Test
    @Config(sdk = [28], application = Application::class)
    fun c35_theMarkIsStillBeforeAndroid12() {
        assertTrue(icon(R.style.Theme_Splash_Light) is VectorDrawable)
        assertTrue(icon(R.style.Theme_Splash_Dark) is VectorDrawable)
    }
}
