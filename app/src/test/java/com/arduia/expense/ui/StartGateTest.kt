package com.arduia.expense.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.arduia.expense.data.StorageState
import com.arduia.expense.data.StorageStatus
import com.arduia.expense.testing.ComposeUiTests
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// REQ-SYNC-3 R35, C49 — nothing opens before the update is done, and the
// loading is shown only after the start screen had its time.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ComposeUiTests::class)
class StartGateTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val storage =
        object : StorageStatus {
            override val state = MutableStateFlow(StorageState.Opening)
        }
    private var starts = 0

    private fun show() =
        rule.setContent {
            StartGate(storage) { isSplashOver, splash ->
                LaunchedEffect(Unit) { starts++ }
                if (isSplashOver) Text("the app") else splash()
            }
        }

    private fun isShown(text: String) = rule.onNodeWithText(text).assertIsDisplayed()

    private fun isAbsent(text: String) = rule.onNodeWithText(text).assertDoesNotExist()

    @Test
    fun anUpdateWithinTheStartScreenSaysNothing_andTheAppOpensWhenItsTimeIsOver() {
        rule.mainClock.autoAdvance = false
        show()
        storage.state.value = StorageState.Updating
        repeat(15) {
            rule.mainClock.advanceTimeBy(100)
            isAbsent(UPDATING)
        }
        storage.state.value = StorageState.Ready
        repeat(5) {
            rule.mainClock.advanceTimeBy(100)
            isAbsent(UPDATING)
        }
        isShown("the app")
        assertEquals(1, starts)
    }

    @Test
    fun aLongerUpdateIsShownAfterTheStartScreen_withoutAButton_andTheAppOpensAtOnceWhenItIsDone() {
        rule.mainClock.autoAdvance = false
        show()
        storage.state.value = StorageState.Updating
        rule.mainClock.advanceTimeBy(1_700)
        isAbsent(UPDATING)
        rule.mainClock.advanceTimeBy(300)
        isShown(UPDATING)
        rule.mainClock.advanceTimeBy(60_000)
        isShown(UPDATING)
        rule.onAllNodes(hasClickAction()).assertCountEquals(0)
        assertEquals(0, starts)
        storage.state.value = StorageState.Ready
        rule.mainClock.advanceTimeBy(100)
        isShown("the app")
        isAbsent(UPDATING)
    }

    private companion object {
        const val UPDATING = "Updating your notebook"
    }
}
