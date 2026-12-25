package com.arduia.expense.ui.people

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arduia.expense.feature.loan.ui.people.FriendEditScreen
import com.arduia.expense.feature.loan.ui.people.FriendFormActions
import com.arduia.expense.feature.loan.ui.people.LateLoanUi
import com.arduia.expense.feature.loan.ui.people.PeopleScreen
import com.arduia.expense.feature.loan.ui.people.previewFriendFilled
import com.arduia.expense.feature.loan.ui.people.previewPeopleLateLoan
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-3 R11 (one avatar, same size for the same role, whatever the picture) and R5 (Edit back target). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class FriendsInteractionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun sameRoleMeasuresTheSameWhateverThePicture() {
        rule.setContent {
            ProExpenseTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ProAvatarSize.entries.forEach { size ->
                        listOf("initial" to null, "avatar" to 5).forEach { (kind, index) ->
                            ProAvatar("A", Modifier.testTag("$size-$kind"), size, avatarIndex = index)
                        }
                    }
                }
            }
        }
        ProAvatarSize.entries.forEach { size ->
            val expected =
                mapOf(
                    ProAvatarSize.Small to 28,
                    ProAvatarSize.List to 36,
                    ProAvatarSize.Row to 44,
                    ProAvatarSize.Card to 56,
                    ProAvatarSize.Slot to 72,
                    ProAvatarSize.Hero to 96,
                ).getValue(size).dp
            listOf("initial", "avatar").forEach { kind ->
                rule.onNodeWithTag("$size-$kind").assertWidthIsEqualTo(expected).assertHeightIsEqualTo(expected)
            }
        }
    }

    @Test
    fun editFormOnScreenBackReachesTheSameTargetAsSystemBack() {
        var backs = 0
        rule.setContent {
            ProExpenseTheme { FriendEditScreen(previewFriendFilled, FriendFormActions.None, onBack = { backs++ }) }
        }
        rule.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertEquals(2, backs)
    }

    /** REQ-HOME-4 R26: the reminder that used to be on Home is on Friends, and only while a loan is late. */
    @Test
    fun lateLoan_remindReportsThatLoan_andLeavesWithIt() {
        val reminded = mutableListOf<LateLoanUi>()
        var state by mutableStateOf(previewPeopleLateLoan)
        rule.setContent {
            ProExpenseTheme {
                PeopleScreen(
                    state = state,
                    onTabChange = {},
                    onQueryChange = {},
                    onPersonClick = {},
                    onSplitBill = {},
                    onRecordLoan = {},
                    onReviewPair = {},
                    onBack = {},
                    onRemind = { reminded += it },
                )
            }
        }
        rule.onNodeWithText("Remind").performClick()
        assertEquals(listOf(previewPeopleLateLoan.lateLoan), reminded.toList<LateLoanUi?>())

        state = previewPeopleLateLoan.copy(lateLoan = null)
        rule.waitForIdle()
        rule.onNodeWithTag("friends_late_loan").assertDoesNotExist()
    }
}
