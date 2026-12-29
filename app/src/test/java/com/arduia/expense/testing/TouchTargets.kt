package com.arduia.expense.testing

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import java.io.File

/** A row, a framed tile or an icon button: Compose pads anything this size to a 48dp touch area. */
private const val MIN_CONTROL_DP = 43.5f

/** A chip or tab draws its own pill, and the pill carries the ripple. */
private const val MIN_PILL_DP = 30.5f

private val baseline: Set<String> by lazy {
    object {}
        .javaClass
        .getResourceAsStream("/touch-target-baseline.txt")
        ?.bufferedReader()
        ?.readLines()
        .orEmpty()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .toSet()
}

/**
 * Fails when something clickable on the captured screen is too small to tap or to show its ripple.
 * The measured size is the clickable node's own, which is where the ripple is drawn: room reserved
 * around it does not count. Old cases are listed in `touch-target-baseline.txt`; fix a new one
 * instead of adding it there.
 */
internal fun assertTouchTargets(root: SemanticsNode) {
    val screen =
        Throwable()
            .stackTrace
            .firstOrNull { it.className.endsWith("ScreenshotTest") }
            ?.className
            ?.substringAfterLast('.')
            .orEmpty()
    val small = mutableMapOf<String, String>()
    collectSmall(root, screen, small)
    System.getenv("TOUCH_TARGET_REPORT")?.let { path ->
        small.keys.forEach { File(path).appendText("$it\n") }
        return
    }
    val new = small.filterKeys { it !in baseline }
    if (new.isNotEmpty()) {
        val lines = new.entries.joinToString("\n") { "  ${it.value}  ${it.key}" }
        throw AssertionError("Controls too small to tap (CONTRIBUTING.md, touch targets):\n$lines")
    }
}

private fun collectSmall(
    node: SemanticsNode,
    screen: String,
    into: MutableMap<String, String>,
) {
    if (node.config.getOrNull(SemanticsActions.OnClick) != null && node.size.width > 0 && node.size.height > 0) {
        val density = node.layoutInfo.density.density
        val width = node.size.width / density
        val height = node.size.height / density
        val role = node.config.getOrNull(SemanticsProperties.Role)
        // A category chip that can be chosen with others is a checkbox with its label inside its own pill.
        val isChoiceChip = role == Role.Checkbox && node.config.getOrNull(SemanticsProperties.Text) != null
        val isPill = role == Role.Tab || role == Role.RadioButton || isChoiceChip
        val min = if (isPill) MIN_PILL_DP else MIN_CONTROL_DP
        if (width < min || height < min) {
            val label = labelOf(node).replace(Regex("\\d[\\d,.]*"), "#").replace('\n', ' ')
            into["$screen|$label"] = "${width.toInt()}x${height.toInt()}dp"
        }
    }
    node.children.forEach { collectSmall(it, screen, into) }
}

private fun labelOf(node: SemanticsNode): String {
    val own =
        node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
            ?: node.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
    val field = if (node.config.getOrNull(SemanticsActions.SetText) != null) "[field] " else ""
    return field + (own ?: node.children.joinToString(" ") { labelOf(it) })
}
