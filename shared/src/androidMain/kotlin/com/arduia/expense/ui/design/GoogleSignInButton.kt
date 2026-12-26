package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val DISABLED_ALPHA = 0.5f
private const val HALF = 0.5f

/** The two looks Google allows for its button; the brand fixes them, so they are not theme colours. */
private enum class GoogleButtonColors(
    val fill: Color,
    val outline: Color,
    val ink: Color,
) {
    Light(Color(0xFFFFFFFF), Color(0xFF747775), Color(0xFF1F1F1F)),
    Dark(Color(0xFF131314), Color(0xFF8E918F), Color(0xFFE3E3E3)),
    ;

    companion object {
        @Composable
        fun current(): GoogleButtonColors = if (ProExpenseTheme.colors.surface.luminance() < HALF) Dark else Light
    }
}

/** Google's own button: its logo, its colours and its words, in our button's size. */
@Composable
fun ProGoogleSignInButton(
    signingIn: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val brand = GoogleButtonColors.current()
    val shape = ProExpenseTheme.shapes.buttonLg
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .alpha(if (enabled || signingIn) 1f else DISABLED_ALPHA)
                .proClickable(onClick = onClick, shape = shape, enabled = enabled && !signingIn, role = Role.Button)
                .background(brand.fill)
                .border(BorderStroke(1.dp, brand.outline), shape)
                .testTag("google-sign-in")
                .heightIn(min = dimens.pinnedButtonHeight)
                .padding(horizontal = dimens.space16, vertical = dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12, Alignment.CenterHorizontally),
    ) {
        if (signingIn) {
            CircularProgressIndicator(Modifier.size(dimens.iconBrand), color = brand.ink, strokeWidth = 2.dp)
        } else {
            Image(painterResource(R.drawable.ic_brand_google), null, Modifier.size(dimens.iconBrand))
        }
        Text(
            text = stringResource(if (signingIn) R.string.google_opening else R.string.google_continue),
            style = ProExpenseTheme.typography.bodySemiBold,
            color = brand.ink,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(
    name = "Google button — ready, opening, off",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    showBackground = true,
)
@Composable
private fun ProGoogleSignInButtonPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) {
            ProGoogleSignInButton(signingIn = false, enabled = true, onClick = {})
            ProGoogleSignInButton(signingIn = true, enabled = true, onClick = {})
            ProGoogleSignInButton(signingIn = false, enabled = false, onClick = {})
        }
    }
}
