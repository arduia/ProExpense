package com.arduia.expense.feature.sharedcost.ui

import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendPicture
import com.arduia.expense.ui.design.FriendOption

internal fun Friend.toOption(caption: String? = null): FriendOption {
    val avatarIndex = (picture as? FriendPicture.Avatar)?.index
    return FriendOption(id, name, initial, avatarIndex, hasPhoto, caption)
}
