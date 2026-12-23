package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.arduia.expense.feature.plan.ui.PlanSetupScreen
import com.arduia.expense.feature.plan.ui.SetupFriends
import com.arduia.expense.feature.plan.ui.detail.PlanDetailScreen
import com.arduia.expense.feature.plan.ui.detail.PlanPageActions
import com.arduia.expense.feature.plan.ui.detail.PlanPageUi
import com.arduia.expense.feature.plan.ui.detail.previewClosedPage
import com.arduia.expense.feature.plan.ui.detail.previewEventPage
import com.arduia.expense.feature.plan.ui.detail.previewGroupPage
import com.arduia.expense.feature.plan.ui.detail.previewTripPage
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.feature.plan.ui.previewFriendOptions
import com.arduia.expense.feature.plan.ui.previewGroupSetupForm
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// REQ-PLN-6 — a plan's description in setup and on its page. Tall windows show the whole screen, as the mockups do.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
@Category(ScreenshotTests::class)
class PlanDescriptionScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        tap: String? = null,
        scrollTo: String? = null,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
            }
        }
        tap?.let { rule.onNodeWithText(it).performScrollTo().performClick() }
        when (scrollTo) {
            null -> Unit
            FIELD_LABEL -> {
                val fields = rule.onAllNodes(hasSetTextAction())
                fields[fields.fetchSemanticsNodes().lastIndex].performScrollTo()
            }
            else -> rule.onNodeWithText(scrollTo).performScrollTo()
        }
        rule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Page(page: PlanPageUi) = PlanDetailScreen(state = page, actions = PlanPageActions())

    @Composable
    private fun Setup(form: EventCreateFormState) =
        PlanSetupScreen(
            form = form,
            dirty = false,
            onBack = {},
            onNameChange = {},
            onBudgetChange = {},
            onPickDates = {},
            onSave = {},
            friends = SetupFriends(options = previewFriendOptions.filter { it.name in setOf("Aye", "Min", "Su") }),
        )

    private val event =
        EventCreateFormState(
            name = "John’s wedding",
            budgetRaw = "2000",
            startLabel = "Jun 4",
            endLabel = "Jun 6",
            hasDates = true,
        )
    private val edited = event.copy(isEdit = true, description = LONG)
    private val trip =
        event.copy(
            name = "Bali",
            isTrip = true,
            startLabel = "May 20",
            endLabel = "Jun 3",
            description = TRIP,
        )
    private val group = previewGroupSetupForm.copy(canChooseType = false, hasDates = true, description = GROUP)
    private val eventPage = previewEventPage.copy(about = SHORT)
    private val longPage = previewEventPage.copy(about = LONG)

    @Test
    @Config(qualifiers = "w427dp-h1010dp")
    fun setup_desc_empty() = capture { Setup(event) }

    @Test
    @Config(qualifiers = "w427dp-h1010dp")
    fun setup_desc_empty_dark() = capture(darkTheme = true) { Setup(event) }

    @Test
    @Config(qualifiers = "w427dp-h1010dp")
    fun setup_desc() = capture { Setup(event.copy(description = SHORT)) }

    @Test
    @Config(qualifiers = "w427dp-h1010dp")
    fun setup_desc_dark() = capture(darkTheme = true) { Setup(event.copy(description = SHORT)) }

    @Test
    @Config(qualifiers = "w427dp-h1100dp")
    fun setup_desc_limit() = capture { Setup(edited) }

    @Test
    @Config(qualifiers = "w427dp-h1100dp")
    fun setup_desc_limit_dark() = capture(darkTheme = true) { Setup(edited) }

    @Test
    @Config(qualifiers = "w427dp-h860dp")
    fun setup_desc_trip() = capture { Setup(trip) }

    @Test
    @Config(qualifiers = "w427dp-h860dp")
    fun setup_desc_trip_dark() = capture(darkTheme = true) { Setup(trip) }

    @Test
    @Config(qualifiers = "w427dp-h1370dp")
    fun setup_desc_group() = capture { Setup(group) }

    @Test
    @Config(qualifiers = "w427dp-h1370dp")
    fun setup_desc_group_dark() = capture(darkTheme = true) { Setup(group) }

    @Test
    @Config(qualifiers = "w427dp-h1310dp")
    fun event_about() = capture { Page(eventPage) }

    @Test
    @Config(qualifiers = "w427dp-h1310dp")
    fun event_about_dark() = capture(darkTheme = true) { Page(eventPage) }

    @Test
    @Config(qualifiers = "w427dp-h1350dp")
    fun event_about_long() = capture { Page(longPage) }

    @Test
    @Config(qualifiers = "w427dp-h1350dp")
    fun event_about_long_dark() = capture(darkTheme = true) { Page(longPage) }

    @Test
    @Config(qualifiers = "w427dp-h1580dp")
    fun event_about_expanded() = capture(tap = "Show more") { Page(longPage) }

    @Test
    @Config(qualifiers = "w427dp-h1580dp")
    fun event_about_expanded_dark() = capture(darkTheme = true, tap = "Show more") { Page(longPage) }

    @Test
    @Config(qualifiers = "w427dp-h1190dp")
    fun event_about_closed() = capture { Page(previewClosedPage.copy(about = SHORT)) }

    @Test
    @Config(qualifiers = "w427dp-h1190dp")
    fun event_about_closed_dark() = capture(darkTheme = true) { Page(previewClosedPage.copy(about = SHORT)) }

    @Test
    @Config(qualifiers = "w427dp-h1480dp")
    fun trip_about() = capture { Page(previewTripPage.copy(about = TRIP, notCounted = null)) }

    @Test
    @Config(qualifiers = "w427dp-h1480dp")
    fun trip_about_dark() = capture(darkTheme = true) { Page(previewTripPage.copy(about = TRIP, notCounted = null)) }

    @Test
    @Config(qualifiers = "w427dp-h1280dp")
    fun group_about() = capture { Page(previewGroupPage.copy(about = GROUP)) }

    @Test
    @Config(qualifiers = "w427dp-h1280dp")
    fun group_about_dark() = capture(darkTheme = true) { Page(previewGroupPage.copy(about = GROUP)) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun setup_desc_compact() = capture(scrollTo = "Description (optional)") { Setup(event.copy(description = SHORT)) }

    @Test
    @Config(qualifiers = "w800dp-h1280dp")
    fun setup_desc_expanded() = capture { Setup(event.copy(description = SHORT)) }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun setup_desc_landscape() = capture(scrollTo = "Description (optional)") { Setup(event.copy(description = SHORT)) }

    @Test
    @Config(qualifiers = "w427dp-h1200dp", fontScale = 1.3f)
    fun setup_desc_font130() = capture { Setup(event.copy(description = SHORT)) }

    @Test
    @Config(qualifiers = "w427dp-h1750dp", fontScale = 2.0f)
    fun setup_desc_font200() = capture { Setup(event.copy(description = SHORT)) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun event_about_compact() = capture(scrollTo = "Show more") { Page(longPage) }

    @Test
    @Config(qualifiers = "w800dp-h1330dp")
    fun event_about_expanded_width() = capture { Page(longPage) }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun event_about_landscape() = capture(scrollTo = "Show more") { Page(longPage) }

    @Test
    @Config(qualifiers = "w427dp-h1600dp", fontScale = 1.3f)
    fun event_about_font130() = capture { Page(longPage) }

    @Test
    @Config(qualifiers = "w427dp-h2400dp", fontScale = 2.0f)
    fun event_about_font200() = capture { Page(longPage) }

    @Test
    @Config(qualifiers = "w427dp-h1350dp")
    fun event_about_longword() = capture { Page(eventPage.copy(about = LONG_WORD)) }
}

private const val FIELD_LABEL = "Description (optional)"

private const val SHORT =
    "Riverside Hall, 12 Lake Road. Ceremony at 3 pm, dinner at 6 pm. Booking ref 4471, ask " +
        "for Nina. Parking is behind the hall, gate code 20B."

private const val LONG =
    "Riverside Hall, 12 Lake Road.\nCeremony at 3 pm, dinner at 6 pm, music until midnight.\n" +
        "Booking ref 4471, ask for Nina.\nParking is behind the hall, gate code 20B. The hall " +
        "opens at 10 am for decorations and must be empty by 1 am.\nFlowers arrive at 11 from " +
        "Rose & Co, already paid. The cake needs a cold room, the kitchen is on the left after " +
        "the stairs.\nBring the guest list, the speaker cable and the small table lamps. Two " +
        "guests need a ramp, use the side door on the garden side. Taxi: ask the desk."

private const val TRIP =
    "Villa Senja, Jalan Raya Ubud 9.\nCheck-in after 2 pm, code 5512.\nDriver: Wayan, meets " +
        "us at arrivals."

private const val GROUP = "Beach house, 27 Lorong Batu. Su has the keys.\nFerry back on Sunday at 4 pm."

private const val LONG_WORD =
    "https://maps.example/riverside-hall/entrance-north/parking-lev" +
        "el-2/gate-20B-after-the-second-roundabout-on-the-left\n" +
        "รายละเอียดงานแต่ง ห้องจัดเลี้ยงริมแม่น้ำ\n" +
        "မင်္ဂလာဆောင် ခန်းမ\nGate 20B\nAsk for Nina"
