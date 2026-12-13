package com.arduia.expense.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.EmptyStateContent
import com.arduia.expense.ui.design.HeroGreeting
import com.arduia.expense.ui.design.NoticeBanner
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.ProTransactionRowModel
import com.arduia.expense.ui.design.QuickAccessTile
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proIconClickable
import com.arduia.expense.ui.design.rememberProSwipeGroupState
import com.arduia.expense.ui.preview.HomeActiveEventState
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.preview.previewHomeBudget
import com.arduia.expense.ui.preview.previewHomeCasual
import com.arduia.expense.ui.preview.previewHomeEmpty
import com.arduia.expense.ui.preview.previewHomeEvent
import com.arduia.expense.ui.preview.previewHomeLoading
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlin.math.roundToInt

private val HomeHeaderTintHeight = 140.dp
private const val HOME_HEADER_TINT_MID = 0.6f

@Composable
fun HomeScreenContent(
    state: HomeUiState,
    onReportsClick: () -> Unit,
    onDebtClick: () -> Unit,
    onSplitClick: () -> Unit,
    onEventsClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPinSetupBanner: Boolean = false,
    onPinBannerTap: () -> Unit = {},
    onPinBannerDismiss: () -> Unit = {},
    onActiveEventClick: (String) -> Unit = {},
    onLogFirstExpense: () -> Unit = {},
    onSetBudget: () -> Unit = {},
    onDismissBudgetInvite: () -> Unit = {},
    onCustomizeQuickAccess: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onRowClick: (ProTransactionRowModel) -> Unit = {},
    visibleTiles: List<QuickAccessTileType> = QuickAccessPrefs.defaultVisible,
    weekControl: HomeWeekControl? = null,
    captureActions: HomeCaptureActions? = null,
    swipeGroup: ProSwipeGroupState = rememberProSwipeGroupState(),
    capture: HomeCaptureRowState? = null,
) {
    val dimens = ProExpenseTheme.dimensions
    val week = state.week
    // Without a hoisted selection (previews, tests) the day is kept here. Keyed by the day's
    // caption, not its index: the week rolls over at midnight and on the first day of the week,
    // and a saved index would then point at a different day.
    var selectedCaption by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedIndex =
        weekControl?.selectedIndex?.takeIf { week != null && it in week.days.indices }
            ?: week
                ?.days
                ?.indexOfFirst { it.caption == selectedCaption && !it.isFuture }
                ?.takeIf { it >= 0 } ?: week?.todayIndex ?: 0
    var whyExpandedFor by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedDay = week?.days?.getOrNull(selectedIndex)
    val whyExpanded = selectedDay != null && selectedDay.why != null && whyExpandedFor == selectedDay.caption
    val onSelectDay: (Int) -> Unit = { index ->
        if (weekControl != null) {
            weekControl.onSelectDay(index)
        } else {
            week?.let { selectedCaption = it.days[index].caption }
        }
    }
    val weekActions =
        weekControl?.actions ?: HomeWeekActions(
            onStepDay = { direction ->
                val target = selectedIndex + direction
                if (week != null && target in week.days.indices && !week.days[target].isFuture) onSelectDay(target)
            },
        )

    val header: @Composable () -> Unit = {
        HomeHeaderContent(
            state = state,
            showPinSetupBanner = showPinSetupBanner,
            onPinBannerTap = onPinBannerTap,
            onPinBannerDismiss = onPinBannerDismiss,
            onActiveEventClick = onActiveEventClick,
            onNotificationsClick = onNotificationsClick,
            onCustomizeQuickAccess = onCustomizeQuickAccess,
            onSetBudget = onSetBudget,
            onDismissBudgetInvite = onDismissBudgetInvite,
            onReportsClick = onReportsClick,
            onDebtClick = onDebtClick,
            onSplitClick = onSplitClick,
            onEventsClick = onEventsClick,
            visibleTiles = visibleTiles,
            alertSlot =
                state.budgetAlert?.takeIf { state.budgetLoaded && !state.isLoading }?.let { alert ->
                    { HomeBudgetBanner(state = alert, onView = { captureActions?.onViewBudget?.invoke() }) }
                },
            captureSlot =
                capture?.takeIf { !state.isLoading }?.let { row ->
                    {
                        HomeCaptureRow(
                            state = row,
                            onVoice = { captureActions?.onVoice?.invoke() },
                            onScan = { captureActions?.onScan?.invoke() },
                            onTurnOn = { captureActions?.onTurnOnCapture?.invoke() },
                        )
                    }
                },
            dueSlot =
                state.dueItems?.takeIf { it.isNotEmpty() && !state.isLoading }?.let { items ->
                    {
                        HomeDueCard(
                            items = items,
                            group = swipeGroup,
                            onLog = { captureActions?.onLogDue?.invoke(it) },
                            onSkip = { captureActions?.onSkipDue?.invoke(it) },
                        )
                    }
                },
            peopleSlot =
                state.people?.takeIf { it.isNotEmpty() && !state.isLoading }?.let { people ->
                    {
                        HomePeopleCard(
                            people = people,
                            onPersonClick = { captureActions?.onPersonClick?.invoke(it.key, it.currencyCode) },
                            onSeeAll = { captureActions?.onSeeAllPeople?.invoke() },
                            nudge = state.peopleNudge,
                            onRemind = { captureActions?.onRemindPerson?.invoke(it.key, it.currencyCode) },
                        )
                    }
                },
            weekSlot =
                if (week != null && !state.isEmpty && !state.isLoading) {
                    {
                        HomeWeekCard(
                            week = week,
                            selectedIndex = selectedIndex,
                            onSelectDay = onSelectDay,
                            whyExpanded = whyExpanded,
                            onToggleWhy = {
                                whyExpandedFor = if (whyExpanded) null else selectedDay?.caption
                            },
                            actions = weekActions,
                        )
                    }
                } else {
                    null
                },
        )
    }

    // The loading/empty states scroll as one page, header included, like the populated list does.
    // A fixed Column hands height out top to bottom, so on a short window or with larger text the
    // last children (the "Log your first expense" pill, the "or tap +" hint) were squeezed — the
    // pill cut mid-glyph, the hint dropped. On tall screens the spacers keep the empty block centred
    // in the space below the header, as before.
    if (state.isLoading || state.isEmpty) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val viewportHeight = maxHeight
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = viewportHeight),
            ) {
                header()

                // While loading, records arrive asynchronously after first composition — showing
                // the empty illustration here would flash it on every cold start for a user who
                // actually has records.
                if (!state.isLoading) {
                    Spacer(modifier = Modifier.weight(1f))
                    HomeEmptyContent(
                        onLogFirstExpense = onLogFirstExpense,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = dimens.screenPadding),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(dimens.navShellBottomInset))
            }
        }
    } else {
        val listState = rememberLazyListState()
        // R3a: scrolling the list closes an open swipe row.
        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress) swipeGroup.closeAll()
        }
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = dimens.navShellBottomInset),
        ) {
            item(key = "header") { header() }
            if (selectedDay != null) {
                item(key = "day") {
                    HomeDayEntries(
                        day = selectedDay,
                        biggestFirst = whyExpanded,
                        onRowClick = onRowClick,
                        swipe = captureActions?.let { HomeRowSwipe(swipeGroup, it) },
                        // R9 (Q10): on a selected day with no entries, Add is dated that day.
                        onAddClick = {
                            if (weekControl != null) weekActions.onAddForDay(selectedIndex) else onLogFirstExpense()
                        },
                        modifier =
                            Modifier
                                .padding(horizontal = dimens.screenPadding)
                                .padding(top = dimens.space18),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHeaderContent(
    state: HomeUiState,
    showPinSetupBanner: Boolean,
    onPinBannerTap: () -> Unit,
    onPinBannerDismiss: () -> Unit,
    onActiveEventClick: (String) -> Unit,
    onNotificationsClick: () -> Unit,
    onCustomizeQuickAccess: () -> Unit,
    onSetBudget: () -> Unit,
    onDismissBudgetInvite: () -> Unit,
    onReportsClick: () -> Unit,
    onDebtClick: () -> Unit,
    onSplitClick: () -> Unit,
    onEventsClick: () -> Unit,
    visibleTiles: List<QuickAccessTileType>,
    weekSlot: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    alertSlot: (@Composable () -> Unit)? = null,
    dueSlot: (@Composable () -> Unit)? = null,
    peopleSlot: (@Composable () -> Unit)? = null,
    captureSlot: (@Composable () -> Unit)? = null,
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
        HomeHeader(
            dateLabel = state.dateLabel,
            greetingName = state.greetingName,
            greetingPrefixRes = state.greetingPrefixRes,
            onNotificationsClick = onNotificationsClick,
        )

        if (showPinSetupBanner) {
            NoticeBanner(
                title = stringResource(R.string.home_pin_banner_title),
                body = stringResource(R.string.home_pin_banner_body),
                onClick = onPinBannerTap,
                onDismiss = onPinBannerDismiss,
                dismissContentDescription = stringResource(R.string.dismiss),
            )
        }

        alertSlot?.invoke()

        // The budget arrives after first composition; showing either card before then would flash
        // "Set a monthly budget" at a user who already has one.
        if (state.budgetLoaded && !state.isLoading) {
            val pace = state.pace
            if (pace != null) {
                HomeBudgetRingCard(pace = pace)
            } else {
                HomeNoBudgetCard(
                    monthLabel = state.monthLabel,
                    monthSpend = state.monthSpend,
                    onSetBudget = onSetBudget.takeUnless { state.isEmpty },
                    dismissed = state.budgetInviteDismissed,
                    onDismiss = onDismissBudgetInvite,
                )
            }
        }

        captureSlot?.invoke()

        dueSlot?.invoke()

        peopleSlot?.invoke()

        weekSlot?.invoke()

        state.activeEvent?.let { event ->
            HomeActiveEventCard(
                event = event,
                onClick = { onActiveEventClick(event.eventId) },
            )
        }

        HomeQuickAccessSection(
            showCustomize = !state.isEmpty,
            onCustomize = onCustomizeQuickAccess,
            onReportsClick = onReportsClick,
            onDebtClick = onDebtClick,
            onSplitClick = onSplitClick,
            onEventsClick = onEventsClick,
            visibleTiles = visibleTiles,
        )
    }
}

@Composable
private fun HomeHeader(
    dateLabel: String,
    greetingName: String,
    greetingPrefixRes: String,
    onNotificationsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val greetingPrefix =
        when (greetingPrefixRes) {
            "welcome" -> stringResource(R.string.home_welcome_prefix)
            else -> stringResource(R.string.home_greeting_prefix)
        }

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
                    prefix = greetingPrefix,
                    prefixColor = colors.onPrimaryTint,
                    emphasisColor = colors.onPrimaryTint,
                    modifier = Modifier.padding(top = dimens.space6),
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

private val HomeEventIconSize = 28.dp
private val HomeEventIconShape = RoundedCornerShape(9.dp)
private val HomeEventBarHeight = 6.dp
private const val PERCENT_SCALE = 100

// Canvas's own $-to-digit size ratios: MonthSpendCard 21/40≈0.53, event card 14/22≈0.64 — this
// splits the difference as one shared token rather than two untethered one-off sp values.
private const val CURRENCY_SYMBOL_SCALE = 0.55f

private data class HomeEventAccent(
    val ink: Color,
    val deep: Color,
    val tint: Color,
)

// Home's floating event card is canvas's own `VBCardSpendTrip` — visually distinct from the
// Events-list screen's `EventBudgetCard` (small @-tagged icon, tag/gold accent, inline "$X left
// of $Y" caption, percent-remaining pill), not a reuse of that shared component.
@Composable
private fun HomeActiveEventCard(
    event: HomeActiveEventState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val cardShape = ProExpenseTheme.shapes.heroCard
    val accent =
        if (event.isOverBudget) {
            HomeEventAccent(colors.danger, colors.danger, colors.dangerTint)
        } else {
            HomeEventAccent(colors.tag, colors.tagDeep, colors.tagTint)
        }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .proCardShadow(cardShape)
                .clip(cardShape)
                .border(BorderStroke(1.dp, colors.line), cardShape)
                .background(colors.surface)
                .proClickable(onClick = onClick, shape = cardShape, scaleOnPress = false)
                .padding(horizontal = dimens.space18, vertical = dimens.space16),
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        HomeEventHeaderRow(event = event, accent = accent)
        HomeEventAmountRow(event = event, accent = accent)
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(HomeEventBarHeight)
                    .clip(ProExpenseTheme.shapes.chip)
                    .background(accent.tint),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(event.progress.coerceIn(0f, 1f))
                        .height(HomeEventBarHeight)
                        .clip(ProExpenseTheme.shapes.chip)
                        .background(Brush.horizontalGradient(listOf(accent.ink, accent.deep)))
                        .align(Alignment.CenterStart),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeEventHeaderRow(
    event: HomeActiveEventState,
    accent: HomeEventAccent,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    // FlowRow: at large text or with a long title the date moves under the title instead of colliding.
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(dimens.space4),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.padding(end = dimens.space8),
            horizontalArrangement = Arrangement.spacedBy(dimens.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(HomeEventIconSize)
                        .clip(HomeEventIconShape)
                        .background(accent.tint),
                contentAlignment = Alignment.Center,
            ) {
                ProIcon(
                    glyph = ProIconGlyph.At,
                    contentDescription = null,
                    tint = accent.ink,
                    size = dimens.iconTag + dimens.space4,
                )
            }
            Text(
                text = event.title,
                style = typography.bodySemiBold,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(text = event.dateRange.uppercase(), style = typography.eyebrow, color = colors.onSurfaceMuted)
    }
}

@Composable
private fun HomeEventAmountRow(
    event: HomeActiveEventState,
    accent: HomeEventAccent,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val remainingPercent = ((1f - event.progress.coerceIn(0f, 1f)) * PERCENT_SCALE).roundToInt()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text =
                buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = accent.ink,
                            fontSize = typography.cardAmount.fontSize * CURRENCY_SYMBOL_SCALE,
                        ),
                    ) {
                        append(event.spentLabel.take(1))
                    }
                    withStyle(
                        SpanStyle(
                            textDecoration = if (event.isOverBudget) TextDecoration.LineThrough else null,
                        ),
                    ) {
                        append(event.spentLabel.drop(1))
                    }
                    append(' ')
                    withStyle(
                        SpanStyle(
                            fontSize = typography.caption.fontSize,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurfaceMuted,
                        ),
                    ) {
                        append(event.budgetLabel)
                    }
                },
            style = typography.cardAmount,
            color = if (event.isOverBudget) colors.danger else colors.onSurface,
        )
        Text(
            text = stringResource(R.string.home_event_remaining_percent, remainingPercent),
            style = typography.eyebrow,
            color = accent.deep,
            modifier =
                Modifier
                    .background(accent.tint, ProExpenseTheme.shapes.chip)
                    .padding(horizontal = dimens.space8, vertical = dimens.space4),
        )
    }
}

