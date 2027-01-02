package com.arduia.expense.ui.people

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.loan.ui.people.PeopleActions
import com.arduia.expense.feature.loan.ui.people.PeopleScreen
import com.arduia.expense.feature.loan.ui.people.PeopleUiState
import com.arduia.expense.feature.loan.ui.people.previewPeopleAdded
import com.arduia.expense.feature.loan.ui.people.previewPeopleAllSettled
import com.arduia.expense.feature.loan.ui.people.previewPeopleEmpty
import com.arduia.expense.feature.loan.ui.people.previewPeopleFilterEmpty
import com.arduia.expense.feature.loan.ui.people.previewPeopleList
import com.arduia.expense.feature.loan.ui.people.previewPeopleLongest
import com.arduia.expense.feature.loan.ui.people.previewPeopleOwesYou
import com.arduia.expense.feature.loan.ui.people.previewPeopleSearch
import com.arduia.expense.feature.loan.ui.people.previewPeopleSearchEmpty
import com.arduia.expense.feature.loan.ui.people.previewPeopleSearchEmptyInAll
import com.arduia.expense.feature.loan.ui.people.previewPeopleSettled
import com.arduia.expense.feature.loan.ui.people.previewPeopleYouOwe
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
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

/** REQ-PRD-4: every state of the Friends list in its approved design, and on small, wide and large-text screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class FriendsListScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        state: PeopleUiState,
        dark: Boolean = false,
        fontScale: Float = 1f,
        toast: String? = null,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize()) {
                        PeopleScreen(state, PeopleActions())
                        ProToastHost(
                            toast =
                                remember {
                                    val view = ProToastAction("View") {}
                                    toast?.let { ProToastData(ProToastKind.Done, it, action = view) }
                                },
                            onDismiss = {},
                        )
                    }
                }
            }
        }
        if (toast != null) {
            composeTestRule.mainClock.autoAdvance = false
            composeTestRule.mainClock.advanceTimeBy(TOAST_IN_MILLIS)
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun list_all() = capture(previewPeopleList)

    @Test
    fun list_all_dark() = capture(previewPeopleList, dark = true)

    @Test
    fun list_owesYou() = capture(previewPeopleOwesYou)

    @Test
    fun list_owesYou_dark() = capture(previewPeopleOwesYou, dark = true)

    @Test
    fun list_youOwe() = capture(previewPeopleYouOwe)

    @Test
    fun list_youOwe_dark() = capture(previewPeopleYouOwe, dark = true)

    @Test
    fun list_settled() = capture(previewPeopleSettled)

    @Test
    fun list_settled_dark() = capture(previewPeopleSettled, dark = true)

    @Test
    fun list_filterEmpty() = capture(previewPeopleFilterEmpty)

    @Test
    fun list_filterEmpty_dark() = capture(previewPeopleFilterEmpty, dark = true)

    @Test
    fun list_allSettled() = capture(previewPeopleAllSettled)

    @Test
    fun list_allSettled_dark() = capture(previewPeopleAllSettled, dark = true)

    @Test
    fun list_search() = capture(previewPeopleSearch)

    @Test
    fun list_search_dark() = capture(previewPeopleSearch, dark = true)

    @Test
    fun list_searchEmpty() = capture(previewPeopleSearchEmpty)

    @Test
    fun list_searchEmpty_dark() = capture(previewPeopleSearchEmpty, dark = true)

    @Test
    fun list_none() = capture(previewPeopleEmpty)

    @Test
    fun list_none_dark() = capture(previewPeopleEmpty, dark = true)

    @Test
    fun list_loading() = capture(PeopleUiState(isLoading = true))

    @Test
    fun list_loading_dark() = capture(PeopleUiState(isLoading = true), dark = true)

    @Test
    fun list_added() = capture(previewPeopleAdded, toast = ADDED)

    @Test
    fun list_added_dark() = capture(previewPeopleAdded, dark = true, toast = ADDED)

    @Test
    fun list_searchEmpty_all() = capture(previewPeopleSearchEmptyInAll)

    // REQ-PRD-5 R25: two friends called Ken are told apart by picture and day.
    private val twoKens =
        previewPeopleList.copy(
            rows =
                listOf(
                    previewPeopleList.rows[0].copy(
                        name = "Ken",
                        key = "ken",
                        initial = "K",
                        avatarIndex = 3,
                        lateBadge = null,
                        subtitle = "Connected Jan 5 · 1 split",
                    ),
                    previewPeopleList.rows[0].copy(
                        name = "Ken",
                        key = "ken2",
                        initial = "K",
                        avatarIndex = null,
                        lateBadge = null,
                        subtitle = "Connected Jan 9 · 1 loan",
                    ),
                ) + previewPeopleList.rows.drop(1).filter { it.key != "ken" },
        )

    @Test
    fun list_same_name() = capture(twoKens)

    @Test
    fun list_same_name_dark() = capture(twoKens, dark = true)

    @Test
    fun list_same_name_font200() = capture(twoKens, fontScale = 2f)

    @Test
    fun list_question() = capture(previewPeopleList.copy(pendingPair = "dewi" to "dewi a."))

    @Test
    @Config(qualifiers = SMALL)
    fun list_all_compact() = capture(previewPeopleList)

    @Test
    @Config(qualifiers = SMALL)
    fun list_searchEmpty_compact() = capture(previewPeopleSearchEmpty)

    @Test
    @Config(qualifiers = SMALL)
    fun list_none_compact() = capture(previewPeopleEmpty)

    @Test
    @Config(qualifiers = SHORT)
    fun list_all_landscape() = capture(previewPeopleList)

    @Test
    @Config(qualifiers = SHORT)
    fun list_none_landscape() = capture(previewPeopleEmpty)

    @Test
    @Config(qualifiers = "w800dp-h1280dp")
    fun list_all_expanded() = capture(previewPeopleList)

    @Test
    fun list_all_font130() = capture(previewPeopleList, fontScale = 1.3f)

    @Test
    fun list_all_font200() = capture(previewPeopleList, fontScale = 2f)

    @Test
    fun list_filterEmpty_font200() = capture(previewPeopleFilterEmpty, fontScale = 2f)

    @Test
    @Config(qualifiers = "th-$SMALL")
    fun list_searchEmpty_thai() = capture(previewPeopleSearchEmpty)

    @Test
    @Config(qualifiers = "my-$SMALL")
    fun list_searchEmpty_burmese() = capture(previewPeopleSearchEmpty)

    @Test
    @Config(qualifiers = "my-$SMALL")
    fun list_filterEmpty_burmese() = capture(previewPeopleFilterEmpty)

    @Test
    fun list_longest() = capture(previewPeopleLongest)

    private companion object {
        const val SMALL = "w360dp-h640dp"
        const val SHORT = "w844dp-h390dp"
        const val ADDED = "Mira added to your friends"
        const val TOAST_IN_MILLIS = 1_000L
    }
}
