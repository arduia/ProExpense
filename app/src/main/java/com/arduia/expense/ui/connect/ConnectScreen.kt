package com.arduia.expense.ui.connect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.ui.account.AccountTitle
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProGlyphTone
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInfoPill
import com.arduia.expense.ui.design.ProInfoPillTone
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProQuestionSheet
import com.arduia.expense.ui.design.ProQuestionSheetHost
import com.arduia.expense.ui.design.ProRadioMark
import com.arduia.expense.ui.design.ProRowSection
import com.arduia.expense.ui.design.ProRowTile
import com.arduia.expense.ui.design.ProScrollPage
import com.arduia.expense.ui.design.ProSheetButton
import com.arduia.expense.ui.design.ProSheetButtons
import com.arduia.expense.ui.design.ProStatusRow
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.more.profileInitial
import com.arduia.expense.ui.preview.previewFound
import com.arduia.expense.ui.preview.previewPeople
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** A saved friend the code could belong to. */
@Immutable
data class ConnectPerson(
    val friendId: String,
    val name: String,
    /** What was shared so far. */
    val line: String,
    val avatarIndex: Int? = null,
    val hasPhoto: Boolean = false,
)

enum class ConnectRefusal { TOO_OLD, NOT_TRUSTED, OWN, NEWER_VERSION, FAILED }

sealed interface ConnectUi {
    data class Opening(
        val name: String?,
    ) : ConnectUi

    data class Found(
        val name: String,
        val avatarIndex: Int? = null,
        val isSignedIn: Boolean = false,
        /** Read from the friend's own phone. */
        val isScanned: Boolean = true,
        /** The user is connected with somebody else of this name. */
        val isAnother: Boolean = false,
        /** Null until a friend was suggested or chosen. */
        val offered: ConnectPerson? = null,
        val isNew: Boolean = true,
        /** An ended connection is only taken up again; there is nothing to choose. */
        val isFixed: Boolean = false,
        /** Friends without another account. */
        val people: List<ConnectPerson> = emptyList(),
        val isChoosing: Boolean = false,
        val isConnecting: Boolean = false,
        val hasFailed: Boolean = false,
    ) : ConnectUi

    data class Already(
        val name: String,
    ) : ConnectUi

    data class Refused(
        val why: ConnectRefusal,
        val isFile: Boolean,
        val name: String? = null,
        val canScan: Boolean = true,
    ) : ConnectUi
}

class ConnectActions(
    val onBack: () -> Unit = {},
    /** Null is a new friend. */
    val onChoose: (String?) -> Unit = {},
    val onOpenList: () -> Unit = {},
    val onCloseList: () -> Unit = {},
    val onConnect: () -> Unit = {},
    val onOpenFriend: () -> Unit = {},
    val onScan: () -> Unit = {},
    val onOpenFile: () -> Unit = {},
)

/** Who a code or a file belongs to, and whether to connect; nothing is saved before Connect (REQ-PRD-5 R23–R27). */
@Composable
fun ConnectScreen(
    state: ConnectUi,
    actions: ConnectActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        when (state) {
            is ConnectUi.Opening ->
                ResultPage(
                    header = stringResource(R.string.connect_title),
                    onBack = actions.onBack,
                    tile = ProRowTile(ProIconGlyph.More),
                    title =
                        state.name?.let { stringResource(R.string.connect_opening_named, it) }
                            ?: stringResource(R.string.connect_opening),
                    line = stringResource(R.string.connect_opening_line),
                )
            is ConnectUi.Found -> FoundPage(state, actions)
            is ConnectUi.Already ->
                ResultPage(
                    header = stringResource(R.string.connect_title),
                    onBack = actions.onBack,
                    tile = ProRowTile(ProIconGlyph.Check, ProGlyphTone.Good),
                    title = stringResource(R.string.connect_already),
                    line = stringResource(R.string.connect_already_line, state.name),
                    primary = ResultAction(stringResource(R.string.connect_open_friend, state.name), actions.onOpenFriend),
                    secondary = ResultAction(stringResource(R.string.connect_close), actions.onBack),
                )
            is ConnectUi.Refused -> RefusedPage(state, actions)
        }
    }
}

@Composable
private fun RefusedPage(
    state: ConnectUi.Refused,
    actions: ConnectActions,
) {
    val isFile = state.isFile
    val tone = if (state.why == ConnectRefusal.NOT_TRUSTED) ProGlyphTone.Danger else ProGlyphTone.Attention
    val next =
        when {
            isFile -> ResultAction(stringResource(R.string.connect_another_file), actions.onOpenFile)
            state.canScan -> ResultAction(stringResource(R.string.connect_scan_again), actions.onScan)
            else -> null
        }
    ResultPage(
        header = stringResource(R.string.connect_title),
        onBack = actions.onBack,
        tile = ProRowTile(ProIconGlyph.Exclaim, tone),
        title = stringResource(state.why.title(isFile)),
        line = stringResource(state.why.line(isFile), state.name.orEmpty()),
        primary = next,
        secondary = ResultAction(stringResource(R.string.connect_close), actions.onBack),
    )
}

