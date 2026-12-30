package com.arduia.expense.ui.design.toast

import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.ProLightColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** US-HOME-3 Scenario 5 (REQ-HOME-6 R6): the green mark's tick draws itself once, or stands at once. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class CelebratingTickTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val first = ProToastData(ProToastKind.Done, "First expense saved", "$12.50", "Food", celebrates = true)

    private fun show() {
        rule.mainClock.autoAdvance = false
        rule.setContent { ProExpenseTheme { ProToastHost(first, onDismiss = {}) } }
    }

    /** Green left uncovered on the disc: the more of the tick is drawn, the less. */
    private fun greenAfter(millis: Long): Int {
        rule.mainClock.advanceTimeBy(millis)
        rule.waitForIdle()
        return rule.runOnUiThread {
            val view = rule.activity.window.decorView
            val picture = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(picture))
            val pixels = IntArray(view.width * view.height)
            picture.getPixels(pixels, 0, view.width, 0, 0, view.width, view.height)
            pixels.count { it == ProLightColors.toastDone.toArgb() }
        }
    }

    @Test
    fun theTickDrawsItselfOnce_afterTheBarIsUp() {
        show()
        val seen = List(8) { greenAfter(100) }.filter { it > 0 }
        assertTrue("$seen", seen.max() > seen.last())
        assertEquals("only ever more of the tick: $seen", seen.sortedDescending(), seen)
        assertEquals("does not start again", seen.last(), greenAfter(1_000))
    }

    @Test
    fun reducedMotion_theTickStandsAtOnce() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        show()
        val seen = List(8) { greenAfter(100) }.filter { it > 0 }
        assertEquals("$seen", 1, seen.distinct().size)
    }
}
