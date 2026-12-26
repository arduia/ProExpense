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
import com.arduia.expense.feature.history.ui.JournalDetailActions
import com.arduia.expense.feature.history.ui.JournalDetailScreen
import com.arduia.expense.feature.history.ui.RecordDetailLoading
import com.arduia.expense.feature.history.ui.preview.previewJournalDetail
import com.arduia.expense.feature.loan.ui.people.FriendEditScreen
import com.arduia.expense.feature.loan.ui.people.FriendFormActions
import com.arduia.expense.feature.loan.ui.people.FriendFormUi
import com.arduia.expense.feature.loan.ui.people.PersonDetailScreen
import com.arduia.expense.feature.loan.ui.people.PersonPlanUi
import com.arduia.expense.feature.loan.ui.people.previewPersonDetail
import com.arduia.expense.feature.plan.ui.EventActionsSheetContent
import com.arduia.expense.feature.plan.ui.EventBudgetListScreen
import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.feature.plan.ui.PlanSetupScreen
import com.arduia.expense.feature.plan.ui.detail.FundHistoryScreen
import com.arduia.expense.feature.plan.ui.detail.FundHistoryUi
import com.arduia.expense.feature.plan.ui.detail.FundRowUi
import com.arduia.expense.feature.plan.ui.detail.PlanCategoriesUi
import com.arduia.expense.feature.plan.ui.detail.PlanCategoryUi
import com.arduia.expense.feature.plan.ui.detail.PlanDayUi
import com.arduia.expense.feature.plan.ui.detail.PlanDaysUi
import com.arduia.expense.feature.plan.ui.detail.PlanDetailScreen
import com.arduia.expense.feature.plan.ui.detail.PlanExpenseUi
import com.arduia.expense.feature.plan.ui.detail.PlanFriendUi
import com.arduia.expense.feature.plan.ui.detail.PlanFundUi
import com.arduia.expense.feature.plan.ui.detail.PlanPageActions
import com.arduia.expense.feature.plan.ui.detail.PlanPageUi
import com.arduia.expense.feature.plan.ui.detail.PlanRateFieldUi
import com.arduia.expense.feature.plan.ui.detail.PlanRateUi
import com.arduia.expense.feature.plan.ui.detail.PlanSummaryUi
import com.arduia.expense.feature.plan.ui.detail.PlanTileUi
import com.arduia.expense.feature.plan.ui.detail.RateSheetContent
import com.arduia.expense.feature.plan.ui.events.EventItemUi
import com.arduia.expense.feature.plan.ui.events.EventItemsUi
import com.arduia.expense.feature.plan.ui.links.PartOfCard
import com.arduia.expense.feature.plan.ui.links.PartOfFundUi
import com.arduia.expense.feature.plan.ui.links.PartOfUi
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.feature.plan.ui.preview.previewEventList
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.EventBudgetTone
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInfoPillTone
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// REQ-PLN-5 — every settled state of a plan page and of the screens that link to and from it.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class PlanPageScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
            }
        }
        rule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Page(page: PlanPageUi?) = PlanDetailScreen(state = page, actions = PlanPageActions())

    @Composable
    private fun Sheet(content: @Composable () -> Unit) {
        Box(Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) { content() }
    }

    @Test
    fun event_active() = capture { Page(eventActive) }

    @Test
    fun event_active_dark() = capture(darkTheme = true) { Page(eventActive) }

    @Test
    fun event_over() = capture { Page(eventOver) }

    @Test
    fun event_over_dark() = capture(darkTheme = true) { Page(eventOver) }

    @Test
    fun event_empty() = capture { Page(eventEmpty) }

    @Test
    fun event_empty_dark() = capture(darkTheme = true) { Page(eventEmpty) }

    @Test
    fun event_closed() = capture { Page(eventClosed) }

    @Test
    fun event_closed_dark() = capture(darkTheme = true) { Page(eventClosed) }

    @Test
    fun detail_loading() = capture { Page(null) }

    @Test
    fun detail_loading_dark() = capture(darkTheme = true) { Page(null) }

    @Test
    fun record_loading() = capture { RecordDetailLoading(onBack = {}) }

    @Test
    fun record_loading_dark() = capture(darkTheme = true) { RecordDetailLoading(onBack = {}) }

    @Test
    fun trip_over_pace() = capture { Page(tripActive) }

    @Test
    fun trip_over_pace_dark() = capture(darkTheme = true) { Page(tripActive) }

    @Test
    fun trip_no_budget() = capture { Page(tripNoBudget) }

    @Test
    fun trip_no_budget_dark() = capture(darkTheme = true) { Page(tripNoBudget) }

    @Test
    fun trip_before() = capture { Page(tripBefore) }

    @Test
    fun trip_before_dark() = capture(darkTheme = true) { Page(tripBefore) }

    @Test
    fun trip_over_budget() = capture { Page(tripOver) }

    @Test
    fun trip_over_budget_dark() = capture(darkTheme = true) { Page(tripOver) }

    @Test
    fun trip_closed() = capture { Page(tripClosed) }

    @Test
    fun trip_closed_dark() = capture(darkTheme = true) { Page(tripClosed) }

    @Test
    fun trip_no_rate() = capture { Page(tripNoRate) }

    @Test
    fun trip_no_rate_dark() = capture(darkTheme = true) { Page(tripNoRate) }

    @Test
    fun group_active() = capture { Page(groupActive) }

    @Test
    fun group_active_dark() = capture(darkTheme = true) { Page(groupActive) }

    @Test
    fun group_fund_short() = capture { Page(groupShort) }

    @Test
    fun group_fund_short_dark() = capture(darkTheme = true) { Page(groupShort) }

    @Test
    fun group_no_fund() = capture { Page(groupNoFund) }

    @Test
    fun group_no_fund_dark() = capture(darkTheme = true) { Page(groupNoFund) }

    @Test
    fun group_closed() = capture { Page(groupClosed) }

    @Test
    fun group_closed_dark() = capture(darkTheme = true) { Page(groupClosed) }

    @Test
    fun fund_history() = capture { History(fundHistory) }

    @Test
    fun fund_history_dark() = capture(darkTheme = true) { History(fundHistory) }

    @Test
    fun fund_history_empty() = capture { History(fundHistoryEmpty) }

    @Test
    fun fund_history_empty_dark() = capture(darkTheme = true) { History(fundHistoryEmpty) }

    @Test
    fun rate_new() = capture { Rate("") }

    @Test
    fun rate_new_dark() = capture(darkTheme = true) { Rate("") }

    @Test
    fun rate_filled() = capture { Rate("35.7") }

    @Test
    fun rate_filled_dark() = capture(darkTheme = true) { Rate("35.7") }

    @Test
    fun actions_active() = capture { Actions(closed = false) }

    @Test
    fun actions_active_dark() = capture(darkTheme = true) { Actions(closed = false) }

    @Test
    fun actions_closed() = capture { Actions(closed = true) }

    @Test
    fun actions_closed_dark() = capture(darkTheme = true) { Actions(closed = true) }

    @Test
    fun setup_new() = capture { Setup(newForm) }

    @Test
    fun setup_new_dark() = capture(darkTheme = true) { Setup(newForm) }

    @Test
    fun setup_edit_dates() = capture { Setup(editForm) }

    @Test
    fun setup_edit_dates_dark() = capture(darkTheme = true) { Setup(editForm) }

    @Test
    fun setup_archived_name() {
        val form = editForm.copy(name = "Wedding", isArchivedName = true, hasDates = false)
        capture { Setup(form) }
    }

    @Test
    fun setup_archived_name_dark() =
        capture(darkTheme = true) {
            Setup(editForm.copy(name = "Wedding", isArchivedName = true, hasDates = false))
        }

    @Test
    fun setup_raise_limit() = capture { Setup(editForm, raise = true) }

    @Test
    fun setup_raise_limit_dark() = capture(darkTheme = true) { Setup(editForm, raise = true) }

    @Test
    fun setup_save_failed() = capture { Setup(editForm.copy(saveFailed = true)) }

    @Test
    fun setup_save_failed_dark() = capture(darkTheme = true) { Setup(editForm.copy(saveFailed = true)) }

    @Test
    fun hub_only_archived() = capture { Hub() }

    @Test
    fun hub_only_archived_dark() = capture(darkTheme = true) { Hub() }

    @Test
    fun part_of_event() = capture { Expense(partOfEvent) }

    @Test
    fun part_of_event_dark() = capture(darkTheme = true) { Expense(partOfEvent) }

    @Test
    fun part_of_group() = capture { Expense(partOfGroup) }

    @Test
    fun part_of_group_dark() = capture(darkTheme = true) { Expense(partOfGroup) }

    @Test
    fun friend_in_plans() = capture { Friend() }

    @Test
    fun friend_in_plans_dark() = capture(darkTheme = true) { Friend() }

    @Test
    fun friend_delete_blocked() = capture { FriendBlocked() }

    @Test
    fun friend_delete_blocked_dark() = capture(darkTheme = true) { FriendBlocked() }

    @Composable
    private fun History(state: FundHistoryUi) =
        FundHistoryScreen(state, readOnly = false, onBack = {}, onExpense = {}, onRemove = {}, onAddMoney = {})

    @Composable
    private fun Rate(raw: String) {
        val field = PlanRateFieldUi("USD", "", 1, 2_000L, "$")
        Sheet { RateSheetContent(PlanRateUi("THB", "฿", listOf(field)), field, raw, {}, {}) }
    }

    @Composable
    private fun Actions(closed: Boolean) =
        Sheet {
            EventActionsSheetContent(
                onEdit = {},
                onClose = {},
                onArchive = {},
                onDelete = {},
                onCancel = {},
                closed = closed,
                onRate = {}.takeUnless { closed },
                rateLine = "1 USD = 35.70 THB",
            )
        }

    @Composable
    private fun Setup(
        form: EventCreateFormState,
        raise: Boolean = false,
    ) = PlanSetupScreen(
        form = form,
        dirty = false,
        onBack = {},
        onNameChange = {},
        onBudgetChange = {},
        onPickDates = {},
        onSave = {},
        focusBudget = raise,
    )

    @Composable
    private fun Hub() =
        EventBudgetListScreen(
            events = emptyList(),
            archived = previewEventList.take(1),
            onCreateEvent = {},
            onEventClick = {},
            selectedTab = HomeNavTab.Budget,
            onTabSelected = {},
            onAddClick = {},
        )

    @Composable
    private fun Expense(partOf: PartOfUi) {
        val group = partOf.kind == PlanKind.Group
        JournalDetailScreen(
            state =
                previewJournalDetail.copy(
                    amountLabel = if (group) "$150" else "$850",
                    dateTimeLabel = if (group) "Sun · Jun 7 · 7:40 PM" else "Thu · Jun 4 · 2:15 PM",
                    note = if (group) "Seafood dinner" else "Catering",
                ),
            // The item owns the note of an expense that pays for it.
            actions = JournalDetailActions(onEditNote = if (partOf.paysForItem) null else ({})),
            partOfSlot = { PartOfCard(partOf, {}, {}) },
        )
    }

    @Composable
    private fun Friend() =
        PersonDetailScreen(
            detail = previewPersonDetail,
            onSettleUp = {},
            onBack = {},
            onEdit = {},
            onInfo = {},
            plans = listOf(PersonPlanUi("g", "Penang weekend", ProIconGlyph.People, "Put $100 into the shared fund")),
        )

    @Composable
    private fun FriendBlocked() =
        FriendEditScreen(
            form =
                FriendFormUi(
                    name = "Su",
                    canSave = true,
                    deleteBlockedTitle = "Su is in 1 plan",
                    deleteBlockedText =
                        "Penang weekend. Su’s info stays while the plan has it. " +
                            "Take Su out of the plan first if you want to delete the info.",
                ),
            actions = FriendFormActions.None,
            onBack = {},
        )
}

