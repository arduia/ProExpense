package com.arduia.expense.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.feature.sync.ui.CloudSign
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProCardLabel
import com.arduia.expense.ui.design.ProCardLabels
import com.arduia.expense.ui.design.ProInlineTextAction
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion

private const val PLAN_BORDER_ALPHA = 0.5f

// The drawing is smaller than its box; so placed, the cloud itself ends where the figures end.
private val CloudInset = 3.dp
private val CloudLift = 11.dp
private val CloudLiftBesideLabels = 5.dp
private val CloudRoom = 42.dp

/** What the cloud on the main card says and does (REQ-SYNC-4 R1). */
internal class HomeCloud(
    val status: CloudStatus = CloudStatus.Unknown,
    val onTap: () -> Unit = {},
    val onHold: () -> Unit = {},
)

/** One main card: a running plan, or the month (REQ-HOME-4 R1–R9, R28). */
@Composable
internal fun HomeMainCard(
    card: HomeCard,
    labels: List<HomeCardLabel>,
    selectedLabel: String,
    actions: HomeCardActions,
    cloud: HomeCloud = HomeCloud(),
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val hasCloud = cloud.status != CloudStatus.Unknown
    // Room for the cloud is kept in the row beside it, whichever that is.
    val roomForCloud = if (hasCloud) CloudRoom else 0.dp
    ProCard(
        modifier = Modifier.fillMaxWidth().testTag("home_main_card"),
        onClick = actions::onOpenBudget.takeIf { card is HomeCard.Budget },
        padding = dimens.space16,
        borderColor = if (card is HomeCard.RunningPlan) colors.tagSoft.copy(alpha = PLAN_BORDER_ALPHA) else colors.line,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val hasLabels = labels.isNotEmpty()
            if (hasLabels) {
                val myMonth = stringResource(R.string.home_card_my_month)
                val needsALook = stringResource(R.string.home_card_my_month_attention)
                ProCardLabels(
                    labels =
                        labels.map { label ->
                            ProCardLabel(label.id, label.planName ?: myMonth, needsALook.takeIf { label.attention })
                        },
                    selectedId = selectedLabel,
                    onSelect = actions::onSelectLabel,
                    // The pill's 48dp target already spaces the row.
                    modifier = Modifier.padding(end = roomForCloud).offset(x = -dimens.space4, y = -dimens.space8),
                )
            }
            HomeCardBody(card, selectedLabel, actions, headEnd = if (hasLabels) 0.dp else roomForCloud)
        }
        if (hasCloud) {
            val lift = if (labels.isEmpty()) CloudLift else CloudLiftBesideLabels
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
                // Outside the fade between cards, so it stays still while the card changes.
                CloudSign(
                    status = cloud.status,
                    onTap = cloud.onTap,
                    onHold = cloud.onHold,
                    modifier = Modifier.offset(CloudInset, -lift),
                )
            }
        }
    }
}

/** Keeps the old figures under the new ones for one short fade, so a switch is never blank (R4, R27). */
@Composable
private fun HomeCardBody(
    card: HomeCard,
    selectedLabel: String,
    actions: HomeCardActions,
    headEnd: Dp,
) {
    val duration = if (rememberProReduceMotion()) 0 else ProExpenseTheme.motion.fadeDurationMillis
    AnimatedContent(
        targetState = card,
        transitionSpec = { fadeIn(tween(duration)) togetherWith fadeOut(tween(duration)) },
        contentKey = { it::class to selectedLabel.takeIf { _ -> it is HomeCard.RunningPlan } },
        label = "homeMainCard",
    ) { shown ->
        Column(modifier = Modifier.fillMaxWidth()) {
            when (shown) {
                HomeCard.Loading -> HomeCardPlaceholder()
                is HomeCard.Error -> HomeErrorBody(shown, actions)
                is HomeCard.Budget -> HomeBudgetBody(shown, headEnd)
                is HomeCard.NoBudget -> HomeNoBudgetBody(shown, actions, headEnd)
                is HomeCard.RunningPlan -> HomePlanBody(shown, actions, headEnd)
            }
        }
    }
}

@Composable
private fun HomeErrorBody(
    card: HomeCard.Error,
    actions: HomeCardActions,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        HomeCardEyebrow(stringResource(R.string.home_card_my_month))
        Text(
            text = stringResource(R.string.home_card_error_title),
            style = typography.sheetTitle,
            color = colors.onSurface,
            modifier = Modifier.padding(top = dimens.space6),
        )
        HomeCardLine(stringResource(R.string.home_card_error_body))
    }
    HorizontalDivider(modifier = Modifier.padding(top = dimens.space12), color = colors.lineSoft)
    Box(
        modifier = Modifier.fillMaxWidth().padding(top = dimens.space12),
        contentAlignment = Alignment.CenterEnd,
    ) {
        ProInlineTextAction(
            text = stringResource(R.string.home_card_retry),
            onClick = actions::onRetry,
            enabled = !card.retrying,
        )
    }
}

@Preview(name = "Main card, loading and cannot read", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HomeMainCardPreview() {
    ProExpenseTheme {
        Column(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space14),
        ) {
            listOf(previewHomeLoading.model, previewHomeError.model).forEach {
                HomeMainCard(it.card, it.labels, it.selectedLabel, object : HomeCardActions {})
            }
        }
    }
}
