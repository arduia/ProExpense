package com.arduia.expense.ui.design

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import kotlin.math.max

/** A tappable action on a toast, e.g. Undo. */
class ProToastAction(
    val label: String,
    val onClick: () -> Unit,
)

/**
 * One toast (REQ-UI-5). Two toasts with the same text are still two events, so equality is by
 * identity; create it where the event happens, or `remember` it by the event. [action] belongs to this
 * message, so an old action can never sit under a new one.
 */
@Stable
class ProToastData(
    val kind: ProToastKind,
    val text: String,
    /** Never broken over two lines and never cut (R4). */
    val amount: String? = null,
    val detail: String? = null,
    val action: ProToastAction? = null,
    /** A small green mark that draws itself, for something reached (REQ-HOME-6 R6). Only with [ProToastKind.Done]. */
    val celebrates: Boolean = false,
)

/** The bar itself; screens show it through [ProToastHost]. */
@Composable
fun ProToast(
    toast: ProToastData,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.toast
    val action = toast.action
    val lineHeight =
        with(LocalDensity.current) {
            ProExpenseTheme.typography.bodySemiBold.lineHeight
                .toPx()
        }
    val gap = with(LocalDensity.current) { dimens.space12.roundToPx() }
    val policy = remember(lineHeight, gap) { toastBodyPolicy(gap, lineHeight * MAX_LINES_BESIDE_ACTION) }

    Box(
        modifier =
            modifier
                .widthIn(max = dimens.toastMaxWidth)
                .fillMaxWidth()
                .proToastShadow(shape)
                .background(colors.onSurface, shape)
                .heightIn(min = dimens.toastMinHeight)
                // The action's own padding reaches the bar's end, so its label lines up at 16dp.
                .padding(start = dimens.space12, end = if (action != null) dimens.space8 else dimens.space16),
        contentAlignment = Alignment.CenterStart,
    ) {
        Layout(
            content = {
                if (toast.celebrates) CelebratingTick(toast) else ToastIcon(toast.kind)
                ToastText(toast, onDismiss)
                if (action != null) {
                    ProTextAction(
                        text = action.label,
                        onClick = action.onClick,
                        style = ProExpenseTheme.typography.bodySemiBold.copy(fontWeight = FontWeight.Bold),
                        color = colors.toastAction,
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            measurePolicy = policy,
        )
    }
}

@Composable
private fun ToastIcon(kind: ProToastKind) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Box(
        modifier = Modifier.size(dimens.space28).background(colors.toastDisc, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(glyph = kind.glyph(), contentDescription = null, tint = kind.tint(), size = dimens.iconInline)
    }
}

/** The tick on a solid green disc with a soft ring; it draws itself once, when the bar has come up. */
@Composable
private fun CelebratingTick(toast: ProToastData) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val drawn = remember(toast) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(toast) {
        drawn.animateTo(
            1f,
            tween(motion.screenDurationMillis, delayMillis = motion.fadeDurationMillis, motion.standardEasing),
        )
    }
    val halo = dimens.space4
    Box(
        modifier =
            Modifier
                .size(dimens.space28)
                .drawBehind { drawCircle(colors.toastDoneHalo, size.minDimension / 2 + halo.toPx()) }
                .background(colors.toastDone, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = ProIconGlyph.Check,
            contentDescription = null,
            tint = colors.onSurface,
            size = dimens.iconFact,
            // A tick is written from left to right.
            modifier =
                Modifier.drawWithContent {
                    clipRect(right = size.width * drawn.value) { this@drawWithContent.drawContent() }
                },
        )
    }
}

@Composable
private fun ToastText(
    toast: ProToastData,
    onDismiss: (() -> Unit)?,
) {
    val isProblem = toast.kind == ProToastKind.Problem
    val message = toastText(toast, ProExpenseTheme.colors.toastDetail)
    // A failure is told apart by its icon and colour only, so the spoken text names it (R12).
    val spoken = if (isProblem) stringResource(R.string.toast_problem_spoken, message.text) else message.text
    Text(
        text = message,
        style = ProExpenseTheme.typography.bodySemiBold,
        color = ProExpenseTheme.colors.paper,
        maxLines = if (LocalDensity.current.fontScale > LARGE_TEXT_SCALE) LARGE_TEXT_MAX_LINES else MAX_LINES,
        overflow = TextOverflow.Ellipsis,
        modifier =
            Modifier
                .padding(vertical = ProExpenseTheme.dimensions.space6)
                .semantics {
                    if (isProblem) contentDescription = spoken
                    liveRegion = if (isProblem) LiveRegionMode.Assertive else LiveRegionMode.Polite
                    if (onDismiss != null) {
                        dismiss {
                            onDismiss()
                            true
                        }
                    }
                },
    )
}

private fun toastText(
    toast: ProToastData,
    detailColor: Color,
): AnnotatedString =
    buildAnnotatedString {
        append(toast.text)
        withStyle(SpanStyle(color = detailColor, fontWeight = FontWeight.Normal)) {
            toast.amount?.let { append(" · ${it.replace(' ', NO_BREAK_SPACE)}") }
            toast.detail?.let { append(" · $it") }
        }
    }

/**
 * Icon, text, then the action at the end. When the text beside the action would need more than
 * [maxBesideHeight], the action moves below it (REQ-UI-5 R5).
 */
private fun toastBodyPolicy(
    gap: Int,
    maxBesideHeight: Float,
) = MeasurePolicy { measurables, constraints ->
    val loose = constraints.copy(minWidth = 0, minHeight = 0)
    val icon = measurables[0].measure(loose)
    val action = measurables.getOrNull(2)?.measure(loose)
    val start = icon.width + gap
    val full = max(0, constraints.maxWidth - start)
    val beside = if (action == null) full else max(0, full - gap - action.width)
    val isBelow = action != null && measurables[1].maxIntrinsicHeight(beside) > maxBesideHeight
    val text = measurables[1].measure(loose.copy(maxWidth = if (isBelow) full else beside))
    val rowHeight = max(icon.height, text.height)
    val height =
        when {
            action == null -> rowHeight
            isBelow -> rowHeight + action.height
            else -> max(rowHeight, action.height)
        }
    layout(constraints.maxWidth, height) {
        val iconArea = if (isBelow) minOf(rowHeight, icon.height + gap) else height
        icon.placeRelative(0, (iconArea - icon.height) / 2)
        text.placeRelative(start, if (isBelow) 0 else (height - text.height) / 2)
        action?.placeRelative(
            constraints.maxWidth - action.width,
            if (isBelow) rowHeight else (height - action.height) / 2,
        )
    }
}

private fun ProToastKind.glyph(): ProIconGlyph =
    when (this) {
        ProToastKind.Done -> ProIconGlyph.Check
        ProToastKind.Removed -> ProIconGlyph.Trash
        ProToastKind.Archived -> ProIconGlyph.Archive
        ProToastKind.Problem -> ProIconGlyph.Warning
        ProToastKind.Note -> ProIconGlyph.InfoOutline
    }

@Composable
private fun ProToastKind.tint(): Color =
    with(ProExpenseTheme.colors) {
        when (this@tint) {
            ProToastKind.Done -> toastDone
            ProToastKind.Problem -> toastProblem
            ProToastKind.Removed, ProToastKind.Archived, ProToastKind.Note -> toastInfo
        }
    }

private const val NO_BREAK_SPACE = '\u00A0'
private const val MAX_LINES = 3
private const val LARGE_TEXT_MAX_LINES = 6
private const val LARGE_TEXT_SCALE = 1.2f

// Two lines and the text's own padding.
private const val MAX_LINES_BESIDE_ACTION = 2.8f

@Preview(name = "ProToast — every kind", widthDp = 427)
@Preview(name = "ProToast — every kind, dark", widthDp = 427, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "ProToast — every kind, 200% text", widthDp = 427, fontScale = 2f)
@Composable
private fun ProToastKindsPreview() {
    val undo = ProToastAction("Undo") {}
    ProExpenseTheme {
        Column(
            modifier =
                Modifier
                    .background(ProExpenseTheme.colors.paper)
                    .padding(ProExpenseTheme.dimensions.space20),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space10),
        ) {
            ProToast(ProToastData(ProToastKind.Done, "Expense saved", amount = "$12.40", detail = "Food"))
            ProToast(
                ProToastData(ProToastKind.Done, "First expense saved", "$12.50", "Food", celebrates = true),
            )
            ProToast(ProToastData(ProToastKind.Done, "Split saved"))
            ProToast(ProToastData(ProToastKind.Done, "Added “Maya”", action = ProToastAction("View") {}))
            ProToast(ProToastData(ProToastKind.Removed, "“Bus to office” deleted", action = undo))
            ProToast(ProToastData(ProToastKind.Archived, "Archived “Dinner at Nobu”", action = undo))
            ProToast(ProToastData(ProToastKind.Problem, "Couldn’t delete this entry. Try again."))
            ProToast(
                ProToastData(
                    ProToastKind.Problem,
                    "Couldn’t open your entries",
                    action = ProToastAction("Try again") {},
                ),
            )
            ProToast(ProToastData(ProToastKind.Note, "Up to 4 shortcuts fit on Home"))
            ProToast(ProToastData(ProToastKind.Note, "Allow notifications in system settings to turn this on."))
        }
    }
}