@Composable
private fun CustomizeAction(onClick: () -> Unit) {
    val colors = ProExpenseTheme.colors
    ProTextAction(
        text = stringResource(R.string.customize),
        onClick = onClick,
        style = ProExpenseTheme.typography.caption,
        color = colors.onSurfaceMuted,
        leading = {
            ProIcon(
                glyph = ProIconGlyph.Edit,
                contentDescription = null,
                tint = colors.onSurfaceMuted,
                size = ProExpenseTheme.dimensions.iconInline,
            )
        },
    )
}

@Composable
private fun HomeQuickAccessSection(
    showCustomize: Boolean,
    onCustomize: () -> Unit,
    onReportsClick: () -> Unit,
    onDebtClick: () -> Unit,
    onSplitClick: () -> Unit,
    onEventsClick: () -> Unit,
    visibleTiles: List<QuickAccessTileType> = QuickAccessPrefs.defaultVisible,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(modifier = modifier.fillMaxWidth()) {
        ProSectionHeader(
            label = stringResource(R.string.quick_access_section),
            trailing =
                if (showCustomize) {
                    {
                        CustomizeAction(onClick = onCustomize)
                    }
                } else {
                    null
                },
        )
        // Equal-height tiles: a label that needs more room grows every tile, not just its own.
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = dimens.space10)
                    .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            visibleTiles.forEach { tile ->
                val (icon, labelRes, onClick) =
                    when (tile) {
                        QuickAccessTileType.Reports ->
                            Triple(ProIconGlyph.FeatReports, R.string.quick_access_reports, onReportsClick)
                        QuickAccessTileType.Debt ->
                            Triple(ProIconGlyph.FeatDebt, R.string.quick_access_debt, onDebtClick)
                        QuickAccessTileType.Split ->
                            Triple(ProIconGlyph.FeatSplit, R.string.quick_access_split, onSplitClick)
                        QuickAccessTileType.Events ->
                            Triple(ProIconGlyph.FeatEvents, R.string.quick_access_events, onEventsClick)
                    }
                // Goals (Events) is the one tile canvas gives a gold accent — the other three
                // share the default blue tint.
                val isGoalsTile = tile == QuickAccessTileType.Events
                QuickAccessTile(
                    label = stringResource(labelRes),
                    icon = icon,
                    onClick = onClick,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    iconTint = if (isGoalsTile) colors.highlightDeep else null,
                    iconBackground = if (isGoalsTile) colors.highlightTint else null,
                )
            }
        }
    }
}

