package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.LedgerSource
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-HOME-4 C29, R25: the Debt and Split sheets never say "None" before the loans are read, and report the person
 * tapped.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class MoneySheetTransitionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val now = at(25)

    private fun host() =
        HomeHost(
            HomeLayoutStore(rule.activity),
            mutableStateOf<String?>(null),
            mutableStateOf<LedgerSource?>(null),
        )

    private fun shown(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    @Composable
    private fun Sheet(
        host: HomeHost,
        ledger: PersonLedger?,
        actions: MoneySheetActions = object : MoneySheetActions {},
    ) = HomeMoneySheetHost(host, ledger, CurrencyCode("USD"), now) { actions }

    /** Every frame from the tap until the sheet rests: loading, a list, or "None". */
    private fun framesUntilLoaded(loaded: PersonLedger): List<String> {
        val host = host()
        var ledger by mutableStateOf<PersonLedger?>(null)
        val seen = mutableListOf<String>()

        fun record(frames: Int) =
            repeat(frames) {
                rule.mainClock.advanceTimeByFrame()
                seen +=
                    when {
                        shown("money_sheet_loading") -> "loading"
                        rule.onAllNodesWithText("None").fetchSemanticsNodes().isNotEmpty() -> "none"
                        shown("money_person_dewi_OWED_TO_ME") -> "list"
                        else -> "closed"
                    }
            }
        rule.setContent { ProExpenseTheme { Sheet(host, ledger) } }
        rule.mainClock.autoAdvance = false
        host.moneySheet = LedgerSource.LOAN
        record(FRAMES)
        ledger = loaded
        record(FRAMES)
        return seen.fold(emptyList()) { steps, step -> if (steps.lastOrNull() == step) steps else steps + step }
    }

    @Test
    fun open() {
        val steps = framesUntilLoaded(ledgerOf(testDebt("a", "Dewi")))
        assertEquals(listOf("loading", "list"), steps.filter { it != "closed" })
    }

    @Test
    fun open_withNoLoans_saysNoneOnlyAtTheEnd() {
        assertEquals(listOf("loading", "none"), framesUntilLoaded(ledgerOf()).filter { it != "closed" })
    }

    @Test
    fun rowsSeeAllAndAdd_reportThemselves() {
        val calls = mutableListOf<String>()
        val actions =
            object : MoneySheetActions {
                override fun onSeeAll() {
                    calls += "all"
                }

                override fun onPerson(personKey: String) {
                    calls += personKey
                }

                override fun onAdd() {
                    calls += "add"
                }
            }
        val host = host().apply { moneySheet = LedgerSource.LOAN }
        val names = listOf("Dewi", "Sam", "Aiko", "Budi")
        val people = names.mapIndexed { i, name -> testDebt(name, name, time = at(20 + i)) }
        rule.setContent { ProExpenseTheme { Sheet(host, ledgerOf(*people.toTypedArray()), actions) } }
        rule.waitForIdle()
        rule.onNodeWithText("Budi").assertDoesNotExist()
        rule.onNodeWithText("1 more in See all").assertExists()
        rule.onNodeWithTag("money_person_dewi_OWED_TO_ME").performClick()
        rule.onNodeWithText("See all").performClick()
        rule.onNodeWithTag("money_sheet_add").performClick()
        assertEquals(listOf("dewi", "all", "add"), calls)
    }

    private companion object {
        const val FRAMES = 40
    }
}
