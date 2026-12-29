package com.arduia.expense.testing

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.design.ProCheckbox
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.proCircularRippleClickable
import com.arduia.expense.ui.design.proIconClickable
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

// CONTRIBUTING.md, touch targets: the click and ripple of a small control are full size, and the check that says so works.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class TouchTargetsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun anIconButtonsClickAndRippleAreFullSizeAndItsGlyphEdgeIsNotTheLimit() {
        var clicks = 0
        rule.setContent {
            ProExpenseTheme {
                ProIcon(
                    glyph = ProIconGlyph.Trash,
                    contentDescription = "Remove",
                    size = 16.dp,
                    modifier = Modifier.padding(40.dp).proIconClickable(onClick = { clicks++ }),
                )
            }
        }

        rule.onNodeWithContentDescription("Remove").assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
        rule.onNodeWithContentDescription("Remove").performTouchInput {
            down(topLeft.copy(x = 4f, y = height / 2f))
            up()
        }
        rule.runOnIdle { assertEquals(1, clicks) }
    }

    @Test
    fun aCheckboxKeepsItsMarkSizeInTheLayoutWithAFullSizeTarget() {
        rule.setContent {
            ProExpenseTheme {
                ProCheckbox(checked = false, onCheckedChange = {}, contentDescription = "Bought")
            }
        }

        rule.onNodeWithContentDescription("Bought").assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
    }

    @Test
    fun theScreenCheckFailsOnAControlTheSizeOfItsIcon() {
        rule.setContent {
            Box(Modifier.size(16.dp).proCircularRippleClickable(onClick = {}))
        }
        val root = rule.onRoot().fetchSemanticsNode()

        assertThrows(AssertionError::class.java) { assertTouchTargets(root) }
    }

    @Test
    fun everyScreenshotGoesThroughTheCheck() {
        val bypassing =
            File("src/test/java")
                .walk()
                .filter { it.extension == "kt" && it.parentFile?.name != "testing" }
                .filter { file -> Regex("captureRoboImage\\s*\\(").containsMatchIn(file.readText()) }
                .map { it.name }
                .toList()

        assertEquals(emptyList<String>(), bypassing)
    }
}
