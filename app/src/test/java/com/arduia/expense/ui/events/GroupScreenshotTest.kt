package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.arduia.expense.feature.plan.FriendOption
import com.arduia.expense.feature.plan.ui.EventDetailScreen
import com.arduia.expense.feature.plan.ui.FriendsInlineSection
import com.arduia.expense.feature.plan.ui.PlanCurrencyScreen
import com.arduia.expense.feature.plan.ui.PlanSetupScreen
import com.arduia.expense.feature.plan.ui.SetupFriends
import com.arduia.expense.feature.plan.ui.groupcosts.GroupExpenseSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFundSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFundUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupPersonUi
import com.arduia.expense.feature.plan.ui.groupcosts.previewGroupDetailState
import com.arduia.expense.feature.plan.ui.groupcosts.previewGroupUi
import com.arduia.expense.feature.plan.ui.preview.DraftPlanItem
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.feature.plan.ui.previewFriendOptions
import com.arduia.expense.feature.plan.ui.previewGroupSetupForm
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// REQ-PLN-4 — every settled state of the plan setup screen, its pickers and the Group cost detail.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class GroupScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val people =
        listOf(
            GroupPersonUi("me", "You", isMe = true, holdsFund = true),
            GroupPersonUi("min", "Min", inUse = true),
            GroupPersonUi("su", "Su"),
        )
    private val friends =
        listOf("Aye", "Bo Bo", "Ko Ko", "Min", "Min Thu", "Nilar", "Su", "Thida", "Zaw")
            .mapIndexed { i, n -> FriendOption("f$i", n) }
    private val dates = EventCreateFormState(startLabel = "Jun 06", endLabel = "Jun 08")

    private fun capture(
        darkTheme: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Detail(state: com.arduia.expense.feature.plan.ui.preview.EventDetailUiState = previewGroupDetailState) {
        EventDetailScreen(state = state, onBack = {}, onMore = {}, onAddTagged = {}, onExpenseClick = {})
    }

    @Composable
    private fun Setup(
        form: EventCreateFormState,
        discard: Boolean = false,
        newFriendName: String? = null,
    ) {
        PlanSetupScreen(
            form = form,
            dirty = true,
            onBack = {},
            onNameChange = {},
            onBudgetChange = {},
            onPickDates = {},
            onSave = {},
            friends = SetupFriends(options = previewFriendOptions, recentKeys = setOf("f3")),
            startDiscardOpen = discard,
            startNewFriendName = newFriendName,
        )
    }

    @Composable
    private fun Sheet(content: @Composable () -> Unit) {
        Box(Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) { content() }
    }

    @Test
    fun group_detail() = capture { Detail() }

    @Test
    fun group_detail_dark() = capture(darkTheme = true) { Detail() }

    @Test
    fun group_detail_fund_short() =
        capture {
            Detail(
                previewGroupDetailState.copy(
                    group =
                        previewGroupUi.copy(
                            fund = GroupFundUi("$24 short", true, 1f, "The fund is short. Add money to it."),
                        ),
                ),
            )
        }

    @Test
    fun group_detail_closed() {
        val closed = previewGroupDetailState.copy(readOnly = true, isClosed = true, showAddExpense = false)
        capture { Detail(closed) }
    }

    @Test
    fun group_add_fund_sheet() = capture { Sheet { GroupFundSheetContent(people, "min", "50", {}, {}, {}) } }

    @Test
    fun group_expense_sheet() {
        capture { Sheet { GroupExpenseSheetContent(paidFromFund = true, canMark = true, {}, {}) } }
    }

    @Test
    fun plan_setup_event() =
        capture {
            Setup(dates.copy(name = "Su & Min wedding", budgetRaw = "8000", canChooseType = true))
        }

    // REQ-PLN-1 E1 / C20 — Must-have and Nice-to-have items entered while the event is set up.
    @Test
    fun plan_setup_event_items() =
        capture {
            Setup(
                dates.copy(
                    name = "Su & Min wedding",
                    budgetRaw = "8000",
                    canChooseType = true,
                    items =
                        listOf(
                            DraftPlanItem("Venue", "3000"),
                            DraftPlanItem("Catering", "2500"),
                            DraftPlanItem("Flowers", "400", mustHave = false),
                        ),
                ),
            )
        }

    @Test
    fun plan_setup_trip() =
        capture {
            Setup(
                dates.copy(
                    name = "Bali",
                    budgetRaw = "60000",
                    isTrip = true,
                    currencyCode = "THB",
                    canChooseType = true,
                ),
            )
        }

    @Test
    fun plan_setup_group() = capture { Setup(previewGroupSetupForm) }

    @Test
    fun plan_setup_group_dark() = capture(darkTheme = true) { Setup(previewGroupSetupForm) }

    @Test
    fun plan_setup_empty_group() = capture { Setup(dates.copy(isGroup = true, canChooseType = true)) }

    @Test
    fun plan_setup_new_friend_sheet() = capture { Setup(previewGroupSetupForm, newFriendName = "Aye Aye") }

    @Test
    fun plan_setup_new_friend_existing() = capture { Setup(previewGroupSetupForm, newFriendName = "aye") }

    @Test
    fun plan_setup_edit_group() {
        val locked = previewGroupSetupForm.copy(isEdit = true, canChooseType = false, currencyLocked = true)
        capture { Setup(locked) }
    }

    @Test
    fun plan_setup_discard() = capture { Setup(dates.copy(name = "Bali", isTrip = true), discard = true) }

    @Test
    fun plan_currency_picker() =
        capture {
            PlanCurrencyScreen(
                selectedCode = "THB",
                recentCodes = listOf("USD", "THB"),
                eyebrow = "New trip",
                onUse = {},
                onBack = {},
            )
        }

    @Test
    fun plan_currency_picker_no_match() =
        capture {
            PlanCurrencyScreen(
                selectedCode = "USD",
                recentCodes = listOf("USD"),
                eyebrow = "New trip",
                onUse = {},
                onBack = {},
                initialQuery = "zzz",
            )
        }

    @Composable
    private fun Friends(
        chosen: List<FriendOption>,
        all: List<FriendOption> = friends,
        query: String = "",
    ) {
        Sheet {
            FriendsInlineSection(
                friends = all,
                chosen = chosen,
                youLabel = "You",
                recentKeys = setOf("f3"),
                onChange = {},
                onNewFriend = { _, _ -> },
                initialQuery = query,
            )
        }
    }

    @Test
    fun setup_friends() = capture { Friends(listOf(friends[3], friends[6])) }

    @Test
    fun setup_friends_dark() = capture(darkTheme = true) { Friends(listOf(friends[3])) }

    @Test
    fun setup_friends_searching() = capture { Friends(listOf(friends[6]), query = "min") }

    @Test
    fun setup_friends_long_list() {
        val many = (1..124).map { FriendOption("k$it", "Friend $it") }
        capture { Friends(emptyList(), all = many) }
    }

    @Test
    fun setup_friends_cap_reached() = capture { Friends(friends.take(9)) }
}