private fun ConnectRefusal.title(isFile: Boolean): Int =
    when (this) {
        ConnectRefusal.TOO_OLD -> if (isFile) R.string.connect_file_old else R.string.connect_code_old
        ConnectRefusal.NOT_TRUSTED -> if (isFile) R.string.connect_file_bad else R.string.connect_code_bad
        ConnectRefusal.OWN -> if (isFile) R.string.connect_file_own else R.string.connect_code_own
        ConnectRefusal.NEWER_VERSION -> R.string.connect_update
        ConnectRefusal.FAILED -> R.string.connect_failed
    }

private fun ConnectRefusal.line(isFile: Boolean): Int =
    when (this) {
        ConnectRefusal.TOO_OLD -> if (isFile) R.string.connect_file_old_line else R.string.connect_code_old_line
        ConnectRefusal.NOT_TRUSTED -> if (isFile) R.string.connect_file_bad_line else R.string.connect_code_bad_line
        ConnectRefusal.OWN -> if (isFile) R.string.connect_file_own_line else R.string.connect_code_own_line
        ConnectRefusal.NEWER_VERSION ->
            if (isFile) R.string.connect_update_file_line else R.string.connect_update_line
        ConnectRefusal.FAILED -> R.string.connect_failed_line
    }

@Composable
private fun FoundPage(
    state: ConnectUi.Found,
    actions: ConnectActions,
) {
    ProScrollPage(stringResource(R.string.connect_with, state.name), actions.onBack) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8),
        ) {
            ProAvatar(profileInitial(state.name), size = ProAvatarSize.Hero, avatarIndex = state.avatarIndex)
            AccountTitle(state.name)
            ProInfoPill(
                text =
                    stringResource(
                        if (state.isSignedIn) R.string.account_type_google else R.string.account_type_anonymous,
                    ),
                tone = if (state.isSignedIn) ProInfoPillTone.Info else ProInfoPillTone.Neutral,
            )
        }
        HowSure(state)
        WhoIsThis(state, actions)
        ProSheetButtons {
            if (state.hasFailed) {
                Text(
                    text = stringResource(R.string.connect_not_saved),
                    style = ProExpenseTheme.typography.captionSemiBold,
                    color = ProExpenseTheme.colors.danger,
                )
            }
            ProSheetButton(
                text =
                    stringResource(
                        when {
                            state.isAnother && state.isNew -> R.string.connect_as_new
                            !state.isScanned -> R.string.connect_yes
                            else -> R.string.connect_do
                        },
                    ),
                onClick = actions.onConnect,
                modifier = Modifier.testTag("connect"),
                enabled = !state.isConnecting,
            )
            ProSheetButton(
                text = stringResource(R.string.connect_not_now),
                onClick = actions.onBack,
                variant = ProButtonVariant.SecondaryAccent,
            )
        }
    }
    ProQuestionSheetHost(visible = state.isChoosing, onClose = actions.onCloseList) { PeopleSheet(state, actions) }
}

/** Both can be true at once: a file in the name of a friend, from somebody who is not that friend. */
@Composable
private fun HowSure(state: ConnectUi.Found) {
    ProRowSection(null, Modifier.testTag("connect-how-sure")) {
        if (state.isAnother) {
            ProStatusRow(
                title = stringResource(R.string.connect_another, state.name),
                line = stringResource(R.string.connect_another_line, state.name),
                tile = ProRowTile(ProIconGlyph.Exclaim, ProGlyphTone.Danger),
            )
            if (!state.isScanned) ProItemDivider()
        }
        if (!state.isScanned) {
            ProStatusRow(
                title = stringResource(R.string.connect_from_file, state.name),
                line = stringResource(R.string.connect_from_file_line, state.name),
                tile = ProRowTile(ProIconGlyph.Exclaim, ProGlyphTone.Attention),
            )
        } else if (!state.isAnother) {
            ProStatusRow(
                title = stringResource(R.string.connect_own_code, state.name),
                line = stringResource(R.string.connect_checked),
                tile = ProRowTile(ProIconGlyph.Check, ProGlyphTone.Good),
            )
        }
    }
}

