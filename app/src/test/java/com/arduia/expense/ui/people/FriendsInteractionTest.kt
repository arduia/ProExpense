package com.arduia.expense.ui.people

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arduia.expense.feature.loan.ui.people.FriendEditScreen
import com.arduia.expense.feature.loan.ui.people.FriendFormActions
import com.arduia.expense.feature.loan.ui.people.PeopleActions
import com.arduia.expense.feature.loan.ui.people.PeopleScreen
import com.arduia.expense.feature.loan.ui.people.previewFriendFilled
import com.arduia.expense.feature.loan.ui.people.previewPeopleLateLoan
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.FriendPhotoLoader
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProProvideFriendPhotos
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    /** REQ-SYNC-3 C75: a photo that another phone changed is read again while it is on screen. */
    @Test
    fun aNewLoaderReadsThePhotoOnScreenAgain() {
        val read = mutableListOf<Int>()
        var version by mutableIntStateOf(1)
        rule.setContent {
            val loader =
                remember(version) {
                    FriendPhotoLoader {
                        read += version
                        null
                    }
                }
            ProExpenseTheme { ProProvideFriendPhotos(loader) { ProAvatar("A", photoFriendId = "f1") } }
        }
        rule.waitForIdle()
        version = 2
        rule.waitForIdle()
        assertEquals(listOf(1, 2), read)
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

    /** US-HOME-11 Scenario 6: at 360dp and 130% text the badge moves the amount down instead of losing its words. */
    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun lateBadge_isNeverCut_onASmallPhoneWithLargerText() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f)) {
                ProExpenseTheme {
                    PeopleScreen(previewPeopleLateLoan, PeopleActions())
                }
            }
        }
        previewPeopleLateLoan.rows.mapNotNull { it.lateBadge }.forEach { badge ->
            val layouts = mutableListOf<TextLayoutResult>()
            rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(badge))
            rule
                .onNodeWithText(badge, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertFalse(badge, layouts.single().isLineEllipsized(0))
        }
    }
}
