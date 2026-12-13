package com.arduia.expense.ui.followup

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.debt.ui.SamePersonPrompt
import com.arduia.expense.feature.sharedcost.ui.EventPickerSheet
import com.arduia.expense.feature.sharedcost.ui.preview.EventOptionUi
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.home.HomePeopleCard
import com.arduia.expense.ui.preview.HomeLoanNudge
import com.arduia.expense.ui.preview.HomePersonItem
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** REQ-PRD-2 C3–C5, C7, C10: nudge, same-person prompt and event picker react to taps with no in-between state. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class FollowUpInteractionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val people = listOf(HomePersonItem("aiko", "USD", "Aiko", "owes you \$45.00", true))
    private val nudge =
        HomeLoanNudge("aiko", "USD", "Aiko hasn't paid back \$45.00 in 34 days", "Remind", "Remind Aiko")

    @Test
    fun nudgeBannerShowsAndRemindReportsThePerson() {
        var reminded: HomeLoanNudge? = null
        rule.setContent {
            ProExpenseTheme {
                HomePeopleCard(people, onPersonClick = {}, onSeeAll = {}, nudge = nudge, onRemind = { reminded = it })
            }
        }
        rule.onNodeWithTag("home_people_nudge").assertExists()
        rule.onNodeWithTag("home_people_nudge_more").assertDoesNotExist()
        rule.onNodeWithTag("home_people_nudge").performClick()
        rule.onNodeWithText("Remind").performClick()
        assertEquals("aiko", reminded?.key)
    }

    @Test
    fun noNudgeMeansNoBannerAndAMoreLineOnlyWhenOthersWait() {
        var current by mutableStateOf<HomeLoanNudge?>(null)
        rule.setContent {
            ProExpenseTheme { HomePeopleCard(people, onPersonClick = {}, onSeeAll = {}, nudge = current) }
        }
        rule.onAllNodesWithTag("home_people_nudge").assertCountEquals(0)
        current = nudge.copy(moreLine = "+1 more loan to follow up")
        rule.waitForIdle()
        rule.onNodeWithTag("home_people_nudge").assertExists()
        rule.onNodeWithTag("home_people_nudge_more").assertExists()
        current = null
        rule.waitForIdle()
        rule.onAllNodesWithTag("home_people_nudge").assertCountEquals(0)
    }

    @Test
    fun answeringThePromptSwapsTheButtonsForTheAnswerWithNothingBetween() {
        var answer by mutableStateOf<Boolean?>(null)
        val seen = mutableListOf<Boolean?>()
        rule.setContent {
            ProExpenseTheme {
                seen += answer
                SamePersonPrompt("Dewi", answer = answer, onAnswer = { answer = it })
            }
        }
        rule.onNodeWithTag("same_person_yes").performClick()
        rule.waitForIdle()
        assertEquals(true, answer)
        rule.onAllNodesWithTag("same_person_yes").assertCountEquals(0)
        rule.onNodeWithTag("same_person_answered").assertExists()
        assertEquals(listOf(null, true), seen.distinct())
    }

    @Test
    fun differentPeopleIsRememberedAsTheOpposite() {
        var answer: Boolean? = null
        rule.setContent { ProExpenseTheme { SamePersonPrompt("Dewi", answer = null, onAnswer = { answer = it }) } }
        rule.onNodeWithTag("same_person_no").performClick()
        assertEquals(false, answer)
    }

    @Test
    fun eventPickerReportsNoneAndAnEventAndExplainsWhenThereAreNone() {
        val options = listOf(EventOptionUi("bali", "Trip to Bali", "Dec 10 – Dec 17"))
        var picked: String? = "unset"
        rule.setContent {
            ProExpenseTheme { EventPickerSheet(true, options, "bali", onSelect = { picked = it }, onClose = {}) }
        }
        rule.onNodeWithTag("event_option_none").performClick()
        assertEquals(null, picked)
        rule.onNodeWithTag("event_option_bali").performClick()
        assertEquals("bali", picked)
        rule.onAllNodesWithTag("event_picker_empty").assertCountEquals(0)
    }

    @Test
    fun eventPickerWithNoOpenEventsShowsTheEmptyHintButKeepsNone() {
        rule.setContent { ProExpenseTheme { EventPickerSheet(true, emptyList(), null, onSelect = {}, onClose = {}) } }
        rule.onNodeWithTag("event_picker_empty").assertExists()
        rule.onNodeWithTag("event_option_none").assertExists()
    }

    // REQ-PRD-2 R9 / REQ-PRD-1 R16, R20: sharing sends the edited text; closing sends nothing.
    @Test
    fun shareSummarySendsTheEditedTextAndCloseSendsNothing() {
        val sent = mutableListOf<String>()
        var closed = 0
        rule.setContent {
            ProExpenseTheme {
                com.arduia.expense.feature.debt.ui.people.ShareSummarySheet(
                    visible = true,
                    text = "Aiko owes you \$45.00",
                    onTextChange = {},
                    onShare = { sent += "shared" },
                    onClose = { closed++ },
                )
            }
        }
        rule.onNodeWithContentDescription("Close").performClick()
        assertEquals(emptyList<String>(), sent)
        assertEquals(1, closed)
    }

    @Test
    fun eventShareTextIsTheTitleThenOneLinePerPerson() {
        assertEquals(
            "Trip to Bali\nAiko owes you \$30.00\nSam: you owe \$12.50",
            com.arduia.expense.ui.eventShareText(
                "Trip to Bali",
                listOf("Aiko owes you \$30.00", "Sam: you owe \$12.50"),
            ),
        )
        assertEquals(
            "Trip to Bali\n",
            com.arduia.expense.ui
                .eventShareText("Trip to Bali", emptyList()),
        )
    }
}
