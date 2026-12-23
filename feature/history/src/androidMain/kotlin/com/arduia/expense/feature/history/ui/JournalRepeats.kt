package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.feature.history.R
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.Flow

/** An expense's Repeats as Journal detail shows it; [frequency] null means Off (REQ-PRD-1 R4). */
data class JournalRepeatUi(
    val frequency: RepeatFrequency?,
    val nextDueLabel: String? = null,
)

/** Supplied by the app shell, which owns the repeat rules; Journal only shows and changes them. */
interface JournalRepeatControl {
    fun observe(recordId: String): Flow<JournalRepeatUi>

    suspend fun set(
        recordId: String,
        frequency: RepeatFrequency?,
    )
}

/** What the entry's menu says under Repeats: "Off", or the choice with its next date (REQ-HIS-2 R13). */
@Composable
internal fun repeatSummary(repeat: JournalRepeatUi): String {
    val choice = frequencyLabel(repeat.frequency)
    val nextDue = repeat.nextDueLabel.takeIf { repeat.frequency != null } ?: return choice
    return "$choice · ${stringResource(R.string.journal_repeats_next, nextDue)}"
}

/** The Repeats sheet: Off, Monthly, Yearly, the next date and Stop repeating (spec 06 ❽ ❾). */
@Composable
internal fun JournalRepeatsSheetContent(
    repeat: JournalRepeatUi,
    onSelect: (RepeatFrequency?) -> Unit,
    onStop: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        Text(
            text = stringResource(R.string.journal_repeats_hint),
            style = typography.caption,
            color = colors.onSurfaceMuted,
        )
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
        Column(modifier = Modifier.selectableGroup()) {
            listOf(null, RepeatFrequency.MONTHLY, RepeatFrequency.YEARLY).forEach { option ->
                val selected = repeat.frequency == option
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(option) })
                            .padding(vertical = dimens.space16, horizontal = dimens.space4)
                            .testTag("journal_repeats_option_${option?.name ?: "OFF"}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = frequencyLabel(option),
                        style = typography.body,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) ProIcon(glyph = ProIconGlyph.Check, contentDescription = null, tint = colors.primary)
                }
            }
        }
        if (repeat.frequency != null && repeat.nextDueLabel != null) {
            Text(
                text =
                    if (repeat.frequency == RepeatFrequency.MONTHLY) {
                        stringResource(R.string.journal_repeats_next_monthly, repeat.nextDueLabel)
                    } else {
                        stringResource(R.string.journal_repeats_next, repeat.nextDueLabel)
                    },
                style = typography.caption,
                color = colors.onSurfaceMuted,
                modifier = Modifier.padding(horizontal = dimens.space4),
            )
            ProButton(
                text = stringResource(R.string.journal_repeats_stop),
                onClick = onStop,
                variant = ProButtonVariant.DangerOutline,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                modifier = Modifier.padding(top = dimens.space8),
            )
        }
    }
}

@Composable
private fun frequencyLabel(frequency: RepeatFrequency?): String =
    stringResource(
        when (frequency) {
            null -> R.string.journal_repeats_off
            RepeatFrequency.MONTHLY -> R.string.journal_repeats_monthly
            RepeatFrequency.YEARLY -> R.string.journal_repeats_yearly
        },
    )

@Preview(name = "Repeats sheet — monthly", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun JournalRepeatsSheetPreview() {
    ProExpenseTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            JournalRepeatsSheetContent(
                repeat = JournalRepeatUi(RepeatFrequency.MONTHLY, "Jan 1"),
                onSelect = {},
                onStop = {},
            )
        }
    }
}
