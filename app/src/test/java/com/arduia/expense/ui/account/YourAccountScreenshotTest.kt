package com.arduia.expense.ui.account

import com.arduia.expense.domain.Account
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.cleardata.StateScreenshots
import com.arduia.expense.ui.more.ProfileEditorState
import com.arduia.expense.ui.more.ProfilePictureUi
import com.arduia.expense.ui.preview.previewAccount
import com.arduia.expense.ui.preview.previewAccountAdded
import com.arduia.expense.ui.preview.previewAccountSignedIn
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-5 R1-R3, R11: every state of Your account. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ScreenshotTests::class)
class YourAccountScreenshotTest : StateScreenshots() {
    private fun show(
        state: AccountUi,
        dark: Boolean = false,
        fontScale: Float = 1f,
        profile: ProfileEditorState = previewProfile,
    ) = capture(dark, fontScale) { YourAccountScreen(state, AccountActions(), profile = profile) }

    private val naming = previewProfile.copy(isNaming = true)
    private val typed = naming.copy(name = "Ken T")
    private val longName = "Maximiliana Montgomery-Harring"

    private fun naming(
        profile: ProfileEditorState,
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) = show(previewAccountSignedIn, dark, fontScale, profile)

    private fun status(status: AccountStatus) = previewAccountSignedIn.copy(status = status)

    @Test
    fun anonymous() = show(previewAccount)

    @Test
    fun anonymous_dark() = show(previewAccount, dark = true)

    @Test
    fun signed_in() = show(previewAccountSignedIn)

    @Test
    fun signed_in_dark() = show(previewAccountSignedIn, dark = true)

    @Test
    fun after_adding() = show(previewAccountAdded)

    @Test
    fun after_adding_dark() = show(previewAccountAdded, dark = true)

    @Test
    fun no_access() = show(status(AccountStatus.NO_ACCESS))

    @Test
    fun no_access_dark() = show(status(AccountStatus.NO_ACCESS), dark = true)

    @Test
    fun pin_needed() = show(status(AccountStatus.PIN_NEEDED))

    @Test
    fun pin_needed_dark() = show(status(AccountStatus.PIN_NEEDED), dark = true)

    @Test
    fun looking() = show(status(AccountStatus.LOOKING))

    @Test
    fun looking_dark() = show(status(AccountStatus.LOOKING), dark = true)

    @Test
    fun offline() = show(status(AccountStatus.OFFLINE))

    @Test
    fun offline_dark() = show(status(AccountStatus.OFFLINE), dark = true)

    @Test
    fun not_kept() = show(status(AccountStatus.NOT_KEPT))

    @Test
    fun not_kept_dark() = show(status(AccountStatus.NOT_KEPT), dark = true)

    @Test
    fun failed() = show(status(AccountStatus.FAILED))

    @Test
    fun failed_dark() = show(status(AccountStatus.FAILED), dark = true)

    @Test
    fun saved_just_now() {
        val now = previewAccountSignedIn.account?.copy(savedAtEpochMillis = System.currentTimeMillis())
        show(previewAccountSignedIn.copy(account = now))
    }

    @Test
    fun not_known_yet() = show(previewAccount.copy(isSignedIn = null, status = null, isGoogleOffered = false))

    @Test
    fun without_google() = show(previewAccount.copy(isGoogleOffered = false))

    @Test
    fun no_name() = show(AccountUi(picture = ProfilePictureUi(), account = Account("c7f4"), isSignedIn = false))

    @Test
    fun name_open() = naming(naming)

    @Test
    fun name_open_dark() = naming(naming, dark = true)

    @Test
    fun name_typed() = naming(typed)

    @Test
    fun name_typed_dark() = naming(typed, dark = true)

    @Test
    fun name_not_saved() = naming(typed.copy(saveFailed = true))

    @Test
    fun name_not_saved_dark() = naming(typed.copy(saveFailed = true), dark = true)

    @Test
    fun name_empty() = naming(naming.copy(name = ""))

    @Test
    fun name_long() = show(previewAccountSignedIn.copy(name = longName))

    @Test
    fun name_long_dark() = show(previewAccountSignedIn.copy(name = longName), dark = true)

    @Test
    fun name_font200() = naming(typed.copy(name = longName, saveFailed = true), fontScale = 2f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun name_compact() = naming(typed.copy(saveFailed = true))

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun name_landscape() = naming(typed.copy(saveFailed = true))

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun name_burmese() = naming(typed, fontScale = 1.3f)

    @Test
    fun stress_font200() = show(status(AccountStatus.NO_ACCESS), fontScale = 2f)

    @Test
    fun stress_font130() = show(status(AccountStatus.NO_ACCESS), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_compact() = show(status(AccountStatus.NO_ACCESS))

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_landscape() = show(status(AccountStatus.NO_ACCESS))

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_burmese() = show(status(AccountStatus.NO_ACCESS), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_thai() = show(status(AccountStatus.NO_ACCESS), fontScale = 1.3f)
}
