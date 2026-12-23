package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProSectionHeaderCount
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val TITLE_LINES = 2

/** A titled Home section: the name above its card, an optional muted figure on the right. */
@Composable
internal fun HomeSectionBlock(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    content: @Composable () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        ProSectionHeader(
            label = title.uppercase(),
            modifier = Modifier.padding(horizontal = dimens.space2).semantics { heading() },
            trailing = trailing?.let { { ProSectionHeaderCount(it) } },
        )
        content()
    }
}

/** Badge, title and line, then what the row ends with: the one row shape of Home's cards. */
@Composable
internal fun HomeRow(
    title: String,
    line: String,
    badge: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    below: (@Composable () -> Unit)? = null,
    end: @Composable RowScope.() -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = dimens.space14, vertical = dimens.rowPaddingV),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            badge()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = typography.bodyMedium,
                    color = colors.onSurface,
                    maxLines = TITLE_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(text = line, style = typography.caption, color = colors.onSurfaceMuted)
                below?.invoke()
            }
            end()
        }
        if (showDivider) HorizontalDivider(color = colors.lineSoft)
    }
}
