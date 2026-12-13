package com.arduia.expense.ui.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * Single-date full-screen picker (e.g. a debt due date) matching the Claude Design "Date & Time
 * Picker — Dev Handoff" spec's `DatePickerSheet`. When [allowClear] is true, a secondary Clear
 * button sits beside Apply — the field this feeds is optional and previously had no way back to
 * "unset" once a date was picked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerScreen(
    visible: Boolean,
    title: String,
    initialEpochMillis: Long?,
    allowClear: Boolean,
    onApply: (Long) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    initialDisplayedMonthEpochMillis: Long? = null,
    maxEpochMillis: Long? = null,
) {
    val dimens = ProExpenseTheme.dimensions

    // See DateTimePickerScreen for why this keys on the initial value, not `visible`.
    val datePickerState =
        key(initialEpochMillis) {
            val initialSelected = initialEpochMillis?.let(::startOfDay)
            rememberDatePickerState(
                initialSelectedDateMillis = initialSelected,
                initialDisplayedMonthMillis = initialDisplayedMonthEpochMillis ?: initialSelected,
                selectableDates =
                    object : SelectableDates {
                        override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                            maxEpochMillis == null || utcTimeMillis <= maxEpochMillis
                    },
            )
        }
    val selected = datePickerState.selectedDateMillis

    PickerScreenShell(
        visible = visible,
        title = title,
        onClose = onDismiss,
        footer = {
            DatePickerFooter(
                selected = selected,
                allowClear = allowClear,
                onApply = onApply,
                onClear = onClear,
                onDismiss = onDismiss,
            )
        },
    ) {
        // Scrolls on short windows (split screen) instead of letting the footer cover the last weeks.
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight
            Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                MaterialTheme(typography = proDatePickerTypography()) {
                    DatePicker(
                        state = datePickerState,
                        title = null,
                        headline = null,
                        showModeToggle = false,
                        colors = proDatePickerColors(),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = viewportHeight)
                                .fitMaterialDatePickerWidth(),
                    )
                }
            }
        }
    }
}

@Preview(
    name = "Date picker — empty, clearable",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun DatePickerScreenEmptyPreview() {
    ProExpenseTheme {
        DatePickerScreen(
            visible = true,
            title = "Due date",
            initialEpochMillis = null,
            allowClear = true,
            onApply = {},
            onClear = {},
            onDismiss = {},
            initialDisplayedMonthEpochMillis = PREVIEW_DISPLAYED_MONTH_MILLIS,
        )
    }
}

@Preview(
    name = "Date picker — selected",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun DatePickerScreenSelectedPreview() {
    ProExpenseTheme {
        DatePickerScreen(
            visible = true,
            title = "Due date",
            initialEpochMillis = 1_716_600_000_000L,
            allowClear = true,
            onApply = {},
            onClear = {},
            onDismiss = {},
        )
    }
}

@Composable
private fun DatePickerFooter(
    selected: Long?,
    allowClear: Boolean,
    onApply: (Long) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val useLabel =
        selected?.let { stringResource(R.string.date_picker_use, PlatformDateFormatter.shortDateLabel(it)) }
            ?: stringResource(R.string.date_picker_select)
    ProButtonRow(spacing = dimens.space8) {
        if (allowClear) {
            ProButton(
                text = stringResource(R.string.date_picker_clear),
                onClick = {
                    onClear()
                    onDismiss()
                },
                variant = ProButtonVariant.Secondary,
                size = ProButtonSize.Md,
                fillMaxWidth = true,
            )
        }
        ProButton(
            text = useLabel,
            onClick = {
                selected?.let {
                    onApply(it)
                    onDismiss()
                }
            },
            enabled = selected != null,
            size = ProButtonSize.Md,
            fillMaxWidth = true,
        )
    }
}

// A fixed month (May 2024) keeps the empty preview free of the real "today" ring.
private const val PREVIEW_DISPLAYED_MONTH_MILLIS = 1_716_600_000_000L
