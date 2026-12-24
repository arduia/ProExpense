package com.arduia.expense.feature.reports.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.ReportsPage
import com.arduia.expense.feature.reports.words.ReportTarget
import com.arduia.expense.feature.reports.words.ReportWords
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val SKELETON_WEEKS = 5
private const val DAYS_IN_WEEK = 7
private const val SKELETON_ROWS = 3
private val SkeletonLabel = 90.dp
private val SkeletonAmount = 140.dp

internal data class ReportMessage(
    val title: String,
    val body: String? = null,
    val action: String? = null,
    val event: ReportEvent? = null,
)

/** A calm message with one next step. */
@Composable
internal fun ReportMessageBlock(
    message: ReportMessage,
    onEvent: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.space28, vertical = dimens.space32)
                .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(dimens.messageIconDisc).background(colors.primaryTint, ProExpenseTheme.shapes.tile),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(ProIconGlyph.Calendar, contentDescription = null, tint = colors.primaryText, size = dimens.messageIconGlyph)
        }
        Text(
            text = message.title,
            style = ProExpenseTheme.typography.messageTitle,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = dimens.space14).semantics { heading() },
        )
        message.body?.let {
            Text(
                text = it,
                style = ProExpenseTheme.typography.body,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = dimens.space6),
            )
        }
        if (message.action != null && message.event != null) {
            ProButton(
                text = message.action,
                onClick = { onEvent(message.event) },
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                maxLines = 2,
                modifier = Modifier.padding(top = dimens.space16),
            )
        }
    }
}

@Composable
internal fun firstUseMessage() =
    ReportMessage(
        title = stringResource(R.string.reports_first_title),
        body = stringResource(R.string.reports_first_body),
        action = stringResource(R.string.reports_first_action),
        event = ReportEvent.LogFirst,
    )

@Composable
internal fun errorMessage() =
    ReportMessage(
        title = stringResource(R.string.reports_error_title),
        body = stringResource(R.string.reports_error_body),
        action = stringResource(R.string.reports_try_again),
        event = ReportEvent.Retry,
    )

/** What a tab says when it has nothing for the dates, or null when it has rows to show. */
internal fun ReportWords.emptyMessage(
    page: ReportsPage,
    tab: ReportTab,
): ReportMessage? {
    val report = page.report
    val name = period(report.period)
    return when {
        tab == ReportTab.People && !report.people.everUsed ->
            ReportMessage(
                title = text(R.string.reports_people_empty_title),
                body = text(R.string.reports_people_empty_body),
                action = text(R.string.reports_people_empty_action),
                event = ReportEvent.Open(ReportTarget.People),
            )
        tab == ReportTab.People && with(report.people) { people.isEmpty() && shared.isEmpty() } ->
            ReportMessage(text(R.string.reports_people_quiet_title), text(R.string.reports_people_empty_body))
        tab == ReportTab.Plans && !report.plans.everUsed ->
            ReportMessage(text(R.string.reports_plans_empty_title), text(R.string.reports_plans_empty_body))
        tab == ReportTab.Spending && report.spending.categories.isEmpty() ->
            elsewhere(page, if (report.isEmpty) R.string.reports_nothing_title else R.string.reports_nothing_spent_title, name)
        tab == ReportTab.Money && with(report.money) { incomes.isEmpty() && bills.isEmpty() && budget == null && foreign.isEmpty() } ->
            if (report.isEmpty) elsewhere(page, R.string.reports_nothing_title, name) else ReportMessage(text(R.string.reports_nothing_in))
        else -> null
    }
}

/** "Nothing in August 2025", with a way to the month that has the latest entries (C28). */
private fun ReportWords.elsewhere(
    page: ReportsPage,
    title: Int,
    name: String,
): ReportMessage {
    val latest = page.dates.latestEntryDay?.takeIf { it !in page.report.period.start..page.report.period.end }
    val month =
        latest?.let {
            com.arduia.expense.feature.reports.ReportPeriod
                .month(it)
        }
    return ReportMessage(
        title = text(title, name),
        body = month?.let { text(R.string.reports_latest_in, dates.monthYear(it.start)) } ?: text(R.string.reports_nothing_body),
        action = month?.let { text(R.string.reports_show, dates.monthYear(it.start)) },
        event = month?.let { ReportEvent.Open(ReportTarget.Dates(it)) },
    )
}

/** Grey shapes where the figures will stand, shown only when reading takes a moment (state matrix: loading). */
@Composable
internal fun ReportLoading(
    tab: ReportTab,
    onEvent: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val description = stringResource(R.string.reports_loading)
    Column(
        modifier = modifier.semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(dimens.space10),
    ) {
        ReportCardFrame(tab, onEvent) {
            Shape(dimens.space12, SkeletonLabel)
            Shape(dimens.space28, SkeletonAmount)
            repeat(SKELETON_WEEKS) {
                Row(horizontalArrangement = Arrangement.spacedBy(dimens.space4)) {
                    repeat(DAYS_IN_WEEK) { Shape(dimens.space38, null, Modifier.weight(1f)) }
                }
            }
        }
        ProCard(Modifier.fillMaxWidth(), padding = dimens.space14) {
            Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
                repeat(SKELETON_ROWS) { Shape(dimens.space38, null, Modifier.fillMaxWidth()) }
            }
        }
    }
}

@Composable
private fun Shape(
    height: Dp,
    width: Dp?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .then(if (width != null) Modifier.width(width) else Modifier)
            .height(height)
            .background(ProExpenseTheme.colors.lineStrong, ProExpenseTheme.shapes.calendarTile)
            .clearAndSetSemantics {},
    )
}

@Preview(name = "Report message", widthDp = 360, showBackground = true)
@Composable
private fun ReportMessagePreview() {
    ProExpenseTheme { ReportMessageBlock(firstUseMessage(), {}) }
}

@Preview(name = "Report loading", widthDp = 328, showBackground = true)
@Composable
private fun ReportLoadingPreview() {
    ProExpenseTheme { ReportLoading(ReportTab.Spending, {}) }
}
