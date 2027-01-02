package com.arduia.expense.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.data.AmountsText
import com.arduia.expense.domain.AccountKey
import com.arduia.expense.feature.importexport.ui.inWords
import com.arduia.expense.feature.onboarding.ui.GoogleProfileSheet
import com.arduia.expense.feature.onboarding.ui.GoogleProfileUi
import com.arduia.expense.feature.sync.ui.syncDay
import com.arduia.expense.feature.sync.ui.syncTime
import com.arduia.expense.ui.design.ProAvatarBadge
import com.arduia.expense.ui.design.ProAvatarEditSlot
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProGlyphTone
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInfoPill
import com.arduia.expense.ui.design.ProInfoPillTone
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProRowAction
import com.arduia.expense.ui.design.ProRowSection
import com.arduia.expense.ui.design.ProRowTile
import com.arduia.expense.ui.design.ProScrollPage
import com.arduia.expense.ui.design.ProStatusRow
import com.arduia.expense.ui.more.ProfileAvatar
import com.arduia.expense.ui.preview.previewAccount
import com.arduia.expense.ui.preview.previewAccountAdded
import com.arduia.expense.ui.preview.previewAccountSignedIn
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

class AccountActions(
    val onBack: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onBackup: () -> Unit = {},
    val onCloudSync: () -> Unit = {},
    val onAllow: () -> Unit = {},
    val onEnterPin: () -> Unit = {},
    val onCode: () -> Unit = {},
    val onVisible: () -> Unit = {},
    val onSignOut: () -> Unit = {},
)

/** More → picture in the corner: who the user is, and how well that is kept (REQ-PRD-5 R1, R2). */
@Composable
fun YourAccountScreen(
    state: AccountUi,
    actions: AccountActions,
    modifier: Modifier = Modifier,
    google: GoogleProfileUi = GoogleProfileUi(),
) {
    Box(modifier.fillMaxSize()) {
        ProScrollPage(stringResource(R.string.account_title), actions.onBack) {
            AccountHero(state, actions.onEdit)
            state.status?.let { KeptSection(it, state.account?.savedAtEpochMillis, actions) }
            FriendsSection(actions)
            val keys = state.account?.keys.orEmpty()
            if (keys.size > 1) AddedSection(keys)
            if (state.isGoogleOffered) GoogleSection(state.email, google, actions.onSignOut)
        }
        GoogleProfileSheet(google)
    }
}

@Composable
private fun AccountHero(
    state: AccountUi,
    onEdit: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        ProAvatarEditSlot(
            contentDescription = stringResource(R.string.account_edit),
            onClick = onEdit,
            size = ProAvatarSize.Hero,
            modifier = Modifier.padding(bottom = dimens.space4),
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                ProfileAvatar(name = state.name, picture = state.picture)
                ProAvatarBadge(glyph = ProIconGlyph.Edit)
            }
        }
        AccountTitle(state.name)
        state.isSignedIn?.let {
            ProInfoPill(
                text = stringResource(if (it) R.string.account_type_google else R.string.account_type_anonymous),
                tone = if (it) ProInfoPillTone.Info else ProInfoPillTone.Neutral,
            )
        }
    }
}

