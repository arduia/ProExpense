package com.arduia.expense.ui.people

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.height
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.feature.loan.FriendFilter
import com.arduia.expense.feature.loan.SharedPrefsFriendFilterStore
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.ui.home.testLoan
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-4 R1, R4, R6, R7, R9-R11, R13, R14 (US-PPL-1 Scenarios 3-8), and every change of its state matrix. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class FriendsFilterTest : FriendsListTest() {
    private val everyone = listOf("Dewi", "Aiko", "Sam", "Nilar", "Tom", "Ken", "Mira")
    private val store by lazy { SharedPrefsFriendFilterStore(context) }

    @Test
    fun c1_c2_c6_eachChipShowsItsFriendsAtOnce_andTheTotalsStay() {
        openHome { sevenFriends() }
        openFriends()
        chip("All").assertIsSelected()
        assertEquals(everyone, names())

        val expected =
            mapOf(
                "Owes you" to listOf("Dewi", "Aiko"),
                "You owe" to listOf("Sam"),
                "Settled" to listOf("Nilar", "Tom"),
                "All" to everyone,
            )
        expected.forEach { (label, friends) ->
            val frames = framesAfter { chip(label).performClick() }
            assertTrue(frames.none { frame -> frame.texts.any { it in messages } })
            frames.filter { it.chosen == label }.also { assertTrue(label, it.isNotEmpty()) }.forEach { frame ->
                assertEquals(label, friends, everyone.filter { it in frame.texts })
            }
            assertEquals(friends, names())
            rule.onNodeWithText("$75").assertIsDisplayed()
        }
    }

    @Test
    fun c11_theKeptFilterReturns_fromAFriend_andOnTheNextVisit() {
        openHome { sevenFriends() }
        listOf(::onScreenBack, ::back).forEach { goBack ->
            openFriends()
            choose("Settled")
            tap("Tom")
            rule.onNodeWithText("All settled").assertIsDisplayed()
            val returning = framesAfter { goBack() }
            assertOnly("Settled", returning)
            chip("Settled").assertIsSelected()
            assertEquals(listOf("Nilar", "Tom"), names())
            goBack()
            waitForHome()
            openFriends()
            chip("Settled").assertIsSelected()
            goBack()
            waitForHome()
        }
        assertEquals(FriendFilter.SETTLED, store.load())
    }

    @Test
    fun c11_c13_withSlowData_onlyTheHeaderShows_thenTheKeptFilter_neverAllFirst() {
        store.save(FriendFilter.SETTLED)
        loaded.value = false
        openHome { sevenFriends() }
        val waiting = framesAfter { tapFriends() }
        assertTrue(waiting.all { it.chosen == null && it.texts.isEmpty() })
        rule.onNodeWithText("Friends").assertIsDisplayed()

        val arriving = framesAfter { loaded.value = true }
        rule.waitUntil(WAIT_MILLIS) { names().isNotEmpty() }
        assertTrue(arriving.all { it.chosen == null || it.chosen == "Settled" })
        assertTrue(arriving.none { frame -> frame.texts.any { it in messages } })
        assertEquals(listOf("Nilar", "Tom"), names())
    }

    @Test
    fun c10_aFilterWithNoMatch_offersAllFriends_whichIsThenKept() {
        openHome { loanRepository.upsert(testLoan("dewi", "Dewi", time = daysAgo(1))) }
        openFriends()
        choose("You owe")
        rule.onNodeWithText("You don’t owe anyone right now").assertIsDisplayed()
        assertEquals(FriendFilter.YOU_OWE, store.load())

        val frames = framesAfter { rule.onNodeWithText("Show all friends").performClick() }
        assertTrue(frames.none { "No friends yet" in it.texts })
        waitForChosen("All")
        assertEquals(listOf("Dewi"), names())
        assertEquals(FriendFilter.ALL, store.load())
    }

    @Test
    fun c8_c14_searchStaysInsideTheFilter_andCanBeWidenedKeepingTheText() {
        openHome { twelveFriends() }
        openFriends()
        choose("Owes you")
        val typing = framesAfter { rule.onNode(hasSetTextAction()).performTextInput("tom") }
        assertTrue(typing.none { frame -> frame.texts.any { it in messages } })
        rule.onNodeWithText("No friend called “tom” here").assertIsDisplayed()
        rule.onNodeWithText("Only friends under “Owes you” are shown.").assertIsDisplayed()

        val widening = framesAfter { rule.onNodeWithText("Search all friends").performClick() }
        assertTrue(widening.none { frame -> frame.texts.any { it in messages } })
        waitForChosen("All")
        rule.onNodeWithText("tom").assertIsDisplayed()
        assertEquals(listOf("Tom"), names())
        assertEquals(FriendFilter.ALL, store.load())
    }

    @Test
    fun clearSearch_keepsTheFilter() {
        openHome { twelveFriends() }
        openFriends()
        choose("Owes you")
        rule.onNode(hasSetTextAction()).performTextInput("tom")
        waitFor("Clear search")
        val clearing = framesAfter { rule.onNodeWithText("Clear search").performClick() }
        assertOnly("Owes you", clearing)
        chip("Owes you").assertIsSelected()
        assertEquals(listOf("Dewi", "Aiko"), names())
    }

    @Test
    fun tenFriendsOrFewer_haveNoSearch() {
        openHome { sevenFriends() }
        openFriends()
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun c9_noFriends_saysSo_withoutFilterOrTotals() {
        openHome { }
        openFriends()
        rule.onNodeWithText("No friends yet").assertIsDisplayed()
        rule.onNodeWithText("Split a bill").assertIsDisplayed()
        rule.onNodeWithText("Record a loan").assertIsDisplayed()
        chip("All").assertDoesNotExist()
        rule.onNodeWithText("OWED TO YOU").assertDoesNotExist()
    }

    @Test
    fun c7_everyoneSettled_hidesTheTotals() {
        openHome { loanRepository.upsert(testLoan("tom", "Tom", time = daysAgo(1)).copy(isSettled = true)) }
        openFriends()
        assertEquals(listOf("Tom"), names())
        rule.onNodeWithText("OWED TO YOU").assertDoesNotExist()
    }

    @Test
    fun settlingOnTheFriendsPage_movesThemOutOfOwesYou() {
        openHome { sevenFriends() }
        openFriends()
        choose("Owes you")
        tap("Dewi")
        tap("Settle up")
        waitFor("Record payment")
        tap("Record payment")
        waitFor("All settled")
        val returning = framesAfter { back() }
        assertOnly("Owes you", returning)
        assertTrue(returning.none { frame -> "Dewi" in frame.texts && "Aiko" in frame.texts })
        chip("Owes you").assertIsSelected()
        assertEquals(listOf("Aiko"), names())
        choose("Settled")
        assertEquals(listOf("Dewi", "Nilar", "Tom"), names())
    }

    @Test
    fun c3_c15_aSettledCurrencyHasNoRow_andItsItemsAreOnTheFriendsPage() {
        val euros = Money(Amount(2_000), CurrencyCode("EUR"))
        openHome {
            loanRepository.upsert(testLoan("usd", "Aiko", time = daysAgo(1)))
            loanRepository.upsert(testLoan("eur", "Aiko", euros, time = daysAgo(2)).copy(isSettled = true))
        }
        openFriends()
        assertEquals(listOf("Aiko"), names())
        tap("Aiko")
        rule.onNodeWithText("EUR 20", substring = true).assertExists()
    }

    /** No other filter and no message shows on the way. */
    private fun assertOnly(
        label: String,
        frames: List<FriendsFrame>,
    ) {
        assertTrue(frames.all { it.chosen == null || it.chosen == label })
        assertTrue(frames.none { frame -> frame.texts.any { it in messages } })
    }

    @Test
    fun chips_shareOneHeight() {
        openHome { sevenFriends() }
        openFriends()
        val heights =
            listOf("All", "Owes you", "You owe", "Settled").map {
                chip(it).getUnclippedBoundsInRoot().height.value
            }
        assertEquals("$heights", heights.min(), heights.max(), 0.5f)
        assertEquals(36f, heights.max(), 0.5f)
    }
}
