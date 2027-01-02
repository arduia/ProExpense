package com.arduia.expense.ui.connect

import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.cleardata.StateScreenshots
import com.arduia.expense.ui.preview.previewCodeText
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-5 R26: the friend still needs the user's code. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ScreenshotTests::class)
class AlmostConnectedScreenshotTest : StateScreenshots() {
    private val waiting = AlmostUi("Ken", previewCodeText)

    private fun show(
        state: AlmostUi,
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(dark, fontScale) { AlmostConnectedScreen(state, AlmostActions()) }

    @Test
    fun almost() = show(waiting)

    @Test
    fun almost_dark() = show(waiting, dark = true)

    @Test
    fun almost_done() = show(waiting.copy(isDone = true))

    @Test
    fun stress_font200() = show(waiting.copy(friendName = "Alexandria Montgomery-Whitfiel"), fontScale = 2f)

    @Test
    fun stress_font130() = show(waiting.copy(friendName = "Alexandria Montgomery-Whitfiel"), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_compact() = show(waiting.copy(friendName = "Alexandria Montgomery-Whitfiel"))

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_landscape() = show(waiting.copy(friendName = "Alexandria Montgomery-Whitfiel"))

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_burmese() = show(waiting.copy(friendName = "Alexandria Montgomery-Whitfiel"), fontScale = 1.3f)

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_thai() = show(waiting.copy(friendName = "Alexandria Montgomery-Whitfiel"), fontScale = 1.3f)
}
