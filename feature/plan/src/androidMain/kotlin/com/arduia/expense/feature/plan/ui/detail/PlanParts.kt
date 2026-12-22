package com.arduia.expense.feature.plan.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.design.LogCategoryBadge
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.design.proRippleClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val STACK_FONT_SCALE = 1.5f
private const val STACK_WIDTH_DP = 360
private const val TITLE_LINES = 2

/** Large text or a small screen: side-by-side parts go under each other (REQ-PLN-5 annotations). */
@Composable
internal fun planStacks(): Boolean =
    LocalDensity.current.fontScale >= STACK_FONT_SCALE || LocalConfiguration.current.screenWidthDp < STACK_WIDTH_DP

@Composable
internal fun PlanCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val shape = ProExpenseTheme.shapes.card
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .proCardShadow(shape)
                .clip(shape)
                .background(colors.surface)
                .border(BorderStroke(1.dp, colors.line), shape),
        content = content,
    )
}

@Composable
internal fun PlanDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(ProExpenseTheme.colors.lineSoft))
}

/** An amount shrinks to fit its line and is never cut. */
@Composable
internal fun FitAmount(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color),
        maxLines = 1,
        softWrap = false,
        autoSize =
            TextAutoSize.StepBased(
                minFontSize = ProExpenseTheme.typography.listAmount.fontSize,
                maxFontSize = style.fontSize,
            ),
    )
}

@Composable
internal fun PlanLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    plus: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    ProTextAction(
        text = text,
        onClick = onClick,
        modifier = modifier,
        style = ProExpenseTheme.typography.bodyMedium,
        color = colors.primaryText,
        leading =
            if (plus) {
                {
                    ProIcon(
                        glyph = ProIconGlyph.Plus,
                        contentDescription = null,
                        tint = colors.primaryText,
                        size = ProExpenseTheme.dimensions.iconInline,
                    )
                }
            } else {
                null
            },
    )
}

@Composable
internal fun PlanPill(
    text: String,
    tone: PlanPillTone,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val (fill, ink) =
        when (tone) {
            PlanPillTone.Info -> colors.primaryTint to colors.onPrimaryTint
            PlanPillTone.Neutral -> colors.paperAlt to colors.onSurfaceVariant
            PlanPillTone.Warning -> colors.warningTint to colors.warning
        }
    Text(
        text = text,
        style = ProExpenseTheme.typography.captionMedium,
        color = ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            Modifier
                .clip(ProExpenseTheme.shapes.chip)
                .background(fill)
                .padding(horizontal = dimens.space8, vertical = dimens.space2),
    )
}

/** One expense of a plan: the whole row opens it. */
@Composable
internal fun PlanExpenseRow(
    expense: PlanExpenseUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .proRippleClickable(onClick = onClick, role = Role.Button)
                .proListRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        LogCategoryBadge(categoryId = expense.categoryId, size = dimens.space38)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space2)) {
            Text(
                text = expense.title,
                style = typography.bodySemiBold,
                color = colors.onSurface,
                maxLines = TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space6),
            ) {
                expense.pill?.let { PlanPill(it, expense.pillTone) }
                Text(text = expense.meta, style = typography.caption, color = colors.onSurfaceMuted)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(text = expense.amount, style = typography.listAmount, color = colors.onSurface)
            expense.secondAmount?.let { Text(text = it, style = typography.caption, color = colors.onSurfaceMuted) }
        }
        ProIcon(
            glyph = ProIconGlyph.ChevronRight,
            contentDescription = null,
            tint = colors.onSurfaceMuted,
            size = dimens.iconInline,
        )
    }
}

@Preview(name = "Plan expense rows", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun PlanExpenseRowPreview() {
    ProExpenseTheme {
        PlanCard {
            previewExpenses.forEachIndexed { index, expense ->
                if (index > 0) PlanDivider()
                PlanExpenseRow(expense, onClick = {})
            }
        }
    }
}