private fun paid(
    id: String,
    title: String,
    cost: String,
    paid: String,
) = EventItemUi(id, title, cost, bought = true, paidLabel = paid, recordId = "r$id", hasRecordedExpense = true)

private fun expense(
    id: String,
    title: String,
    category: String,
    meta: String,
    amount: String,
    pill: String? = null,
    tone: ProInfoPillTone = ProInfoPillTone.Info,
    second: String? = null,
) = PlanExpenseUi(id, title, category, pill, tone, meta, amount, second)

private val eventActive =
    PlanPageUi(
        id = "e",
        title = "John’s wedding",
        kind = PlanKind.Event,
        closed = false,
        meta = "Event · Jun 4 – Jun 6",
        summary =
            PlanSummaryUi.Ring(
                "Left to spend",
                "$360",
                82,
                EventBudgetTone.OnTrack,
                "$1,640 spent of $2,000",
                "2 of 3 must-haves bought · $150 still to buy",
            ),
        items =
            EventItemsUi(
                mustHave =
                    listOf(
                        paid("1", "Venue", "$800", "$790"),
                        paid("2", "Catering", "$850", "$850"),
                        EventItemUi("3", "Cake", "$150"),
                    ),
                niceToHave = listOf(EventItemUi("4", "Flowers", "$200", mustHave = false)),
                mustPlannedLabel = "$1,790 planned",
                nicePlannedLabel = "$200 planned",
            ),
        expenses =
            listOf(
                expense("1", "Catering", "food", "Jun 4", "$850", "For Catering"),
                expense("2", "Venue deposit", "home", "May 20", "$790", "For Venue"),
            ),
    )

