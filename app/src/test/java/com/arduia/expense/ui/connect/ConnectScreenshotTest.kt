package com.arduia.expense.ui.connect

import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.cleardata.StateScreenshots
import com.arduia.expense.ui.preview.previewFound
import com.arduia.expense.ui.preview.previewPeople
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-5 R23-R27: what a code or file can turn out to be. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ScreenshotTests::class)
class ConnectScreenshotTest : StateScreenshots() {
    private val found = previewFound.copy(avatarIndex = 3)
    private val newFriend = found.copy(offered = null, isNew = true, people = previewPeople)
    private val worst = newFriend.copy(name = LONG, isSignedIn = true, isScanned = false, isAnother = true, hasFailed = true)

    private fun show(
        state: ConnectUi,
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(dark, fontScale) { ConnectScreen(state, ConnectActions()) }

    private fun refused(
        why: ConnectRefusal,
        isFile: Boolean = false,
    ) = ConnectUi.Refused(why, isFile, "Ken")

    @Test
    fun opening() = show(ConnectUi.Opening("Ken"))

    @Test
    fun opening_dark() = show(ConnectUi.Opening("Ken"), dark = true)

    @Test
    fun saved_friend() = show(found.copy(people = previewPeople))

    @Test
    fun saved_friend_dark() = show(found.copy(people = previewPeople), dark = true)

    @Test
    fun new_friend() = show(newFriend)

    @Test
    fun new_friend_dark() = show(newFriend, dark = true)

    @Test
    fun choose() = show(newFriend.copy(isChoosing = true))

    @Test
    fun choose_dark() = show(newFriend.copy(isChoosing = true), dark = true)

    @Test
    fun from_file() = show(found.copy(isScanned = false))

    @Test
    fun from_file_dark() = show(found.copy(isScanned = false), dark = true)

    @Test
    fun another_ken() = show(newFriend.copy(isAnother = true))

    @Test
    fun another_ken_dark() = show(newFriend.copy(isAnother = true), dark = true)

    @Test
    fun already() = show(ConnectUi.Already("Ken"))

    @Test
    fun already_dark() = show(ConnectUi.Already("Ken"), dark = true)

    @Test
    fun code_old() = show(refused(ConnectRefusal.TOO_OLD))

    @Test
    fun code_old_dark() = show(refused(ConnectRefusal.TOO_OLD), dark = true)

    @Test
    fun file_old() = show(refused(ConnectRefusal.TOO_OLD, isFile = true))

    @Test
    fun file_old_dark() = show(refused(ConnectRefusal.TOO_OLD, isFile = true), dark = true)

    @Test
    fun not_trusted() = show(refused(ConnectRefusal.NOT_TRUSTED))

    @Test
    fun not_trusted_dark() = show(refused(ConnectRefusal.NOT_TRUSTED), dark = true)

    @Test
    fun own() = show(refused(ConnectRefusal.OWN))

    @Test
    fun own_dark() = show(refused(ConnectRefusal.OWN), dark = true)

    @Test
    fun update() = show(refused(ConnectRefusal.NEWER_VERSION))

    @Test
    fun update_dark() = show(refused(ConnectRefusal.NEWER_VERSION), dark = true)

    @Test
    fun opening_without_a_name() = show(ConnectUi.Opening(null))

    @Test
    fun not_trusted_file() = show(refused(ConnectRefusal.NOT_TRUSTED, isFile = true))

    @Test
    fun own_file() = show(refused(ConnectRefusal.OWN, isFile = true))

    @Test
    fun update_file() = show(refused(ConnectRefusal.NEWER_VERSION, isFile = true))

    @Test
    fun could_not_check() = show(refused(ConnectRefusal.FAILED))

    @Test
    fun cannot_scan() = show(refused(ConnectRefusal.TOO_OLD).copy(canScan = false))

    @Test
    fun once_ended() = show(found.copy(isFixed = true))

    @Test
    fun another_ken_from_file() = show(newFriend.copy(isAnother = true, isScanned = false))

    @Test
    fun not_saved() = show(found.copy(hasFailed = true))

    @Test
    fun stress_font200() = show(worst, fontScale = 2f)

    @Test
    fun stress_font130() = show(worst, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_compact() = show(worst)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_landscape() = show(worst)

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_burmese() = show(worst, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_thai() = show(worst, fontScale = 1.3f)

    @Test
    fun stress_choose_font200() = show(newFriend.copy(isChoosing = true), fontScale = 2f)

    @Test
    fun stress_choose_font130() = show(newFriend.copy(isChoosing = true), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_choose_compact() = show(newFriend.copy(isChoosing = true))

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_choose_landscape() = show(newFriend.copy(isChoosing = true))

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_choose_burmese() = show(newFriend.copy(isChoosing = true), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_choose_thai() = show(newFriend.copy(isChoosing = true), fontScale = 1.3f)

    @Test
    fun stress_refused_font200() = show(refused(ConnectRefusal.NOT_TRUSTED), fontScale = 2f)

    @Test
    fun stress_refused_font130() = show(refused(ConnectRefusal.NOT_TRUSTED), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_refused_compact() = show(refused(ConnectRefusal.NOT_TRUSTED))

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_refused_landscape() = show(refused(ConnectRefusal.NOT_TRUSTED))

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_refused_burmese() = show(refused(ConnectRefusal.NOT_TRUSTED), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_refused_thai() = show(refused(ConnectRefusal.NOT_TRUSTED), fontScale = 1.3f)

    private companion object {
        const val LONG = "Alexandria Montgomery-Whitfiel"
    }
}
