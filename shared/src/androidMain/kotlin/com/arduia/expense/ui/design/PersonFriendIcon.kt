package com.arduia.expense.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * A person's name with a small mark right after it: a quiet status for a friend, a button for somebody who can
 * be added, nothing when [isFriend] is null. Kept with the name, so that it never reads as part of an amount.
 */
@Composable
fun ProPersonName(
    name: String,
    isFriend: Boolean?,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    canAdd: Boolean = true,
    color: Color = ProExpenseTheme.colors.onSurface,
    maxLines: Int = 1,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = ProExpenseTheme.typography.bodyMedium,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (isFriend != null) FriendMark(name, isFriend, onAdd, enabled = canAdd)
    }
}

/** Both marks take the same room; the button's 48dp target reaches past it, and the row under it never gets the tap. */
@Composable
private fun FriendMark(
    name: String,
    isFriend: Boolean,
    onAdd: () -> Unit,
    enabled: Boolean,
) {
    val colors = ProExpenseTheme.colors
    val size = ProExpenseTheme.dimensions.iconFact
    if (isFriend) {
        ProIcon(
            glyph = ProIconGlyph.UserCheck,
            contentDescription = stringResource(R.string.friend_mark_cd, name),
            tint = colors.onSurfaceMuted,
            size = size,
        )
    } else {
        ProIcon(
            glyph = ProIconGlyph.UserPlus,
            contentDescription = stringResource(R.string.friend_add_cd, name),
            tint = colors.primaryText,
            size = size,
            modifier =
                Modifier
                    .proOverflowTarget()
                    .clip(CircleShape)
                    .proCircularRippleClickable(onClick = onAdd, enabled = enabled, role = Role.Button)
                    .wrapContentSize(),
        )
    }
}

@Preview(name = "Friend, and add a friend", showBackground = true)
@Composable
private fun ProPersonNamePreview() {
    ProExpenseTheme {
        Row(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
            horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space24),
        ) {
            ProPersonName("Ben", isFriend = true, onAdd = {})
            ProPersonName("Mira", isFriend = false, onAdd = {})
            ProPersonName("You", isFriend = null, onAdd = {})
        }
    }
}
