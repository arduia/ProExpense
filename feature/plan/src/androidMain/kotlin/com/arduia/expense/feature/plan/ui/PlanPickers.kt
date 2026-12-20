package com.arduia.expense.feature.plan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.plan.FriendOption
import com.arduia.expense.feature.plan.FriendSelection
import com.arduia.expense.feature.plan.R
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.CurrencyOption
import com.arduia.expense.ui.design.CurrencyPickerContent
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProSelectableCard
import com.arduia.expense.ui.design.SearchField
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
            .navigationBarsPadding(),
    ) {
        ProFlatHeader(
            title = stringResource(R.string.trip_currency_title),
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

private val FriendSelectionSaver =
    listSaver<FriendSelection, String>(save = { it.chosen }, restore = { FriendSelection(it) })

/**
 * S7 — choose friends from a list of any size: lazy rows, a search that only filters what is shown,
 * "New friend" first. [friends] is null until the People list has loaded, so "no match" never shows early.
 */
@Composable
fun FriendPickerScreen(
    friends: List<FriendOption>?,
    initial: FriendSelection,
    eyebrow: String,
    onNewFriend: (name: String, onSaved: (FriendOption) -> Unit) -> Unit,
    onDone: (chosen: List<FriendOption>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    recentKeys: Set<String> = emptySet(),
    lockedKeys: Set<String> = emptySet(),
    initialQuery: String = "",
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var selection by rememberSaveable(stateSaver = FriendSelectionSaver) { mutableStateOf(initial) }
    var added by remember { mutableStateOf(emptyList<FriendOption>()) }
    var capHit by remember { mutableStateOf(false) }
    val all = remember(friends, added) { (friends.orEmpty() + added).distinctBy { it.key } }
    val shown =
        remember(all, query, recentKeys) {
            val visible = selection.visible(all, query)
            visible.filter { it.key in recentKeys } + visible.filter { it.key !in recentKeys }
        }
    val q = query.trim()
    val exactMatch = q.isNotEmpty() && all.any { it.name.trim().equals(q, ignoreCase = true) }
    val friendLabel = stringResource(R.string.group_friend_caption)
    val recentLabel = stringResource(R.string.group_recent_caption)
    val lockedLabel = stringResource(R.string.group_friend_locked)

    Column(
        modifier
            .fillMaxSize()
            .background(colors.paper)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        ProFlatHeader(
            title = stringResource(R.string.group_choose_friends),
            onBack = onBack,
            eyebrow = eyebrow,
            backContentDescription = stringResource(R.string.events_back),
        )
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = dimens.screenPadding, vertical = dimens.space8),
            verticalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
            item(key = "_search") {
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = pluralStringResource(R.plurals.group_friends_search, all.size, all.size),
                    active = query.isNotEmpty(),
                )
            }
            if (!exactMatch) {
                item(key = "_new") {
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
                            if (q.isNotEmpty() && selection.canChoose) {
                                onNewFriend(q) { saved ->
                                    added = added + saved
                                    selection = selection.toggle(saved.key)
                                    query = ""
                                }
                            } else if (!selection.canChoose) {
                                capHit = true
                            }
                        },
                    )
                }
            }
            if (capHit || !selection.canChoose) {
                item(key = "_cap") {
                    Text(text = stringResource(R.string.group_friends_cap), style = typography.caption, color = colors.onSurfaceMuted)
                }
            }
            if (friends != null && shown.isEmpty() && q.isNotEmpty()) {
                item(key = "_none") {
                    Text(
                        text = stringResource(R.string.group_friends_no_match, q),
                        style = typography.body,
                        color = colors.onSurfaceMuted,
                        modifier = Modifier.padding(vertical = dimens.space16),
                    )
                }
            }
            items(shown, key = { it.key }) { f ->
                val locked = f.key in lockedKeys
                ProSelectableCard(
                    title = f.name,
                    caption =
                        when {
                            locked -> lockedLabel
                            f.key in recentKeys -> recentLabel
                            else -> friendLabel
                        },
                    selected = selection.isChosen(f.key),
                    leading = { ProAvatar(initial = f.name.take(1).uppercase()) },
                    onClick = {
                        if (!locked) {
                            val next = selection.toggle(f.key)
                            capHit = next == selection && !selection.isChosen(f.key)
                            selection = next
                        }
                    },
                )
            }
        }
        val count = selection.chosen.size
        ProButton(
            text =
                if (count ==
                    0
                ) {
                    stringResource(R.string.group_friends_done)
                } else {
                    pluralStringResource(R.plurals.group_friends_done_count, count, count)
                },
            onClick = { onDone(selection.chosen.mapNotNull { key -> all.firstOrNull { it.key == key } }) },
            variant = ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            modifier = Modifier.padding(horizontal = dimens.screenPadding).padding(top = dimens.space8, bottom = dimens.space18),
        )
    }
}

internal val previewFriendOptions =
    listOf("Aye", "Bo Bo", "Ko Ko", "Min", "Nilar", "Su", "Thida", "Zaw").mapIndexed { i, n -> FriendOption("f$i", n) }

@Preview(
    name = "Choose friends",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun FriendPickerPreview() {
    ProExpenseTheme {
        FriendPickerScreen(
            friends = previewFriendOptions,
            initial = FriendSelection(listOf("f3", "f5")),
            eyebrow = "New group cost",
            recentKeys = setOf("f3"),
            onNewFriend = { _, _ -> },
            onDone = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "Choose friends — searching",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun FriendPickerSearchPreview() {
    ProExpenseTheme {
        FriendPickerScreen(
            friends = previewFriendOptions,
            initial = FriendSelection(listOf("f5")),
            eyebrow = "New group cost",
            initialQuery = "mi",
            onNewFriend = { _, _ -> },
            onDone = {},
            onBack = {},
        )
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
