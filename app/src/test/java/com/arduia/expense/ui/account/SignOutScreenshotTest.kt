package com.arduia.expense.ui.account

import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.SignOutState
import com.arduia.expense.data.UnsentEntries
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.cleardata.StateScreenshots
import com.arduia.expense.ui.preview.previewAccountSignedIn
import com.arduia.expense.ui.preview.previewUnsent
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-5 R12-R15: every state of signing out, over Your account. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ScreenshotTests::class)
class SignOutScreenshotTest : StateScreenshots() {
    private fun show(
        state: SignOutState,
        isAsked: Boolean = false,
        isRemoving: Boolean = true,
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(dark, fontScale) {
        YourAccountScreen(previewAccountSignedIn, AccountActions())
        SignOutSheet(state, SignOutChoice(isRemoving, isAsked), SignOutActions())
        if (state == SignOutState.Removing) SigningOutPage()
    }

    private val unsaved = SignOutState.Unsaved(previewUnsent)
    private val failed = SignOutState.NotSaved(CloudNeed.CONNECTION, previewUnsent)

    @Test
    fun checking() = show(SignOutState.Checking)

    @Test
    fun checking_dark() = show(SignOutState.Checking, dark = true)

    @Test
    fun saved() = show(SignOutState.Saved)

    @Test
    fun saved_dark() = show(SignOutState.Saved, dark = true)

    @Test
    fun unsaved() = show(unsaved)

    @Test
    fun unsaved_dark() = show(unsaved, dark = true)

    @Test
    fun saving_failed() = show(failed)

    @Test
    fun saving_failed_dark() = show(failed, dark = true)

    @Test
    fun only_copy() = show(SignOutState.OnlyCopy)

    @Test
    fun only_copy_dark() = show(SignOutState.OnlyCopy, dark = true)

    @Test
    fun asked_once_more() = show(unsaved, isAsked = true)

    @Test
    fun asked_once_more_dark() = show(unsaved, isAsked = true, dark = true)

    @Test
    fun only_copy_asked() = show(SignOutState.OnlyCopy, isAsked = true)

    @Test
    fun only_copy_asked_dark() = show(SignOutState.OnlyCopy, isAsked = true, dark = true)

    @Test
    fun account_not_saved() = show(SignOutState.AccountNotSaved())

    @Test
    fun account_not_saved_dark() = show(SignOutState.AccountNotSaved(), dark = true)

    @Test
    fun leaving() = show(SignOutState.Leaving)

    @Test
    fun leaving_dark() = show(SignOutState.Leaving, dark = true)

    @Test
    fun removing() = show(SignOutState.Removing)

    @Test
    fun removing_dark() = show(SignOutState.Removing, dark = true)

    @Test
    fun saved_keeping() = show(SignOutState.Saved, isRemoving = false)

    @Test
    fun not_proven() = show(SignOutState.NotSaved(CloudNeed.ACCESS, UnsentEntries()))

    @Test
    fun account_needs_access() = show(SignOutState.AccountNotSaved(CloudNeed.ACCESS))

    @Test
    fun stress_account_font200() = show(SignOutState.AccountNotSaved(), fontScale = 2f)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_account_landscape() = show(SignOutState.AccountNotSaved())

    @Test
    fun stress_font200() = show(failed, fontScale = 2f)

    @Test
    fun stress_font130() = show(failed, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_compact() = show(failed)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_landscape() = show(failed)

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_burmese() = show(failed, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_thai() = show(failed, fontScale = 1.3f)
}
