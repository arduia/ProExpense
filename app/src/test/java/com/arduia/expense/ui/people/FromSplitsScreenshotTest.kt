package com.arduia.expense.ui.people

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.loan.ui.people.FriendFormActions
import com.arduia.expense.feature.loan.ui.people.FromSplitBillUi
import com.arduia.expense.feature.loan.ui.people.FromSplitsActions
import com.arduia.expense.feature.loan.ui.people.FromSplitsScreen
import com.arduia.expense.feature.loan.ui.people.NewFriendSheet
import com.arduia.expense.feature.loan.ui.people.PeopleActions
import com.arduia.expense.feature.loan.ui.people.PeopleScreen
import com.arduia.expense.feature.loan.ui.people.PeopleUiState
import com.arduia.expense.feature.loan.ui.people.SameFriendSheet
import com.arduia.expense.feature.loan.ui.people.WhichBillsSheet
import com.arduia.expense.feature.loan.ui.people.previewFriendTaken
import com.arduia.expense.feature.loan.ui.people.previewFriendUnnamed
import com.arduia.expense.feature.loan.ui.people.previewFromSplitBills
import com.arduia.expense.feature.loan.ui.people.previewFromSplitBillsLongest
import com.arduia.expense.feature.loan.ui.people.previewPeopleFromSplits
import com.arduia.expense.feature.loan.ui.people.previewPeopleFromSplitsAdded
import com.arduia.expense.feature.loan.ui.people.previewPeopleFromSplitsLongest
import com.arduia.expense.feature.loan.ui.people.previewPeopleFromSplitsYouOwe
import com.arduia.expense.feature.loan.ui.people.previewPeopleOnlyFromSplits
import com.arduia.expense.feature.loan.ui.people.previewWhichBills
import com.arduia.expense.feature.loan.ui.people.previewWhichBillsMany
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

private const val PHONE = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp"

