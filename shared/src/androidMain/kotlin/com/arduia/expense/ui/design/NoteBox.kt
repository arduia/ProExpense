package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** A message in the page: amber when something needs the user, calm blue when nothing is wrong, red for a problem. */
@Composable
fun ProNoteBox(
    text: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    isCalm: Boolean = false,
    isProblem: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val fill =
        when {
            isProblem -> colors.dangerTint
            isCalm -> colors.primaryTint
            else -> colors.warningTint
        }
    val ink = if (isCalm || isProblem) colors.onSurface else colors.warning
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(fill, ProExpenseTheme.shapes.tile)
                .padding(horizontal = dimens.space14, vertical = dimens.space12)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        title?.let { Text(text = it, style = typography.bodySemiBold, color = if (isProblem) colors.danger else ink) }
        Text(text = text, style = typography.body, color = ink)
    }
}

@Preview(name = "Note box — all kinds", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProNoteBoxPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ProNoteBox("Couldn’t reach Google. Nothing was changed.")
            ProNoteBox("Everything is safe on this phone.", title = "Drive access is needed")
            ProNoteBox("Sign-in wasn’t finished. Nothing was changed.", isCalm = true)
            ProNoteBox("Nothing was changed.", title = "This file can’t be read", isProblem = true)
        }
    }
}
