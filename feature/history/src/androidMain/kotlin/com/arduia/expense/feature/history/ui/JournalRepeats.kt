package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.arduia.expense.ui.design.proClickable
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

/** The Repeats row on an expense's detail (spec 06 ❽). */
@Composable
internal fun JournalRepeatsCard(
    repeat: JournalRepeatUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .background(colors.surface)
                .proClickable(onClick = onClick, shape = shape)
                .padding(dimens.cardPadding)
                .testTag("journal_repeats_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Box(
            modifier = Modifier.size(dimens.iconBadge).clip(CircleShape).background(colors.primaryTint),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(glyph = ProIconGlyph.Repeat, contentDescription = null, tint = colors.primary)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.journal_repeats_label),
                style = typography.bodyMedium,
                color = colors.onSurface,
            )
            if (repeat.frequency != null && repeat.nextDueLabel != null) {
                Text(
                    text = stringResource(R.string.journal_repeats_next, repeat.nextDueLabel),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        }
        Text(text = frequencyLabel(repeat.frequency), style = typography.navAction, color = colors.primary)
        ProIcon(
            glyph = ProIconGlyph.ChevronRight,
            contentDescription = null,
            tint = colors.primary,
            size = dimens.iconInline,
        )
    }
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

@Preview(name = "Repeats row — monthly", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun JournalRepeatsCardPreview() {
    ProExpenseTheme {
        JournalRepeatsCard(
            repeat = JournalRepeatUi(RepeatFrequency.MONTHLY, "Jan 1"),
            onClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Repeats row — off", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun JournalRepeatsCardOffPreview() {
    ProExpenseTheme {
        JournalRepeatsCard(repeat = JournalRepeatUi(null), onClick = {}, modifier = Modifier.padding(16.dp))
    }
}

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
