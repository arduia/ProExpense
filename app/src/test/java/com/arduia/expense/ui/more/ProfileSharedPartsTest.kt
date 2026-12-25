package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.arduia.expense.feature.loan.ui.people.FriendEditScreen
import com.arduia.expense.feature.loan.ui.people.FriendFormActions
import com.arduia.expense.feature.loan.ui.people.FriendFormUi
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** TD-MORE-3: the parts Your profile shares with Edit friend are the same size in the same place. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class ProfileSharedPartsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun back_picture_andSave_matchEditFriend() {
        var friend by mutableStateOf(false)
        rule.setContent {
            ProExpenseTheme {
                if (friend) {
                    FriendEditScreen(FriendFormUi(name = "Maya", canSave = true), FriendFormActions.None, onBack = {})
                } else {
                    MoreProfileScreen(previewProfileOpened, "USD", ProfileActions.None)
                }
            }
        }
        val back = rule.onNodeWithContentDescription("Back").getBoundsInRoot()
        val picture = rule.onNodeWithContentDescription("Change your picture").getBoundsInRoot()
        val save = rule.onNodeWithTag("profile-save").getBoundsInRoot()

        friend = true
        rule.waitForIdle()

        assertEquals(back, rule.onNodeWithContentDescription("Back").getBoundsInRoot())
        assertEquals(save, rule.onNodeWithTag("friend-save").getBoundsInRoot())
        val friendPicture = rule.onNodeWithContentDescription("Change picture for Maya").getBoundsInRoot()
        assertEquals(picture.width, friendPicture.width)
        assertEquals(picture.height, friendPicture.height)
        assertEquals(picture.left, friendPicture.left)
    }
}
