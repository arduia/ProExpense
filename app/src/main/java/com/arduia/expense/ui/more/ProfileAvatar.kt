package com.arduia.expense.ui.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The first whole character, so a name that starts with an emoji is not cut in half. */
internal fun profileInitial(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return ""
    return String(Character.toChars(trimmed.codePointAt(0))).uppercase()
}

/** Picture, else initial, else a person icon (REQ-MORE-3 R8). Decorative: the control around it speaks. */
@Composable
internal fun ProfileAvatar(
    name: String,
    picture: ProfilePictureUi,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    if (picture.isEmpty && name.isBlank()) {
        Box(
            modifier = modifier.size(dimens.avatarHero).background(colors.primaryTint, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                ProIconGlyph.User,
                contentDescription = null,
                tint = colors.onPrimaryTint,
                size = dimens.emptyIconDiscGlyph,
            )
        }
    } else {
        ProAvatar(
            initial = profileInitial(name),
            modifier = modifier,
            size = ProAvatarSize.Hero,
            avatarIndex = picture.avatarIndex,
            photo = picture.photo,
        )
    }
}

/** The corner of More: the picture fills the circle; without one it is a bordered circle (canvas More-C1). */
@Composable
internal fun ProfileCornerAvatar(
    name: String,
    picture: ProfilePictureUi,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    if (!picture.isEmpty) {
        ProAvatar(
            initial = profileInitial(name),
            modifier = modifier,
            size = ProAvatarSize.Row,
            avatarIndex = picture.avatarIndex,
            photo = picture.photo,
        )
        return
    }
    Box(
        modifier =
            modifier
                .size(dimens.avatarRow)
                .border(BorderStroke(1.dp, colors.line), CircleShape)
                .background(colors.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (name.isBlank()) {
            ProIcon(ProIconGlyph.User, contentDescription = null, tint = colors.primaryText, size = dimens.iconNav)
        } else {
            Text(
                text = profileInitial(name),
                style = ProExpenseTheme.typography.bodySemiBold,
                color = colors.primaryText,
            )
        }
    }
}

@Preview(name = "Profile picture — every form", showBackground = true)
@Composable
private fun ProfileAvatarPreview() {
    ProExpenseTheme {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProfileCornerAvatar("Maya", ProfilePictureUi())
            ProfileCornerAvatar("", ProfilePictureUi())
            ProfileCornerAvatar("Maya", ProfilePictureUi(avatarIndex = 3))
            ProfileAvatar("Maya", ProfilePictureUi())
            ProfileAvatar("", ProfilePictureUi())
        }
    }
}
