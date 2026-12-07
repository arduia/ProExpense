package com.arduia.expense.ui.home

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proIconClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion

/**
 * REQ-HOME-2 R4, A1, A3–A6: month total only, with an optional invitation to set a budget — a
 * dismissible card, or once dismissed a single line (no ring, no pace).
 */
@Composable
internal fun HomeNoBudgetCard(
    monthLabel: String,
    monthSpend: String,
    onSetBudget: (() -> Unit)?,
    modifier: Modifier = Modifier,
    dismissed: Boolean = false,
    onDismiss: () -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()

    Column(modifier = modifier.fillMaxWidth()) {
        Text(text = monthLabel.uppercase(), style = typography.eyebrow, color = colors.onSurfaceMuted)
        Text(
            text = monthSpend,
            style = typography.summaryAmount,
            color = colors.onSurface,
            modifier = Modifier.padding(top = dimens.space6),
        )
        Text(
            text = stringResource(R.string.home_spent_this_month_caption),
            style = typography.body,
            color = colors.onSurfaceMuted,
            modifier = Modifier.padding(top = dimens.space2),
        )
        // First run has its own "Log your first expense" action; a second primary button competes with it.
        if (onSetBudget == null) return@Column
        Box(
            modifier =
                Modifier.animateContentSize(
                    animationSpec =
                        if (reduceMotion) {
                            snap()
                        } else {
                            tween(motion.fadeDurationMillis, easing = motion.standardEasing)
                        },
                ),
        ) {
            if (dismissed) {
                HomeBudgetInviteLine(onClick = onSetBudget)
            } else {
                HomeBudgetInviteCard(onSetBudget = onSetBudget, onDismiss = onDismiss)
            }
        }
    }
}

@Composable
private fun HomeBudgetInviteCard(
    onSetBudget: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    ProCard(modifier = Modifier.fillMaxWidth().padding(top = dimens.space20)) {
        Box {
            Column {
                Text(
                    text = stringResource(R.string.home_set_budget_title),
                    style = typography.sectionHead,
                    color = colors.onSurface,
                    modifier = Modifier.padding(end = dimens.touchTargetMin),
                )
                Text(
                    text = stringResource(R.string.home_set_budget_body),
                    style = typography.body,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = dimens.space6),
                )
                ProButton(
                    text = stringResource(R.string.home_set_budget_action),
                    onClick = onSetBudget,
                    fillMaxWidth = true,
                    modifier = Modifier.padding(top = dimens.space14),
                )
            }
            // The 48dp target is pulled up and out so the glyph sits on the card's inner corner
            // without inflating the title row.
            ProIcon(
                glyph = ProIconGlyph.Close,
                contentDescription = stringResource(R.string.dismiss),
                tint = colors.muted,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = dimens.space12, y = -dimens.space12)
                        .proIconClickable(onClick = onDismiss),
            )
        }
    }
}

@Composable
private fun HomeBudgetInviteLine(onClick: () -> Unit) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    // ProTextAction insets its label by space8; pull it back so the line shares the screen margin.
    ProTextAction(
        text = stringResource(R.string.home_set_budget_title),
        onClick = onClick,
        modifier = Modifier.offset(x = -dimens.space8).padding(top = dimens.space6),
        style = typography.bodySemiBold,
        color = colors.primaryText,
        leading = {
            ProIcon(
                glyph = ProIconGlyph.Plus,
                contentDescription = null,
                tint = colors.primaryText,
                size = with(LocalDensity.current) { typography.bodySemiBold.fontSize.toDp() },
            )
        },
    )
}

@Preview(name = "No budget — dismissible card", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeNoBudgetCardPreview() {
    ProExpenseTheme {
        HomeNoBudgetCard(
            monthLabel = "May",
            monthSpend = "$482.50",
            onSetBudget = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "No budget — dismissed line", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeNoBudgetDismissedPreview() {
    ProExpenseTheme {
        HomeNoBudgetCard(
            monthLabel = "May",
            monthSpend = "$482.50",
            onSetBudget = {},
            dismissed = true,
            modifier = Modifier.padding(16.dp),
        )
    }
}
