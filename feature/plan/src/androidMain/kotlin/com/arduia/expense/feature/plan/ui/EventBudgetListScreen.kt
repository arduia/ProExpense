package com.arduia.expense.feature.plan.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.preview.previewEventList
import com.arduia.expense.ui.design.EventBudgetCardState
import com.arduia.expense.ui.design.EventRingCard
import com.arduia.expense.ui.design.FilterChip
import com.arduia.expense.ui.design.HomeBottomNav
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.PlanTypeTile
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTintHeader
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proHeaderTint
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
fun EventBudgetListScreen(
    events: List<EventBudgetCardState>,
    onCreateEvent: () -> Unit,
    onEventClick: (String) -> Unit,
    selectedTab: HomeNavTab,
    onTabSelected: (HomeNavTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    archived: List<EventBudgetCardState> = emptyList(),
    onUnarchive: (String) -> Unit = {},
    onCreateType: (PlanKind) -> Unit = { onCreateEvent() },
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    var showArchived by rememberSaveable { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf(EventListFilter.Active) }
    val shown =
        when (filter) {
            EventListFilter.Active -> events.filterNot { it.isClosed }
            EventListFilter.Closed -> events.filter { it.isClosed }
            EventListFilter.All -> events
        }

    if (showArchived && archived.isNotEmpty()) {
        ArchivedPlansList(
            plans = archived,
            onBack = { showArchived = false },
            onOpen = onEventClick,
            onUnarchive = onUnarchive,
            modifier = modifier,
        )
        return
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .proHeaderTint()
                .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ProTintHeader(
                title = stringResource(R.string.events_title),
                eyebrow = stringResource(R.string.events_eyebrow),
            )
            if (isLoading) {
                // Events load after first composition; an empty box avoids flashing the empty state.
                Box(modifier = Modifier.weight(1f).fillMaxWidth())
            } else if (events.isEmpty()) {
                EventEmptyContent(
                    chips = { PlanFilterChips(filter, onSelect = { filter = it }) },
                    onCreateEvent = onCreateEvent,
                    onCreateType = onCreateType,
                    footer = {
                        if (archived.isNotEmpty()) ArchivedRow(count = archived.size, onClick = { showArchived = true })
                    },
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = dimens.screenPadding)
                            .padding(bottom = dimens.navShellBottomInset),
                )
            } else {
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = dimens.screenPadding)
                            .padding(top = dimens.space16, bottom = dimens.navShellBottomInset),
                    verticalArrangement = Arrangement.spacedBy(dimens.space12),
                ) {
                    PlanFilterChips(filter, onSelect = { filter = it })
                    if (shown.isEmpty()) {
                        Text(
                            text = stringResource(filter.emptyRes),
                            style = ProExpenseTheme.typography.caption,
                            color = colors.onSurfaceMuted,
                        )
                    }
                    // Two columns; the trailing "New event" tile fills the last open cell.
                    val cells: List<EventBudgetCardState?> = shown + null
                    // Spec 22: the grid reflows to one column at large font scales.
                    val columns = if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) 1 else 2
                    cells.chunked(columns).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                        ) {
                            pair.forEach { event ->
                                val cellModifier = Modifier.weight(1f).fillMaxHeight()
                                if (event == null) {
                                    EventNewTile(onClick = onCreateEvent, modifier = cellModifier)
                                } else {
                                    EventRingCard(
                                        state = event,
                                        modifier =
                                            cellModifier.proClickable(
                                                onClick = { onEventClick(event.id) },
                                                shape = ProExpenseTheme.shapes.card,
                                            ),
                                    )
                                }
                            }
                            if (pair.size < columns) Spacer(Modifier.weight(1f))
                        }
                    }
                    if (archived.isNotEmpty()) {
                        ArchivedRow(count = archived.size, onClick = { showArchived = true })
                    }
                }
            }
        }

        HomeBottomNav(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            onAddClick = onAddClick,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun PlanFilterChips(
    selected: EventListFilter,
    onSelect: (EventListFilter) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8)) {
        EventListFilter.entries.forEach { option ->
            FilterChip(
                label = stringResource(option.labelRes),
                selected = option == selected,
                onClick = { onSelect(option) },
            )
        }
    }
}

private enum class EventListFilter(
    val labelRes: Int,
    val emptyRes: Int,
) {
    Active(R.string.events_filter_active, R.string.plans_filter_empty_active),
    Closed(R.string.events_filter_closed, R.string.plans_filter_empty_closed),
    All(R.string.events_filter_all, R.string.plans_filter_empty_active),
}

