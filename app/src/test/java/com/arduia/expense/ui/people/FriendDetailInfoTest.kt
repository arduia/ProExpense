package com.arduia.expense.ui.people

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arduia.expense.feature.debt.ui.people.ContactInfoContent
import com.arduia.expense.feature.debt.ui.people.PersonDetailScreen
import com.arduia.expense.feature.debt.ui.people.previewPersonDetail
import com.arduia.expense.feature.debt.ui.people.previewPersonDetailInfo
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-3 R4, R17–R20 (US-PPL-5 Scenario 9): money-only detail, Edit then Info, contact info in a sheet. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class FriendDetailInfoTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var info = 0
    private var edit = 0

    private fun detail() {
        rule.setContent {
            ProExpenseTheme {
                PersonDetailScreen(
                    previewPersonDetailInfo,
                    onSettleUp = {},
                    onBack = {},
                    onEdit = { edit++ },
                    onInfo = { info++ },
                )
            }
        }
    }

    @Test
    fun detailNeverShowsContactValuesOrShare() {
        detail()
        listOf("+95 9 123 456", "aiko@example.com", "Trip to Bali crew").forEach {
            rule.onAllNodesWithText(it).assertCountEquals(0)
        }
        rule.onAllNodesWithText("Share summary").assertCountEquals(0)
    }

    @Test
    fun editComesBeforeInfoInTheHeaderAndBothAreTappable() {
        detail()
        val editLeft = rule.onNodeWithTag("friend-edit").getUnclippedBoundsInRoot().left
        val infoLeft = rule.onNodeWithTag("friend-info").getUnclippedBoundsInRoot().left
        assertTrue("Edit must sit before Info", editLeft < infoLeft)
        rule.onNodeWithTag("friend-info").performClick()
        rule.onNodeWithTag("friend-edit").performClick()
        assertEquals(1, info)
        assertEquals(1, edit)
    }

    @Test
    fun buttonsAreHiddenWithoutASavedFriend() {
        rule.setContent {
            ProExpenseTheme { PersonDetailScreen(previewPersonDetail, onSettleUp = {}, onBack = {}) }
        }
        rule.onNodeWithTag("friend-info").assertDoesNotExist()
        rule.onNodeWithTag("friend-edit").assertDoesNotExist()
        rule.onNodeWithContentDescription("Back").assertIsDisplayed()
    }

    @Test
    fun sheetListsTheValuesThatAreSet() {
        rule.setContent { ProExpenseTheme { ContactInfoContent(previewPersonDetailInfo, {}, {}, {}, {}) } }
        listOf("+95 9 123 456", "aiko@example.com", "Trip to Bali crew", "Edit info").forEach {
            rule.onNodeWithText(it).assertIsDisplayed()
        }
    }

    @Test
    fun sheetWithNothingSetOffersToAddAndNeverListsValues() {
        var edited = 0
        rule.setContent { ProExpenseTheme { ContactInfoContent(previewPersonDetail, {}, {}, {}, { edited++ }) } }
        rule.onNodeWithText("Add contact info").performClick()
        assertEquals(1, edited)
        rule.onAllNodesWithText("Edit info").assertCountEquals(0)
    }
}
