package com.arduia.expense.ui.loan

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.AnnotatedString
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.ui.LoanDetailScreen
import com.arduia.expense.feature.loan.ui.LoanFormActions
import com.arduia.expense.feature.loan.ui.LoanFormScreen
import com.arduia.expense.feature.loan.ui.LoanFriendFieldState
import com.arduia.expense.feature.loan.ui.LoanListScreen
import com.arduia.expense.feature.loan.ui.preview.LoanAddFormState
import com.arduia.expense.feature.loan.ui.preview.LoanSide
import com.arduia.expense.feature.loan.ui.preview.previewLoanAddLent
import com.arduia.expense.feature.loan.ui.preview.previewLoanEditOwe
import com.arduia.expense.feature.loan.ui.preview.previewLoanLent
import com.arduia.expense.feature.loan.ui.preview.previewLoanLentDetail
import com.arduia.expense.feature.loan.ui.preview.previewLoanLoading
import com.arduia.expense.feature.loan.ui.preview.previewLoanNone
import com.arduia.expense.feature.loan.ui.preview.previewLoanOwe
import com.arduia.expense.feature.loan.ui.preview.previewLoanOweDetail
import com.arduia.expense.feature.loan.ui.preview.previewLoanSettled
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.FriendOption
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class LoanScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(ProExpenseTheme.colors.paper),
                ) {
                    content()
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    private fun captureLent() =
        capture {
            LoanListScreen(previewLoanLent, onSideSelected = {}, onAddRecord = {}, onRecordClick = {}, onBack = {})
        }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun loan_lent_compact_font130() {
        RuntimeEnvironment.setFontScale(1.3f)
        captureLent()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun loan_lent_font200() {
        RuntimeEnvironment.setFontScale(2f)
        captureLent()
    }

    @Test
    @Config(qualifiers = "my-w360dp-h640dp")
    fun loan_lent_burmese() = captureLent()

    @Test
    @Config(qualifiers = "th-w360dp-h640dp")
    fun loan_lent_thai() = captureLent()

    @Test
    fun loan_lent() =
        capture {
            LoanListScreen(
                state = previewLoanLent,
                onSideSelected = {},
                onAddRecord = {},
                onRecordClick = {},
                onBack = {},
            )
        }

    @Test
    fun loan_lent_dark() =
        capture(darkTheme = true) {
            LoanListScreen(
                state = previewLoanLent,
                onSideSelected = {},
                onAddRecord = {},
                onRecordClick = {},
                onBack = {},
            )
        }

    @Test
    fun loan_loading() =
        capture {
            LoanListScreen(
                state = previewLoanLoading,
                onSideSelected = {},
                onAddRecord = {},
                onRecordClick = {},
                onBack = {},
            )
        }

    @Test
    fun loan_owe() =
        capture {
            LoanListScreen(
                state = previewLoanOwe,
                onSideSelected = {},
                onAddRecord = {},
                onRecordClick = {},
                onBack = {},
            )
        }

    private val dewi = FriendOption("f1", "Dewi", "D", 3)

    private fun captureNewLoan(darkTheme: Boolean = false) =
        capture(darkTheme) {
            LoanFormScreen(
                form = previewLoanAddLent.copy(person = "Dewi"),
                actions = LoanFormActions(),
                friendField = LoanFriendFieldState(selected = dewi),
            )
        }

    private fun captureEdit(darkTheme: Boolean = false) =
        capture(darkTheme) {
            LoanFormScreen(
                form = previewLoanEditOwe,
                actions = LoanFormActions(),
                friendField = LoanFriendFieldState(selected = FriendOption("f4", "David", "D", 5)),
            )
        }

    @Test
    fun loan_form_new() = captureNewLoan()

    @Test
    fun loan_form_new_dark() = captureNewLoan(darkTheme = true)

    @Test
    fun loan_form_blank() =
        capture {
            LoanFormScreen(LoanAddFormState(dateLabel = "May 12"), LoanFormActions())
        }

    @Test
    fun loan_form_edit() = captureEdit()

    @Test
    fun loan_form_edit_dark() = captureEdit(darkTheme = true)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun loan_form_new_compact_font130() {
        RuntimeEnvironment.setFontScale(1.3f)
        captureNewLoan()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun loan_form_new_font200() {
        RuntimeEnvironment.setFontScale(2f)
        captureNewLoan()
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun loan_form_new_landscape() = captureNewLoan()

    @Test
    @Config(qualifiers = "my-w360dp-h640dp")
    fun loan_form_new_burmese() = captureNewLoan()

    private fun captureNone(
        darkTheme: Boolean = false,
        side: LoanSide = LoanSide.Lent,
    ) = capture(darkTheme) {
        LoanListScreen(previewLoanNone.copy(side = side), {}, {}, {}, {})
    }

    @Test
    fun loan_none_lent() = captureNone()

    @Test
    fun loan_none_lent_dark() = captureNone(darkTheme = true)

    @Test
    fun loan_none_owe() = captureNone(side = LoanSide.Owe)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun loan_none_font200() {
        RuntimeEnvironment.setFontScale(2f)
        captureNone()
    }

    @Test
    fun loan_lent_detail() =
        capture {
            LoanDetailScreen(
                state = previewLoanLentDetail,
                onBack = {},
                onMore = {},
                onEdit = {},
                onMarkSettled = {},
                onClose = {},
            )
        }

    @Test
    fun loan_owe_detail() =
        capture {
            LoanDetailScreen(
                state = previewLoanOweDetail,
                onBack = {},
                onMore = {},
                onEdit = {},
                onMarkSettled = {},
                onClose = {},
            )
        }

    @Test
    fun edge_loan_settled_detail() =
        capture {
            LoanDetailScreen(
                state = previewLoanLentDetail.copy(settled = true, statusLabel = "Settled"),
                onBack = {},
                onMore = {},
                onEdit = {},
                onMarkSettled = {},
                onClose = {},
            )
        }

    @Test
    fun edge_loan_conflict() =
        capture {
            Box(Modifier.fillMaxSize()) {
                LoanFormScreen(previewLoanAddLent, LoanFormActions())
                ProAlertDialog(
                    visible = true,
                    icon = ProIconGlyph.User,
                    iconTint = ProExpenseTheme.colors.warning,
                    iconBackground = ProExpenseTheme.colors.warningTint,
                    title = stringResource(R.string.loan_conflict_title, "John"),
                    body =
                        AnnotatedString(
                            stringResource(
                                R.string.loan_conflict_body,
                                "John",
                                "\"" + stringResource(R.string.loan_tab_owe) + "\"",
                                "\"" + stringResource(R.string.loan_tab_lent) + "\"",
                            ),
                        ),
                    confirmLabel = stringResource(R.string.loan_continue),
                    onConfirm = {},
                    dismissLabel = stringResource(R.string.loan_cancel),
                    onDismiss = {},
                    confirmVariant = ProButtonVariant.Warning,
                )
            }
        }

    @Test
    fun edge_loan_settled() =
        capture {
            Box(Modifier.fillMaxSize()) {
                LoanListScreen(
                    state = previewLoanSettled,
                    onSideSelected = {},
                    onAddRecord = {},
                    onRecordClick = {},
                    onBack = {},
                )
                ProAlertDialog(
                    visible = true,
                    icon = ProIconGlyph.Close,
                    iconTint = ProExpenseTheme.colors.danger,
                    iconBackground = ProExpenseTheme.colors.dangerTint,
                    title = stringResource(R.string.loan_delete_title),
                    body = AnnotatedString(stringResource(R.string.loan_delete_body, "Aiko")),
                    confirmLabel = stringResource(R.string.loan_delete),
                    onConfirm = {},
                    dismissLabel = stringResource(R.string.loan_cancel),
                    onDismiss = {},
                    confirmVariant = ProButtonVariant.Danger,
                )
            }
        }
}
