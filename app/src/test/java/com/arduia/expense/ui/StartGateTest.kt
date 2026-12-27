package com.arduia.expense.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

// REQ-SYNC-3 R35, C49 — nothing opens before the update is done, and the words come only when it takes a while.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ComposeUiTests::class)
class StartGateTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val storage =
        object : StorageStatus {
            override val state = MutableStateFlow(StorageState.Opening)
            var retries = 0

            override fun retry() {
                retries++
                state.value = StorageState.Updating
            }
        }
    private var starts = 0

    private fun show() =
        rule.setContent {
            StartGate(storage) {
                LaunchedEffect(Unit) { starts++ }
                Text("the app")
            }
        }

    private fun isShown(text: String) = rule.onNodeWithText(text).assertIsDisplayed()

    private fun isAbsent(text: String) = rule.onNodeWithText(text).assertDoesNotExist()

    @Test
    fun aQuickUpdateSaysNothing_aSlowOneSaysSo_thenTheAppOpens() {
        rule.mainClock.autoAdvance = false
        show()
        storage.state.value = StorageState.Updating
        rule.mainClock.advanceTimeBy(900)
        isAbsent(UPDATING)
        rule.mainClock.advanceTimeBy(300)
        isShown(UPDATING)
        assertEquals(0, starts)
        storage.state.value = StorageState.Ready
        rule.mainClock.advanceTimeBy(100)
        isShown("the app")
        isAbsent(UPDATING)
    }

    @Test
    fun aFailedUpdateOffersTryAgain_andSaysAtOnceThatItIsTrying() {
        rule.mainClock.autoAdvance = false
        show()
        storage.state.value = StorageState.Failed
        rule.mainClock.advanceTimeBy(100)
        isShown("The update didn’t finish")
        isAbsent("the app")
        rule.onNodeWithText("Try again").performClick()
        rule.mainClock.advanceTimeBy(100)
        isShown(UPDATING)
        isAbsent("Try again")
        assertEquals(1, storage.retries)
        assertEquals(0, starts)
    }

    private companion object {
        const val UPDATING = "Updating your notebook"
    }
}