private val dinnerItems =
    EventItemsUi(mustHave = listOf(paid("1", "Dinner", "$200", "$265")), mustPlannedLabel = "$265 planned")

private val partyExpenses =
    listOf(
        expense("1", "Dinner", "food", "Apr 28", "$265", "For Dinner"),
        expense("2", "Cake", "food", "Food · Apr 28", "$90"),
        expense("3", "Decorations", "shopping", "Shopping · Apr 27", "$45"),
        expense("4", "Balloons", "shopping", "Shopping · Apr 27", "$45"),
    )

private val eventOver =
    PlanPageUi(
        id = "e2",
        title = "Housewarming",
        kind = PlanKind.Event,
        closed = false,
        meta = "Event · No dates",
        summary =
            PlanSummaryUi.Ring(
                "Over by",
                "$45",
                112,
                EventBudgetTone.SignificantlyOver,
                "$445 spent of $400",
                "New expenses add to the overspend.",
                "Raise limit",
            ),
        items = dinnerItems,
        expenses = partyExpenses,
    )

private val eventEmpty =
    eventActive.copy(
        summary = PlanSummaryUi.Ring("Left to spend", "$2,000", 0, EventBudgetTone.OnTrack, "$0 spent of $2,000"),
        items = EventItemsUi(),
        expenses = emptyList(),
    )

