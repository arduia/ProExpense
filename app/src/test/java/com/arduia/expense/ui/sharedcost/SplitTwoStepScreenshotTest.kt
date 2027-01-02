package com.arduia.expense.ui.sharedcost

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import com.arduia.expense.domain.Friend
import com.arduia.expense.feature.loan.ui.people.FriendFormActions
import com.arduia.expense.feature.loan.ui.people.FriendFormUi
import com.arduia.expense.feature.loan.ui.people.NewFriendSheet
import com.arduia.expense.feature.sharedcost.SharedCostSplitLogic
import com.arduia.expense.feature.sharedcost.ui.NewFriendRequest
import com.arduia.expense.feature.sharedcost.ui.SharedCostsDetailsScreen
import com.arduia.expense.feature.sharedcost.ui.SharedCostsFlow
import com.arduia.expense.feature.sharedcost.ui.SharedCostsTotalScreen
import com.arduia.expense.feature.sharedcost.ui.SplitDetailsActions
import com.arduia.expense.feature.sharedcost.ui.SplitPrefill
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostUiState
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitCustom
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitCustomOff
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitFriends
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitLongest
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitMixed
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitMixedSaved
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitState
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitUnnamed
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every state of the two-step split, as named in the States table of design-system-spec/screens/10-shared-costs.md. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ScreenshotTests::class)
class SplitTwoStepScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(
        dark: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ProExpenseTheme(darkTheme = dark, content = content)
            }
        }
    }

    private fun capture() = rule.onRoot().captureRoboImageWithTolerance()

    private fun total(
        raw: String,
        people: Int,
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) {
        show(dark, fontScale) { SharedCostsTotalScreen(raw, people, {}, {}, {}, {}, {}) }
        capture()
    }

    @Suppress("LongParameterList")
    private fun details(
        state: SharedCostUiState,
        dark: Boolean = false,
        fontScale: Float = 1f,
        readOnly: Boolean = false,
        friends: Boolean = true,
        eventName: String? = null,
        atEnd: Boolean = false,
    ) {
        val names = state.participants.map { it.name }
        val offers = previewSplitFriends.filter { friends && it.name !in names }
        show(dark, fontScale) {
            SharedCostsDetailsScreen(
                state = state,
                actions = SplitDetailsActions(),
                readOnly = readOnly,
                friendOffers = offers,
                eventName = eventName,
            )
        }
        if (atEnd) {
            rule.onNodeWithText("Also record as an expense").performScrollTo()
            rule.onRoot().performTouchInput { swipeUp(startY = centerY, endY = top) }
        }
        capture()
    }

    private var newFriend: NewFriendRequest? = null

    private fun flow(
        dark: Boolean,
        fontScale: Float = 1f,
        friends: List<Friend> = splitFriends,
        captions: Map<String, String> = emptyMap(),
        steps: () -> Unit,
    ) {
        show(dark, fontScale) {
            SharedCostsFlow(
                onDismiss = {},
                friends = friends,
                sameNameCaptions = captions,
                recentFriendKeys = recentSplitKeys,
                newSplitPrefill = SplitPrefill("120", 4, "Dinner at Nobu"),
                newFriendForm = {
                    newFriend = it
                    val form = FriendFormUi(name = it.name, canSave = true)
                    NewFriendSheet(it.visible, form, FriendFormActions.None, it.onClose)
                },
            )
        }
        steps()
        rule.waitForIdle()
        capture()
    }

    private fun addFriend(name: String) {
        rule.onNode(hasTestTag("friend-picture") and hasText(name)).performScrollTo().performClick()
    }

    private fun editPerson(name: String) {
        rule.onNodeWithContentDescription("Edit $name").performScrollTo().performClick()
    }

    private fun pick(
        vararg names: String,
        dark: Boolean = false,
        fontScale: Float = 1f,
        query: String? = null,
    ) = flow(dark, fontScale) {
        rule.onNodeWithContentDescription("Choose friends").performScrollTo().performClick()
        val list = rule.onNodeWithTag("friend-list")
        names.forEach {
            list.performScrollToNode(hasText(it))
            rule.onNode(hasText(it) and hasAnyAncestor(hasTestTag("friend-list"))).performClick()
        }
        if (names.isNotEmpty()) list.performScrollToNode(hasText("Ben"))
        val search = hasSetTextAction() and hasAnySibling(hasTestTag("friend-list"))
        query?.let { rule.onNode(search).performTextReplacement(it) }
    }

    private fun pickNew(
        dark: Boolean = false,
        fontScale: Float = 1f,
        saved: Boolean = false,
    ) = flow(dark, fontScale) {
        rule.onNodeWithContentDescription("Choose friends").performScrollTo().performClick()
        rule.onNode(hasSetTextAction() and hasAnySibling(hasTestTag("friend-list"))).performTextReplacement("Mir")
        rule.onNodeWithText("Add “Mir” as a friend").performClick()
        if (saved) rule.runOnUiThread { newFriend?.onSaved?.invoke(Friend("mir", "Mir", avatarIndex = 3)) }
    }

    private fun pickEmpty(dark: Boolean) =
        flow(dark, friends = emptyList()) { rule.onNodeWithText("Choose friends").performScrollTo().performClick() }

    private fun editFriends(
        dark: Boolean,
        typed: String? = null,
    ) = flow(dark) {
        addFriend("Ben")
        editPerson("Person 3")
        typed?.let { rule.onNode(hasSetTextAction() and hasText("Person 3")).performTextReplacement(it) }
    }

    private fun editLast(dark: Boolean) =
        flow(dark) {
            listOf("Ben", "Carlos", "Dee").forEach(::addFriend)
            editPerson("Dee")
        }

    // REQ-PRD-5 R33: two friends called Ken are told apart by picture and day.
    private fun twoKens(
        dark: Boolean,
        fontScale: Float = 1f,
        steps: () -> Unit,
    ) = flow(dark, fontScale, friends = listOf(splitFriends.first()) + splitKens, captions = splitKenCaptions, steps = steps)

    private fun typeKen() {
        editPerson("Person 2")
        rule.onNode(hasSetTextAction() and hasText("Person 2")).performTextReplacement("Ken")
    }

    @Test
    fun same_name_typed() = twoKens(dark = false) { typeKen() }

    @Test
    fun same_name_typed_dark() = twoKens(dark = true) { typeKen() }

    @Test
    fun same_name_typed_font200() = twoKens(dark = false, fontScale = 2f) { typeKen() }

    @Test
    fun same_name_both() =
        twoKens(dark = false) {
            rule.onNodeWithContentDescription("Choose friends").performScrollTo().performClick()
            splitKenCaptions.values.forEach {
                rule.onNode(hasText(it) and hasAnyAncestor(hasTestTag("friend-list"))).performClick()
            }
        }

    private val twoPeople = previewSplitState(names = listOf("You", "Person 2"), note = "")
    private val twenty = previewSplitState(names = SharedCostSplitLogic.defaultNames(20))
    private val choices =
        previewSplitState().copy(payerIndex = 1, settledIndices = setOf(2), recordAsTransaction = true)

    @Test
    fun total_zero() = total("", 2)

    @Test
    fun total_zero_dark() = total("", 2, dark = true)

    @Test
    fun total_typed() = total("120", 4)

    @Test
    fun total_typed_dark() = total("120", 4, dark = true)

    @Test
    fun total_max() = total("120", 20)

    @Test
    fun total_max_dark() = total("120", 20, dark = true)

    @Test
    fun details_new() = details(previewSplitUnnamed)

    @Test
    fun details_new_dark() = details(previewSplitUnnamed, dark = true)

    @Test
    fun details_even() = details(previewSplitState())

    @Test
    fun details_even_dark() = details(previewSplitState(), dark = true)

    @Test
    fun details_even_end() = details(previewSplitState(), atEnd = true)

    @Test
    fun details_even_end_dark() = details(previewSplitState(), dark = true, atEnd = true)

    @Test
    fun details_custom() = details(previewSplitCustom)

    @Test
    fun details_custom_dark() = details(previewSplitCustom, dark = true)

    @Test
    fun details_custom_off() = details(previewSplitCustomOff)

    @Test
    fun details_custom_off_dark() = details(previewSplitCustomOff, dark = true)

    @Test
    fun details_choices() = details(choices, eventName = "Bali trip", atEnd = true)

    @Test
    fun details_choices_dark() = details(choices, dark = true, eventName = "Bali trip", atEnd = true)

    @Test
    fun details_min() = details(twoPeople)

    @Test
    fun details_min_dark() = details(twoPeople, dark = true)

    @Test
    fun details_max() = details(twenty)

    @Test
    fun details_max_dark() = details(twenty, dark = true)

    @Test
    fun details_no_friends() = details(previewSplitUnnamed, friends = false)

    @Test
    fun details_no_friends_dark() = details(previewSplitUnnamed, dark = true, friends = false)

    @Test
    fun pick_chosen() = pick("Ben", "Carlos", "Dee")

    @Test
    fun pick_chosen_dark() = pick("Ben", "Carlos", "Dee", dark = true)

    @Test
    fun pick_more() = pick("Ben", "Carlos", "Dee", "Mia")

    @Test
    fun pick_more_dark() = pick("Ben", "Carlos", "Dee", "Mia", dark = true)

    @Test
    fun pick_search() = pick(query = "Mir")

    @Test
    fun pick_search_dark() = pick(query = "Mir", dark = true)

    @Test
    fun pick_new_friend() = pickNew()

    @Test
    fun pick_new_friend_dark() = pickNew(dark = true)

    @Test
    fun pick_added() = pickNew(saved = true)

    @Test
    fun pick_added_dark() = pickNew(dark = true, saved = true)

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun stress_pick_new_friend_compact() = pickNew()

    @Test
    fun stress_pick_new_friend_font200() = pickNew(fontScale = 2f)

    @Test
    fun pick_empty() = pickEmpty(dark = false)

    @Test
    fun pick_empty_dark() = pickEmpty(dark = true)

    @Test
    fun edit_friends() = editFriends(dark = false)

    @Test
    fun edit_friends_dark() = editFriends(dark = true)

    @Test
    fun edit_typing() = editFriends(dark = false, typed = "Mi")

    @Test
    fun edit_typing_dark() = editFriends(dark = true, typed = "Mi")

    @Test
    fun edit_last() = editLast(dark = false)

    @Test
    fun edit_last_dark() = editLast(dark = true)

    @Test
    fun saved_even() = details(previewSplitState(), readOnly = true)

    @Test
    fun saved_even_dark() = details(previewSplitState(), dark = true, readOnly = true)

    @Test
    fun saved_custom() = details(previewSplitCustom, readOnly = true)

    @Test
    fun saved_custom_dark() = details(previewSplitCustom, dark = true, readOnly = true)

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun stress_total_compact() = total("120", 4)

    @Test
    fun stress_total_font200() = total("120", 4, fontScale = 2f)

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun stress_details_compact() = details(previewSplitUnnamed)

    @Test
    fun stress_details_font130() = details(previewSplitUnnamed, fontScale = 1.3f)

    @Test
    fun stress_details_font200() = details(previewSplitUnnamed, fontScale = 2f)

    @Test
    @Config(sdk = [33], qualifiers = "w844dp-h390dp")
    fun stress_details_landscape() = details(previewSplitUnnamed)

    @Test
    fun stress_details_long() =
        details(
            previewSplitState(
                rawTotal = "999999999.99",
                names = listOf("You", "Alexandria Montgomery-Fairweather", "Carlos", "Dee"),
                note = "Weekend trip to the mountains with everyone",
            ),
        )

    @Test
    fun stress_pick_font200() = pick("Ben", "Carlos", "Dee", fontScale = 2f)

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun stress_edit_compact() = editFriends(dark = false)

    // REQ-SHC-3: a friend, somebody who can be added, and somebody without a name.
    @Test
    fun details_who_is_a_friend() = details(previewSplitMixed)

    @Test
    fun details_who_is_a_friend_dark() = details(previewSplitMixed, dark = true)

    @Test
    fun saved_who_is_a_friend() = details(previewSplitMixedSaved, readOnly = true)

    @Test
    fun saved_who_is_a_friend_dark() = details(previewSplitMixedSaved, dark = true, readOnly = true)

    @Test
    fun details_longest() = details(previewSplitLongest)

    @Test
    fun details_longest_dark() = details(previewSplitLongest, dark = true)

    private fun added(dark: Boolean) =
        flow(dark) {
            addFriend("Ben")
            rename("Person 3", "Mira")
            rule.onNodeWithContentDescription("Add Mira to friends").performScrollTo().performClick()
            rule.runOnUiThread {
                newFriend?.onMessage?.invoke(ProToastData(ProToastKind.Done, "Mira added to your friends"))
                newFriend?.onSaved?.invoke(Friend("mira", "Mira"))
            }
        }

    private fun rename(
        from: String,
        to: String,
    ) {
        editPerson(from)
        rule.onNode(hasSetTextAction() and hasText(from)).performTextReplacement(to)
        rule.onNodeWithText("Done").performClick()
    }

    @Test
    fun details_friend_added() = added(dark = false)

    @Test
    fun details_friend_added_dark() = added(dark = true)

    @Test
    fun edit_friend_typed() = editFriends(dark = false, typed = "Carlos")

    @Test
    fun edit_friend_typed_dark() = editFriends(dark = true, typed = "Carlos")

    @Test
    fun edit_name_taken() = editFriends(dark = false, typed = "Ben")

    @Test
    fun edit_name_taken_dark() = editFriends(dark = true, typed = "Ben")

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun stress_friends_compact() = details(previewSplitMixed)

    @Test
    fun stress_friends_font130() = details(previewSplitMixed, fontScale = 1.3f)

    @Test
    fun stress_friends_font200() = details(previewSplitMixed, fontScale = 2f)

    @Test
    @Config(sdk = [33], qualifiers = "w844dp-h390dp")
    fun stress_friends_landscape() = details(previewSplitMixedSaved, readOnly = true)

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun stress_edit_taken_compact() = editFriends(dark = false, typed = "Ben")
}
