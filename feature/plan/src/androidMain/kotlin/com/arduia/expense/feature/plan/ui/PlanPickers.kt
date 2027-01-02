package com.arduia.expense.feature.plan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.domain.FriendRules
import com.arduia.expense.feature.plan.FriendOption
import com.arduia.expense.feature.plan.FriendSelection
import com.arduia.expense.feature.plan.MAX_GROUP_PEOPLE
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.existingFriendNamed
import com.arduia.expense.feature.plan.friendsNamed
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.CurrencyOption
import com.arduia.expense.ui.design.CurrencyPickerContent
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFilterChip
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProSelectableCard
import com.arduia.expense.ui.design.SearchField
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.design.sameNameHint
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** S3 — every currency in the catalog, the given [recentCodes] first; the More › Currency form. */
internal fun currencyOptions(
    query: String,
    recentCodes: List<String>,
): List<CurrencyOption> {
    val all = CurrencyCatalog.ALL.map { CurrencyOption(it.code, it.name) }
    val ordered = recentCodes.mapNotNull { code -> all.firstOrNull { it.code == code } } + all.filter { it.code !in recentCodes }
    val q = query.trim()
    return if (q.isEmpty()) {
        ordered
    } else {
        ordered.filter { it.code.contains(q, ignoreCase = true) || it.label.contains(q, ignoreCase = true) }
    }
}

@Composable
fun PlanCurrencyScreen(
    selectedCode: String,
    recentCodes: List<String>,
    eyebrow: String,
    onUse: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialQuery: String = "",
    title: String = stringResource(R.string.trip_currency_title),
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var chosen by rememberSaveable { mutableStateOf(selectedCode) }
    val options = remember(query, recentCodes) { currencyOptions(query, recentCodes) }
    Column(
        modifier
            .fillMaxSize()
            .background(colors.paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        ProFlatHeader(
            title = title,
            onBack = onBack,
            eyebrow = eyebrow,
            backContentDescription = stringResource(R.string.events_back),
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = dimens.screenPadding)
                    .padding(top = dimens.space8),
            verticalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            SearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.trip_currency_search),
                active = query.isNotEmpty(),
            )
            if (options.isEmpty()) {
                Text(
                    text = stringResource(R.string.trip_currency_no_match, query.trim()),
                    style = ProExpenseTheme.typography.body,
                    color = colors.onSurfaceMuted,
                )
            } else {
                CurrencyPickerContent(options = options, selectedCode = chosen, onSelected = { chosen = it })
            }
        }
        ProButton(
            text = stringResource(R.string.trip_currency_use, chosen),
            onClick = { onUse(chosen) },
            variant = ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            modifier = Modifier.padding(horizontal = dimens.screenPadding).padding(top = dimens.space12, bottom = dimens.space18),
        )
    }
}