private fun final(
    result: String,
    spent: String,
    count: String,
    biggest: String,
    daily: String,
) = PlanSummaryUi.Final(
    result,
    false,
    spent,
    listOf(PlanTileUi("Expenses", count), PlanTileUi("Biggest", biggest), PlanTileUi("A day", daily)),
)

private val eventClosed =
    eventOver.copy(
        title = "Birthday party",
        closed = true,
        meta = "Event · Apr 27 – Apr 28",
        summary = final("$20 under", "$380 spent of $400", "4", "$220", "$190"),
    )

private val tripDays =
    PlanDaysUi(
        "Daily budget $133",
        listOf(
            PlanDayUi("Today, May 14", "3 expenses", "$230", 0.74f, true),
            PlanDayUi("May 13", "2 expenses", "$180", 0.58f, true),
            PlanDayUi("May 12", "3 expenses", "$310", 1f, true),
        ),
        before = "$40",
    )

private val tripExpenses =
    listOf(
        expense("1", "Dinner by the beach", "food", "Food · May 14", "฿1,000", second = "$28"),
        expense("2", "Scooter rental", "transport", "Transport · May 14", "$45"),
        expense("3", "Night market", "shopping", "Shopping · May 13", "$18"),
        expense("4", "Breakfast", "food", "Food · May 14", "$12"),
    )

