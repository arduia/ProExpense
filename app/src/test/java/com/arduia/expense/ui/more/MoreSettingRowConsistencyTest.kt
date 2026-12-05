package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.preview.MoreSettingKind
import com.arduia.expense.ui.preview.MoreSettingRowUi
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.absoluteValue

/**
 * REQ-NOTIF-1 R3, C20: the Notifications toggle row sits in the settings card between Nav rows. The
 * Switch's own 48dp floor once made toggle rows ~12dp taller than their siblings; the row is now
 * the switch's touch target, so heights match and a tap anywhere on the row flips it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class MoreSettingRowConsistencyTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun setRows() {
        rule.setContent {
            var on by remember { mutableStateOf(false) }
            ProExpenseTheme {
                Column {
                    MoreSettingRow(
                        setting =
                            MoreSettingRowUi("theme", ProIconGlyph.Sparkle, "Theme", "System", MoreSettingKind.Nav),
                        onClick = {},
                        onToggle = {},
                    )
                    MoreSettingRow(
                        setting =
                            MoreSettingRowUi(
                                "notifications",
                                ProIconGlyph.Bell,
                                "Notifications",
                                kind = MoreSettingKind.Toggle,
                                toggleOn = on,
                            ),
                        onClick = {},
                        onToggle = { on = it },
                    )
                }
            }
        }
    }

    @Test
    fun toggleRow_matchesNavRowHeight() {
        setRows()
        val nav = rule.onNodeWithText("Theme").getUnclippedBoundsInRoot().height
        val toggle = rule.onNodeWithText("Notifications").getUnclippedBoundsInRoot().height
        assertTrue("toggle row $toggle vs nav row $nav", (nav - toggle).value.absoluteValue < 1f)
    }

    @Test
    fun tappingRowLabel_flipsSwitch() {
        setRows()
        rule.onNodeWithText("Notifications").assertIsOff().performClick()
        rule.onNodeWithText("Notifications").assertIsOn()
    }

    // At 200% text the value moves under the label instead of squeezing it to "Goo…".
    @Test
    fun largeText_stacksValueUnderLabel() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                ProExpenseTheme {
                    MoreSettingRow(
                        setting =
                            MoreSettingRowUi(
                                "sync",
                                ProIconGlyph.Note,
                                "Google Drive Sync",
                                "Not connected",
                                MoreSettingKind.Nav,
                            ),
                        onClick = {},
                        onToggle = {},
                    )
                }
            }
        }
        val label = rule.onNodeWithText("Google Drive Sync", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val value = rule.onNodeWithText("Not connected", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("value top ${value.top} should be below label bottom ${label.bottom}", value.top >= label.bottom)
    }
}
