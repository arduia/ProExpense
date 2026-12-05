package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Preview(
    name = "ProTopBar — app bar title",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    showBackground = true,
)
@Composable
private fun ProTopBarPreview() {
    ProExpenseTheme {
        ProTopBar(
            title = "New expense",
            onBack = {},
            backLabel = "Back",
        )
    }
}

private const val TITLE_MAX_LINES = 2
private const val SIDE_MAX_FRACTION = 0.4f

enum class ProTopBarAction {
    None,
    More,
    Close,
    Add,
}

@Composable
fun ProTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    backLabel: String? = null,
    action: ProTopBarAction = ProTopBarAction.None,
    onAction: () -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Layout(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = dimens.space8),
        content = {
            Box {
                if (onBack != null) {
                    if (backLabel != null) {
                        ProTextAction(
                            text = backLabel,
                            onClick = onBack,
                            style = typography.bodyMedium,
                            color = colors.onSurface,
                            leading = {
                                ProIcon(
                                    glyph = ProIconGlyph.Back,
                                    contentDescription = null,
                                    tint = colors.onSurface,
                                )
                            },
                        )
                    } else {
                        ProIcon(
                            glyph = ProIconGlyph.Back,
                            contentDescription = stringResource(R.string.back),
                            tint = colors.onSurface,
                            modifier = Modifier.proIconClickable(onClick = onBack),
                        )
                    }
                }
            }
            Box {
                if (title.isNotEmpty()) {
                    Text(
                        text = title,
                        style = typography.appBarTitle,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = TITLE_MAX_LINES,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box { TopBarAction(action = action, onAction = onAction) }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = dimens.space8.roundToPx()
        val sideCap = (width * SIDE_MAX_FRACTION).toInt()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val start = measurables[0].measure(loose.copy(maxWidth = sideCap))
        val end = measurables[2].measure(loose.copy(maxWidth = sideCap))
        // Equal side gutters keep the title optically centred; it wraps or ellipsizes inside them
        // instead of drawing over the back label at large text.
        val side = maxOf(start.width, end.width)
        val titleSpace = (width - 2 * (side + if (side > 0) gap else 0)).coerceAtLeast(0)
        val titlePlaceable = measurables[1].measure(loose.copy(maxWidth = titleSpace))
        val height = maxOf(start.height, end.height, titlePlaceable.height)
        layout(width, height) {
            start.placeRelative(0, (height - start.height) / 2)
            titlePlaceable.placeRelative((width - titlePlaceable.width) / 2, (height - titlePlaceable.height) / 2)
            end.placeRelative(width - end.width, (height - end.height) / 2)
        }
    }
}

@Composable
private fun TopBarAction(
    action: ProTopBarAction,
    onAction: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    when (action) {
        ProTopBarAction.More ->
            ProIcon(
                glyph = ProIconGlyph.More,
                contentDescription = stringResource(R.string.more),
                tint = colors.onSurface,
                modifier = Modifier.proIconClickable(onClick = onAction),
            )
        ProTopBarAction.Close ->
            ProIcon(
                glyph = ProIconGlyph.Close,
                contentDescription = stringResource(R.string.close),
                tint = colors.onSurface,
                modifier = Modifier.proIconClickable(onClick = onAction),
            )
        ProTopBarAction.Add ->
            Box(
                modifier =
                    Modifier
                        .size(dimens.touchTargetMin)
                        .clip(ProExpenseTheme.shapes.tile)
                        .background(colors.primary)
                        .proIconClickable(onClick = onAction),
                contentAlignment = Alignment.Center,
            ) {
                ProIcon(
                    glyph = ProIconGlyph.Plus,
                    contentDescription = stringResource(R.string.nav_add),
                    tint = colors.onPrimaryWarm,
                    size = dimens.iconNav,
                )
            }
        ProTopBarAction.None -> Unit
    }
}
