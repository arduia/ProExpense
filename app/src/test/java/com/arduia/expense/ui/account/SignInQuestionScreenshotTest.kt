package com.arduia.expense.ui.account

import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.SignInQuestion
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.cleardata.StateScreenshots
import com.arduia.expense.ui.preview.previewAccountSignedIn
import com.arduia.expense.ui.preview.previewQuestion
import com.arduia.expense.ui.preview.previewRecorded
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-5 R7-R10: every state of the question after signing in. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ScreenshotTests::class)
class SignInQuestionScreenshotTest : StateScreenshots() {
    private fun show(
        question: SignInQuestion,
        isApart: Boolean = false,
        email: String? = "maya@example.com",
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(dark, fontScale) {
        YourAccountScreen(previewAccountSignedIn, AccountActions())
        SignInQuestionSheet(question, SignInQuestionActions(), isApart, listOf("Min"), email)
    }

    private val everything = SignInQuestion.Add(null, DataAmounts(DataKind.entries.associateWith { 2 }, 1, 1, friends = 9))

    @Test
    fun what_was_done() = show(previewQuestion)

    @Test
    fun what_was_done_dark() = show(previewQuestion, dark = true)

    @Test
    fun adding() = show(SignInQuestion.Adding)

    @Test
    fun adding_dark() = show(SignInQuestion.Adding, dark = true)

    @Test
    fun not_added() = show(SignInQuestion.NotAdded(CloudNeed.CONNECTION))

    @Test
    fun not_added_dark() = show(SignInQuestion.NotAdded(CloudNeed.CONNECTION), dark = true)

    @Test
    fun keep_apart() = show(previewQuestion, isApart = true)

    @Test
    fun keep_apart_dark() = show(previewQuestion, isApart = true, dark = true)

    @Test
    fun other_profile() = show(SignInQuestion.OtherProfile("Maya", previewRecorded))

    @Test
    fun other_profile_dark() = show(SignInQuestion.OtherProfile("Maya", previewRecorded), dark = true)

    @Test
    fun every_kind() = show(everything)

    @Test
    fun every_kind_font200() = show(everything, fontScale = 2f)

    @Test
    fun stress_font200() = show(previewQuestion, fontScale = 2f)

    @Test
    fun stress_font130() = show(previewQuestion, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_compact() = show(previewQuestion)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_landscape() = show(previewQuestion)

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_burmese() = show(previewQuestion, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_thai() = show(previewQuestion, fontScale = 1.3f)
}
