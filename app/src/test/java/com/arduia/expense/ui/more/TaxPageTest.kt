package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-LOG-2 R1–R4 (C1–C3, C14) and the Tax page rows of the state matrix, through More as it is wired. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class TaxPageTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val on = TaxSettings(enabled = true, usualPercent = TaxPercent(800))
    private var tax = FakeTaxSettingsRepository()

    private fun content(categories: TaxCategories): @androidx.compose.runtime.Composable () -> Unit =
        {
            KoinApplication(application = { modules(moreFlowTestModule(tax = tax)) }) {
                ProExpenseTheme {
                    MoreFlow(
                        features = FeatureUiRegistry(),
                        selectedTab = HomeNavTab.More,
                        onTabSelected = { error("must stay on More") },
                        onAddClick = {},
                        onLoanClick = {},
                        onSharedClick = {},
                        pinConfigured = false,
                        initialDisplayName = "Maya",
                        taxCategories = categories,
                    )
                }
            }
        }

    private fun show(
        settings: TaxSettings? = TaxSettings(),
        categories: TaxCategories = sampleTaxCategories,
    ) {
        tax = FakeTaxSettingsRepository(settings)
        rule.setContent(content(categories))
        rule.waitForIdle()
    }

    private fun openPage() {
        rule.onNodeWithText("Tax on expenses").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun tap(vararg texts: String) =
        texts.forEach {
            rule.onNodeWithText(it).performClick()
            rule.waitForIdle()
        }

    private fun toggle() {
        rule.onAllNodes(isToggleable()).onFirst().performClick()
        rule.waitForIdle()
    }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun headerBack() {
        rule.onNodeWithContentDescription("Back").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun assertOnMore() = rule.onNodeWithText("App version").assertExists()

    @Test
    fun turnedOn_savesPercentAndShopping_andMoreShowsIt() {
        show()
        openPage()
        rule.onNodeWithText("Save").assertIsNotEnabled()
        toggle()
        tap("8", "Done", "Save")
        assertEquals(on, tax.stored.value)
        assertOnMore()
        rule.onNodeWithText("8%").assertExists()
    }

    // C3
    @Test
    fun withoutAPercent_saveWaits_andBothBacksLeaveTaxOff() {
        show()
        listOf(::systemBack, ::headerBack).forEach { back ->
            openPage()
            toggle()
            tap("Cancel")
            rule.onNodeWithText("Set percent").assertIsDisplayed()
            rule.onNodeWithText("Save").assertIsNotEnabled()
            back()
            assertOnMore()
        }
        assertEquals(TaxSettings(), tax.stored.value)
    }

    @Test
    fun systemBack_closesThePercentSheetFirst() {
        show()
        openPage()
        toggle()
        rule.onNodeWithText("Done").assertIsNotEnabled()
        systemBack()
        rule.onNodeWithText("Done").assertDoesNotExist()
        rule.onNodeWithText("Set percent").assertIsDisplayed()
    }

    // R4
    @Test
    fun theLastCategory_staysChosen_andAnotherOneCanReplaceIt() {
        show(on)
        openPage()
        tap("Shopping")
        rule.onNodeWithText("At least one category is needed while tax is on.").assertIsDisplayed()
        rule.onNodeWithText("Shopping").assertIsOn()
        rule.onNodeWithText("Save").assertIsNotEnabled()
        tap("Food", "Shopping")
        rule.onNodeWithText("At least one category is needed while tax is on.").assertDoesNotExist()
        rule.onNodeWithText("Shopping").assertIsOff()
        tap("Save")
        assertEquals(setOf("food"), tax.stored.value?.categoryIds)
    }

    // C14
    @Test
    fun whenNoChosenCategoryIsLeft_moreAsksForOne_andSaveWaitsForIt() {
        show(on.copy(categoryIds = setOf("deleted")))
        rule.onNodeWithText("Choose category").assertExists()
        openPage()
        rule.onNodeWithText("At least one category is needed while tax is on.").assertIsDisplayed()
        tap("Pet care")
        rule.onNodeWithText("Save").assertIsEnabled()
        tap("Save")
        assertEquals(setOf("pets"), tax.stored.value?.categoryIds)
    }

    @Test
    fun aFailedSave_keepsThePageAndWhatWasChanged() {
        show(on)
        openPage()
        tax.isFailing = true
        tap("Food")
        rule.onNodeWithText("Save").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Couldn’t save the tax setting. Try again.").assertExists()
        rule.onNodeWithText("Food").assertIsOn()
        assertEquals(on, tax.stored.value)
    }

    private fun countOf(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun <T> framesAfterSave(probe: () -> T): List<T> = framesAfter(rule.onNodeWithText("Save"), probe)

    private fun <T> framesAfter(
        clicked: SemanticsNodeInteraction,
        probe: () -> T,
    ): List<T> {
        rule.mainClock.autoAdvance = false
        clicked.performSemanticsAction(SemanticsActions.OnClick)
        val seen =
            List(FRAMES) {
                rule.mainClock.advanceTimeByFrame()
                probe()
            }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        return seen
    }

    // State matrix: switched on without a percent. Save is never available, with the sheet opening or open.
    @Test
    fun switchedOnWithoutAPercent_saveIsNeverAvailable() {
        show()
        openPage()
        val seen =
            framesAfter(rule.onAllNodes(isToggleable()).onFirst()) {
                rule.onAllNodes(hasText("Save") and isEnabled()).fetchSemanticsNodes().size to countOf("Done")
            }
        assertEquals("$seen", setOf(0), seen.map { it.first }.toSet())
        assertEquals(1, seen.last().second)
    }

    // State matrix: saved, then More. The row never reads "Off" while tax is on.
    @Test
    fun onTheWayBackFromSave_moreNeverReadsOff() {
        show()
        openPage()
        toggle()
        tap("8", "Done")
        val seen = framesAfterSave { countOf("App version") to countOf("Off") }
        val settled = countOf("Off")
        val onMore = seen.filter { it.first > 0 }
        assertTrue("$seen", onMore.isNotEmpty() && onMore.all { it.second == settled })
        rule.onNodeWithText("8%").assertExists()
    }

    // State matrix: a failed save. The page and what was changed are there in every frame.
    @Test
    fun whileASaveFails_thePageNeverCloses() {
        show(on)
        openPage()
        tax.isFailing = true
        tap("Food")
        val seen = framesAfterSave { countOf("Record tax") to countOf("App version") }
        assertEquals(setOf(1 to 0), seen.toSet())
        rule.onNodeWithText("Food").assertIsOn()
    }

    @Test
    fun leavingWhileItSaves_stillSaves() {
        show(on)
        openPage()
        val pause = CompletableDeferred<Unit>()
        tax.pause = pause
        tap("Food", "Save")
        systemBack()
        assertOnMore()
        pause.complete(Unit)
        rule.waitForIdle()
        assertEquals(setOf("shopping", "food"), tax.stored.value?.categoryIds)
        assertOnMore()
    }

    // State matrix: never "Off" before the setting is read, neither in More nor on the page.
    @Test
    fun untilTheSettingIsRead_nothingSaysThatTaxIsOff() {
        show(settings = null)
        rule.onNodeWithText("Tax on expenses").performScrollTo()
        val offBefore = rule.onAllNodesWithText("Off").fetchSemanticsNodes().size
        openPage()
        rule.onNode(isToggleable()).assertDoesNotExist()
        rule.onNodeWithText("Save").assertDoesNotExist()
        tax.stored.value = on
        rule.waitForIdle()
        rule.onNodeWithText("Record tax").assertIsDisplayed()
        rule.onNodeWithText("8%").assertIsDisplayed()
        systemBack()
        assertEquals(offBefore, rule.onAllNodesWithText("Off").fetchSemanticsNodes().size)
    }

    @Test
    fun whatIsNotSavedYet_survivesARestart() {
        tax = FakeTaxSettingsRepository(on)
        val restoration = StateRestorationTester(rule)
        restoration.setContent(content(sampleTaxCategories))
        openPage()
        tap("Food")
        restoration.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        rule.onNodeWithText("Food").assertIsOn()
        rule.onNodeWithText("Save").assertIsEnabled()
    }
}

private const val FRAMES = 60