private val tripActive =
    PlanPageUi(
        id = "t",
        title = "Bali trip",
        kind = PlanKind.Trip,
        closed = false,
        meta = "Trip · day 3 of 15",
        summary =
            PlanSummaryUi.Pace(
                "You can spend",
                "$95",
                "a day for 13 days",
                "Over pace by $107 a day",
                true,
                0.38f,
                "$760 spent of $2,000",
                "$1,240 left",
            ),
        days = tripDays,
        categories =
            PlanCategoriesUi(
                true,
                listOf(PlanCategoryUi("Stay", "$360 of $900", 0.4f), PlanCategoryUi("Food", "$210 of $300", 0.7f)),
                "$190",
            ),
        expenses = tripExpenses,
    )

private val tripNoBudget =
    tripActive.copy(
        summary = PlanSummaryUi.Plain("Spent in 3 days", "$760", "$240 a day on average", canSetBudget = true),
        days = tripDays.copy(dailyBudget = null, rows = tripDays.rows.map { it.copy(over = false) }),
        categories =
            PlanCategoriesUi(
                false,
                listOf(
                    PlanCategoryUi("Stay", "$360", 1f),
                    PlanCategoryUi("Food", "$210", 0.58f),
                    PlanCategoryUi("Transport", "$145", 0.4f),
                    PlanCategoryUi("Shopping", "$45", 0.13f),
                ),
            ),
    )

private val tripBefore =
    tripActive.copy(
        meta = "Trip · starts in 9 days",
        summary =
            PlanSummaryUi.Pace(
                "You will have",
                "$131",
                "a day for 15 days",
                "Starts on May 12",
                false,
                0.02f,
                "$40 spent of $2,000",
                "$1,960 left",
            ),
        days = PlanDaysUi("Daily budget $133", before = "$40"),
        categories =
            PlanCategoriesUi(
                true,
                listOf(PlanCategoryUi("Stay", "$0 of $900", 0f), PlanCategoryUi("Food", "$0 of $300", 0f)),
                "$40",
            ),
        expenses = listOf(expense("1", "Airport transfer", "travel", "Transport · May 3", "$40")),
    )

private val tripOver =
    tripActive.copy(
        meta = "Trip · day 12 of 15",
        summary =
            PlanSummaryUi.Ring(
                "Over by",
                "$120",
                106,
                EventBudgetTone.OverBudget,
                "$2,120 spent of $2,000",
                "New expenses add to the overspend.",
                "Raise budget",
            ),
        days =
            PlanDaysUi(
                "Daily budget $133",
                listOf(
                    PlanDayUi("Today, May 23", "2 expenses", "$190", 0.61f, true),
                    PlanDayUi("May 22", "1 expense", "$90", 0.29f, false),
                    PlanDayUi("May 21", "4 expenses", "$310", 1f, true),
                    PlanDayUi("May 20", "1 expense", "$60", 0.19f, false),
                ),
            ),
        categories =
            PlanCategoriesUi(
                true,
                listOf(
                    PlanCategoryUi("Stay", "$900 of $900", 1f),
                    PlanCategoryUi("Food", "$640 of $300", 1f, over = true),
                ),
                "$580",
            ),
        expenses = emptyList(),
    )

private val tripClosed =
    tripNoBudget.copy(
        closed = true,
        meta = "Trip · May 12 – May 26",
        summary = final("$85 under", "$1,915 spent of $2,000", "31", "$360", "$125"),
    )

