package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-UI-1 R1/R1a: every screen's back tile is the same 44dp tile at the same inset. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class ProFlatHeaderBoundsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun backTile_sameSizeAndInset_withAndWithoutEyebrow() {
        rule.setContent {
            ProExpenseTheme {
                Column {
                    ProFlatHeader(title = "Plain", onBack = {}, backContentDescription = "back-a")
                    ProFlatHeader(
                        title = "Eyebrow",
                        eyebrow = "SECTION",
                        onBack = {},
                        backContentDescription = "back-b",
                    )
                }
            }
        }
        val a = rule.onNodeWithContentDescription("back-a").getUnclippedBoundsInRoot()
        val b = rule.onNodeWithContentDescription("back-b").getUnclippedBoundsInRoot()
        assertEquals(a.left.value, b.left.value, 0.5f)
        assertEquals(24f, a.left.value, 0.5f)
        assertEquals(a.width.value, b.width.value, 0.5f)
        assertEquals(a.height.value, b.height.value, 0.5f)
    }

    @Test
    fun tap_onTile_invokesBack_once() {
        var calls = 0
        rule.setContent {
            ProExpenseTheme {
                ProFlatHeader(title = "T", onBack = { calls++ }, backContentDescription = "back")
            }
        }
        rule.onNodeWithContentDescription("back").performClick()
        assertEquals(1, calls)
    }

    @Test
    fun tap_twoDpOutsideTile_stillInvokesBack() {
        var calls = 0
        rule.setContent {
            ProExpenseTheme {
                ProFlatHeader(title = "T", onBack = { calls++ }, backContentDescription = "back")
            }
        }
        rule.onNodeWithContentDescription("back").performTouchInput {
            click(Offset(-2.dp.toPx(), center.y))
        }
        assertEquals(1, calls)
    }

    @Test
    fun menuButton_tap_invokesOnClick_once() {
        var calls = 0
        rule.setContent {
            ProExpenseTheme {
                ProFlatHeader(
                    title = "T",
                    onBack = {},
                    trailing = { ProHeaderMenuButton(onClick = { calls++ }, contentDescription = "menu") },
                )
            }
        }
        rule.onNodeWithContentDescription("menu").performClick()
        assertEquals(1, calls)
    }

    @Test
    fun longTitle_isCappedAtTwoLines() {
        rule.setContent {
            ProExpenseTheme {
                ProFlatHeader(title = "word ".repeat(30).trim(), onBack = {}, backContentDescription = "back")
            }
        }
        val h =
            rule
                .onNodeWithText("word ".repeat(30).trim())
                .getUnclippedBoundsInRoot()
                .height.value
        assert(h < 80f) { "title must stop at two lines, was ${h}dp" }
    }
}
