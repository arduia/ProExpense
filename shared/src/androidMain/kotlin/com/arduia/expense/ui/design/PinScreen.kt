package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** What a PIN page asks for. With [digits] an eye can show them; without, only how many there are is known here. */
data class ProPinEntry(
    val heading: String,
    val filled: Int,
    val digits: String? = null,
    val state: PinKeypadState = PinKeypadState.Default,
)

/**
 * A page that asks for six digits: the app lock's and the Drive PIN's. The keypad stays at the bottom; where the
 * window is too short for both, the page scrolls instead of cutting something off.
 */
@Composable
fun ProPinScreen(
    title: String,
    entry: ProPinEntry,
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backContentDescription: String? = null,
    /** One line between the heading and the dots. */
    helper: (@Composable () -> Unit)? = null,
    belowDots: @Composable () -> Unit = {},
    footer: (@Composable () -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        ProFlatHeader(title = title, onBack = onBack, backContentDescription = backContentDescription)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(horizontal = dimens.screenPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = dimens.space16),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = entry.heading,
                        style = ProExpenseTheme.typography.profileScreenTitle,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = dimens.space24).semantics { heading() },
                    )
                    helper?.let { Box(Modifier.padding(top = dimens.space8)) { it() } }
                    Dots(entry)
                    belowDots()
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val isLocked = entry.state == PinKeypadState.Locked
                    val opacity = if (isLocked) ProExpenseTheme.motion.keypadDisabledOpacity else 1f
                    PinKeypadGrid(
                        onDigit = onDigit,
                        onBackspace = onBackspace,
                        enabled = !isLocked,
                        modifier = Modifier.widthIn(max = KEYPAD_MAX_WIDTH).alpha(opacity),
                    )
                    Box(Modifier.padding(top = if (footer == null) dimens.space24 else dimens.space12)) {
                        footer?.let { Box(Modifier.padding(bottom = dimens.space12)) { it() } }
                    }
                }
            }
        }
    }
}

@Composable
private fun Dots(entry: ProPinEntry) {
    val dimens = ProExpenseTheme.dimensions
    var isRevealed by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        PinDots(
            filledCount = entry.filled,
            state = entry.state,
            digitsText = entry.digits?.takeIf { isRevealed },
            modifier = Modifier.padding(top = dimens.space16),
        )
        if (entry.digits != null) {
            ProIcon(
                glyph = if (isRevealed) ProIconGlyph.EyeOff else ProIconGlyph.Eye,
                contentDescription = stringResource(if (isRevealed) R.string.pin_hide else R.string.pin_show),
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(top = dimens.space16, end = dimens.space16)
                        .proIconClickable(onClick = { isRevealed = !isRevealed }),
                tint = ProExpenseTheme.colors.onSurfaceMuted,
            )
        }
    }
}

/** The line of a PIN page; it is read out when it changes. */
@Composable
fun ProPinHelper(
    text: String,
    color: Color = ProExpenseTheme.colors.onSurfaceMuted,
) {
    Text(
        text = text,
        style = ProExpenseTheme.typography.body,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Wide windows keep keys that can be reached and a page that is not all keypad. */
private val KEYPAD_MAX_WIDTH = 420.dp

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ProPinScreenPreview() {
    ProExpenseTheme {
        ProPinScreen(
            title = "Set PIN",
            entry = ProPinEntry("Choose a 6-digit PIN", filled = 3, digits = "482"),
            onDigit = {},
            onBackspace = {},
            onBack = {},
            helper = { ProPinHelper("6 digits") },
        )
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ProPinScreenLockedPreview() {
    ProExpenseTheme(darkTheme = true) {
        ProPinScreen(
            title = "Google Drive",
            entry = ProPinEntry("Enter your PIN", filled = 0, state = PinKeypadState.Locked),
            onDigit = {},
            onBackspace = {},
            onBack = {},
            helper = { ProPinHelper("Too many attempts", ProExpenseTheme.colors.warning) },
            footer = { ProTextAction("Forgot PIN?", onClick = {}) },
        )
    }
}