/** REQ-SHC-3 — people of splits in Friends, their page, and the questions asked when one is added. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = PHONE)
@Category(ScreenshotTests::class)
class FromSplitsScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        dark: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ProExpenseTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        rule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun People(state: PeopleUiState) = PeopleScreen(state, PeopleActions())

    @Composable
    private fun Page(bills: List<FromSplitBillUi>) = FromSplitsScreen(bills, FromSplitsActions())

    @Composable
    private fun Same(name: String = "Mira") = SameFriendSheet(true, name, isSaving = false, {}, {}, {})

    @Composable
    private fun Behind(sheet: @Composable () -> Unit) {
        People(previewPeopleFromSplits)
        sheet()
    }

    @Test
    fun friends_from_splits() = capture { People(previewPeopleFromSplits) }

    @Test
    fun friends_from_splits_dark() = capture(dark = true) { People(previewPeopleFromSplits) }

    @Test
    fun friends_from_splits_added() = capture { People(previewPeopleFromSplitsAdded) }

    @Test
    fun friends_from_splits_added_dark() = capture(dark = true) { People(previewPeopleFromSplitsAdded) }

    @Test
    fun friends_only_from_splits() = capture { People(previewPeopleOnlyFromSplits) }

    @Test
    fun friends_only_from_splits_dark() = capture(dark = true) { People(previewPeopleOnlyFromSplits) }

    @Test
    fun friends_from_splits_you_owe() = capture { People(previewPeopleFromSplitsYouOwe) }

    @Test
    fun friends_from_splits_you_owe_dark() = capture(dark = true) { People(previewPeopleFromSplitsYouOwe) }

    @Test
    fun from_splits_page() = capture { Page(previewFromSplitBills) }

    @Test
    fun from_splits_page_dark() = capture(dark = true) { Page(previewFromSplitBills) }

    @Test
    fun from_splits_page_settled() = capture { Page(emptyList()) }

    @Test
    fun from_splits_page_settled_dark() = capture(dark = true) { Page(emptyList()) }

    @Test
    fun which_bills() = capture { Behind { WhichBillsSheet(true, previewWhichBills, {}, {}, {}) } }

    @Test
    fun which_bills_dark() = capture(dark = true) { Behind { WhichBillsSheet(true, previewWhichBills, {}, {}, {}) } }

    @Test
    fun same_friend() = capture { Behind { Same() } }

    @Test
    fun same_friend_dark() = capture(dark = true) { Behind { Same() } }

    @Test
    fun new_friend_unnamed() =
        capture {
            Behind { NewFriendSheet(true, previewFriendUnnamed, FriendFormActions.None, {}) }
        }

    @Test
    fun new_friend_unnamed_dark() =
        capture(dark = true) { Behind { NewFriendSheet(true, previewFriendUnnamed, FriendFormActions.None, {}) } }

    @Test
    fun new_friend_name_taken() =
        capture {
            Behind { NewFriendSheet(true, previewFriendTaken, FriendFormActions.None, {}) }
        }

    @Test
    fun new_friend_name_taken_dark() =
        capture(dark = true) { Behind { NewFriendSheet(true, previewFriendTaken, FriendFormActions.None, {}) } }

    @Test
    fun friends_from_splits_font200() = capture(fontScale = 2f) { People(previewPeopleFromSplitsLongest) }

    @Test
    fun friends_from_splits_font130() = capture(fontScale = 1.3f) { People(previewPeopleFromSplitsLongest) }

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun friends_from_splits_compact() = capture { People(previewPeopleFromSplitsLongest) }

    @Test
    @Config(sdk = [33], qualifiers = "w844dp-h390dp")
    fun friends_from_splits_landscape() = capture { People(previewPeopleFromSplitsLongest) }

    @Test
    @Config(sdk = [33], qualifiers = "th-" + PHONE)
    fun friends_from_splits_thai() = capture { People(previewPeopleFromSplitsLongest) }

    @Test
    @Config(sdk = [33], qualifiers = "my-" + PHONE)
    fun friends_from_splits_burmese() = capture { People(previewPeopleFromSplitsLongest) }

    @Test
    fun from_splits_page_font200() = capture(fontScale = 2f) { Page(previewFromSplitBillsLongest) }

    @Test
    fun from_splits_page_font130() = capture(fontScale = 1.3f) { Page(previewFromSplitBillsLongest) }

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun from_splits_page_compact() = capture { Page(previewFromSplitBillsLongest) }

    @Test
    @Config(sdk = [33], qualifiers = "w844dp-h390dp")
    fun from_splits_page_landscape() = capture { Page(previewFromSplitBillsLongest) }

    @Test
    @Config(sdk = [33], qualifiers = "th-" + PHONE)
    fun from_splits_page_thai() = capture { Page(previewFromSplitBillsLongest) }

    @Test
    @Config(sdk = [33], qualifiers = "my-" + PHONE)
    fun from_splits_page_burmese() = capture { Page(previewFromSplitBillsLongest) }

    @Test
    fun which_bills_font200() = capture(fontScale = 2f) { ManyBills() }

    @Test
    fun which_bills_font130() = capture(fontScale = 1.3f) { ManyBills() }

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun which_bills_compact() = capture { Behind { WhichBillsSheet(true, previewWhichBillsMany, {}, {}, {}) } }

    @Test
    @Config(sdk = [33], qualifiers = "w844dp-h390dp")
    fun which_bills_landscape() = capture { Behind { WhichBillsSheet(true, previewWhichBillsMany, {}, {}, {}) } }

    @Test
    @Config(sdk = [33], qualifiers = "th-" + PHONE)
    fun which_bills_thai() = capture { Behind { WhichBillsSheet(true, previewWhichBillsMany, {}, {}, {}) } }

    @Test
    @Config(sdk = [33], qualifiers = "my-" + PHONE)
    fun which_bills_burmese() = capture { Behind { WhichBillsSheet(true, previewWhichBillsMany, {}, {}, {}) } }

    @Test
    fun same_friend_font200() = capture(fontScale = 2f) { Behind { Same("Maximiliana Alexandra") } }

    @Test
    fun same_friend_font130() = capture(fontScale = 1.3f) { Behind { Same("Maximiliana Alexandra") } }

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun same_friend_compact() = capture { Behind { Same("Maximiliana Alexandra") } }

    @Test
    @Config(sdk = [33], qualifiers = "w844dp-h390dp")
    fun same_friend_landscape() = capture { Behind { Same("Maximiliana Alexandra") } }

    @Test
    @Config(sdk = [33], qualifiers = "th-" + PHONE)
    fun same_friend_thai() = capture { Behind { Same("Maximiliana Alexandra") } }

    @Test
    @Config(sdk = [33], qualifiers = "my-" + PHONE)
    fun same_friend_burmese() = capture { Behind { Same("Maximiliana Alexandra") } }

    @Composable
    private fun ManyBills() = Behind { WhichBillsSheet(true, previewWhichBillsMany, {}, {}, {}) }
}
