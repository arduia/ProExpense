package com.arduia.expense.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * Beside a person's name: a status for a friend, a button for somebody who can be added. Both take the same
 * room; the button's 48dp target reaches past it, and the row under it never gets the tap.
 */
@Composable
fun ProPersonFriendIcon(
    name: String,
    isFriend: Boolean,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = ProExpenseTheme.colors
    val size = ProExpenseTheme.dimensions.iconNav
    if (isFriend) {
        ProIcon(
            glyph = ProIconGlyph.UserCheck,
            contentDescription = stringResource(R.string.friend_mark_cd, name),
            tint = colors.success,
            size = size,
            modifier = modifier,
        )
    } else {
        ProIcon(
            glyph = ProIconGlyph.UserPlus,
            contentDescription = stringResource(R.string.friend_add_cd, name),
            tint = colors.primaryText,
            size = size,
            modifier =
                modifier
                    .proOverflowTarget()
                    .clip(CircleShape)
                    .proCircularRippleClickable(onClick = onAdd, enabled = enabled, role = Role.Button)
                    .wrapContentSize(),
        )
    }
}

@Preview(name = "Friend, and add a friend", showBackground = true)
@Composable
private fun ProPersonFriendIconPreview() {
    ProExpenseTheme {
        Row(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
            horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space24),
        ) {
            ProPersonFriendIcon("Ben", isFriend = true, onAdd = {})
            ProPersonFriendIcon("Mira", isFriend = false, onAdd = {})
        }
    }
}
