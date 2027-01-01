package com.arduia.expense.ui.people

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Friend
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.storage.ProExpenseStorage
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.ui.theme.ProArtboard
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

/** REQ-PRD-3 C26–C32 on the whole app: a friend's photo is cropped by hand, and the form outlives the PIN lock. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class FriendPhotoFlowTest : WholeAppTest() {
    private val oldPhoto = image(SIDE, SIDE, Color.GREEN, Color.GREEN, Bitmap.CompressFormat.JPEG)
    private val pin =
        mockk<PinAuthRepository>(relaxed = true) {
            coEvery { isPinConfigured() } returns Result.Success(true)
            coEvery { verifyPin(any()) } returns Result.Success(true)
            coEvery { isStayUnlockedInBackgroundEnabled() } returns Result.Success(false)
            coEvery { isBiometricEnrolled() } returns Result.Success(false)
            coEvery { getLockoutUntilMs() } returns Result.Success(null)
            coEvery { getFailedAttemptCount() } returns Result.Success(0L)
            coEvery { resetFailedAttempts() } returns Result.Success(Unit)
        }

    /** [top] above [bottom], so a saved part tells where it was cut from. */
    private fun image(
        width: Int,
        height: Int,
        top: Int,
        bottom: Int,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG,
    ): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val paint = Paint()
        Canvas(bitmap).apply {
            drawRect(0f, 0f, width.toFloat(), height / 2f, paint.apply { color = top })
            drawRect(0f, height / 2f, width.toFloat(), height.toFloat(), paint.apply { color = bottom })
        }
        return ByteArrayOutputStream().also { bitmap.compress(format, 100, it) }.toByteArray()
    }

    private fun friend(name: String): Friend =
        runBlocking { (storage.friendRepository.getAll() as Result.Success).data.single { it.name == name } }

    private fun savedPhoto(name: String): ByteArray? =
        runBlocking { (storage.friendRepository.photo(friend(name).id) as Result.Success).data }

    private fun has(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun waitTag(tag: String) = rule.waitUntil(WAIT_MILLIS) { has(tag) }

    private fun waitGone(tag: String) = rule.waitUntil(WAIT_MILLIS) { !has(tag) }

    private fun click(tag: String) {
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
    }

    private fun unlock() {
        waitFor("5")
        listOf("friend-name", "picture-crop", "picker-photo-tile").forEach { assertFalse(it, has(it)) }
        repeat(6) { rule.onAllNodes(hasText("5") and hasClickAction())[0].performClick() }
        rule.waitForIdle()
    }

    private fun openFriends(
        locked: Boolean = false,
        seed: suspend ProExpenseStorage.() -> Unit = {},
    ) {
        open(overrides = module { if (locked) single<PinAuthRepository> { pin } }) {
            val saved = friendRepository.create(FriendDraft("Aiko", null, "", "", ""), oldPhoto) as Result.Success
            check(saved.data is FriendSaveResult.Saved)
            seed()
        }
        if (locked) unlock()
        waitForHome()
        rule.onNodeWithText("More").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Friends").performScrollTo().performClick()
        waitFor("Aiko")
    }

    private fun openEditInfo() {
        rule.onNodeWithText("Aiko").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Edit", substring = true).performClick()
        waitTag("friend-save")
    }

    private fun openPicture() {
        rule.onNodeWithContentDescription("Change picture", substring = true).performClick()
        waitTag("picker-photo-tile")
    }

    /** Taps Choose a photo and answers for the system photo picker, with [away] as what happens meanwhile. */
    private fun choosePhoto(
        bytes: ByteArray = image(60, 120, Color.RED, Color.BLUE),
        away: (answer: () -> Unit) -> Unit = { it() },
    ) {
        click("picker-photo-tile")
        val uri = Uri.parse("content://test/photo")
        shadowOf(context.contentResolver).registerInputStream(uri, bytes.inputStream())
        val request = shadowOf(rule.activity).nextStartedActivityForResult.intent
        away {
            rule.runOnUiThread {
                shadowOf(rule.activity).receiveResult(request, Activity.RESULT_OK, Intent().setData(uri))
            }
        }
    }

    private fun throughTheLock(answer: () -> Unit) {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        answer()
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        unlock()
    }

    private fun cropAction(label: String) {
        val before = squareState()
        val area = rule.onNodeWithTag("picture-crop-area").fetchSemanticsNode()
        rule.runOnUiThread { area.config[SemanticsActions.CustomActions].single { it.label == label }.action() }
        rule.waitUntil(WAIT_MILLIS) { squareState() != before }
    }

    private fun squareState() =
        rule
            .onNodeWithTag("picture-crop-area")
            .fetchSemanticsNode()
            .config[SemanticsProperties.StateDescription]

    private fun assertCutFrom(
        jpeg: ByteArray?,
        isTop: Boolean,
    ) {
        val bitmap = BitmapFactory.decodeByteArray(jpeg!!, 0, jpeg.size)
        val colour = bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)
        assertTrue(Color.red(colour) > HIGH == isTop)
        assertTrue(Color.blue(colour) > HIGH == !isTop)
    }

    // C26: exactly the part in the square is stored, and only with Save.
    @Test
    fun c26_thePartInTheSquare_isStoredWithSave() {
        openFriends()
        openEditInfo()
        openPicture()
        choosePhoto()
        waitTag("picture-crop")
        rule.onNodeWithText("Crop picture").assertIsDisplayed()
        repeat(4) { cropAction("Move up") }
        cropAction("Make smaller")
        click("picture-crop-use")
        waitGone("picture-crop")
        assertFalse(has("picker-photo-tile"))
        assertArrayEquals(oldPhoto, savedPhoto("Aiko"))
        rule.onNodeWithTag("friend-save").assertIsEnabled()
        click("friend-save")
        waitGone("friend-save")
        assertCutFrom(savedPhoto("Aiko"), isTop = true)
    }

    // C27, C32: both backs reach the sheet, then the form; leaving without Save keeps the old picture.
    @Test
    fun c27_c32_backLeadsToTheSheetThenTheForm_andNothingIsStoredWithoutSave() {
        openFriends()
        openEditInfo()
        openPicture()
        val onScreenBack = {
            rule.onAllNodesWithContentDescription("Back").onLast().performClick()
            rule.waitForIdle()
        }
        listOf(::back, onScreenBack).forEach { goBack ->
            choosePhoto()
            waitTag("picture-crop")
            goBack()
            waitGone("picture-crop")
            rule.onNodeWithTag("picker-photo-tile").assertIsDisplayed()
            rule.onNodeWithTag("friend-save").assertIsNotEnabled()
        }
        choosePhoto()
        waitTag("picture-crop")
        click("picture-crop-use")
        waitGone("picture-crop")
        back()
        waitGone("friend-save")
        assertArrayEquals(oldPhoto, savedPhoto("Aiko"))
        // Opened again, the form starts from what is stored.
        rule.onNodeWithContentDescription("Edit", substring = true).performClick()
        waitTag("friend-save")
        rule.onNodeWithTag("friend-save").assertIsNotEnabled()
    }

    // C29
    @Test
    fun c29_aPhotoThatCannotBeRead_isSaidInTheSheet() {
        openFriends()
        openEditInfo()
        openPicture()
        choosePhoto(byteArrayOf(1, 2, 3))
        waitFor("Couldn’t use that photo. Try another.")
        assertFalse(has("picture-crop"))
        rule.onNodeWithTag("friend-save").assertIsNotEnabled()
    }

    // C30: the saved photo is in the tile, and can be removed.
    @Test
    fun c30_aSavedPhoto_isMarkedInTheSheet_andCanBeRemoved() {
        openFriends()
        openEditInfo()
        openPicture()
        rule.onNodeWithTag("picker-photo-tile").assertIsSelected()
        rule.onNodeWithTag("picker-remove").performScrollTo().performClick()
        waitGone("picker-photo-tile")
        assertArrayEquals(oldPhoto, savedPhoto("Aiko"))
        click("friend-save")
        waitGone("friend-save")
        assertFalse(friend("Aiko").hasPhoto)
    }

    // C31, Edit info: the lock hides the form; after the PIN it is there with the crop page, and no list in between.
    @Test
    fun c31_editInfo_isThereAfterThePin_withTextSquareAndPhoto() {
        openFriends(locked = true)
        openEditInfo()
        rule.onNodeWithTag("friend-note").performScrollTo().performTextReplacement("Likes tea")
        openPicture()
        choosePhoto(away = ::throughTheLock)
        waitTag("picture-crop")
        rule.onNodeWithTag("friend-note").assert(hasText("Likes tea"))

        // Locked a second time on the crop page itself: the square stays where it was put.
        cropAction("Move up")
        val moved = squareState()
        throughTheLock {}
        waitTag("picture-crop")
        assertEquals(moved, squareState())

        click("picture-crop-use")
        waitGone("picture-crop")
        rule.onNodeWithTag("friend-note").assert(hasText("Likes tea"))
        click("friend-save")
        waitGone("friend-save")
        assertEquals("Likes tea", friend("Aiko").note)
        assertFalse(oldPhoto.contentEquals(savedPhoto("Aiko")))
    }

    // State matrix, unlock: frame by frame, neither the friends list nor a form without its text.
    @Test
    fun c31_noFrameAfterThePin_showsTheListOrAnEmptyForm() {
        openFriends(locked = true)
        openEditInfo()
        rule.onNodeWithTag("friend-note").performScrollTo().performTextReplacement("Likes tea")
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        waitFor("5")
        repeat(5) { rule.onAllNodes(hasText("5") and hasClickAction())[0].performClick() }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onAllNodes(hasText("5") and hasClickAction())[0].performClick()
        var formFrames = 0
        repeat(60) {
            rule.mainClock.advanceTimeByFrame()
            rule.runOnIdle { }
            if (has("friend-note")) {
                formFrames++
                rule.onNodeWithTag("friend-note").assert(hasText("Likes tea"))
                rule.onNodeWithTag("friend-name").assert(hasText("Aiko"))
            } else {
                assertFalse("frame $it shows the page without its form", visibleText().any { t -> t == "Friends" })
            }
        }
        rule.mainClock.autoAdvance = true
        assertTrue("the form never came back", formFrames > 0)
    }

    private fun visibleText(): List<String> {
        val roots = rule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
        return roots.flatMap { it.texts() }
    }

    private fun androidx.compose.ui.semantics.SemanticsNode.texts(): List<String> =
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + children.flatMap { it.texts() }

    // C28, C31, New friend: the name is kept, and the keyboard stays down over the crop page.
    @Test
    fun c28_c31_newFriend_keepsItsName_andTheKeyboardStaysDown() {
        openFriends(locked = true)
        rule.onNodeWithContentDescription("Add friend", substring = true, ignoreCase = true).performClick()
        waitTag("friend-name")
        rule.onNodeWithTag("friend-name").assertIsFocused()
        rule.onNodeWithTag("friend-name").performTextReplacement("Mir")
        openPicture()
        choosePhoto(away = ::throughTheLock)
        waitTag("picture-crop")
        rule.onNodeWithTag("friend-name").assertIsNotFocused()
        rule.onNodeWithTag("friend-name").assert(hasText("Mir"))
        click("picture-crop-use")
        waitGone("picture-crop")
        rule.onNodeWithTag("friend-name").assertIsNotFocused()
        rule.onNodeWithTag("friend-save").performScrollTo().performClick()
        waitGone("friend-save")
        assertTrue(friend("Mir").hasPhoto)
    }

    private companion object {
        const val SIDE = 64
        const val HIGH = 150
    }
}
