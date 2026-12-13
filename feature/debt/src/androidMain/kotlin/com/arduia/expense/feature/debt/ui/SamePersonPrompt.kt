package com.arduia.expense.feature.debt.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.debt.R
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val STACK_FONT_SCALE = 1.5f

/**
 * Asks, under the Person field, whether a new name is a known person (REQ-PRD-2 R5). It never blocks
 * Save: unanswered, the pair still appears in the People review. [answer] is null while unanswered.
 */
@Composable
fun SamePersonPrompt(
    existingName: String,
    answer: Boolean?,
    onAnswer: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colors.paperAlt, ProExpenseTheme.shapes.card)
                .padding(horizontal = dimens.space16, vertical = dimens.space12)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("same_person_prompt"),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        if (answer == null) {
            Text(
                stringResource(R.string.debt_same_prompt, existingName),
                style = typography.bodyMedium,
                color = colors.onSurface,
            )
            val stacked = LocalDensity.current.fontScale >= STACK_FONT_SCALE
            val buttons: @Composable (Modifier) -> Unit = { fill ->
                ProButton(
                    text = stringResource(R.string.people_same_no),
                    onClick = { onAnswer(false) },
                    variant = ProButtonVariant.Secondary,
                    size = ProButtonSize.Md,
                    modifier = fill.testTag("same_person_no"),
                )
                ProButton(
                    text = stringResource(R.string.people_same_yes),
                    onClick = { onAnswer(true) },
                    size = ProButtonSize.Md,
                    modifier = fill.testTag("same_person_yes"),
                )
            }
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) { buttons(Modifier.fillMaxWidth()) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(dimens.space8)) { buttons(Modifier.weight(1f)) }
            }
        } else {
            Text(
                stringResource(if (answer) R.string.debt_same_counted else R.string.debt_same_separate, existingName),
                style = typography.body,
                color = colors.onSurfaceMuted,
                modifier = Modifier.testTag("same_person_answered"),
            )
        }
    }
}

@Preview(name = "Same person prompt", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun SamePersonPromptPreview() {
    ProExpenseTheme { SamePersonPrompt("Dewi", answer = null, onAnswer = {}, modifier = Modifier.padding(16.dp)) }
}

@Preview(name = "Same person answered", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun SamePersonAnsweredPreview() {
    ProExpenseTheme { SamePersonPrompt("Dewi", answer = true, onAnswer = {}, modifier = Modifier.padding(16.dp)) }
}
