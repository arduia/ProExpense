package com.arduia.expense.feature.sharedcost.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.ui.preview.EventOptionUi
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proOptionRowPadding
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Picks the event a new split is logged to; **None** first, open events after (REQ-PRD-2 R7). */
@Composable
fun EventPickerSheet(
    visible: Boolean,
    options: List<EventOptionUi>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onClose: () -> Unit,
) {
    ProBottomSheetHost(
        visible = visible,
        title = stringResource(R.string.shared_event_picker_title),
        onClose = onClose,
    ) {
        EventPickerContent(options, selectedId, onSelect)
    }
}

@Composable
internal fun EventPickerContent(
    options: List<EventOptionUi>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        EventPickerRow(
            stringResource(R.string.shared_event_none),
            null,
            selectedId == null,
            "event_option_none",
        ) { onSelect(null) }
        options.forEach { option ->
            EventPickerRow(
                option.name,
                option.meta,
                option.id == selectedId,
                "event_option_${option.id}",
            ) { onSelect(option.id) }
        }
        if (options.isEmpty()) {
            Column(
                modifier = Modifier.padding(vertical = dimens.space16).testTag("event_picker_empty"),
                verticalArrangement = Arrangement.spacedBy(dimens.space4),
            ) {
                Text(
                    stringResource(R.string.shared_event_empty_title),
                    style = typography.bodyMedium,
                    color = colors.onSurface,
                )
                Text(
                    stringResource(R.string.shared_event_empty_body),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        }
    }
}

@Composable
private fun EventPickerRow(
    name: String,
    meta: String?,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .proClickable(onClick = onClick, shape = RectangleShape, role = Role.RadioButton)
                .proOptionRowPadding()
                .semantics { this.selected = selected }
                .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                name,
                style = typography.bodyMedium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta !=
                null
            ) {
                Text(
                    meta,
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            ProIcon(
                glyph = ProIconGlyph.Check,
                contentDescription = null,
                tint = colors.primary,
                size = dimens.iconInline,
            )
        }
    }
}

private val previewEvents =
    listOf(
        EventOptionUi("bali", "Trip to Bali", "Dec 10 – Dec 17 · \$840.00"),
        EventOptionUi("ofc", "Office lunch", "Dec 1 · \$62.00"),
    )

@Preview(name = "Event picker", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun EventPickerPreview() {
    ProExpenseTheme { EventPickerContent(previewEvents, selectedId = "bali", onSelect = {}) }
}

@Preview(name = "Event picker empty", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun EventPickerEmptyPreview() {
    ProExpenseTheme { EventPickerContent(emptyList(), selectedId = null, onSelect = {}) }
}
