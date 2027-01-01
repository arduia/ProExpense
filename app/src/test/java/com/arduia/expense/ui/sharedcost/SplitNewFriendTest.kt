package com.arduia.expense.ui.sharedcost

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.ui.design.shortcutPillTag
import com.arduia.expense.ui.theme.ProArtboard
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

/** US-SHC-1 Scenario 10 (REQ-SHC-1 P25) on the whole app: a split adds someone with the New friend form of Friends. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class SplitNewFriendTest : WholeAppTest() {
    private val inList = hasAnyAncestor(hasTestTag("friend-list"))
    private val nameField get() = rule.onNodeWithTag("friend-name")
    private val choosePhoto = hasText("Choose a photo") or hasContentDescription("Choose a photo")

    private fun friends(): List<Friend> = runBlocking { (storage.friendRepository.getAll() as Result.Success).data }

    private fun search(text: String) {
        rule.onNode(hasSetTextAction() and hasAnySibling(hasTestTag("friend-list"))).performTextReplacement(text)
        rule.waitForIdle()
    }

    private fun unlock() {
        waitFor("5")
        rule.onNodeWithTag("friend-name").assertDoesNotExist()
        repeat(6) { rule.onAllNodes(hasText("5") and hasClickAction())[0].performClick() }
        rule.waitForIdle()
    }

    private fun openChooseFriends(pin: PinAuthRepository? = null) {
        open(overrides = module { if (pin != null) single { pin } }) {
            friendRepository.ensure("Aiko")
            friendRepository.ensure("Ben")
        }
        if (pin != null) unlock()
        waitForHome()
        rule.onNodeWithTag(shortcutPillTag(HomeShortcut.Split.name)).performClick()
        waitFor("Next")
        rule.typeTotal("60")
        rule.onNodeWithText("Next").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Choose friends").performScrollTo().performClick()
        waitFor("Done")
    }

    private fun openForm(name: String) {
        search(name)
        rule.onNodeWithText("Add “$name” as a friend").performClick()
        waitFor("Save friend")
        rule.waitForIdle()
    }

    private fun waitForPictureSheet(isOpen: Boolean) =
        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodesWithTag("picker-photo-tile").fetchSemanticsNodes().isNotEmpty() == isOpen
        }

    private fun openPicture(name: String) {
        rule.onNodeWithContentDescription("Change picture for $name").performClick()
        waitForPictureSheet(isOpen = true)
        rule.waitForIdle()
    }

    @Test
    fun aNewFriendIsSavedWithPictureAndContact_andTicked() {
        openChooseFriends()
        openForm("Mir")
        nameField.assertIsFocused()
        // Typing goes on after the name that came along.
        nameField.performTextInput("a")
        nameField.assert(hasText("Mira"))
        openPicture("Mira")
        rule.onNodeWithContentDescription("Avatar 4").performClick()
        waitForPictureSheet(isOpen = false)
        rule.onNodeWithTag("friend-more-details").performScrollTo().performClick()
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithTag("friend-phone").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("friend-phone").performScrollTo().performTextReplacement("+95 9 123")
        rule.onNodeWithTag("friend-save").performScrollTo().performClick()

        waitFor("Added to your friends")
        rule.onNodeWithTag("friend-save").assertDoesNotExist()
        rule.onAllNodes(hasText("Mira") and inList).assertCountEquals(1)
        rule.onNode(hasText("Mira") and inList).assertIsDisplayed()
        val mira = friends().single { it.name == "Mira" }
        assertEquals(3, mira.avatarIndex)
        assertEquals("+95 9 123", mira.phone)

        rule.onNodeWithText("Done").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Save split", substring = true).performClick()
        rule.waitUntil(WAIT_MILLIS) {
            runBlocking { storage.sharedCostRepository.getAll() as Result.Success }.data.isNotEmpty()
        }
        val split = runBlocking { storage.sharedCostRepository.getAll() as Result.Success }.data.single()
        assertEquals(listOf("You", "Mira"), split.participants.map { it.name })
        assertEquals(listOf("Aiko", "Ben", "Mira"), friends().map { it.name }.sorted())
    }

    // PC40: the photo picker sends the app to the background, which locks it; after the PIN nothing is lost.
    @Test
    fun choosingAPhoto_locksTheApp_andTheSplitAndTheFormAreThereAfterThePin() {
        val pin =
            mockk<PinAuthRepository>(relaxed = true) {
                coEvery { isPinConfigured() } returns Result.Success(true)
                coEvery { verifyPin(any()) } returns Result.Success(true)
                coEvery { isStayUnlockedInBackgroundEnabled() } returns Result.Success(false)
                coEvery { isBiometricEnrolled() } returns Result.Success(false)
                coEvery { getLockoutUntilMs() } returns Result.Success(null)
                coEvery { getFailedAttemptCount() } returns Result.Success(0L)
                coEvery { resetFailedAttempts() } returns Result.Success(Unit)
            }
        openChooseFriends(pin)
        rule.onNode(hasText("Ben") and inList).performClick()
        openForm("Mir")
        openPicture("Mir")
        rule.onNode(choosePhoto).performClick()
        rule.waitForIdle()
        val picked = Uri.parse("content://test/photo")
        val png = ByteArrayOutputStream()
        Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, png)
        shadowOf(context.contentResolver).registerInputStream(picked, png.toByteArray().inputStream())
        val request = shadowOf(rule.activity).nextStartedActivityForResult.intent

        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.runOnUiThread {
            shadowOf(rule.activity).receiveResult(request, Activity.RESULT_OK, Intent().setData(picked))
        }
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        unlock()

        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithTag("friend-name").fetchSemanticsNodes().isNotEmpty() }
        nameField.assert(hasText("Mir"))
        // REQ-PRD-3 C28, C31: the photo waits on the crop page, over the same form.
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithTag("picture-crop").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Crop picture").assertIsDisplayed()
        rule.onNodeWithTag("picture-crop-use").performClick()
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithTag("picture-crop").fetchSemanticsNodes().isEmpty() }
        rule.onNode(choosePhoto).assertDoesNotExist()
        rule.onNodeWithTag("friend-save").performScrollTo().performClick()
        waitFor("Added to your friends")
        assertEquals(true, friends().single { it.name == "Mir" }.hasPhoto)
        rule.onNodeWithText("You and 2 friends · 3 people, $20 each").assertExists()
        rule.onNodeWithText("Done").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Save split · $60").assertExists()

        // Left with Back twice, the kept split is dropped: the next one starts empty.
        back()
        back()
        waitForHome()
        rule.onNodeWithTag(shortcutPillTag(HomeShortcut.Split.name)).performClick()
        waitFor("Next")
        rule.onNodeWithText("60").assertDoesNotExist()
    }

    // Back closes the picture sheet, then the form, then Choose friends; nobody is saved on the way.
    @Test
    fun back_closesOneSheetAtATime() {
        openChooseFriends()
        openForm("Mir")
        openPicture("Mir")
        rule.onNodeWithContentDescription("Avatar 4").assertIsDisplayed()
        back()
        waitForPictureSheet(isOpen = false)
        nameField.assertExists()
        back()
        nameField.assertDoesNotExist()
        rule.onNodeWithText("Add “Mir” as a friend").assertIsDisplayed()
        back()
        rule.onNodeWithTag("friend-list").assertDoesNotExist()
        rule.onNodeWithText("Save split", substring = true).assertExists()
        assertEquals(2, friends().size)
    }

    // The form refuses a name another friend has, as it does in Friends; opened again, it starts afresh.
    @Test
    fun aTakenNameIsRefused_andTheNextFormStartsAfresh() {
        openChooseFriends()
        openForm("Be")
        nameField.performTextReplacement("ben")
        rule.onNodeWithText("You already have a friend called ben.").assertExists()
        rule.onNodeWithTag("friend-save").assertIsNotEnabled()
        back()
        openForm("Zoe")
        nameField.assert(hasText("Zoe"))
        rule.onNodeWithTag("friend-save").assertIsEnabled()
    }
}
