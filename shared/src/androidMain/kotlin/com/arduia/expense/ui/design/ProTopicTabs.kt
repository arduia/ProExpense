package com.arduia.expense.ui.design

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

private val LineHeight = 3.dp

/**
 * Text tabs along the bottom edge of a card. They share the width equally; when long words or large text
 * need more, the row scrolls with a soft edge and the chosen tab is brought into view.
 */
@Composable
fun ProTopicTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(color = ProExpenseTheme.colors.line)
        BoxWithConstraints {
            val share = maxWidth / labels.size
            Row(Modifier.horizontalFadingEdge(scroll).horizontalScroll(scroll).selectableGroup()) {
                labels.forEachIndexed { index, label ->
                    TopicTab(label, index == selectedIndex, { onSelect(index) }, share)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopicTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    minWidth: Dp,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val intoView = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) { if (selected) intoView.bringIntoView() }
    Box(
        modifier =
            Modifier
                .widthIn(min = minWidth)
                .heightIn(min = dimens.touchTargetMin)
                .bringIntoViewRequester(intoView)
                .proSelectableClickable(selected = selected, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style =
                ProExpenseTheme.typography.rowLabel.let {
                    if (selected) it.copy(fontWeight = FontWeight.Bold) else it
                },
            color = if (selected) colors.primaryText else colors.onSurfaceMuted,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = dimens.space14, vertical = dimens.space12),
        )
        if (selected) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(horizontal = dimens.space14, vertical = dimens.space4),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(LineHeight)
                        .clip(ProExpenseTheme.shapes.chip)
                        .background(colors.primaryText),
                )
            }
        }
    }
}

@Preview(name = "Topic tabs", widthDp = 328, showBackground = true)
@Composable
private fun ProTopicTabsPreview() {
    ProExpenseTheme { ProTopicTabs(listOf("Spending", "Money", "People", "Plans"), 0, {}) }
}

@Preview(name = "Topic tabs — text at 200%", widthDp = 328, showBackground = true, fontScale = 2f)
@Composable
private fun ProTopicTabsLargePreview() {
    ProExpenseTheme { ProTopicTabs(listOf("Spending", "Money", "People", "Plans"), 1, {}) }
}