private val tripNoRate =
    PlanPageUi(
        id = "c",
        title = "Chiang Mai",
        kind = PlanKind.Trip,
        closed = false,
        meta = "Trip · Dec 20 – Dec 24",
        summary =
            PlanSummaryUi.Pace(
                "You can spend",
                "฿1,820",
                "a day for 5 days",
                "On pace",
                false,
                0.09f,
                "฿900 spent of ฿10,000",
                "฿9,100 left",
            ),
        notCounted = "1 expense not counted",
        days =
            PlanDaysUi(
                "Daily budget ฿2,000",
                listOf(PlanDayUi("Today, Dec 20", "2 expenses", "฿900", 0.45f, false)),
            ),
        expenses =
            listOf(
                expense("1", "Travel SIM", "shopping", "Not counted", "$20", "No rate", ProInfoPillTone.Warning),
                expense("2", "Khao soi", "food", "Food · Dec 20", "฿180"),
                expense("3", "Train tickets", "transport", "Transport · Dec 20", "฿720"),
            ),
    )

private val groupExpenses =
    listOf(
        expense("1", "Seafood dinner", "food", "Jun 7", "$150", "From the fund"),
        expense("2", "Drinks", "food", "Jun 7", "$30", "Paid by you", ProInfoPillTone.Neutral),
    )

private val fund =
    PlanFundUi("Shared fund, held by you", "$150 left", false, 0.5f, "$300 put in · $150 paid out", false)

private val members =
    listOf(
        PlanFriendUi("me", "You", true, "Holds the fund", "$100"),
        PlanFriendUi("min", "Min", false, "Friend", "$100"),
        PlanFriendUi("su", "Su", false, "Friend", "$100"),
    )

internal val groupActive =
    PlanPageUi(
        id = "g",
        title = "Penang weekend",
        kind = PlanKind.Group,
        closed = false,
        meta = "Group cost · Jun 6 – Jun 8",
        summary =
            PlanSummaryUi.Ring(
                "Left of the group budget",
                "$1,820",
                9,
                EventBudgetTone.OnTrack,
                "$180 spent of $2,000",
            ),
        fund = fund,
        friends = members,
        expenses = groupExpenses,
    )

private val groupShort =
    groupActive.copy(
        summary =
            PlanSummaryUi.Ring(
                "Left of the group budget",
                "$1,650",
                17,
                EventBudgetTone.OnTrack,
                "$350 spent of $2,000",
            ),
        fund =
            fund.copy(
                headline = "Short by $20",
                short = true,
                progress = 1f,
                totals = "$300 put in · $320 paid out",
            ),
    )

private val groupNoFund =
    groupActive.copy(
        summary = PlanSummaryUi.Plain("Spent together", "$180", "No budget set"),
        fund = PlanFundUi("Shared fund", "", false, 0f, "", true),
        friends = members.map { it.copy(subtitle = if (it.isMe) null else "Friend", putIn = null) },
    )

private val groupClosed =
    groupActive.copy(closed = true, summary = final("$1,820 under", "$180 spent of $2,000", "2", "$150", "$60"))

private val fundHistory =
    FundHistoryUi(
        "$150",
        false,
        "$300 put in · $150 paid out",
        false,
        listOf(
            FundRowUi.Paid(expense("9", "Seafood dinner", "food", "Paid from the fund · Jun 7", "-$150")),
            FundRowUi.PutIn("1", "Su", "Jun 5", "$100"),
            FundRowUi.PutIn("2", "Min", "Jun 5", "$100"),
            FundRowUi.PutIn("3", "You", "Jun 5", "$100"),
        ),
    )

private val fundHistoryEmpty = FundHistoryUi("$0", false, "Nothing put in yet", true, emptyList())

private val newForm = EventCreateFormState(canChooseType = false)

private val editForm =
    EventCreateFormState(
        name = "John’s wedding",
        budgetRaw = "1999.50",
        startLabel = "Jun 4",
        endLabel = "Jun 6",
        hasDates = true,
        isEdit = true,
        currencyLocked = true,
    )

private val partOfEvent =
    PartOfUi("e", "John’s wedding", PlanKind.Event, "Pays for Catering · $360 left", 0.82f, paysForItem = true)

private val partOfGroup =
    PartOfUi(
        "g",
        "Penang weekend",
        PlanKind.Group,
        "$1,820 left of the group budget",
        0.09f,
        fund = PartOfFundUi(paid = true, caption = "$150 left in the fund"),
    )
