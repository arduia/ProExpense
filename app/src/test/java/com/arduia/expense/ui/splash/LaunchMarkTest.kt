package com.arduia.expense.ui.splash

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AnimatedVectorDrawable
import android.graphics.drawable.Drawable
import android.os.Looper
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.R
import com.arduia.expense.ui.design.IntroHeroMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import java.time.Duration
import kotlin.math.abs
import com.arduia.expense.shared.R as SharedR

/** US-ONB-5 Scenarios 1 and 4 (REQ-ONB-1 R46, R47; C44, C45): the mark Android draws and the app's own are one. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "xhdpi", application = Application::class)
class LaunchMarkTest {
    private val context: Application = ApplicationProvider.getApplicationContext()

    private fun drawable(id: Int): Drawable = AppCompatResources.getDrawable(context, id)!!

    private fun Drawable.drawn(
        size: Int = SIZE,
        inset: Int = 0,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        setBounds(inset, inset, inset + size, inset + size)
        draw(Canvas(bitmap))
        return bitmap
    }

    /** One moment of the animation, played by Android's own animator on a test clock. */
    private fun frame(
        id: Int,
        millis: Long,
    ): Bitmap {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(FRAME_MILLIS))
        val icon = drawable(id) as AnimatedVectorDrawable
        AnimatedVectorDrawable::class.java.getMethod("forceAnimationOnUI").invoke(icon)
        icon.start()
        icon.setBounds(0, 0, SIZE, SIZE)
        // The animator advances only as the icon is drawn, so every frame is drawn, as on a phone.
        repeat((millis / FRAME_MILLIS).toInt() + 1) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(FRAME_MILLIS))
            icon.drawn()
        }
        return icon.drawn()
    }

    private fun Bitmap.isPaintedAt(
        x: Int,
        y: Int,
    ) = Color.alpha(getPixel(x * SIZE / ICON_DP, y * SIZE / ICON_DP)) > 200

    private fun Bitmap.alphaAt(index: Int) = Color.alpha(getPixel(index % SIZE, index / SIZE))

    /** Edges may be smoothed a little differently; a shift by one pixel already fails. */
    private fun assertSameShape(
        expected: Bitmap,
        actual: Bitmap,
    ) {
        val shifted = (0 until SIZE * SIZE).count { abs(expected.alphaAt(it) - actual.alphaAt(it)) > 160 }
        assertEquals("pixels outside the still mark", 0, shifted)
    }

    @Test
    fun c44_dotsComeFirst_clockwise_thenLinesJoinThem() {
        listOf(R.drawable.ic_splash_mark_light, R.drawable.ic_splash_mark_dark).forEach { id ->
            val corners = listOf(106 to 106, 182 to 106, 182 to 182, 106 to 182)
            val sides = listOf(144 to 106, 182 to 144, 144 to 183, 106 to 144)

            val start = frame(id, 0)
            assertTrue((corners + sides).none { (x, y) -> start.isPaintedAt(x, y) })
            val first = frame(id, 50)
            assertEquals(listOf(true, false, false, false), corners.map { (x, y) -> first.isPaintedAt(x, y) })
            val dots = frame(id, 230)
            assertTrue(corners.all { (x, y) -> dots.isPaintedAt(x, y) })
            assertTrue(sides.none { (x, y) -> dots.isPaintedAt(x, y) })
            val end = frame(id, 650)
            assertTrue((corners + sides).all { (x, y) -> end.isPaintedAt(x, y) })
        }
    }

    @Test
    fun c44_theLastFrame_isTheStillMark_atTheSizeOfTheAppsOwn() {
        val imageInIcon = markImageSize(280.dp).value / ICON_DP * SIZE
        val inset = ((SIZE - imageInIcon) / 2).toInt()
        val own = drawable(SharedR.drawable.ic_brand_mark).drawn(imageInIcon.toInt(), inset)
        assertEquals(ICON_DP * 2, drawable(R.drawable.ic_splash_mark_light).intrinsicWidth)
        assertSameShape(own, frame(R.drawable.ic_splash_mark_light, 650))
        assertSameShape(own, frame(R.drawable.ic_splash_mark_dark, 650))
    }

    private fun imageOn(
        width: Dp,
        height: Dp,
    ) = markImageSize(IntroHeroMetrics.of(width, height, 1f).pictureSize)

    @Test
    fun c45_usualPhones_showTheMarkAtAndroidsSize() {
        val usual = listOf(320.dp to 700.dp, 360.dp to 668.dp, 360.dp to 728.dp, 390.dp to 844.dp, 800.dp to 1280.dp)
        usual.forEach { (width, height) -> assertEquals("$width x $height", 192.dp, imageOn(width, height)) }
    }

    @Test
    fun c45_onShortWindows_theMarkStaysInsideTheCircle() {
        listOf(360.dp to 616.dp, 844.dp to 390.dp).forEach { (width, height) ->
            val picture = IntroHeroMetrics.of(width, height, 1f).pictureSize
            assertEquals(picture, markImageSize(picture))
        }
    }

    private companion object {
        const val ICON_DP = 288
        const val SIZE = 576
        const val FRAME_MILLIS = 10L
    }
}