@Composable
private fun WhoIsThis(
    state: ConnectUi.Found,
    actions: ConnectActions,
) {
    ProRowSection(stringResource(R.string.connect_who), Modifier.selectableGroup()) {
        val offered = state.offered
        val newLine = if (state.isAnother) R.string.connect_new_second else R.string.connect_new_line
        val canOpenList = !state.isFixed && state.people.any { it.friendId != offered?.friendId }
        val newFriend: @Composable () -> Unit = {
            ChoiceRow(
                title = stringResource(R.string.connect_new),
                line = stringResource(newLine, state.name),
                isSelected = state.isNew,
                onClick = { actions.onChoose(null) },
                modifier = Modifier.testTag("connect-new"),
            )
        }
        if (offered == null) {
            newFriend()
            if (canOpenList) {
                ProItemDivider()
                ChoiceRow(
                    title = stringResource(R.string.connect_someone),
                    line = stringResource(R.string.connect_someone_line),
                    isSelected = false,
                    onClick = actions.onOpenList,
                    modifier = Modifier.testTag("connect-someone"),
                    opensList = true,
                )
            }
        } else {
            ChoiceRow(
                title = stringResource(R.string.connect_saved, offered.name),
                line = offered.line,
                isSelected = !state.isNew,
                onClick = {
                    if (state.isNew) {
                        actions.onChoose(offered.friendId)
                    } else if (canOpenList) {
                        actions.onOpenList()
                    }
                },
                modifier = Modifier.testTag("connect-saved"),
                opensList = canOpenList && !state.isNew,
            )
            if (!state.isFixed) {
                ProItemDivider()
                newFriend()
            }
        }
    }
}

@Composable
private fun ChoiceRow(
    title: String,
    line: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    opensList: Boolean = false,
) {
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .proClickable(onClick = onClick, shape = RectangleShape, role = Role.RadioButton)
                .semantics { selected = isSelected }
                .padding(dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProRadioMark(isSelected)
        Column(Modifier.weight(1f)) {
            Text(title, style = ProExpenseTheme.typography.bodySemiBold, color = ProExpenseTheme.colors.onSurface)
            Text(line, style = ProExpenseTheme.typography.caption, color = ProExpenseTheme.colors.onSurfaceMuted)
        }
        if (opensList) {
            ProIcon(
                glyph = ProIconGlyph.ChevronRight,
                contentDescription = null,
                tint = ProExpenseTheme.colors.primaryText,
                size = dimens.iconBrand,
            )
        }
    }
}

@Composable
private fun PeopleSheet(
    state: ConnectUi.Found,
    actions: ConnectActions,
) = ProQuestionSheet(stringResource(R.string.connect_list), stringResource(R.string.connect_list_line)) {
    val chosen = state.offered?.friendId.takeIf { !state.isNew }
    ProRowSection(null, Modifier.selectableGroup()) {
        state.people.forEachIndexed { index, person ->
            if (index > 0) ProItemDivider()
            PersonChoice(person, person.friendId == chosen) { actions.onChoose(person.friendId) }
        }
    }
    ProSheetButton(
        text = stringResource(R.string.send_cancel),
        onClick = actions.onCloseList,
        variant = ProButtonVariant.SecondaryAccent,
    )
}

@Composable
private fun PersonChoice(
    person: ConnectPerson,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("connect-person")
                .proClickable(onClick = onClick, shape = RectangleShape, role = Role.RadioButton)
                .semantics { selected = isSelected }
                .padding(horizontal = dimens.space14, vertical = dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProAvatar(
            initial = profileInitial(person.name),
            size = ProAvatarSize.Row,
            avatarIndex = person.avatarIndex,
            photoFriendId = person.friendId.takeIf { person.hasPhoto },
        )
        Column(Modifier.weight(1f)) {
            Text(person.name, style = ProExpenseTheme.typography.bodySemiBold, color = ProExpenseTheme.colors.onSurface)
            Text(person.line, style = ProExpenseTheme.typography.caption, color = ProExpenseTheme.colors.onSurfaceMuted)
        }
        ProRadioMark(isSelected)
    }
}

@Composable
private fun ConnectPreview(
    state: ConnectUi,
    darkTheme: Boolean = false,
) = ProExpenseTheme(darkTheme = darkTheme) { ConnectScreen(state, ConnectActions()) }

@Preview(name = "Connect — opening", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ConnectOpeningPreview() = ConnectPreview(ConnectUi.Opening("Ken"))

@Preview(name = "Connect — saved friend", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ConnectSavedPreview() = ConnectPreview(previewFound)

@Preview(name = "Connect — new friend, from a file", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ConnectFilePreview() =
    ConnectPreview(previewFound.copy(isScanned = false, offered = null, isNew = true, people = previewPeople))

@Preview(name = "Connect — another of this name", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ConnectAnotherPreview() =
    ConnectPreview(previewFound.copy(isAnother = true, offered = null, isNew = true, people = previewPeople))

@Preview(name = "Connect — who is it", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ConnectListPreview() =
    ConnectPreview(previewFound.copy(offered = null, isNew = true, people = previewPeople, isChoosing = true))

@Preview(name = "Connect — already connected", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ConnectAlreadyPreview() = ConnectPreview(ConnectUi.Already("Ken"))

@Preview(name = "Connect — code not trusted", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ConnectNotTrustedPreview() = ConnectPreview(ConnectUi.Refused(ConnectRefusal.NOT_TRUSTED, isFile = false), darkTheme = true)

@Preview(name = "Connect — file too old", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ConnectFileOldPreview() = ConnectPreview(ConnectUi.Refused(ConnectRefusal.TOO_OLD, isFile = true, "Ken"))