/**
 * S7 — friends are chosen right on the setup screen: chips for who is in, a search over the whole People
 * list and a short list of suggestions under it ("New friend" first). [friends] is null until People has
 * loaded, so "no match" never shows early. Tapping a chosen chip takes that friend out again.
 * Tapping New friend calls [onNewFriend] with the search text as the starting name; the caller asks for the
 * name (the New friend sheet) and reports the saved friend, who is then chosen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FriendsInlineSection(
    friends: List<FriendOption>?,
    chosen: List<FriendOption>,
    youLabel: String,
    onChange: (List<FriendOption>) -> Unit,
    onNewFriend: (name: String, onSaved: (FriendOption) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    recentKeys: Set<String> = emptySet(),
    lockedKeys: Set<String> = emptySet(),
    initialQuery: String = "",
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var capHit by remember { mutableStateOf(false) }
    val selection = FriendSelection(chosen.map { it.key })
    val all = remember(friends, chosen) { (friends.orEmpty() + chosen).distinctBy { it.key } }
    val q = query.trim()
    val out = remember(all, query, recentKeys, chosen) { selection.suggest(all, query, recentKeys) }
    val friendLabel = stringResource(R.string.group_friend_caption)
    val recentLabel = stringResource(R.string.group_recent_caption)
    val lockedLabel = stringResource(R.string.group_friend_locked)
    val toggle = { f: FriendOption ->
        when {
            selection.isChosen(f.key) -> {
                if (f.key !in lockedKeys) onChange(chosen.filterNot { it.key == f.key })
                capHit = false
            }
            selection.canChoose -> onChange(chosen + f)
            else -> capHit = true
        }
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(dimens.space8),
            verticalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
            ProFilterChip(label = youLabel, active = true, onClick = {})
            chosen.forEach { f ->
                val caption = friends?.firstOrNull { it.key == f.key }?.caption
                ProFilterChip(label = listOfNotNull(f.name, caption).joinToString(" · "), active = true, onClick = { toggle(f) })
            }
        }
        val caption = stringResource(R.string.group_choose_caption, chosen.size + 1, MAX_GROUP_PEOPLE, all.size)
        Text(
            text = if (chosen.isEmpty()) caption else caption + " · " + stringResource(R.string.group_friends_tap_hint),
            style = typography.caption,
            color = colors.onSurfaceMuted,
        )
        SearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = pluralStringResource(R.plurals.group_friends_search, all.size, all.size),
            active = query.isNotEmpty(),
        )
        if (capHit || !selection.canChoose) {
            Text(text = stringResource(R.string.group_friends_cap), style = typography.caption, color = colors.onSurfaceMuted)
        }
        if (friends != null) {
            if (!out.exactMatch && selection.canChoose) {
                ProSelectableCard(
                    title =
                        if (q.isEmpty()) {
                            stringResource(
                                R.string.group_new_friend,
                            )
                        } else {
                            stringResource(R.string.group_new_friend_named, q)
                        },
                    caption = stringResource(if (q.isEmpty()) R.string.group_new_friend_type else R.string.group_new_friend_caption),
                    selected = false,
                    titleColor = colors.primaryText,
                    leading = { ProAvatar(initial = "+") },
                    onClick = {
                        onNewFriend(q) { saved ->
                            if (chosen.none { it.key == saved.key }) onChange(chosen + saved)
                            query = ""
                        }
                    },
                )
            }
            if (out.rows.isEmpty() && q.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.group_friends_no_match, q),
                    style = typography.body,
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.padding(vertical = dimens.space8),
                )
            }
            out.rows.forEach { f ->
                key(f.key) {
                    ProSelectableCard(
                        title = f.name,
                        caption =
                            when {
                                f.key in lockedKeys -> lockedLabel
                                f.caption != null -> f.caption
                                f.key in recentKeys -> recentLabel
                                else -> friendLabel
                            },
                        selected = selection.isChosen(f.key),
                        leading = { ProAvatar(initial = f.name.take(1).uppercase()) },
                        onClick = { toggle(f) },
                    )
                }
            }
            if (out.more > 0) {
                Text(
                    text = pluralStringResource(R.plurals.group_friends_more, out.more, out.more),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        }
    }
}

/**
 * S6 — the New friend sheet: the name field is focused with the keyboard up and starts with what was typed
 * in the search. A name already in People picks that friend instead of making a duplicate.
 */
@Composable
fun NewFriendNameSheet(
    visible: Boolean,
    name: String,
    friends: List<FriendOption>,
    onNameChange: (String) -> Unit,
    onSave: (name: String, existing: FriendOption?) -> Unit,
    onClose: () -> Unit,
) {
    ProBottomSheetHost(visible = visible, title = stringResource(R.string.group_new_friend), onClose = onClose) {
        NewFriendNameContent(name, friends, onNameChange, onSave)
    }
}

