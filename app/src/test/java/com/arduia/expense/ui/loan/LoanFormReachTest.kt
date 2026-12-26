package com.arduia.expense.ui.loan

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.loan.ui.LoanFormActions
import com.arduia.expense.feature.loan.ui.LoanFormScreen
import com.arduia.expense.feature.loan.ui.preview.previewLoanAddLent
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** US-LOAN-2 Scenario 3: with little room, as over a keyboard, the fields scroll and Save stays in view. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class LoanFormReachTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun showForm(height: Int) =
        rule.setContent {
            ProExpenseTheme {
                Box(Modifier.fillMaxWidth().height(height.dp)) {
                    LoanFormScreen(previewLoanAddLent, LoanFormActions())
                }
            }
        }

    @Test
    fun littleRoom_saveStaysInView_andTheLastFieldIsReached() {
        showForm(height = 380)
        rule.onNode(hasScrollAction()).assertExists()
        rule.onNodeWithText("FRIEND").assertIsDisplayed()
        rule.onNodeWithText("Save record").assertIsDisplayed()

        rule.onNodeWithText("Also record as expense/income").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Save record").assertIsDisplayed()
    }

    @Test
    fun tappingTheEdgeOfTheAmountBox_startsTyping() {
        showForm(height = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
        rule.onNodeWithText("$50").performTouchInput { down(Offset(2f, 2f)).also { up() } }
        rule.waitForIdle()
        rule.onNodeWithText("$50").assertIsFocused()
    }
}
