package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.arduia.expense.shared.CropSquare
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.PictureCropActions
import com.arduia.expense.ui.design.PictureCropUi
import com.arduia.expense.ui.design.ProPictureCropScreen
import com.arduia.expense.ui.design.sampleCropPhoto
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-MORE-3 C15 (R7): the square follows the finger, stays square and never leaves the photo. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class PictureCropGestureTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var crop by mutableStateOf(PictureCropUi(sampleCropPhoto()))
    private var used = 0
    private var backs = 0

    private fun show() =
        rule.setContent {
            ProExpenseTheme {
                ProPictureCropScreen(
                    crop,
                    PictureCropActions({ crop = crop.copy(square = it) }, { used++ }, { backs++ }),
                )
            }
        }

    /** A drag between two points of the photo, in photo widths. */
    private fun drag(
        from: Offset,
        to: Offset,
    ) {
        rule.onNodeWithTag("picture-crop-area").performTouchInput {
            // The room left around the photo is the same on both sides, and 16dp above it.
            val top = 16f * density
            val photoWidth = (height - top * 2) * crop.photo.width / crop.photo.height
            val origin = Offset((width - photoWidth) / 2, top)
            down(origin + from * photoWidth)
            repeat(STEPS) { moveTo(origin + (from + (to - from) * ((it + 1f) / STEPS)) * photoWidth) }
            up()
        }
        rule.waitForIdle()
    }

    private fun assertSquare(
        expected: CropSquare,
        actual: CropSquare = crop.square,
    ) {
        assertEquals("left of $actual", expected.left, actual.left, CLOSE)
        assertEquals("top of $actual", expected.top, actual.top, CLOSE)
        assertEquals("side of $actual", expected.side, actual.side, CLOSE)
    }

    @Test
    fun aCornerResizes_theMiddleMoves_andTheEdgesHold() {
        show()
        val top = crop.square.top
        drag(Offset(1f, top + 1f), Offset(0.6f, top + 0.6f))
        assertSquare(CropSquare(0f, top, 0.6f))

        drag(Offset(0.3f, top + 0.3f), Offset(0.5f, top + 0.4f))
        assertSquare(CropSquare(0.2f, top + 0.1f, 0.6f))

        drag(Offset(0.5f, top + 0.4f), Offset(1f, 1.3f))
        assertSquare(CropSquare(0.4f, 520f / 390f - 0.6f, 0.6f))
    }

    // Past the smallest size the opposite corner stays where it is.
    @Test
    fun aCornerPulledTooFar_stopsAtTheSmallestSize() {
        show()
        val top = crop.square.top
        drag(Offset(0f, top), Offset(1f, top + 1f))
        assertSquare(CropSquare(0.75f, top + 0.75f, 0.25f))
    }

    @Test
    fun screenReaderActions_doTheSame() {
        show()
        val node = rule.onNodeWithTag("picture-crop-area").fetchSemanticsNode()
        val actions = node.config[SemanticsActions.CustomActions]
        assertEquals(6, actions.size)
        val before = crop.square.side
        rule.runOnUiThread { actions[4].action() }
        rule.waitForIdle()
        assertTrue(crop.square.side < before)
    }

    @Test
    fun whilePreparing_nothingAnswers() {
        crop = crop.copy(square = CropSquare(0.2f, 0.3f, 0.5f), busy = true)
        show()
        drag(Offset(0.45f, 0.55f), Offset(0.6f, 0.7f))
        assertSquare(CropSquare(0.2f, 0.3f, 0.5f))
        rule.onNodeWithTag("picture-crop-use").assertIsNotEnabled().performClick()
        rule.onNodeWithContentDescription("Back").performClick()
        assertEquals(0, used + backs)
    }

    private companion object {
        const val STEPS = 8
        const val CLOSE = 0.02f
    }
}
