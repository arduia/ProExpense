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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.preview.MoreSettingGroup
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
                            MoreSettingRowUi(
                                "theme",
                                ProIconGlyph.Sparkle,
                                "Theme",
                                MoreSettingGroup.General,
                                "System",
                                MoreSettingKind.Nav,
                            ),
                        onClick = {},
                        onToggle = {},
                    )
                    MoreSettingRow(
                        setting =
                            MoreSettingRowUi(
                                "notifications",
                                ProIconGlyph.Bell,
                                "Notifications",
                                MoreSettingGroup.Alerts,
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
                                ProIconGlyph.Cloud,
                                "Cloud sync",
                                MoreSettingGroup.YourData,
                                "Not connected",
                                MoreSettingKind.Nav,
                            ),
                        onClick = {},
                        onToggle = {},
                    )
                }
            }
        }
        val label = rule.onNodeWithText("Cloud sync", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val value = rule.onNodeWithText("Not connected", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("value top ${value.top} should be below label bottom ${label.bottom}", value.top >= label.bottom)
    }

    // REQ-SYNC-3 R40: the switch does not make the row taller, and both halves can be tapped.
    @Test
    fun cloudRow_matchesNavRowHeight_withATargetForEachHalf() {
        rule.setContent {
            ProExpenseTheme {
                Column {
                    MoreSettingRow(
                        setting =
                            MoreSettingRowUi(
                                "theme",
                                ProIconGlyph.Sparkle,
                                "Theme",
                                MoreSettingGroup.General,
                                "System",
                            ),
                        onClick = {},
                        onToggle = {},
                    )
                    MoreCloudSyncRow(ProIconGlyph.Cloud, previewCloudSynced, {}, {}, {})
                }
            }
        }
        val nav = rule.onNodeWithText("Theme").getUnclippedBoundsInRoot()
        val open = rule.onNodeWithTag(CLOUD_SYNC_ROW_TAG).getUnclippedBoundsInRoot()
        val switch = rule.onNodeWithTag(CLOUD_SYNC_SWITCH_TAG).getUnclippedBoundsInRoot()
        assertTrue("cloud ${open.height} vs nav ${nav.height}", (nav.height - open.height).value.absoluteValue < 1f)
        assertTrue("switch ${switch.width} x ${switch.height}", switch.width >= 48.dp && switch.height >= 48.dp)
        assertTrue("the halves touch and do not overlap", open.right <= switch.left)
        assertTrue("the switch ends where the row ends", (nav.right - switch.right).value.absoluteValue < 1f)
    }
}
