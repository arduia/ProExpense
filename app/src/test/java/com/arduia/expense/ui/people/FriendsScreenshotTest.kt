package com.arduia.expense.ui.people

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.debt.ui.DebtAddSheetContent
import com.arduia.expense.feature.debt.ui.DebtFriendFieldState
import com.arduia.expense.feature.debt.ui.people.FriendEditScreen
import com.arduia.expense.feature.debt.ui.people.FriendFormActions
import com.arduia.expense.feature.debt.ui.people.NewFriendContent
import com.arduia.expense.feature.debt.ui.people.PeopleScreen
import com.arduia.expense.feature.debt.ui.people.PersonDetailScreen
import com.arduia.expense.feature.debt.ui.people.previewFriendErrors
import com.arduia.expense.feature.debt.ui.people.previewFriendFilled
import com.arduia.expense.feature.debt.ui.people.previewPeopleListPictures
import com.arduia.expense.feature.debt.ui.people.previewPersonDetail
import com.arduia.expense.feature.debt.ui.people.previewPersonDetailInfo
import com.arduia.expense.feature.debt.ui.preview.previewDebtAddLent
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.FriendOption
import com.arduia.expense.ui.design.ProPicturePicker
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-3 — Friends list, detail, New friend sheet, Edit friend and the picture picker. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class FriendsScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme(darkTheme = darkTheme) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun List() =
        PeopleScreen(
            state = previewPeopleListPictures,
            onTabChange = {},
            onQueryChange = {},
            onPersonClick = {},
            onSplitBill = {},
            onRecordLoan = {},
            onReviewPair = {},
            onBack = {},
        )

    @Composable
    private fun Sheet(content: @Composable () -> Unit) =
        Box(Modifier.fillMaxSize().padding(ProExpenseTheme.dimensions.space18)) { content() }

    @Test
    fun friends_list_pictures() = capture { List() }

    @Test
    fun friends_list_pictures_dark() = capture(darkTheme = true) { List() }

    @Test
    fun friends_list_pictures_font200() = capture(fontScale = 2f) { List() }

    @Test
    fun friend_detail_info() =
        capture {
            PersonDetailScreen(
                previewPersonDetailInfo,
                onSettleUp = {},
                onShare = {},
                onBack = {},
            )
        }

    @Test
    fun friend_detail_info_dark() =
        capture(darkTheme = true) {
            PersonDetailScreen(
                previewPersonDetailInfo,
                onSettleUp = {},
                onShare = {},
                onBack = {},
            )
        }

    @Test
    fun friend_detail_no_info() =
        capture {
            PersonDetailScreen(
                previewPersonDetail,
                onSettleUp = {},
                onShare = {},
                onBack = {},
            )
        }

    @Test
    fun friend_new_sheet() = capture { Sheet { NewFriendContent(previewFriendFilled, FriendFormActions.None) } }

    @Test
    fun friend_new_sheet_expanded_errors() =
        capture {
            Sheet { NewFriendContent(previewFriendErrors, FriendFormActions.None) }
        }

    @Test
    fun friend_edit_deletable() =
        capture { FriendEditScreen(previewFriendFilled.copy(canDelete = true), FriendFormActions.None, onBack = {}) }

    @Test
    fun friend_edit_has_records_dark() =
        capture(darkTheme = true) {
            FriendEditScreen(
                previewFriendFilled.copy(deleteBlockedText = "Ken has splits or loans, so they can't be deleted."),
                FriendFormActions.None,
                onBack = {},
            )
        }

    @Test
    fun friend_picture_picker() =
        capture {
            Sheet {
                ProPicturePicker(
                    "K",
                    4,
                    null,
                    hasPicture = true,
                    refused = false,
                    onPickPhoto = {},
                    onPickAvatar = {},
                    onRemove = {},
                )
            }
        }

    @Test
    fun friend_picture_picker_refused_font200() =
        capture(fontScale = 2f) {
            Sheet {
                ProPicturePicker(
                    "K",
                    null,
                    null,
                    hasPicture = false,
                    refused = true,
                    onPickPhoto = {},
                    onPickAvatar = {},
                    onRemove = {},
                )
            }
        }

    private fun loanForm(
        person: String,
        field: DebtFriendFieldState,
    ) = capture {
        DebtAddSheetContent(
            form = previewDebtAddLent.copy(person = person),
            onSideSelected = {},
            onPersonChange = {},
            onAmountChange = {},
            onPickDate = {},
            onPickDue = {},
            onNoteChange = {},
            onRecordAsTransactionChange = {},
            onSave = {},
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space18),
            friendField = field,
        )
    }

    private val ai = FriendOption("f2", "Aiko", "A", 9)

    @Test
    fun loan_person_suggestions() =
        loanForm(
            "Ai",
            DebtFriendFieldState(listOf(ai, FriendOption("f5", "Maiko", "M")), "Ai", null, false, {}, {}, {}),
        )

    @Test
    fun loan_person_new_name() = loanForm("Mira", DebtFriendFieldState(emptyList(), "Mira", null, false, {}, {}, {}))

    @Test
    fun loan_person_selected() = loanForm("Aiko", DebtFriendFieldState(emptyList(), null, ai, false, {}, {}, {}))
}
