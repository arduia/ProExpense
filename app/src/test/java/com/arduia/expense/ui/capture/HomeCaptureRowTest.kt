package com.arduia.expense.ui.capture

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.arduia.expense.feature.logging.capture.AiModelStatus
import com.arduia.expense.feature.logging.capture.CaptureAvailability
import com.arduia.expense.feature.logging.capture.InstalledModel
import com.arduia.expense.feature.logging.capture.captureAvailability
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.home.HomeCaptureRowState
import com.arduia.expense.ui.home.HomeCaptureSection
import com.arduia.expense.ui.home.HomeRowActions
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
import kotlin.math.abs

/** US-HOME-9 Scenarios 1–3 (REQ-PRD-1 R9, R9a, R25; C4, C4a, C28): Home's capture row. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class HomeCaptureRowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val ready = AiModelStatus.Ready(InstalledModel("1.0", 48L * 1024 * 1024))
    private val status = mutableStateOf<AiModelStatus?>(null)
    private val taps = mutableListOf<String>()

    private fun show() {
        rule.setContent {
            ProExpenseTheme {
                HomeCaptureSection(
                    state = HomeCaptureRowState(captureAvailability(status.value), 48L * 1024 * 1024),
                    actions =
                        object : HomeRowActions {
                            override fun onVoice() {
                                taps += "voice"
                            }

                            override fun onScan() {
                                taps += "scan"
                            }

                            override fun onTurnOnCapture() {
                                taps += "turnOn"
                            }
                        },
                )
            }
        }
    }

    private fun shown(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun readyModel_showsVoiceAndScanOfEqualSize() {
        status.value = ready
        show()
        rule.onNodeWithTag("home_capture_voice").performClick()
        rule.onNodeWithTag("home_capture_scan").performClick()
        assertEquals(listOf("voice", "scan"), taps)
        val voice = rule.onNodeWithTag("home_capture_voice").getUnclippedBoundsInRoot()
        val scan = rule.onNodeWithTag("home_capture_scan").getUnclippedBoundsInRoot()
        assertTrue(abs(voice.height.value - scan.height.value) <= 1f)
        // The row above carries the divider, and an odd size splits with one pixel to spare.
        assertTrue(abs(voice.width.value - scan.width.value) <= 1f)
    }

    @Test
    fun notDownloaded_showsOneTurnOnButton() {
        status.value = AiModelStatus.NotDownloaded(48L * 1024 * 1024)
        show()
        assertTrue(!shown("home_capture_voice") && !shown("home_capture_scan"))
        rule.onNodeWithTag("home_capture_turn_on").performClick()
        assertEquals(listOf("turnOn"), taps)
    }

    @Test
    fun unsupportedPhone_showsNothing() {
        status.value = AiModelStatus.Unsupported
        show()
        assertTrue(!shown("home_capture_row") && !shown("home_capture_turn_on"))
    }

    /** Testing rule 10: while the status loads, neither Turn on nor the tiles flash before Ready. */
    @Test
    fun statusArriving_goesFromNothingStraightToReady() {
        rule.mainClock.autoAdvance = false
        show()
        val seen = mutableListOf<CaptureAvailability>()

        fun record() {
            seen +=
                when {
                    shown("home_capture_turn_on") -> CaptureAvailability.TurnOn
                    shown("home_capture_row") -> CaptureAvailability.Ready
                    else -> CaptureAvailability.Unknown
                }
        }
        record()
        status.value = ready
        repeat(5) {
            rule.mainClock.advanceTimeByFrame()
            record()
        }
        assertTrue(CaptureAvailability.TurnOn !in seen)
        assertEquals(CaptureAvailability.Unknown, seen.first())
        assertEquals(CaptureAvailability.Ready, seen.last())
    }
}
