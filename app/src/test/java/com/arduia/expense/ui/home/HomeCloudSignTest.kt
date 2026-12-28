package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.feature.sync.OffReason
import com.arduia.expense.feature.sync.UserNeed
import com.arduia.expense.feature.sync.WaitReason
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.preview.HomeUiState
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

/** REQ-SYNC-4 R1, R7, R9 to R13, R15, R19: the cloud on the main card, and what a tap and holding it do. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ComposeUiTests::class)
class HomeCloudSignTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()
    private var state by mutableStateOf(HomeUiState())

    private val actions =
        HomeActions(
            card =
                object : HomeCardActions {
                    override fun onOpenBudget() {
                        calls += "budget"
                    }
                },
            page =
                object : HomePageActions {
                    override fun onEnterDrivePin() {
                        calls += "pin"
                    }

                    override fun onSyncNow() {
                        calls += "sync"
                    }

                    override fun onOpenCloudSync() {
                        calls += "cloud"
                    }
                },
        )

    private val sign get() = rule.onNodeWithTag("cloud-sign")
    private val card get() = rule.onNodeWithTag("home_main_card")

    private fun show(shown: HomeUiState) {
        // The arrows turn for ever.
        rule.mainClock.autoAdvance = false
        state = shown
        rule.setContent { ProExpenseTheme { HomeTop(state, actions) } }
        settle()
    }

    private fun change(shown: HomeUiState) {
        rule.runOnUiThread { state = shown }
        Snapshot.sendApplyNotifications()
    }

    private fun settle() = rule.mainClock.advanceTimeBy(SETTLE_MILLIS)

    private fun callsAfter(touch: () -> Unit): List<String> {
        calls.clear()
        touch()
        settle()
        return calls.toList()
    }

    private val tapLeadsTo =
        listOf(CloudStatus.Synced to listOf("sync"), CloudStatus.Syncing to emptyList()) +
            WaitReason.entries.map { CloudStatus.Waiting(it) to listOf("sync") } +
            UserNeed.entries.map { CloudStatus.NeedsUser(it) to listOf(if (it == UserNeed.PIN) "pin" else "cloud") } +
            OffReason.entries.map { CloudStatus.Off(it) to listOf("cloud") }

    // C6 to C11, C16: and the card under it stays closed.
    @Test
    fun aTap_doesWhatTheStateNeeds_andHoldingOpensCloudSync() {
        show(previewHomeBudget)
        tapLeadsTo.forEach { (status, expected) ->
            change(state.copy(cloud = status))
            settle()
            assertEquals("tap on $status", expected, callsAfter { sign.performTouchInput { click() } })
            assertEquals("hold on $status", listOf("cloud"), callsAfter { sign.performTouchInput { longClick() } })
        }
    }

    // C17
    @Test
    fun aTapBesideTheSign_opensTheBudget() {
        show(previewHomeBudget.copy(cloud = CloudStatus.Synced))
        assertEquals(listOf("budget"), callsAfter { card.performTouchInput { click(center) } })
    }

    // C13, C14
    @Test
    fun nothingIsDrawn_untilTheStateIsKnown() {
        show(previewHomeBudget)
        sign.assertDoesNotExist()
        change(state.copy(cloud = CloudStatus.Off(OffReason.NOT_CONNECTED)))
        settle()
        sign.assertExists()
    }

    // R1, C18: one place on every kind of card, also while the card changes.
    @Test
    fun everyCard_hasTheSign_insideItsTopEndCorner() {
        show(previewHomeBudget.copy(cloud = CloudStatus.Synced))
        listOf(previewHomeBudget, previewHomeNoBudget, previewHomeTrip, previewHomeError, previewHomeLoading).forEach {
            change(it.copy(cloud = CloudStatus.Synced))
            rule.mainClock.advanceTimeByFrame()
            val shown = sign.getBoundsInRoot()
            val around = card.getBoundsInRoot()
            assertTrue("${it.model.card}", shown.right in (around.right - 20.dp)..around.right)
            assertTrue("${it.model.card}", shown.top in (around.top - 6.dp)..(around.top + 12.dp))
        }
    }

    // R19: never told by the drawing alone.
    @Test
    fun theSign_isReadOut_withItsStateAndBothActions() {
        show(previewHomeBudget.copy(cloud = CloudStatus.Synced))
        val spoken =
            tapLeadsTo.map { (status, _) ->
                change(state.copy(cloud = status))
                settle()
                val config = sign.fetchSemanticsNode().config
                assertEquals("Cloud sync", config[SemanticsProperties.ContentDescription].single())
                assertEquals("Open Cloud sync", config[SemanticsActions.OnLongClick].label)
                val expected = status !is CloudStatus.Syncing
                assertEquals("$status", expected, config.getOrNull(SemanticsActions.OnClick)?.label != null)
                config[SemanticsProperties.StateDescription]
            }
        assertEquals(SIGNS, spoken.toSet().size)
        val bounds = sign.fetchSemanticsNode().size
        val density = rule.activity.resources.displayMetrics.density
        assertTrue("$bounds", bounds.width >= TOUCH_DP * density && bounds.height >= TOUCH_DP * density)
    }

    private companion object {
        const val SETTLE_MILLIS = 1_000L
        const val SIGNS = 5
        const val TOUCH_DP = 48
    }
}
