package com.arduia.expense.feature.sharedcost.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendRules
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.SharedCostFriendSlots
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSelectableCard
import com.arduia.expense.ui.design.SearchField
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val FULL_ROW_ALPHA = 0.5f

/** What the split becomes with the current ticks. [each] is null when the shares are set by hand. */
data class FriendsResultUi(
    val peopleCount: Int,
    val each: String?,
    val canAddMore: Boolean,
)

/** [names] are the people in the split, friends as their tag; the first is the user. A null [friends] is still loading. */
@Composable
fun ChooseFriendsSheetContent(
    friends: List<Friend>?,
    names: List<String>,
    resultOf: (ticked: List<String>, unticked: Set<String>) -> FriendsResultUi,
    onDone: (ticked: List<String>, unticked: Set<String>) -> Unit,
    modifier: Modifier = Modifier,
    recentFriendKeys: List<String> = emptyList(),
    sameNameCaptions: Map<String, String> = emptyMap(),
    state: ChooseFriendsState = rememberChooseFriendsState(),
    onAddNew: (name: String) -> Unit = {},
) {
    val dimens = ProExpenseTheme.dimensions
    val inSplit = names.drop(1).map { PersonKey.of(it) }
    val query = state.query
    val ticked = state.ticked
    val unticked = state.unticked.toSet()
    val result = resultOf(ticked, unticked)
    val addedKeys = state.added.map { it.key }
    val saved = friends.orEmpty()
    val added = state.added.map { new -> saved.firstOrNull { it.key == new.key } ?: new }
    val everyone = added + saved.filter { it.key !in addedKeys }
    val rows =
        SharedCostFriendSlots.ordered(added, query = query) +
            SharedCostFriendSlots.ordered(everyone.drop(added.size), recentFriendKeys, query)
    val known = everyone.map { PersonKey.nameIn(it.key) }
    val typed = query.trim()
    val typedIsInSplit = PersonKey.of(typed).let { it.isNotEmpty() && it !in known && it in names.map(PersonKey::of) }
    val canAddTyped =
        friends != null &&
            typed.isNotEmpty() &&
            typed.length <= FriendRules.NAME_MAX &&
            !typedIsInSplit &&
            PersonKey.of(typed) !in known

    Column(modifier = modifier.fillMaxWidth().fillMaxHeight()) {
        SearchField(
            value = query,
            onValueChange = { state.query = it },
            placeholder =
                stringResource(
                    if (friends?.isEmpty() == true) {
                        R.string.shared_friends_search_none
                    } else {
                        R.string.shared_friends_search
                    },
                ),
            active = query.isNotEmpty(),
            onSearch = {},
        )
        LazyColumn(
            modifier = Modifier.weight(1f).padding(top = dimens.space10).testTag("friend-list"),
            verticalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
            if (canAddTyped) {
                item(key = "add") {
                    AddFriendRow(typed, enabled = result.canAddMore) { onAddNew(typed) }
                }
            }
            if (typedIsInSplit) item(key = "in-split") { AlreadyInSplit(typed) }
            items(rows, key = { it.id }) { friend ->
                val selected = state.isTicked(friend.tag, inSplit)
                FriendPickRow(
                    friend = friend,
                    caption = sameNameCaptions[friend.key] ?: friendCaption(friend, recentFriendKeys, addedKeys),
                    selected = selected,
                    enabled = selected || result.canAddMore,
                    onClick = { state.toggle(friend.tag, inSplit) },
                )
            }
            if (friends?.isEmpty() == true && everyone.isEmpty() && typed.isEmpty()) {
                item(key = "empty") { NoFriendsYet() }
            }
        }
        ResultLine(result, friendCount = everyone.count { state.isTicked(it.tag, inSplit) })
        ProButton(
            text = stringResource(R.string.shared_done),
            onClick = { onDone(ticked, unticked) },
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
        )
    }
}

@Composable
private fun friendCaption(
    friend: Friend,
    recentFriendKeys: List<String>,
    addedKeys: List<String>,
): String =
    stringResource(
        when {
            friend.key in addedKeys -> R.string.shared_friend_added
            friend.key in recentFriendKeys -> R.string.shared_friend_recent_caption
            else -> R.string.shared_friend_caption
        },
    )

