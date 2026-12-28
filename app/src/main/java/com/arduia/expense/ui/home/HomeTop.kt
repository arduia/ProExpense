package com.arduia.expense.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.ui.design.HeroGreeting
import com.arduia.expense.ui.design.NoticeBanner
import com.arduia.expense.ui.design.ProAlertBanner
import com.arduia.expense.ui.design.ProAlertTone
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.proIconClickable
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private val HomeHeaderTintHeight = 140.dp
private const val HOME_HEADER_TINT_MID = 0.6f

/** Greeting, bell, PIN reminder and the main card, over the tint that starts behind the status bar. */
@Composable
internal fun HomeTop(
    state: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val tintTop = colors.primaryTint
    val tintMid = colors.primaryTintSoft
    val paper = colors.paper
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .drawBehind {
                    val height = HomeHeaderTintHeight.toPx().coerceAtMost(size.height)
                    drawRect(
                        brush =
                            Brush.verticalGradient(
                                0f to tintTop,
                                HOME_HEADER_TINT_MID to tintMid,
                                1f to paper,
                                endY = height,
                            ),
                        size = size.copy(height = height),
                    )
                }.statusBarsPadding()
                .padding(horizontal = dimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(dimens.space14),
    ) {
        HomeHeader(state.dateLabel, state.greetingName, actions.page::onNotifications)
        if (state.showPinSetupBanner) {
            NoticeBanner(
                title = stringResource(R.string.home_pin_banner_title),
                body = stringResource(R.string.home_pin_banner_body),
                onClick = actions.page::onSetUpPin,
                onDismiss = actions.page::onDismissPinBanner,
                dismissContentDescription = stringResource(R.string.dismiss),
            )
        }
        if (state.showDrivePinCard) {
            ProAlertBanner(
                message = stringResource(R.string.home_drive_pin_message),
                tone = ProAlertTone.Reminder,
                actionLabel = stringResource(R.string.home_drive_pin_action),
                onAction = actions.page::onEnterDrivePin,
                modifier = Modifier.testTag("home-drive-pin"),
                onDismiss = actions.page::onCloseDrivePinCard,
            )
        }
        val model = state.model
        HomeMainCard(
            card = model.card,
            labels = model.labels,
            selectedLabel = model.selectedLabel,
            actions = actions.card,
            cloud = homeCloud(state.cloud, actions.page),
        )
    }
}

private fun homeCloud(
    status: CloudStatus,
    actions: HomePageActions,
) = HomeCloud(status, onTap = { actions.onCloudTap(status) }, onHold = actions::onOpenCloudSync)

@Composable
private fun HomeHeader(
    dateLabel: String,
    greetingName: String,
    onNotificationsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        modifier = modifier.fillMaxWidth().padding(top = dimens.space14),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f).padding(top = dimens.space4)) {
            if (dateLabel.isNotBlank()) {
                Text(
                    text = dateLabel.uppercase(),
                    style = typography.eyebrow,
                    color = colors.primaryText,
                )
            }
            if (greetingName.isNotBlank()) {
                HeroGreeting(
                    name = greetingName,
                    prefix = stringResource(R.string.home_greeting_prefix),
                    prefixColor = colors.onPrimaryTint,
                    emphasisColor = colors.onPrimaryTint,
                )
            }
        }
        // proIconClickable keeps the 48dp touch target; the visible circle is the canvas's 44dp.
        Box(
            modifier = Modifier.proIconClickable(onClick = onNotificationsClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(dimens.space44)
                        .clip(CircleShape)
                        .border(BorderStroke(1.dp, colors.line), CircleShape)
                        .background(colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                ProIcon(
                    glyph = ProIconGlyph.Bell,
                    contentDescription = stringResource(R.string.notifications),
                    tint = colors.onPrimaryTint,
                    size = dimens.iconInline,
                )
            }
        }
    }
}

@Preview(name = "Home top, with the PIN reminder", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HomeTopPreview() {
    ProExpenseTheme {
        HomeTop(previewHomeNoBudget.copy(showPinSetupBanner = true), HomeActions())
    }
}

@Preview(name = "Home top, Drive PIN needed", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HomeTopDrivePinPreview() {
    ProExpenseTheme {
        HomeTop(previewHomeNoBudget.copy(showDrivePinCard = true), HomeActions())
    }
}
