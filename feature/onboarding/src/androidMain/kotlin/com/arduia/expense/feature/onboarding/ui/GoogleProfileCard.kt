package com.arduia.expense.feature.onboarding.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.feature.onboarding.R
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInlineTextAction
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.shared.R as SharedR

private enum class CardMark { Drive, Busy, Done, Warning }

private class CardLook(
    val mark: CardMark,
    val title: String,
    val line: String,
    @StringRes val action: Int? = null,
)

/**
 * One card for the whole Google Drive story: the offer, what is happening, and the way out of a problem.
 * [duringSetup] words it for the profile step; otherwise it is Your profile, where the copy can be turned on.
 */
@Composable
fun GoogleProfileCard(
    google: GoogleProfileUi,
    modifier: Modifier = Modifier,
    duringSetup: Boolean = true,
) {
    when (val state = google.state) {
        GoogleProfileState.Unavailable -> Unit
        is GoogleProfileState.SignedOut -> OfferCard(google.actions.onOpenSheet, modifier)
        is GoogleProfileState.SignedIn ->
            StatusCard(lookOf(state, duringSetup), google.actions.onTurnOnCopy, modifier)
    }
}

@Composable
private fun lookOf(
    state: GoogleProfileState.SignedIn,
    duringSetup: Boolean,
): CardLook =
    when (state.copy) {
        ProfileCopyStatus.OFF ->
            CardLook(
                mark = CardMark.Done,
                title = stringResource(R.string.google_profile_signed_in),
                line = stringResource(R.string.google_profile_signed_in_line, state.email),
                action = if (duringSetup) null else R.string.google_profile_turn_on,
            )
        ProfileCopyStatus.CHECKING ->
            CardLook(
                mark = CardMark.Busy,
                title = stringResource(R.string.google_profile_checking),
                line = stringResource(R.string.google_profile_checking_line),
            )
        ProfileCopyStatus.RESTORED ->
            CardLook(
                mark = CardMark.Done,
                title = stringResource(R.string.google_profile_restored),
                line = stringResource(R.string.google_profile_restored_line),
            )
        ProfileCopyStatus.ON ->
            CardLook(mark = CardMark.Done, title = stringResource(R.string.google_profile_on), line = state.email)
        ProfileCopyStatus.NEEDS_PERMISSION ->
            CardLook(
                mark = CardMark.Warning,
                title = stringResource(R.string.google_profile_no_access),
                line =
                    stringResource(
                        if (duringSetup) {
                            R.string.google_profile_no_access_setup
                        } else {
                            R.string.google_profile_no_access_line
                        },
                    ),
                action = R.string.google_profile_turn_on,
            )
        ProfileCopyStatus.FAILED ->
            retryLook(R.string.google_profile_refused, R.string.google_profile_refused_line)
        ProfileCopyStatus.OFFLINE ->
            retryLook(
                R.string.google_profile_failed,
                if (duringSetup) R.string.google_profile_failed_setup else R.string.google_profile_failed_line,
            )
        ProfileCopyStatus.NEWER_VERSION ->
            CardLook(
                mark = CardMark.Warning,
                title = stringResource(R.string.google_profile_newer),
                line = stringResource(R.string.google_profile_newer_line),
            )
    }

@Composable
private fun retryLook(
    title: Int,
    line: Int,
) = CardLook(
    mark = CardMark.Warning,
    title = stringResource(title),
    line = stringResource(line),
    action = R.string.google_profile_try_again,
)

@Composable
private fun OfferCard(
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val shape = ProExpenseTheme.shapes.card
    CardRow(
        modifier = modifier.proClickable(onClick = onClick, shape = shape, role = Role.Button).testTag("google-card"),
        mark = CardMark.Drive,
        title = stringResource(R.string.google_profile_title),
        line = stringResource(R.string.google_profile_offer_line),
    ) {
        ProIcon(
            ProIconGlyph.ChevronRight,
            contentDescription = null,
            tint = ProExpenseTheme.colors.primaryText,
            size = ProExpenseTheme.dimensions.iconNav,
        )
    }
}

@Composable
private fun StatusCard(
    look: CardLook,
    onAction: () -> Unit,
    modifier: Modifier,
) {
    CardRow(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("google-card"),
        mark = look.mark,
        title = look.title,
        line = look.line,
    ) {
        look.action?.let { ProInlineTextAction(text = stringResource(it), onClick = onAction) }
    }
}

@Composable
private fun CardRow(
    mark: CardMark,
    title: String,
    line: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit,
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
                .background(colors.surface)
                .border(BorderStroke(1.dp, colors.line), shape)
                .padding(dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        MarkTile(mark)
        Column(Modifier.weight(1f)) {
            Text(title, style = typography.bodySemiBold, color = colors.onSurface)
            Text(line, style = typography.caption, color = colors.onSurfaceMuted)
        }
        trailing()
    }
}

@Composable
private fun MarkTile(mark: CardMark) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.tileSmall
    val fill =
        when (mark) {
            // White in the dark theme too, as Google asks for its icon.
            CardMark.Drive -> Color.White
            CardMark.Busy -> colors.primaryTint
            CardMark.Done -> colors.successTint
            CardMark.Warning -> colors.warningTint
        }
    val outline = if (mark == CardMark.Drive) Modifier.border(BorderStroke(1.dp, colors.line), shape) else Modifier
    Box(
        modifier = Modifier.size(dimens.cardIconTile).background(fill, shape).then(outline),
        contentAlignment = Alignment.Center,
    ) {
        when (mark) {
            CardMark.Drive ->
                Image(painterResource(SharedR.drawable.ic_brand_google_drive), null, Modifier.size(dimens.iconNav))
            CardMark.Busy ->
                CircularProgressIndicator(
                    modifier = Modifier.size(dimens.iconInline),
                    color = colors.onPrimaryTint,
                    strokeWidth = 2.dp,
                )
            CardMark.Done -> ProIcon(ProIconGlyph.Check, null, tint = colors.success, size = dimens.iconNav)
            CardMark.Warning -> ProIcon(ProIconGlyph.Alert, null, tint = colors.warning, size = dimens.iconNav)
        }
    }
}

@Preview(name = "Google Drive card — every state", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun GoogleProfileCardPreview() {
    ProExpenseTheme {
        Column(
            Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
        ) {
            GoogleProfileCard(GoogleProfileUi(GoogleProfileState.SignedOut()))
            ProfileCopyStatus.entries.forEach {
                GoogleProfileCard(GoogleProfileUi(GoogleProfileState.SignedIn("maya@example.com", it)))
            }
        }
    }
}
