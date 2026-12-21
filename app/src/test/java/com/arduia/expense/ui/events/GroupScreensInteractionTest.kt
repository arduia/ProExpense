package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.arduia.expense.feature.plan.FriendOption
import com.arduia.expense.feature.plan.ui.EventDetailScreen
import com.arduia.expense.feature.plan.ui.FriendsInlineSection
import com.arduia.expense.feature.plan.ui.PlanCurrencyScreen
import com.arduia.expense.feature.plan.ui.PlanSetupScreen
import com.arduia.expense.feature.plan.ui.SetupFriends
import com.arduia.expense.feature.plan.ui.groupcosts.GroupExpenseSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFriendOption
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFundSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.GroupPersonUi
import com.arduia.expense.feature.plan.ui.groupcosts.previewGroupDetailState
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// REQ-PLN-4 S1, S3, S7, S8, S9 — the plan setup screen, its pickers and the Group cost detail actions.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class GroupScreensInteractionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun systemBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    private fun setup(
        form: EventCreateFormState,
        dirty: Boolean,
        onBack: () -> Unit = {},
        onPickCurrency: () -> Unit = {},
    ) = rule.setContent {
        ProExpenseTheme {
            PlanSetupScreen(
                form = form,
                dirty = dirty,
                onBack = onBack,
                onNameChange = {},
                onBudgetChange = {},
                onPickDates = {},
                onSave = {},
                onPickCurrency = onPickCurrency,
            )
        }
    }

    @Test
    fun leavingWithEntriesAsksFirstOnTheArrowAndOnSystemBack() {
        var left = 0
        setup(EventCreateFormState(name = "Bali", isTrip = true), dirty = true, onBack = { left++ })
        rule.onNodeWithContentDescription("Plans").performClick()
        rule.onNodeWithText("Discard this plan?").assertExists()
        rule.onNodeWithText("Keep editing").performClick()
        rule.onNodeWithText("Discard this plan?").assertDoesNotExist()
        systemBack()
        rule.onNodeWithText("Discard").performClick()
        assertEquals(1, left)
    }

    @Test
    fun anEmptyFormLeavesSilently() {
        var left = 0
        setup(EventCreateFormState(isTrip = true), dirty = false, onBack = { left++ })
        systemBack()
        rule.onNodeWithText("Discard this plan?").assertDoesNotExist()
        assertEquals(1, left)
    }

    @Test
    fun aTripShowsItsCurrencyField() {
        var picked = 0
        setup(
            EventCreateFormState(
                name = "Chiang Mai",
                isTrip = true,
                currencyCode = "THB",
                budgetRaw = "2000",
            ),
            dirty = true,
            onPickCurrency = {
                picked++
            },
        )
        rule.onNodeWithText("Thai Baht").performClick()
        assertEquals(1, picked)
        rule.onAllNodesWithText("THB").fetchSemanticsNodes().let { assertTrue(it.size >= 2) }
    }

    // REQ-PLN-4 S3: events and group costs pick a currency too.
    @Test
    fun eventsAndGroupsShowTheCurrencyFieldToo() {
        var picked = 0
        setup(EventCreateFormState(name = "Party", currencyCode = "EUR"), dirty = true, onPickCurrency = { picked++ })
        rule.onNodeWithText("CURRENCY").assertExists()
        rule.onNodeWithText("Euro").performClick()
        assertEquals(1, picked)
    }

    // REQ-PLN-4 S3 / PC9: once an expense is linked the currency stays and the field explains why.
    @Test
    fun aLinkedPlansCurrencyIsLockedWithAReason() {
        var picked = 0
        val group =
            EventCreateFormState(
                name = "Bangkok",
                isGroup = true,
                isEdit = true,
                currencyCode = "THB",
                currencyLocked = true,
            )
        setup(group, dirty = false, onPickCurrency = { picked++ })
        rule.onNodeWithText("Stays as it is once an expense is linked").performClick()
        assertEquals(0, picked)
    }

    @Test
    fun aGroupNeedsAFriendBeforeItCanBeCreated() {
        setup(EventCreateFormState(name = "Penang", isGroup = true), dirty = true)
        rule.onNodeWithText("Create group cost").assertIsNotEnabled()
        rule.onNodeWithText("Search 0 friends").assertExists()
    }

    @Test
    fun currencySearchFiltersAndUseReportsTheChoice() {
        var used: String? = null
        rule.setContent {
            ProExpenseTheme { PlanCurrencyScreen("USD", listOf("USD"), "New trip", onUse = { used = it }, onBack = {}) }
        }
        rule.onNodeWithText("Search currencies").performTextInput("baht")
        rule.onNodeWithText("Thai Baht").performClick()
        rule.onNodeWithText("Use THB").performClick()
        assertEquals("THB", used)
    }

    @Composable
    private fun FriendsHost(
        friends: List<FriendOption>?,
        start: List<FriendOption> = emptyList(),
        onNewFriend: (String, (FriendOption) -> Unit) -> Unit = { _, _ -> },
        onChosen: (List<FriendOption>) -> Unit = {},
    ) {
        var chosen by remember { mutableStateOf(start) }
        ProExpenseTheme {
            FriendsInlineSection(
                friends = friends,
                chosen = chosen,
                youLabel = "You",
                onChange = {
                    chosen = it
                    onChosen(it)
                },
                onNewFriend = onNewFriend,
            )
        }
    }

    @Test
    fun friendsAreChosenOnTheSetupScreenItself() {
        val group = EventCreateFormState(name = "Penang", budgetRaw = "100", isGroup = true, canChooseType = true)
        rule.setContent {
            ProExpenseTheme {
                PlanSetupScreen(
                    form = group,
                    dirty = false,
                    onBack = {},
                    onNameChange = {},
                    onBudgetChange = {},
                    onPickDates = {},
                    onSave = {},
                    friends = SetupFriends(options = listOf(FriendOption("a", "Aye"), FriendOption("m", "Min"))),
                )
            }
        }
        rule.onNodeWithText("Search 2 friends").assertExists()
        rule.onNodeWithText("Aye").assertExists()
        rule.onNodeWithText("Choose friends").assertDoesNotExist()
    }

    @Test
    fun friendSearchKeepsEarlierChoices() {
        val friends = listOf(FriendOption("a", "Aye"), FriendOption("m", "Min"), FriendOption("s", "Su"))
        var chosen: List<FriendOption> = emptyList()
        rule.setContent { FriendsHost(friends, start = listOf(friends[0]), onChosen = { chosen = it }) }
        rule.onNodeWithText("Search 3 friends").performTextInput("min")
        rule.onAllNodesWithText("Min").onFirst().performClick()
        assertEquals(listOf("a", "m"), chosen.map { it.key })
        rule.onNodeWithText("Aye").assertExists()
    }

    @Test
    fun tappingAChosenChipTakesThatFriendOut() {
        val friends = listOf(FriendOption("a", "Aye"), FriendOption("m", "Min"))
        var chosen: List<FriendOption> = friends
        rule.setContent { FriendsHost(friends, start = friends, onChosen = { chosen = it }) }
        rule.onNodeWithText("Aye").performClick()
        assertEquals(listOf("m"), chosen.map { it.key })
    }

    @Test
    fun newFriendFromTheSearchIsSavedAndChosen() {
        var savedName: String? = null
        var chosen: List<FriendOption> = emptyList()
        rule.setContent {
            FriendsHost(
                friends = emptyList(),
                onNewFriend = { name, onSaved ->
                    savedName = name
                    onSaved(FriendOption("new", name))
                },
                onChosen = { chosen = it },
            )
        }
        rule.onNodeWithText("Search 0 friends").performTextInput("Kyaw")
        rule.onNodeWithText("New friend “Kyaw”").performClick()
        assertEquals("Kyaw", savedName)
        assertEquals(listOf("new"), chosen.map { it.key })
    }

    private fun setupWithFriends(
        onNewFriend: (String, (FriendOption) -> Unit) -> Unit,
        onChosen: (List<GroupFriendOption>) -> Unit,
    ) = rule.setContent {
        val start = EventCreateFormState(name = "Penang", budgetRaw = "100", isGroup = true, canChooseType = true)
        var form by remember { mutableStateOf(start) }
        ProExpenseTheme {
            PlanSetupScreen(
                form = form,
                dirty = true,
                onBack = {},
                onNameChange = {},
                onBudgetChange = {},
                onPickDates = {},
                onSave = {},
                onFriendsChange = {
                    form = form.copy(friends = it)
                    onChosen(it)
                },
                friends = SetupFriends(options = listOf(FriendOption("m", "Min")), onNewFriend = onNewFriend),
            )
        }
    }

    // REQ-PLN-4 S6: New friend asks for the name in a sheet, then saves and chooses that friend.
    @Test
    fun newFriendOpensANameSheetThatSavesAndChooses() {
        var savedName: String? = null
        var chosen: List<GroupFriendOption> = emptyList()
        setupWithFriends(
            onNewFriend = { name, onSaved ->
                savedName = name
                onSaved(FriendOption("new", name))
            },
            onChosen = { chosen = it },
        )
        rule.onNodeWithText("New friend").performScrollTo().performClick()
        rule.onNodeWithText("Friend’s name").assertExists()
        rule.onNodeWithText("Add friend").assertIsNotEnabled()
        rule.onNodeWithText("Friend’s name").performTextInput("Kyaw")
        rule.onNodeWithText("Add friend").performClick()
        assertEquals("Kyaw", savedName)
        assertEquals(listOf("new"), chosen.map { it.key })
        rule.onNodeWithText("Add friend").assertDoesNotExist()
    }

    // REQ-PLN-4 S6: the search text is the starting name.
    @Test
    fun theSearchTextStartsTheNewFriendName() {
        var savedName: String? = null
        setupWithFriends(onNewFriend = { name, _ -> savedName = name }, onChosen = {})
        rule.onNodeWithText("Search 1 friend").performScrollTo().performTextInput("Kyaw")
        rule.onNodeWithText("New friend “Kyaw”").performScrollTo().performClick()
        rule.onNodeWithText("Add friend").performClick()
        assertEquals("Kyaw", savedName)
    }

    // REQ-PLN-4 S6: a name already in People picks that friend; no duplicate is saved.
    @Test
    fun aNameAlreadyInPeopleChoosesThatFriend() {
        var saves = 0
        var chosen: List<GroupFriendOption> = emptyList()
        setupWithFriends(onNewFriend = { _, _ -> saves++ }, onChosen = { chosen = it })
        rule.onNodeWithText("New friend").performScrollTo().performClick()
        rule.onNodeWithText("Friend’s name").performTextInput("min")
        rule.onNodeWithText("Min is already in People").assertExists()
        rule.onNodeWithText("Choose Min").performClick()
        assertEquals(0, saves)
        assertEquals(listOf("m"), chosen.map { it.key })
    }

    // REQ-PLN-4 S6: the keyboard's Done key adds the friend, so the keyboard never hides the next step.
    @Test
    fun theKeyboardDoneKeyAddsTheFriend() {
        var savedName: String? = null
        setupWithFriends(onNewFriend = { name, _ -> savedName = name }, onChosen = {})
        rule.onNodeWithText("New friend").performScrollTo().performClick()
        rule.onNodeWithText("Friend’s name").performTextInput("Kyaw")
        rule.onNodeWithText("Kyaw").performImeAction()
        assertEquals("Kyaw", savedName)
    }

    // REQ-PLN-4 S1: Done on the plan name hides the keyboard (focus leaves the field) and saves nothing.
    @Test
    fun theKeyboardDoneKeyOnTheNameHidesTheKeyboard() {
        var saved = 0
        rule.setContent {
            ProExpenseTheme {
                PlanSetupScreen(
                    form = EventCreateFormState(name = "Bali", isTrip = true),
                    dirty = true,
                    onBack = {},
                    onNameChange = {},
                    onBudgetChange = {},
                    onPickDates = {},
                    onSave = { saved++ },
                )
            }
        }
        rule.onNodeWithText("Bali").performClick().assertIsFocused()
        rule.onNodeWithText("Bali").performImeAction()
        rule.onNodeWithText("Bali").assertIsNotFocused()
        assertEquals(0, saved)
    }

    // REQ-PLN-4 S6 / S1: back closes the sheet only; the setup screen stays and nothing is saved.
    @Test
    fun backClosesTheNewFriendSheetOnly() {
        var saves = 0
        setupWithFriends(onNewFriend = { _, _ -> saves++ }, onChosen = {})
        rule.onNodeWithText("New friend").performScrollTo().performClick()
        rule.onNodeWithText("Add friend").assertExists()
        systemBack()
        rule.waitForIdle()
        rule.onNodeWithText("Add friend").assertDoesNotExist()
        rule.onNodeWithText("Discard this plan?").assertDoesNotExist()
        assertEquals(0, saves)
    }

    @Test
    fun searchingAnExistingNameOffersThatFriendNotADuplicate() {
        rule.setContent { FriendsHost(listOf(FriendOption("k1", "Min"))) }
        rule.onNodeWithText("Search 1 friend").performTextInput("min")
        rule.onNodeWithText("Min").assertExists()
        rule.onNodeWithText("New friend “min”").assertDoesNotExist()
    }

    @Test
    fun aLongPeopleListShowsAShortListAndCountsTheRest() {
        val friends = (1..124).map { FriendOption("k$it", "Friend $it") }
        rule.setContent { FriendsHost(friends) }
        rule.onNodeWithText("119 more · keep typing to find them").assertExists()
        rule.onNodeWithText("Search 124 friends").performTextInput("friend 12")
        rule.onNodeWithText("1 more · keep typing to find them").assertExists()
    }

    @Test
    fun theTenthFriendIsRefusedWithAReason() {
        val friends = (1..10).map { FriendOption("k$it", "Friend $it") }
        var chosen: List<FriendOption> = friends.take(9)
        rule.setContent { FriendsHost(friends, start = friends.take(9), onChosen = { chosen = it }) }
        rule.onNodeWithText("A group can have up to 10 people, you included.").assertExists()
        rule.onNodeWithText("Friend 10").performClick()
        assertEquals(9, chosen.size)
    }

    @Test
    fun groupDetailOffersAddExpenseAndAddToFundAndOpensRowsForTheFundMark() {
        var expense = 0
        var fund = 0
        var tapped: String? = null
        rule.setContent {
            ProExpenseTheme {
                EventDetailScreen(
                    state = previewGroupDetailState,
                    onBack = {},
                    onMore = {},
                    onAddTagged = { expense++ },
                    onExpenseClick = { tapped = it },
                    onAddFund = { fund++ },
                )
            }
        }
        rule.onNodeWithText("Add Expense").performClick()
        rule.onNodeWithText("Add to fund").performClick()
        rule.onNodeWithText("Food · From the fund").assertExists()
        rule.onNodeWithText("Who owes whom").assertDoesNotExist()
        assertEquals(1, expense)
        assertEquals(1, fund)
        assertEquals(null, tapped)
    }

    @Test
    fun closedGroupOffersNoWriteActions() {
        rule.setContent {
            ProExpenseTheme {
                EventDetailScreen(
                    state = previewGroupDetailState.copy(readOnly = true, isClosed = true, showAddExpense = false),
                    onBack = {},
                    onMore = {},
                    onAddTagged = {},
                    onExpenseClick = {},
                )
            }
        }
        rule.onNodeWithText("Add Expense").assertDoesNotExist()
        rule.onNodeWithText("Add to fund").assertDoesNotExist()
    }

    @Test
    fun theFundMarkSwitchReportsTheNewValue() {
        var paid by mutableStateOf(true)
        rule.setContent {
            ProExpenseTheme {
                GroupExpenseSheetContent(
                    paidFromFund = paid,
                    canMark = true,
                    onPaidFromFundChange = { paid = it },
                    onOpenExpense = {},
                )
            }
        }
        rule.onNodeWithText("Paid from the fund").performClick()
        assertEquals(false, paid)
    }

    @Test
    fun addToFundNeedsAnAmount() {
        var saved = 0
        rule.setContent {
            ProExpenseTheme {
                GroupFundSheetContent(listOf(GroupPersonUi("min", "Min")), "min", "", {}, {}, { saved++ })
            }
        }
        rule.onNodeWithText("Add to fund").performClick()
        assertEquals(0, saved)
    }
}
