package com.arduia.expense.ui.account

import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.testPhoto
import com.arduia.expense.ui.cleardata.StateScreenshots
import com.arduia.expense.ui.more.ProfilePictureUi
import com.arduia.expense.ui.preview.previewAccount
import com.arduia.expense.ui.preview.previewAccountSignedIn
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-5 R17-R20: Your account as friends see it, Account details and the account name. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ScreenshotTests::class)
class VisibleScreenshotTest : StateScreenshots() {
    private fun show(
        state: AccountUi,
        page: AccountPageUi = AccountPageUi(isFriendsView = true),
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(dark, fontScale) { YourAccountScreen(state, AccountActions(), page = page) }

    private val withEmail =
        previewAccountSignedIn.copy(account = previewAccountSignedIn.account?.copy(isEmailVisible = true))
    private val details = AccountPageUi(sheet = AccountSheet.DETAILS)
    private val naming = AccountPageUi(sheet = AccountSheet.ACCOUNT_NAME)

    @Test
    fun anonymous() = show(previewAccount)

    @Test
    fun anonymous_dark() = show(previewAccount, dark = true)

    @Test
    fun email_hidden() = show(previewAccountSignedIn)

    @Test
    fun email_hidden_dark() = show(previewAccountSignedIn, dark = true)

    @Test
    fun email_shown() = show(withEmail)

    @Test
    fun email_shown_dark() = show(withEmail, dark = true)

    // The code carries an avatar or the initial, never the photo.
    @Test
    fun photo_not_shown() = show(previewAccount.copy(picture = ProfilePictureUi(photo = testPhoto())))

    @Test
    fun photo_not_shown_dark() {
        show(previewAccount.copy(picture = ProfilePictureUi(photo = testPhoto())), dark = true)
    }

    @Test
    fun details_open() = show(previewAccountSignedIn, details)

    @Test
    fun details_open_dark() = show(previewAccountSignedIn, details, dark = true)

    @Test
    fun account_name() = show(previewAccountSignedIn, naming)

    @Test
    fun account_name_dark() = show(previewAccountSignedIn, naming, dark = true)

    @Test
    fun account_name_typed() = show(previewAccountSignedIn, naming.copy(accountName = "Ken's wallet"))

    @Test
    fun account_name_typed_dark() = show(previewAccountSignedIn, naming.copy(accountName = "Ken's wallet"), dark = true)

    @Test
    fun account_name_emoji() {
        show(previewAccount, naming.copy(accountName = "Ken", problem = AccountNameProblem.EMOJI))
    }

    @Test
    fun account_name_not_saved() {
        show(previewAccount, naming.copy(accountName = "Ken", problem = AccountNameProblem.NOT_SAVED))
    }

    @Test
    fun details_named() {
        val named = previewAccount.account?.copy(accountName = "Ken's wallet")
        show(previewAccount.copy(account = named), details)
    }

    @Test
    fun details_font200() = show(previewAccount, details, fontScale = 2f)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun account_name_landscape() = show(previewAccount, naming)

    @Test
    fun stress_font200() = show(withEmail, fontScale = 2f)

    @Test
    fun stress_font130() = show(withEmail, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_compact() = show(withEmail)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_landscape() = show(withEmail)

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_burmese() = show(withEmail, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_thai() = show(withEmail, fontScale = 1.3f)
}
