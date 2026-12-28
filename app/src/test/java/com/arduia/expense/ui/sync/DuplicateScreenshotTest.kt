package com.arduia.expense.ui.sync

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.data.DuplicatePair
import com.arduia.expense.feature.sync.DuplicateUiState
import com.arduia.expense.feature.sync.ui.DuplicateActions
import com.arduia.expense.feature.sync.ui.DuplicateScreen
import com.arduia.expense.testing.FakeDuplicates
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every state of "Same expense?" (REQ-SYNC-3 R17, design-system-spec/screens/35-same-expense.md). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class DuplicateScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val pair = DuplicateUiState.Asking(FakeDuplicates.pair("a"), left = 3)
    private val next = DuplicateUiState.Asking(FakeDuplicates.pair("b", note = "Bus to the office"), left = 2)
    private val long =
        DuplicateUiState.Asking(
            DuplicatePair(
                FakeDuplicates.entry(
                    "a",
                    note = "Airport transfer for everyone, with the big suitcases and the pram, both ways",
                    phone = "Samsung Galaxy S25 Ultra 5G Dual SIM",
                    isThisPhone = true,
                    cents = MAX_CENTS,
                ),
                FakeDuplicates.entry("b", note = null, phone = null, cents = MAX_CENTS),
            ),
            left = 12,
        )

    private fun show(
        state: DuplicateUiState,
        dark: Boolean = false,
        fontScale: Float = 1f,
        over: @Composable () -> Unit = {},
    ) {
        // The ring turns for ever, so the clock is stepped by hand.
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ProExpenseTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize()) {
                        DuplicateScreen(state, DuplicateActions())
                        over()
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(SETTLED_MS)
        rule.onRoot().captureRoboImageWithTolerance()
    }

    private val removed =
        @Composable {
            ProToastHost(
                toast =
                    remember {
                        ProToastData(ProToastKind.Removed, "Later entry removed", action = ProToastAction("Undo") {})
                    },
                onDismiss = {},
            )
        }

    @Test
    fun loading() = show(DuplicateUiState.Loading)

    @Test
    fun loading_dark() = show(DuplicateUiState.Loading, dark = true)

    @Test
    fun pair() = show(pair)

    @Test
    fun pair_dark() = show(pair, dark = true)

    @Test
    fun answering() = show(pair.copy(isAnswering = true))

    @Test
    fun answering_dark() = show(pair.copy(isAnswering = true), dark = true)

    @Test
    fun undo() = show(next, over = removed)

    @Test
    fun undo_dark() = show(next, dark = true, over = removed)

    @Test
    fun nothing() = show(DuplicateUiState.Nothing)

    @Test
    fun nothing_dark() = show(DuplicateUiState.Nothing, dark = true)

    @Test
    fun stress_long() = show(long)

    @Test
    fun stress_pair_font130() = show(pair, fontScale = 1.3f)

    @Test
    fun stress_long_font200() = show(long, fontScale = 2f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_undo_compact_font130() = show(next, fontScale = 1.3f, over = removed)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_pair_landscape() = show(pair)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_nothing_landscape_font200() = show(DuplicateUiState.Nothing, fontScale = 2f)

    @Test
    @Config(qualifiers = "th-w360dp-h640dp")
    fun stress_pair_thai() = show(pair)

    @Test
    @Config(qualifiers = "my-w360dp-h640dp")
    fun stress_pair_burmese() = show(pair)

    private companion object {
        const val SETTLED_MS = 700L
        const val MAX_CENTS = 99_999_999_999L
    }
}