@Composable
private fun FriendPickRow(
    friend: Friend,
    caption: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val option = friend.toOption()
    ProSelectableCard(
        title = friend.name,
        caption = caption,
        selected = selected,
        onClick = { if (enabled) onClick() },
        modifier = Modifier.enabledLook(enabled),
        leading = {
            ProAvatar(
                initial = option.initial,
                avatarIndex = option.avatarIndex,
                photoFriendId = option.id.takeIf { option.hasPhoto },
            )
        },
    )
}

@Composable
private fun AddFriendRow(
    name: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    ProSelectableCard(
        title = stringResource(R.string.shared_friend_add_new, name),
        caption = stringResource(R.string.shared_friend_add_hint),
        selected = false,
        onClick = { if (enabled) onClick() },
        titleColor = colors.primaryText,
        modifier = Modifier.enabledLook(enabled),
        leading = {
            Box(
                Modifier.size(dimens.avatarList).clip(CircleShape).background(colors.primaryTint),
                contentAlignment = Alignment.Center,
            ) {
                ProIcon(
                    glyph = ProIconGlyph.Plus,
                    contentDescription = null,
                    tint = colors.primaryText,
                    size = dimens.iconInline,
                )
            }
        },
    )
}

private fun Modifier.enabledLook(enabled: Boolean): Modifier = if (enabled) this else alpha(FULL_ROW_ALPHA).semantics { disabled() }

@Composable
private fun AlreadyInSplit(name: String) {
    Text(
        text = stringResource(R.string.shared_friend_already_in, name),
        style = ProExpenseTheme.typography.caption,
        color = ProExpenseTheme.colors.onSurfaceMuted,
        modifier = Modifier.padding(ProExpenseTheme.dimensions.space14),
    )
}

@Composable
private fun NoFriendsYet() {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = dimens.space12, vertical = dimens.space44),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        Text(
            text = stringResource(R.string.shared_friends_empty_title),
            style = typography.messageTitle,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.shared_friends_empty_body),
            style = typography.body,
            color = colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ResultLine(
    result: FriendsResultUi,
    friendCount: Int,
) {
    val split =
        if (result.each == null) {
            stringResource(R.string.shared_people_custom, result.peopleCount)
        } else {
            stringResource(R.string.shared_people_each, result.peopleCount, result.each)
        }
    val text =
        listOfNotNull(
            if (friendCount == 0) {
                split
            } else {
                "${pluralStringResource(R.plurals.shared_you_and_friends, friendCount, friendCount)} · $split"
            },
            stringResource(R.string.shared_max_people).takeIf { !result.canAddMore },
        ).joinToString("\n")
    Text(
        text = text,
        style = ProExpenseTheme.typography.caption,
        color = ProExpenseTheme.colors.onSurfaceMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = ProExpenseTheme.dimensions.space12),
    )
}

private val previewFriendList = listOf("Ben", "Carlos", "Dee", "Mia").map { Friend(id = it, name = it) }

@Composable
private fun ChooseFriendsPreview(
    friends: List<Friend>?,
    names: List<String> = listOf("You", "Ben", "Carlos", "Person 4"),
    state: ChooseFriendsState = ChooseFriendsState(),
) {
    ProExpenseTheme {
        ChooseFriendsSheetContent(
            friends = friends,
            names = names,
            resultOf = { _, _ -> FriendsResultUi(peopleCount = 4, each = "$30", canAddMore = true) },
            onDone = { _, _ -> },
            recentFriendKeys = listOf("ben", "carlos"),
            state = state,
            modifier =
                Modifier
                    .background(ProExpenseTheme.colors.paper)
                    .padding(ProExpenseTheme.dimensions.screenPadding),
        )
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ChooseFriendsSheetPreview() = ChooseFriendsPreview(previewFriendList)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ChooseFriendsSheetNewNamePreview() = ChooseFriendsPreview(previewFriendList, state = ChooseFriendsState(query = "Mir"))

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ChooseFriendsSheetAddedPreview() =
    ChooseFriendsPreview(
        friends = previewFriendList,
        state = ChooseFriendsState().apply { addSaved(Friend("mir", "Mir", avatarIndex = 3)) },
    )

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ChooseFriendsSheetEmptyPreview() = ChooseFriendsPreview(emptyList(), names = listOf("You", "Person 2"))

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ChooseFriendsSheetLoadingPreview() = ChooseFriendsPreview(friends = null)