@Composable
internal fun AccountTitle(name: String) {
    Text(
        text = name.ifEmpty { stringResource(R.string.account_no_name) },
        style = ProExpenseTheme.typography.sheetTitle,
        color = ProExpenseTheme.colors.onSurface,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun KeptSection(
    status: AccountStatus,
    savedAt: Long?,
    actions: AccountActions,
) {
    val warning = ProRowTile(ProIconGlyph.Exclaim, ProGlyphTone.Attention)
    ProRowSection(stringResource(R.string.account_section_safe)) {
        val row = Modifier.testTag("account-kept").semantics { liveRegion = LiveRegionMode.Polite }
        when (status) {
            AccountStatus.ONLY_HERE ->
                KeptRow(R.string.account_only_here, R.string.account_only_here_line, warning, row, actions.onBackup)
            AccountStatus.NOT_KEPT ->
                KeptRow(R.string.account_only_here, R.string.account_off_line, warning, row, actions.onCloudSync)
            AccountStatus.FAILED ->
                KeptRow(R.string.account_failed, R.string.account_failed_line, warning, row, actions.onCloudSync)
            AccountStatus.LOOKING ->
                KeptRow(R.string.account_looking, R.string.account_looking_line, ProRowTile(ProIconGlyph.More), row)
            AccountStatus.KEPT ->
                ProStatusRow(
                    title = stringResource(R.string.account_kept),
                    line = savedText(savedAt),
                    modifier = row,
                    tile = ProRowTile(ProIconGlyph.Check, ProGlyphTone.Good),
                    onClick = actions.onCloudSync,
                )
            AccountStatus.OFFLINE ->
                ProStatusRow(
                    title = stringResource(R.string.account_offline),
                    // The last time stays: nothing was lost (REQ-PRD-5 R2).
                    line = savedText(savedAt) ?: stringResource(R.string.account_offline_line),
                    modifier = row,
                    tile = warning,
                    onClick = actions.onCloudSync,
                )
            AccountStatus.NO_ACCESS ->
                ProStatusRow(
                    title = stringResource(R.string.account_only_here),
                    line = stringResource(R.string.account_access_line),
                    modifier = row,
                    tile = warning,
                    action = ProRowAction(stringResource(R.string.account_access_action), actions.onAllow),
                )
            AccountStatus.PIN_NEEDED ->
                ProStatusRow(
                    title = stringResource(R.string.account_pin),
                    line = stringResource(R.string.account_pin_line),
                    modifier = row,
                    tile = warning,
                    action = ProRowAction(stringResource(R.string.account_pin_action), actions.onEnterPin),
                )
        }
    }
}

@Composable
private fun KeptRow(
    title: Int,
    line: Int,
    tile: ProRowTile,
    modifier: Modifier,
    onClick: (() -> Unit)? = null,
) = ProStatusRow(stringResource(title), stringResource(line), modifier, tile, onClick = onClick)

@Composable
private fun savedText(savedAt: Long?): String? =
    when {
        savedAt == null -> null
        System.currentTimeMillis() - savedAt in 0 until JUST_NOW_MILLIS -> stringResource(R.string.account_saved_now)
        else -> stringResource(R.string.account_saved_at, syncTime(LocalContext.current, savedAt))
    }

private const val JUST_NOW_MILLIS = 60_000L

@Composable
private fun FriendsSection(actions: AccountActions) {
    ProRowSection(stringResource(R.string.account_section_friends)) {
        ProStatusRow(
            title = stringResource(R.string.account_code),
            line = stringResource(R.string.account_code_line),
            tile = ProRowTile(ProIconGlyph.Qr),
            onClick = actions.onCode,
        )
        ProItemDivider()
        ProStatusRow(
            title = stringResource(R.string.account_visible),
            line = stringResource(R.string.account_visible_line),
            tile = ProRowTile(ProIconGlyph.User),
            onClick = actions.onVisible,
        )
    }
}

/** What was added to the profile, and when; the keys themselves are never shown (REQ-PRD-5 R11). */
@Composable
private fun AddedSection(keys: List<AccountKey>) {
    ProRowSection(stringResource(R.string.account_section_added)) {
        keys.sortedByDescending { it.isFirst }.forEachIndexed { index, key ->
            if (index > 0) ProItemDivider()
            val amounts = key.addedSummary?.let { AmountsText.read(it).inWords() }
            val day = syncDay(key.addedAtEpochMillis)
            ProStatusRow(
                title = stringResource(if (key.isFirst) R.string.account_started else R.string.account_added),
                line = if (amounts == null) day else stringResource(R.string.account_added_line, day, amounts),
                trailing =
                    if (key.isFirst) {
                        { ProInfoPill(stringResource(R.string.account_first), ProInfoPillTone.Info) }
                    } else {
                        null
                    },
            )
        }
    }
}

@Composable
private fun GoogleSection(
    email: String?,
    google: GoogleProfileUi,
    onSignOut: () -> Unit,
) {
    ProRowSection(stringResource(R.string.account_section_google)) {
        if (email == null) {
            ProStatusRow(
                title = stringResource(R.string.account_sign_in),
                line = stringResource(R.string.account_sign_in_line),
                modifier = Modifier.testTag("account-sign-in"),
                onClick = google.actions.onOpenSheet,
            )
        } else {
            ProStatusRow(
                title = stringResource(R.string.account_sign_out),
                line = email,
                modifier = Modifier.testTag("account-sign-out"),
                onClick = onSignOut,
            )
        }
    }
}

@Composable
private fun AccountPreview(
    state: AccountUi,
    darkTheme: Boolean = false,
) {
    ProExpenseTheme(darkTheme = darkTheme) { YourAccountScreen(state, AccountActions()) }
}

@Preview(name = "Your account — anonymous", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun AccountAnonymousPreview() = AccountPreview(previewAccount)

@Preview(name = "Your account — signed in", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun AccountSignedInPreview() = AccountPreview(previewAccountSignedIn)

@Preview(name = "Your account — no Drive access", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun AccountNoAccessPreview() = AccountPreview(previewAccountSignedIn.copy(status = AccountStatus.NO_ACCESS))

@Preview(name = "Your account — Drive PIN", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun AccountPinPreview() = AccountPreview(previewAccountSignedIn.copy(status = AccountStatus.PIN_NEEDED))

@Preview(name = "Your account — looking", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun AccountLookingPreview() = AccountPreview(previewAccountSignedIn.copy(status = AccountStatus.LOOKING))

@Preview(name = "Your account — no connection", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun AccountOfflinePreview() = AccountPreview(previewAccountSignedIn.copy(status = AccountStatus.OFFLINE))

@Preview(name = "Your account — after adding (dark)", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun AccountAddedPreview() = AccountPreview(previewAccountAdded, darkTheme = true)
