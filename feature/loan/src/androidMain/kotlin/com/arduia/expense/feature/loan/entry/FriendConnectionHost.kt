package com.arduia.expense.feature.loan.entry

import android.content.Context
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendLink
import com.arduia.expense.domain.FriendLinkState
import com.arduia.expense.feature.loan.PeopleData
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.SharedSoFar
import com.arduia.expense.feature.loan.sharedWith
import com.arduia.expense.feature.loan.ui.people.ConnectionState
import com.arduia.expense.feature.loan.ui.people.FriendConnectionUi
import com.arduia.expense.ui.design.PlatformDateFormatter

/** What the friends pages need from the app to connect with somebody; the code and the scanner live there. */
class PeopleConnect(
    val isUserSignedIn: Boolean = false,
    /** The user's code; from a friend's page, with that friend. */
    val onCode: (friendId: String?) -> Unit = {},
    /** The code for a friend who still has to scan it. */
    val onShowCode: (friendId: String) -> Unit = {},
    val onScan: (friendId: String) -> Unit = {},
    val onSend: (friendId: String) -> Unit = {},
)

/** Which part of the connection is open on a friend's page. */
@Stable
internal class ConnectionPages(
    isDetailsOpen: Boolean = false,
    isPageOpen: Boolean = false,
    isAskingToEnd: Boolean = false,
) {
    var isDetailsOpen by mutableStateOf(isDetailsOpen)
    var isPageOpen by mutableStateOf(isPageOpen)
    var isAskingToEnd by mutableStateOf(isAskingToEnd)

    fun closePage() {
        isPageOpen = false
        isAskingToEnd = false
    }
}

@Composable
internal fun rememberConnectionPages(): ConnectionPages =
    rememberSaveable(
        saver =
            listSaver(
                save = { listOf(it.isDetailsOpen, it.isPageOpen, it.isAskingToEnd) },
                restore = { (details, page, ask) -> ConnectionPages(details, page, ask) },
            ),
    ) { ConnectionPages() }

internal fun connectionUi(
    context: Context,
    data: PeopleData,
    friend: Friend?,
    name: String,
    personKey: String,
    isUserSignedIn: Boolean,
): FriendConnectionUi {
    val link = data.link(friend?.id)
    val shared = data.sharedWith(personKey)
    return FriendConnectionUi(
        state = link.toState(isUserSignedIn),
        name = name,
        initial = name.trim().take(1).uppercase(),
        avatarIndex = friend?.avatarIndex,
        photoFriendId = friend?.id?.takeIf { friend.hasPhoto },
        since = link?.let { dayLabel(it.connectedAtEpochMillis) }.orEmpty(),
        isByCode = link?.isByCode != false,
        isSignedIn = link?.isSignedIn == true,
        splits = shared.splits,
        lastSplit = shared.lastSplitAtEpochMillis?.let { dayLabel(it) },
        loans = shared.loans,
        openLoans = shared.openLoans,
        together =
            shared.parts(context.resources).let { parts ->
                when (parts.size) {
                    0 -> context.getString(R.string.friends_no_records)
                    1 -> parts.single()
                    else -> context.getString(R.string.friend_together_both, parts[0], parts[1])
                }
            },
    )
}

private fun FriendLink?.toState(isUserSignedIn: Boolean): ConnectionState =
    when {
        this == null -> ConnectionState.NONE
        state == FriendLinkState.ENDED -> ConnectionState.ENDED
        state == FriendLinkState.WAITING -> ConnectionState.WAITING
        needsProfile(isUserSignedIn) -> ConnectionState.NEEDS_PROFILE
        !isConfirmed -> ConnectionState.FROM_FILE
        else -> ConnectionState.CONNECTED
    }

private fun SharedSoFar.parts(resources: Resources): List<String> =
    listOfNotNull(
        splits.takeIf { it > 0 }?.let { resources.getQuantityString(R.plurals.people_row_splits, it, it) },
        loans.takeIf { it > 0 }?.let { resources.getQuantityString(R.plurals.people_row_loans, it, it) },
    )

/** One line under a friend's name, such as "2 splits, 1 loan". */
fun SharedSoFar.line(resources: Resources): String =
    when {
        isNothing -> resources.getString(R.string.friends_no_records)
        isSettled -> resources.getString(R.string.people_settled_label)
        else -> parts(resources).joinToString()
    }

private fun dayLabel(epochMillis: Long): String {
    val isThisYear = PlatformDateFormatter.yearOf(epochMillis) == PlatformDateFormatter.yearOf(System.currentTimeMillis())
    return PlatformDateFormatter.shortDateLabel(epochMillis, withYear = !isThisYear)
}
