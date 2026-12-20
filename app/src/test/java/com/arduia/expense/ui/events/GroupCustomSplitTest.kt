package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.arduia.expense.feature.plan.ui.groupcosts.GroupExpenseSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.GroupPersonUi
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

// REQ-PLN-3 G4 — a custom split can be saved only when the shares add up to the amount.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class GroupCustomSplitTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val people = listOf(GroupPersonUi("me", "You", isMe = true), GroupPersonUi("min", "Min"))

    private fun show(shares: Map<String, String>) =
        rule.setContent {
            ProExpenseTheme {
                GroupExpenseSheetContent(
                    people = people,
                    title = "Taxi",
                    amountRaw = "100",
                    payerKey = "me",
                    onTitleChange = {},
                    onAmountChange = {},
                    onPayerChange = {},
                    onSave = {},
                    customSplit = true,
                    shareRaws = shares,
                )
            }
        }

    @Test
    fun saveStaysOffUntilTheSharesAddUp() {
        show(mapOf("me" to "60", "min" to "30"))
        rule.onNodeWithText("Save expense").assertIsNotEnabled()
    }

    @Test
    fun saveTurnsOnWhenSharesMatchTheTotal() {
        show(mapOf("me" to "60", "min" to "40"))
        rule.onNodeWithText("Save expense").assertIsEnabled()
    }
}