@Composable
private fun HomeEmptyContent(
    onLogFirstExpense: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyStateContent(
        title = stringResource(R.string.home_empty_title),
        subtitle = stringResource(R.string.home_empty_subtitle),
        actionLabel = stringResource(R.string.home_log_first_expense),
        onActionClick = onLogFirstExpense,
        addHintPrefix = stringResource(R.string.home_empty_tap_add_prefix),
        addHintSuffix = stringResource(R.string.home_empty_tap_add_suffix),
        modifier = modifier,
    )
}

@Preview(
    name = "Home — casual",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeCasualPreview() {
    ProExpenseTheme {
        HomeScreenContent(
            state = previewHomeCasual,
            onReportsClick = {},
            onDebtClick = {},
            onSplitClick = {},
            onEventsClick = {},
        )
    }
}

@Preview(
    name = "Home — casual (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeCasualDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        HomeScreenContent(
            state = previewHomeCasual,
            onReportsClick = {},
            onDebtClick = {},
            onSplitClick = {},
            onEventsClick = {},
        )
    }
}

@Preview(
    name = "Home — budget",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeBudgetPreview() {
    ProExpenseTheme {
        HomeScreenContent(
            state = previewHomeBudget,
            onReportsClick = {},
            onDebtClick = {},
            onSplitClick = {},
            onEventsClick = {},
        )
    }
}

@Preview(
    name = "Home — event",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeEventPreview() {
    ProExpenseTheme {
        HomeScreenContent(
            state = previewHomeEvent,
            onReportsClick = {},
            onDebtClick = {},
            onSplitClick = {},
            onEventsClick = {},
        )
    }
}

@Preview(
    name = "Home — event (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeEventDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        HomeScreenContent(
            state = previewHomeEvent,
            onReportsClick = {},
            onDebtClick = {},
            onSplitClick = {},
            onEventsClick = {},
        )
    }
}

@Preview(
    name = "Home — empty",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeEmptyPreview() {
    ProExpenseTheme {
        HomeScreenContent(
            state = previewHomeEmpty,
            onReportsClick = {},
            onDebtClick = {},
            onSplitClick = {},
            onEventsClick = {},
        )
    }
}

@Preview(
    name = "Home — loading",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeLoadingPreview() {
    ProExpenseTheme {
        HomeScreenContent(
            state = previewHomeLoading,
            onReportsClick = {},
            onDebtClick = {},
            onSplitClick = {},
            onEventsClick = {},
        )
    }
}

@Preview(
    name = "Home — casual with PIN banner",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeCasualWithPinBannerPreview() {
    ProExpenseTheme {
        HomeScreenContent(
            state = previewHomeCasual,
            onReportsClick = {},
            onDebtClick = {},
            onSplitClick = {},
            onEventsClick = {},
            showPinSetupBanner = true,
        )
    }
}
