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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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

/** [names] are the people in the split as shown; the first is the user. A null [friends] is still loading. */
@Composable
fun ChooseFriendsSheetContent(
    friends: List<Friend>?,
    names: List<String>,
    resultOf: (ticked: List<String>, unticked: Set<String>) -> FriendsResultUi,
    onDone: (ticked: List<String>, unticked: Set<String>) -> Unit,
    modifier: Modifier = Modifier,
    recentFriendKeys: List<String> = emptyList(),
    initialQuery: String = "",
) {
    val dimens = ProExpenseTheme.dimensions
    val inSplit = names.drop(1).map { PersonKey.of(it) }
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var ticked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var unticked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    // Names typed here stay listed after an untick, so a slip can be undone.
    var typedNames by rememberSaveable { mutableStateOf(emptyList<String>()) }

    fun isTicked(name: String): Boolean {
        val key = PersonKey.of(name)
        return key !in unticked && (key in inSplit || ticked.any { PersonKey.of(it) == key })
    }

    fun toggle(name: String) {
        val key = PersonKey.of(name)
        when {
            key in inSplit -> unticked = if (key in unticked) unticked - key else unticked + key
            isTicked(name) -> ticked = ticked.filter { PersonKey.of(it) != key }
            else -> ticked = ticked + name
        }
    }

    val result = resultOf(ticked, unticked.toSet())
    val typedAsFriends = typedNames.map { Friend(id = "new:${PersonKey.of(it)}", name = it) }
    val rows =
        SharedCostFriendSlots.ordered(typedAsFriends, query = query) +
            SharedCostFriendSlots.ordered(friends.orEmpty(), recentFriendKeys, query)
    val known = friends.orEmpty().map { it.key } + typedNames.map { PersonKey.of(it) }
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
            onValueChange = { query = it },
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
                    AddFriendRow(typed, enabled = result.canAddMore) {
                        typedNames = typedNames + typed
                        ticked = ticked + typed
                        query = ""
                    }
                }
            }
            if (typedIsInSplit) item(key = "in-split") { AlreadyInSplit(typed) }
            items(rows, key = { it.id }) { friend ->
                val selected = isTicked(friend.name)
                FriendPickRow(
                    friend = friend,
                    caption = friendCaption(friend, recentFriendKeys, typedNames),
                    selected = selected,
                    enabled = selected || result.canAddMore,
                    onClick = { toggle(friend.name) },
                )
            }
            if (friends?.isEmpty() == true && rows.isEmpty() && typed.isEmpty()) {
                item(key = "empty") { NoFriendsYet() }
            }
        }
        ResultLine(result, friendCount = countTicked(friends.orEmpty(), typedNames, ::isTicked))
        ProButton(
            text = stringResource(R.string.shared_done),
            onClick = { onDone(ticked, unticked.toSet()) },
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
        )
    }
}

private fun countTicked(
    friends: List<Friend>,
    typedNames: List<String>,
    isTicked: (String) -> Boolean,
): Int = friends.count { isTicked(it.name) } + typedNames.count { isTicked(it) }

@Composable
private fun friendCaption(
    friend: Friend,
    recentFriendKeys: List<String>,
    typedNames: List<String>,
): String =
    stringResource(
        when {
            friend.name in typedNames -> R.string.shared_friend_add_hint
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
    query: String = "",
) {
    ProExpenseTheme {
        ChooseFriendsSheetContent(
            friends = friends,
            names = names,
            resultOf = { _, _ -> FriendsResultUi(peopleCount = 4, each = "$30", canAddMore = true) },
            onDone = { _, _ -> },
            recentFriendKeys = listOf("ben", "carlos"),
            initialQuery = query,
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
private fun ChooseFriendsSheetNewNamePreview() = ChooseFriendsPreview(previewFriendList, query = "Mir")

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ChooseFriendsSheetEmptyPreview() = ChooseFriendsPreview(emptyList(), names = listOf("You", "Person 2"))

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ChooseFriendsSheetLoadingPreview() = ChooseFriendsPreview(friends = null)
