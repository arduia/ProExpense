package com.arduia.expense.ui.connect

import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.cleardata.StateScreenshots
import com.arduia.expense.ui.more.ProfilePictureUi
import com.arduia.expense.ui.preview.previewCodeText
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-5 R21, R22, R35: every state of Your code and its two sheets. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ScreenshotTests::class)
class YourCodeScreenshotTest : StateScreenshots() {
    private val own = CodeUi("Alex", ProfilePictureUi(avatarIndex = 5), previewCodeText)

    private fun show(
        state: CodeUi,
        dark: Boolean = false,
        fontScale: Float = 1f,
        send: SendUi? = null,
        name: NameUi? = null,
    ) = capture(dark, fontScale) {
        YourCodeScreen(state, CodeActions())
        SendSheet(send, SendActions())
        AddNameSheet(name != null, name ?: NameUi(), {}, {}, {})
    }

    @Test
    fun own() = show(own)

    @Test
    fun own_dark() = show(own, dark = true)

    @Test
    fun no_scanner() = show(own.copy(canScan = false))

    @Test
    fun no_scanner_dark() = show(own.copy(canScan = false), dark = true)

    @Test
    fun no_name() = show(CodeUi(), name = NameUi())

    @Test
    fun no_name_dark() = show(CodeUi(), name = NameUi(), dark = true)

    @Test
    fun send() = show(own, send = SendUi("Alex.proexpense"))

    @Test
    fun send_dark() = show(own, send = SendUi("Alex.proexpense"), dark = true)

    @Test
    fun code_being_made() = show(own.copy(code = null))

    @Test
    fun send_being_made() = show(own, send = SendUi())

    @Test
    fun send_failed() = show(own, send = SendUi(hasFailed = true))

    @Test
    fun name_not_saved() = show(CodeUi(), name = NameUi("Alex", hasFailed = true))

    @Test
    fun stress_font200() = show(own.copy(canScan = false), fontScale = 2f)

    @Test
    fun stress_font130() = show(own.copy(canScan = false), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_compact() = show(own.copy(canScan = false))

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_landscape() = show(own.copy(canScan = false))

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_burmese() = show(own.copy(canScan = false), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_thai() = show(own.copy(canScan = false), fontScale = 1.3f)

    @Test
    fun stress_send_font200() = show(own, send = SendUi("Alex.proexpense"), fontScale = 2f)

    @Test
    fun stress_send_font130() = show(own, send = SendUi("Alex.proexpense"), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_send_compact() = show(own, send = SendUi("Alex.proexpense"))

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_send_landscape() = show(own, send = SendUi("Alex.proexpense"))

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_send_burmese() = show(own, send = SendUi("Alex.proexpense"), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_send_thai() = show(own, send = SendUi("Alex.proexpense"), fontScale = 1.3f)

    @Test
    fun stress_name_font200() = show(CodeUi(), name = NameUi("Alexandria", hasFailed = true), fontScale = 2f)

    @Test
    fun stress_name_font130() = show(CodeUi(), name = NameUi("Alexandria", hasFailed = true), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_name_compact() = show(CodeUi(), name = NameUi("Alexandria", hasFailed = true))

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_name_landscape() = show(CodeUi(), name = NameUi("Alexandria", hasFailed = true))

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_name_burmese() = show(CodeUi(), name = NameUi("Alexandria", hasFailed = true), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_name_thai() = show(CodeUi(), name = NameUi("Alexandria", hasFailed = true), fontScale = 1.3f)
}