/** Dashed "New event" cell at the end of the grid (canvas Event-L2-RingGrid). */
@Composable
private fun EventNewTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.card
    val dashColor = colors.primary.copy(alpha = 0.5f)
    Column(
        modifier =
            modifier
                .heightIn(min = EventNewTileMinHeight)
                .drawBehind {
                    val px = 1.dp.toPx()
                    val radius = 16.dp.toPx()
                    val dash = 4.dp.toPx()
                    drawRoundRect(
                        color = dashColor,
                        topLeft =
                            androidx.compose.ui.geometry
                                .Offset(px / 2, px / 2),
                        size = size.copy(width = size.width - px, height = size.height - px),
                        cornerRadius = CornerRadius(radius, radius),
                        style = Stroke(width = px, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
                    )
                }.clip(shape)
                .proClickable(onClick = onClick, shape = shape, role = Role.Button)
                .padding(dimens.space14),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ProIcon(glyph = ProIconGlyph.Plus, contentDescription = null, tint = colors.primaryText, size = dimens.iconNav)
        Text(
            text = stringResource(R.string.events_new_event),
            style = ProExpenseTheme.typography.bodySemiBold,
            color = colors.primaryText,
            modifier = Modifier.padding(top = dimens.space6),
        )
    }
}

private val EventNewTileMinHeight = 124.dp
private const val LARGE_FONT_SCALE = 1.5f

/** Empty hub (REQ-PLN-4 hub): plans are optional, one card per type, then New plan. */
@Composable
private fun EventEmptyContent(
    onCreateEvent: () -> Unit,
    onCreateType: (PlanKind) -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {},
    chips: @Composable () -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(dimens.space12)) {
        chips()
        PlanKind.entries.forEach { kind ->
            PlanTypeCard(kind = kind, onClick = { onCreateType(kind) })
        }
        Text(
            text = stringResource(R.string.plans_empty_note),
            style = typography.body,
            color = colors.onSurfaceMuted,
        )
        ProButton(
            text = stringResource(R.string.events_new_event),
            onClick = onCreateEvent,
            variant = ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            leading = {
                ProIcon(
                    glyph = ProIconGlyph.Plus,
                    contentDescription = null,
                    tint = colors.onPrimaryWarm,
                    size = dimens.iconInline,
                )
            },
            modifier = Modifier.padding(top = dimens.space4),
        )
        footer()
    }
}

@Composable
private fun PlanTypeCard(
    kind: PlanKind,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .proCardShadow(shape)
                .background(colors.surface, shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .clip(shape)
                .proClickable(onClick = onClick, shape = shape, role = Role.Button)
                .padding(dimens.space16),
        horizontalArrangement = Arrangement.spacedBy(dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlanTypeTile(glyph = kind.glyph)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space2)) {
            Text(text = stringResource(kind.nameRes), style = typography.sectionHead, color = colors.onSurface)
            Text(text = stringResource(kind.bodyRes), style = typography.body, color = colors.onSurfaceMuted)
        }
        ProIcon(
            glyph = ProIconGlyph.ChevronRight,
            contentDescription = null,
            tint = colors.muted,
            size = dimens.iconInline,
        )
    }
}

@Preview(
    name = "Event budget — empty",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun EventBudgetListEmptyPreview() {
    ProExpenseTheme {
        EventBudgetListScreen(
            events = emptyList(),
            onCreateEvent = {},
            onEventClick = {},
            selectedTab = HomeNavTab.Budget,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}

@Preview(
    name = "Event budget — list (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun EventBudgetListDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        EventBudgetListScreen(
            events = previewEventList,
            onCreateEvent = {},
            onEventClick = {},
            selectedTab = HomeNavTab.Budget,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}

@Preview(
    name = "Event budget — loading",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun EventBudgetListLoadingPreview() {
    ProExpenseTheme {
        EventBudgetListScreen(
            events = emptyList(),
            onCreateEvent = {},
            onEventClick = {},
            selectedTab = HomeNavTab.Budget,
            onTabSelected = {},
            onAddClick = {},
            isLoading = true,
        )
    }
}

@Preview(
    name = "Event budget — list",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun EventBudgetListPreview() {
    ProExpenseTheme {
        EventBudgetListScreen(
            events = previewEventList,
            onCreateEvent = {},
            onEventClick = {},
            selectedTab = HomeNavTab.Budget,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}
