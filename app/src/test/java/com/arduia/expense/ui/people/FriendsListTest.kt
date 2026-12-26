package com.arduia.expense.ui.people

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.feature.loan.ObservePeopleUseCase
import com.arduia.expense.feature.loan.ui.people.FRIENDS_LIST_TAG
import com.arduia.expense.storage.ProExpenseStorage
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.ui.design.shortcutPillTag
import com.arduia.expense.ui.home.money
import com.arduia.expense.ui.home.testLoan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import org.koin.core.module.Module
import org.koin.dsl.module
import java.util.Calendar

/** What one drawn frame of the Friends list shows. */
internal data class FriendsFrame(
    val chosen: String?,
    val texts: List<String>,
)

/** The Friends list on the whole app: seven friends in every situation, and a way to look at each frame of a change. */
abstract class FriendsListTest : WholeAppTest() {
    /** False holds the friends back, so the list has to wait for its data. */
    protected val loaded = MutableStateFlow(true)

    protected val messages =
        listOf(
            "No friends yet",
            "No one owes you right now",
            "You don’t owe anyone right now",
            "Nothing settled yet",
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val slowData: Module =
        module {
            factory {
                ObservePeopleUseCase(
                    splits = get<SharedCostRepository>().observeAllIncludingArchived(),
                    loans = get<LoanRepository>().observeAll(),
                    settlements = get<SettlementRepository>().observeAll(),
                    aliases = get<PersonAliasRepository>().observeAll(),
                    friends =
                        loaded.flatMapLatest { if (it) get<FriendRepository>().observeAll() else emptyFlow() },
                )
            }
        }

    protected fun openHome(seed: suspend ProExpenseStorage.() -> Unit) {
        open(overrides = slowData, seed = seed)
        waitForHome()
    }

    protected suspend fun ProExpenseStorage.sevenFriends() {
        loanRepository.upsert(testLoan("dewi", "Dewi", money(3_000), time = daysAgo(3)))
        loanRepository.upsert(testLoan("aiko", "Aiko", money(4_500), time = daysAgo(2)))
        loanRepository.upsert(testLoan("sam", "Sam", money(1_250), LoanDirection.I_OWE, daysAgo(1)))
        listOf("Tom", "Nilar").forEach {
            loanRepository.upsert(testLoan(it, it, time = daysAgo(4)).copy(isSettled = true))
        }
        listOf("Mira", "Ken").forEach { friendRepository.ensure(it) }
    }

    protected suspend fun ProExpenseStorage.twelveFriends() {
        sevenFriends()
        listOf("Una", "Uma", "Ulla", "Udo", "Ursa").forEach { friendRepository.ensure(it) }
    }

    protected fun daysAgo(days: Int): Calendar = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -days) }

    protected fun tapFriends() {
        rule.onNodeWithTag(shortcutPillTag(HomeShortcut.Friends.name)).performClick()
    }

    protected fun openFriends() {
        tapFriends()
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithTag(FRIENDS_LIST_TAG).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    protected fun chip(label: String): SemanticsNodeInteraction = rule.onNode(hasText(label) and isSelectable())

    protected fun choose(label: String) {
        chip(label).performClick()
        waitForChosen(label)
    }

    protected fun waitForChosen(label: String) {
        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodes(hasText(label) and isSelected()).fetchSemanticsNodes().isNotEmpty()
        }
        rule.waitForIdle()
    }

    protected fun onScreenBack() {
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
    }

    protected fun tap(text: String) {
        rule.onNodeWithText(text).performClick()
        rule.waitForIdle()
    }

    /** The names of the drawn rows, from top to bottom. */
    protected fun names(): List<String> =
        rule
            .onAllNodes(
                hasClickAction() and !isSelectable() and !hasSetTextAction() and
                    hasAnyAncestor(hasTestTag(FRIENDS_LIST_TAG)),
            ).fetchSemanticsNodes()
            .sortedBy { it.positionInRoot.y }
            .mapNotNull { node ->
                node.config
                    .getOrNull(SemanticsProperties.Text)
                    ?.map { it.text }
                    ?.firstOrNull { it.length > 1 }
            }

    protected fun bottomOf(text: String): Float =
        rule
            .onNodeWithText(text)
            .getUnclippedBoundsInRoot()
            .bottom.value

    /** Every frame after [action], so a message that flashes for one frame is seen too. */
    internal fun framesAfter(action: () -> Unit): List<FriendsFrame> {
        rule.mainClock.autoAdvance = false
        action()
        val frames =
            List(FRAMES) {
                rule.mainClock.advanceTimeByFrame()
                frame()
            }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        return frames
    }

    private fun frame(): FriendsFrame {
        val inList = hasAnyAncestor(hasTestTag(FRIENDS_LIST_TAG))
        val chosen = rule.onAllNodes(isSelected() and inList).fetchSemanticsNodes().firstOrNull()
        val texts = rule.onAllNodes(hasText("", substring = true) and inList).fetchSemanticsNodes()
        return FriendsFrame(
            chosen
                ?.config
                ?.getOrNull(SemanticsProperties.Text)
                ?.first()
                ?.text,
            texts.flatMap { node ->
                node.config
                    .getOrNull(SemanticsProperties.Text)
                    .orEmpty()
                    .map { it.text }
            },
        )
    }

    private companion object {
        const val FRAMES = 25
    }
}
