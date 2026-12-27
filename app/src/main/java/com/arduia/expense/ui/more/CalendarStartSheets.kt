package com.arduia.expense.ui.more

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.data.WeekStart
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.ui.design.ProBottomSheet
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProDayOfMonthGrid
import com.arduia.expense.ui.design.ProOptionRow
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.design.rememberDateRangeText
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.home.toLocalDate
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import java.text.DateFormatSymbols
import java.util.Calendar

private const val DAYS_PER_WEEK = 7

/** The two sheets of [editor], above whatever screen opened them; [onNotSaved] gets the message to show. */
@Composable
fun CalendarStartSheets(
    editor: CalendarStartEditor,
    onNotSaved: (ProToastData) -> Unit,
) {
    ProBottomSheetHost(
        visible = editor.sheet == CalendarStartSheet.Week,
        title = stringResource(R.string.week_starts_on),
        onClose = editor::close,
        allowTall = true,
    ) {
        editor.choice?.let { WeekStartContent(it.week, editor.regionDay, onSelect = editor::chooseWeek) }
    }
    ProBottomSheetHost(
        visible = editor.sheet == CalendarStartSheet.Month,
        title = stringResource(R.string.month_starts_on),
        onClose = editor::close,
        allowTall = true,
    ) {
        MonthStartContent(
            state = MonthStartUi(editor.picked, editor.canSave, editor.isSaving),
            today = rememberToday(),
            onPick = editor::pick,
            onSave = editor::saveMonth,
        )
    }
    // Added when a sheet opens, so back reaches it before a screen that was opened after this host.
    if (editor.sheet != null) BackHandler(onBack = editor::close)

    val notSaved = stringResource(R.string.calendar_start_not_saved)
    var told by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(editor.failures) {
        if (editor.failures > told) onNotSaved(ProToastData(ProToastKind.Problem, notSaved))
        told = editor.failures
    }
}

@Composable
internal fun WeekStartContent(
    selected: WeekStart,
    regionDay: Int,
    onSelect: (WeekStart) -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()
    Column(
        Modifier.verticalFadingEdge(scroll).verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        SheetCaption(stringResource(R.string.week_starts_caption))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(dimens.space6)) {
            WeekStart.entries.forEach { week ->
                val day = week.isoDay
                ProOptionRow(
                    label = if (day == null) stringResource(R.string.week_starts_region) else weekdayName(day),
                    selected = week == selected,
                    onClick = { onSelect(week) },
                    modifier = Modifier.heightIn(min = dimens.pinnedButtonHeight),
                    detail =
                        if (day == null) {
                            stringResource(R.string.week_starts_region_now, weekdayName(regionDay))
                        } else {
                            null
                        },
                )
            }
        }
    }
}

internal data class MonthStartUi(
    val picked: Int,
    val canSave: Boolean,
    val isSaving: Boolean = false,
)

/** The days scroll in a short window or at large text; Save stays in view. */
@Composable
internal fun MonthStartContent(
    state: MonthStartUi,
    today: LocalDate,
    onPick: (Int) -> Unit,
    onSave: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space14)) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalFadingEdge(scroll).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            SheetCaption(stringResource(R.string.month_starts_caption))
            ProDayOfMonthGrid(selected = state.picked, onSelect = onPick, enabled = !state.isSaving)
            MonthPreview(state.picked, today)
        }
        ProButton(
            text = stringResource(R.string.more_budget_save),
            onClick = onSave,
            modifier = Modifier.proToastFloor(),
            size = ProButtonSize.Lg,
            enabled = state.canSave || state.isSaving,
            loading = state.isSaving,
            fillMaxWidth = true,
        )
    }
}

/** R4, R5: the dates the picked day gives, before anything is saved. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthPreview(
    picked: Int,
    today: LocalDate,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val month = CalendarStart(firstDayOfWeek = 1, monthDay = picked).month(today)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(colors.primaryTint, ProExpenseTheme.shapes.keypadKey)
                .padding(horizontal = dimens.space14, vertical = dimens.space12)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(dimens.space4),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.month_starts_this_month),
                style = typography.captionMedium,
                color = colors.onSurfaceVariant,
            )
            Text(
                text = rememberDateRangeText(today.year).monthDates(month, today),
                style = typography.sectionHead.copy(fontSize = typography.bodySemiBold.fontSize),
                color = colors.onSurface,
            )
        }
        if (picked > CalendarStart.LAST_DAY_IN_EVERY_MONTH) {
            Text(
                text = stringResource(R.string.month_starts_short_months),
                style = typography.caption,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SheetCaption(text: String) {
    Text(text = text, style = ProExpenseTheme.typography.caption, color = ProExpenseTheme.colors.onSurfaceMuted)
}

/** [isoDay] counts Monday 1 to Sunday 7. */
@Composable
internal fun weekdayName(isoDay: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(isoDay, locale) { DateFormatSymbols(locale).weekdays[isoDay % DAYS_PER_WEEK + Calendar.SUNDAY] }
}

@Composable
internal fun rememberToday(): LocalDate = remember { Calendar.getInstance().toLocalDate() }

private val previewToday = LocalDate(2026, 5, 21)

@Composable
private fun SheetPreview(
    title: Int,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    ProExpenseTheme(darkTheme = darkTheme) {
        ProBottomSheet(title = stringResource(title), onClose = {}, allowTall = true, content = content)
    }
}

@Preview(name = "Week starts on — phone’s region", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun WeekRegionPreview() = SheetPreview(R.string.week_starts_on) { WeekStartContent(WeekStart.REGION, 1) {} }

@Preview(name = "Week starts on — Sunday (dark)", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun WeekSundayPreview() {
    SheetPreview(R.string.week_starts_on, darkTheme = true) { WeekStartContent(WeekStart.SUNDAY, 1) {} }
}

@Preview(name = "Month starts on — unchanged", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun MonthUnchangedPreview() =
    SheetPreview(R.string.month_starts_on) { MonthStartContent(MonthStartUi(1, canSave = false), previewToday, {}, {}) }

@Preview(name = "Month starts on — day 31", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun MonthShortMonthsPreview() =
    SheetPreview(R.string.month_starts_on) { MonthStartContent(MonthStartUi(31, canSave = true), previewToday, {}, {}) }

@Preview(name = "Month starts on — saving", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun MonthSavingPreview() =
    SheetPreview(R.string.month_starts_on) {
        MonthStartContent(MonthStartUi(15, canSave = false, isSaving = true), previewToday, {}, {})
    }
