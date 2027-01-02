package com.arduia.expense.ui.design

import android.content.res.Resources
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProExpenseTheme

/** A friend as the field shows them; `shared` does not depend on the domain, so features map into this. */
@Immutable
data class FriendOption(
    val id: String,
    val name: String,
    val initial: String,
    val avatarIndex: Int? = null,
    val hasPhoto: Boolean = false,
    /** Tells friends of one name apart. */
    val caption: String? = null,
)

/** "Connected Jan 5", to tell two friends of one name apart. */
fun connectedOnLabel(
    resources: Resources,
    connectedAtEpochMillis: Long?,
): String {
    if (connectedAtEpochMillis == null) return resources.getString(R.string.friend_field_not_connected)
    val isThisYear =
        PlatformDateFormatter.yearOf(connectedAtEpochMillis) == PlatformDateFormatter.yearOf(System.currentTimeMillis())
    val day = PlatformDateFormatter.shortDateLabel(connectedAtEpochMillis, withYear = !isThisYear)
    return resources.getString(R.string.friend_field_connected_on, day)
}

@Composable
fun sameNameHint(
    name: String,
    count: Int,
): String = stringResource(if (count == 2) R.string.friend_field_same_two else R.string.friend_field_same_many, name)

/**
 * The person field of loans and splits (REQ-PRD-3 R7, R8): a text input, up to five friends below it
 * and, only when the text is not an existing friend, "Add “name” as a friend". A picked friend shows
 * as a chip with a clear button. State in, events out.
 */
@Composable
fun ProFriendField(
    text: String,
    onTextChange: (String) -> Unit,
    placeholder: String,
    suggestions: List<FriendOption>,
    addNewName: String?,
    onPick: (FriendOption) -> Unit,
    onAddNew: () -> Unit,
    modifier: Modifier = Modifier,
    selected: FriendOption? = null,
    selectedIsNew: Boolean = false,
    onClear: () -> Unit = {},
    focusRequester: FocusRequester? = null,
    helper: String? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        if (selected != null || selectedIsNew) {
            val label = selected?.name ?: text.trim()
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(shape)
                        .border(BorderStroke(1.dp, colors.primary), shape)
                        .background(colors.surface)
                        .padding(horizontal = dimens.space12),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space8),
            ) {
                ProAvatar(
                    initial = selected?.initial ?: label.firstOrNull()?.uppercase().orEmpty(),
                    size = ProAvatarSize.Small,
                    avatarIndex = selected?.avatarIndex,
                    photoFriendId = selected?.id?.takeIf { selected.hasPhoto },
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        label,
                        style = typography.bodyMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    selected?.caption?.let { Text(it, style = typography.caption, color = colors.onSurfaceMuted) }
                }
                ProIcon(
                    ProIconGlyph.Close,
                    stringResource(R.string.friend_field_clear_cd),
                    tint = colors.muted,
                    modifier =
                        Modifier
                            .clip(shape)
                            .clickable(onClick = onClear)
                            .padding(dimens.space12)
                            .testTag("friend-field-clear"),
                    size = 20.dp,
                )
            }
            if (selectedIsNew) {
                Text(stringResource(R.string.friend_field_new_hint), style = typography.caption, color = colors.muted)
            }
        } else {
            val focusBorder = BorderStroke(dimens.space2, colors.primaryText)
            var isFocused by remember { mutableStateOf(false) }
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag("friend-field-input"),
                textStyle = typography.fieldValue.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                singleLine = true,
                decorationBox = { inner ->
                    // The box is drawn inside the field, so a tap anywhere in it starts typing.
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = dimens.touchTargetMin)
                                .clip(shape)
                                .border(if (isFocused) focusBorder else BorderStroke(1.dp, colors.lineStrong), shape)
                                .background(colors.surface)
                                .proOptionRowPadding(),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (text.isEmpty()) Text(placeholder, style = typography.fieldValue, color = colors.muted)
                        inner()
                    }
                },
            )
            if (helper != null) {
                Text(
                    helper,
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("friend-field-helper"),
                )
            }
            suggestions.forEach { option ->
                ProFriendSuggestionRow(option, onClick = { onPick(option) })
            }
            if (addNewName != null) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(shape)
                            .clickable(onClick = onAddNew)
                            .semantics { role = Role.Button }
                            .padding(horizontal = dimens.space12)
                            .testTag("friend-field-add-new"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimens.space8),
                ) {
                    ProIcon(ProIconGlyph.Plus, null, tint = colors.primaryText, size = 20.dp)
                    Text(
                        stringResource(R.string.friend_field_add_new, addNewName),
                        style = typography.bodyMedium,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun ProFriendSuggestionRow(
    option: FriendOption,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(ProExpenseTheme.shapes.searchField)
                .clickable(onClick = onClick)
                .semantics { role = Role.Button }
                .padding(horizontal = dimens.space12)
                .testTag("friend-suggestion"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProAvatar(
            initial = option.initial,
            size = ProAvatarSize.Small,
            avatarIndex = option.avatarIndex,
            photoFriendId = option.id.takeIf { option.hasPhoto },
        )
        Column {
            Text(
                option.name,
                style = ProExpenseTheme.typography.bodyMedium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            option.caption?.let {
                Text(it, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
            }
        }
    }
}
