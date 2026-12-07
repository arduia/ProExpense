package com.arduia.expense.ui.a11y

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.catalog.uiCatalogSections
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-UI-2 R1 / C1 and R3 / C3 (spec 17 annotation 6): every clickable, selectable or toggleable
 * node on every screen state in the UI catalog has a touch area of at least 48×48dp and a label a
 * screen reader can announce — at 100%, 130% and 200% text and on a small 360×640 phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class HitAreaTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val interactive =
        SemanticsMatcher("is interactive") { node ->
            SemanticsActions.OnClick in node.config ||
                SemanticsActions.OnLongClick in node.config ||
                SemanticsProperties.ToggleableState in node.config
        }

    @Test
    fun c1_everyInteractiveNode_onEveryCatalogScreen_isAtLeast48dp() = assertCatalogClean()

    @Test
    @Config(fontScale = 1.3f)
    fun c1_atFontScale130_targetsStayAtLeast48dp() = assertCatalogClean()

    @Test
    @Config(fontScale = 2.0f)
    fun c1_atFontScale200_targetsStayAtLeast48dp() = assertCatalogClean()

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun c1_onACompactPhone_targetsStayAtLeast48dp() = assertCatalogClean()

    // Compose already extends a small clickable's touch bounds to 48dp, so the size check guards
    // the cases it can't extend (a target squeezed by a neighbour); the label check must still bite.
    @Test
    fun walker_flagsAnUnlabelledTarget() {
        val findings = findingsFor { Box(Modifier.size(24.dp).clickable {}) }

        assertEquals(1, findings.size)
        assertTrue("no label" in findings.single())
    }

    private fun assertCatalogClean() {
        val entries =
            uiCatalogSections().flatMap { section ->
                section.entries.map { "${section.id}/${it.id}" to it.content }
            }
        val findings = findingsFor(entries)
        assertTrue(
            "Interactive nodes under ${MIN_DP.toInt()}dp or without a label (${findings.size}):\n" +
                findings.distinct().joinToString("\n"),
            findings.isEmpty(),
        )
    }

    private fun findingsFor(content: @Composable () -> Unit): List<String> = findingsFor(listOf("probe" to content))

    private fun findingsFor(entries: List<Pair<String, @Composable () -> Unit>>): List<String> {
        var current by mutableStateOf<(@Composable () -> Unit)?>(null)
        rule.setContent {
            ProExpenseTheme {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { current?.invoke() }
            }
        }
        val density = rule.density.density
        val findings = mutableListOf<String>()
        entries.forEach { (id, content) ->
            rule.runOnUiThread { current = content }
            rule.waitForIdle()
            rule
                .onAllNodes(interactive, useUnmergedTree = true)
                .fetchSemanticsNodes()
                .filter { it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f }
                .forEach { node ->
                    val w = node.touchBoundsInRoot.width / density
                    val h = node.touchBoundsInRoot.height / density
                    // A target cut off at the viewport edge scrolls into full view; its clipped
                    // touch bounds say nothing about its real size.
                    val cutOff =
                        node.boundsInRoot.width < node.size.width - 1 ||
                            node.boundsInRoot.height < node.size.height - 1
                    val label = node.label()
                    if (!cutOff && (w < MIN_DP - TOLERANCE_DP || h < MIN_DP - TOLERANCE_DP)) {
                        findings += "$id: '${label ?: "#${node.id}"}' ${w.toInt()}x${h.toInt()}dp"
                    }
                    if (label == null && !node.isTouchScrim(density)) {
                        findings += "$id: #${node.id} ${w.toInt()}x${h.toInt()}dp has no label"
                    }
                }
        }
        return findings
    }

    private fun SemanticsNode.label(): String? =
        generateSequence(listOf(this)) { level -> level.flatMap { it.children }.ifEmpty { null } }
            .flatten()
            .flatMap { node ->
                listOfNotNull(
                    node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" "),
                    node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" "),
                    node.config.getOrNull(SemanticsProperties.StateDescription),
                    node.config.getOrNull(SemanticsProperties.EditableText)?.text,
                )
            }.joinToString(" ")
            .take(DESCRIBE_CHARS)
            .ifBlank { null }

    // A full-screen touch-swallowing scrim (PIN, pickers, dialogs) is meant to be silent.
    private fun SemanticsNode.isTouchScrim(density: Float): Boolean =
        size.width / density >= SCRIM_MIN_DP && size.height / density >= SCRIM_MIN_DP

    private companion object {
        const val MIN_DP = 48f
        const val TOLERANCE_DP = 0.5f
        const val DESCRIBE_CHARS = 40
        const val SCRIM_MIN_DP = 300f
    }
}
