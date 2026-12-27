package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val COLUMNS = 7

/** The days 1 to 31 of any month, one of them chosen (REQ-MORE-4 R3). They stand under no weekday. */
@Composable
fun ProDayOfMonthGrid(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val gap = ProExpenseTheme.dimensions.space4
    val rows = (CalendarStart.FIRST_DAY..CalendarStart.LAST_DAY).chunked(COLUMNS)
    Column(modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEach { days ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                days.forEach { day -> DayCell(day, isSelected = day == selected, enabled) { onSelect(day) } }
                repeat(COLUMNS - days.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(
    day: Int,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.keypadKey
    val label = stringResource(R.string.day_of_month, day)
    Box(
        modifier =
            Modifier
                .weight(1f)
                .heightIn(min = dimens.space44)
                .clip(shape)
                .background(if (isSelected) colors.primary else colors.paper)
                .proClickable(onClick = onClick, shape = shape, enabled = enabled, role = Role.RadioButton)
                .semantics {
                    selected = isSelected
                    contentDescription = label
                },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.toString(),
            style = if (isSelected) typography.pickerDaySelected else typography.pickerDay,
            color = if (isSelected) colors.onPrimary else colors.onSurface,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

@Preview(name = "Day of month — 15", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun DayOfMonthGridPreview() {
    ProExpenseTheme { ProDayOfMonthGrid(15, onSelect = {}, Modifier.padding(ProExpenseTheme.dimensions.space16)) }
}

@Preview(name = "Day of month — 31 (dark)", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun DayOfMonthGridDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        ProDayOfMonthGrid(31, onSelect = {}, Modifier.padding(ProExpenseTheme.dimensions.space16))
    }
}