@Composable
internal fun NewFriendNameContent(
    name: String,
    friends: List<FriendOption>,
    onNameChange: (String) -> Unit,
    onSave: (name: String, existing: FriendOption?) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val focus = rememberAutoFocusRequester()
    val existing = existingFriendNamed(friends, name)
    val called = friendsNamed(friends, name)
    val isOpen = called.size > 1
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        EventNameField(
            value = name,
            counter = "${name.length}/${FriendRules.NAME_MAX}",
            isError = false,
            onValueChange = { if (it.length <= FriendRules.NAME_MAX) onNameChange(it) },
            focusRequester = focus,
            placeholder = stringResource(R.string.group_new_friend_hint),
            onDone = { if (name.isNotBlank() && !isOpen) onSave(name.trim(), existing) },
        )
        Text(
            text =
                if (isOpen) {
                    sameNameHint(name.trim(), called.size)
                } else if (existing != null) {
                    stringResource(R.string.group_new_friend_exists, existing.name)
                } else {
                    stringResource(R.string.group_new_friend_caption)
                },
            style = typography.caption,
            color = colors.onSurfaceMuted,
        )
        if (isOpen) {
            called.forEach { friend ->
                ProSelectableCard(
                    title = friend.name,
                    caption = friend.caption.orEmpty(),
                    selected = false,
                    leading = { ProAvatar(initial = friend.name.take(1).uppercase()) },
                    onClick = { onSave(friend.name, friend) },
                )
            }
        }
        ProButton(
            text =
                if (existing != null) {
                    stringResource(R.string.group_new_friend_choose, existing.name)
                } else {
                    stringResource(R.string.group_new_friend_add)
                },
            onClick = { onSave(name.trim(), existing) },
            variant = ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            enabled = name.isNotBlank() && !isOpen,
        )
    }
}

val previewFriendOptions =
    listOf("Aye", "Bo Bo", "Ko Ko", "Min", "Nilar", "Su", "Thida", "Zaw").mapIndexed { i, n -> FriendOption("f$i", n) }

@Preview(name = "Friends on setup", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun FriendsInlinePreview() {
    ProExpenseTheme {
        FriendsInlineSection(
            friends = previewFriendOptions,
            chosen = listOf(previewFriendOptions[3], previewFriendOptions[5]),
            youLabel = "You",
            recentKeys = setOf("f3", "f6"),
            onChange = {},
            onNewFriend = { _, _ -> },
        )
    }
}

@Preview(name = "Friends on setup — searching", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun FriendsInlineSearchPreview() {
    ProExpenseTheme {
        FriendsInlineSection(
            friends = previewFriendOptions,
            chosen = listOf(previewFriendOptions[5]),
            youLabel = "You",
            initialQuery = "mi",
            onChange = {},
            onNewFriend = { _, _ -> },
        )
    }
}

@Preview(name = "New friend — typed from the search", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun NewFriendNamePreview() {
    ProExpenseTheme {
        Column(Modifier.background(ProExpenseTheme.colors.surface).padding(ProExpenseTheme.dimensions.screenPadding)) {
            NewFriendNameContent(name = "Aye Aye", friends = previewFriendOptions, onNameChange = {}, onSave = { _, _ -> })
        }
    }
}

@Preview(name = "New friend — two friends of this name", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun NewFriendSameNamePreview() {
    val friends = listOf(FriendOption("k1", "Ken", "Connected Jan 5"), FriendOption("k2", "Ken", "Connected Jan 9"))
    ProExpenseTheme {
        Column(Modifier.background(ProExpenseTheme.colors.surface).padding(ProExpenseTheme.dimensions.screenPadding)) {
            NewFriendNameContent(name = "Ken", friends = friends, onNameChange = {}, onSave = { _, _ -> })
        }
    }
}

@Preview(name = "New friend — name already in People", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun NewFriendExistingPreview() {
    ProExpenseTheme {
        Column(Modifier.background(ProExpenseTheme.colors.surface).padding(ProExpenseTheme.dimensions.screenPadding)) {
            NewFriendNameContent(name = "min", friends = previewFriendOptions, onNameChange = {}, onSave = { _, _ -> })
        }
    }
}

@Preview(
    name = "Trip currency",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun PlanCurrencyPreview() {
    ProExpenseTheme {
        PlanCurrencyScreen(selectedCode = "THB", recentCodes = listOf("USD", "THB"), eyebrow = "New trip", onUse = {}, onBack = {})
    }
}
