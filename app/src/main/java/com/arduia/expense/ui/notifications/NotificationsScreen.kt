package com.arduia.expense.ui.notifications

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.DayHeader
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.preview.PREVIEW_NOTIFICATIONS_NOW
import com.arduia.expense.ui.preview.previewNotifications
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val TITLE_MAX_LINES = 2
private const val BODY_MAX_LINES = 3

/**
 * Notifications list (spec 16, REQ-HOME-1), shown as an overlay above Home. Display-only: rows
 * have no tap target, and nothing in the MVP produces items, so users see the empty state.
 */
@Composable
fun NotificationsScreen(
    items: List<NotificationItemUi>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    nowEpochMillis: Long = System.currentTimeMillis(),
) {
    BackHandler(onBack = onBack)
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val groups =
        remember(items, nowEpochMillis) {
            groupNotificationsByDay(
                items = items,
                dayKeyOf = { PlatformDateFormatter.dayKey(it) },
                dayLabelOf = { PlatformDateFormatter.dayLabel(it, nowEpochMillis) },
            )
        }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                // Overlay sibling above Home: absorb taps so they can't fall through to Home.
                .pointerInput(Unit) { detectTapGestures {} }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = dimens.screenPadding),
    ) {
        ProFlatHeader(
            title = stringResource(R.string.notifications),
            eyebrow = stringResource(R.string.home),
            onBack = onBack,
            backContentDescription = stringResource(R.string.notifications_back_to_home),
            roundBackButton = true,
            modifier = Modifier.padding(vertical = dimens.space14),
        )
        if (groups.isEmpty()) {
            NotificationsEmptyState(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
            )
        } else {
            NotificationsList(
                groups = groups,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
            )
        }
    }
}

@Composable
private fun NotificationsEmptyState(modifier: Modifier = Modifier) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(
        modifier = modifier.padding(horizontal = dimens.space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(dimens.emptyIconDiscSize)
                    .clip(CircleShape)
                    .background(colors.primaryTint),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                glyph = ProIconGlyph.Bell,
                contentDescription = null,
                tint = colors.primary,
                size = dimens.emptyIconDiscGlyph,
            )
        }
        Text(
            text = stringResource(R.string.notifications_empty_title),
            style = typography.sectionHead,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = dimens.space18),
        )
        Text(
            text = stringResource(R.string.notifications_empty_body),
            style = typography.body,
            color = colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = dimens.space8),
        )
    }
}

@Composable
private fun NotificationsList(
    groups: List<NotificationDayGroup>,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = dimens.space24),
    ) {
        items(groups, key = { it.key }) { group ->
            Column {
                DayHeader(title = group.label, total = "", horizontalInset = 0.dp)
                ProCard(padding = 0.dp) {
                    Column {
                        group.items.forEachIndexed { index, item ->
                            if (index > 0) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(colors.lineSoft),
                                )
                            }
                            NotificationRow(item = item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(
    item: NotificationItemUi,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = dimens.space14, vertical = dimens.rowPaddingV),
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Box(
            modifier =
                Modifier
                    .size(dimens.iconBadge)
                    .clip(ProExpenseTheme.shapes.tile)
                    .background(colors.primaryTint),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                glyph = ProIconGlyph.Bell,
                contentDescription = null,
                tint = colors.primary,
                size = dimens.quickAccessIconGlyph,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(dimens.space2),
        ) {
            Text(
                text = item.title,
                style = typography.bodySemiBold,
                color = colors.onSurface,
                maxLines = TITLE_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            item.body?.let { body ->
                Text(
                    text = body,
                    style = typography.bodyCompact,
                    color = colors.onSurfaceMuted,
                    maxLines = BODY_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = PlatformDateFormatter.timeLabel(item.epochMillis),
            style = typography.monoFigure,
            color = colors.onSurfaceMuted,
        )
    }
}

@Preview(
    name = "Notifications — empty",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun NotificationsEmptyPreview() {
    ProExpenseTheme {
        NotificationsScreen(items = emptyList(), onBack = {}, nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW)
    }
}

@Preview(
    name = "Notifications — empty (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun NotificationsEmptyDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        NotificationsScreen(items = emptyList(), onBack = {}, nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW)
    }
}

@Preview(
    name = "Notifications — populated",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun NotificationsPopulatedPreview() {
    ProExpenseTheme {
        NotificationsScreen(items = previewNotifications, onBack = {}, nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW)
    }
}

@Preview(
    name = "Notifications — populated (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun NotificationsPopulatedDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        NotificationsScreen(items = previewNotifications, onBack = {}, nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW)
    }
}

@Preview(
    name = "Notifications — populated (200% text)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
    fontScale = 2f,
)
@Composable
private fun NotificationsPopulatedLargeTextPreview() {
    ProExpenseTheme {
        NotificationsScreen(items = previewNotifications, onBack = {}, nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW)
    }
}
