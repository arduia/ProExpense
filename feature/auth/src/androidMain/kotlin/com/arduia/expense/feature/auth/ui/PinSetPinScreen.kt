package com.arduia.expense.feature.auth.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.auth.PinEntryMode
import com.arduia.expense.feature.auth.PinEntryUiState
import com.arduia.expense.feature.auth.R
import com.arduia.expense.feature.auth.ui.preview.previewPinSetConfirmMismatch
import com.arduia.expense.ui.design.PinKeypadState
import com.arduia.expense.ui.design.ProPinEntry
import com.arduia.expense.ui.design.ProPinHelper
import com.arduia.expense.ui.design.ProPinScreen
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
fun PinSetPinScreen(
    state: PinEntryUiState,
    headingRes: Int,
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isError = state.mode == PinEntryMode.Error
    ProPinScreen(
        title = stringResource(R.string.pin_set_appbar),
        entry =
            ProPinEntry(
                heading = stringResource(headingRes),
                filled = state.filledDots,
                digits = state.digits,
                state = if (isError) PinKeypadState.Error else PinKeypadState.Default,
            ),
        onDigit = onDigit,
        onBackspace = onBackspace,
        onBack = onBack,
        modifier = modifier,
        backContentDescription = stringResource(R.string.pin_setup_back),
        helper =
            if (isError) {
                { ProPinHelper(stringResource(R.string.pin_mismatch_helper), ProExpenseTheme.colors.danger) }
            } else {
                null
            },
    )
}

@Preview(
    name = "PIN set — mismatch",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun PinSetMismatchPreview() {
    ProExpenseTheme {
        PinSetPinScreen(
            state = previewPinSetConfirmMismatch,
            headingRes = R.string.pin_confirm_heading,
            onDigit = {},
            onBackspace = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "PIN set — mismatch (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun PinSetMismatchDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        PinSetPinScreen(
            state = previewPinSetConfirmMismatch,
            headingRes = R.string.pin_confirm_heading,
            onDigit = {},
            onBackspace = {},
            onBack = {},
        )
    }
}
