package com.arduia.expense.ui.cleardata

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.feature.auth.ui.PinEntryScreen
import com.arduia.expense.feature.auth.ui.preview.previewPinEntry
import com.arduia.expense.feature.auth.ui.preview.previewPinWrong
import com.arduia.expense.feature.importexport.ClearDataState
import com.arduia.expense.feature.importexport.ClearStep
import com.arduia.expense.feature.importexport.SavedPlaces
import com.arduia.expense.feature.importexport.ui.ClearChooseScreen
import com.arduia.expense.feature.importexport.ui.ClearConfirmScreen
import com.arduia.expense.feature.importexport.ui.ClearFinishingScreen
import com.arduia.expense.feature.importexport.ui.ClearResultScreen
import com.arduia.expense.feature.importexport.ui.ClearReviewScreen
import com.arduia.expense.feature.importexport.ui.preview.previewBothPlaces
import com.arduia.expense.feature.importexport.ui.preview.previewClear
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.arduia.expense.feature.auth.R as AuthR

/** Clear data from the choice to the result (REQ-MORE-5, design-system-spec/screens/37-clear-data.md). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class ClearDataScreenshotTest : StateScreenshots() {
    private val nothing = DataAmounts()
    private val ticked = previewClear(ClearStep.CHOOSE)
    private val onlyDrive = SavedPlaces(email = "maya@example.com", hasCopyPin = true)

    @Composable
    private fun Choose(state: ClearDataState) = ClearChooseScreen(state, onToggle = {}, onReview = {}, onStartOver = {}, onBack = {})

    @Composable
    private fun Review(
        isStartOver: Boolean,
        isSignedIn: Boolean = true,
    ) = ClearReviewScreen(previewClear(ClearStep.REVIEW, isStartOver), isSignedIn, onContinue = {}, onKeep = {}, onBack = {})

    @Composable
    private fun Confirm(
        state: ClearDataState,
        places: SavedPlaces = previewBothPlaces,
    ) = ClearConfirmScreen(state, places, onClear = {}, onKeep = {}, onBack = {})

    @Composable
    private fun Result(state: ClearDataState) = ClearResultScreen(state, onDone = {}, onTryAgain = {})

    @Test
    fun choose_loading() = capture { Choose(ticked.copy(amounts = null)) }

    @Test
    fun choose_loading_dark() = capture(dark = true) { Choose(ticked.copy(amounts = null)) }

    @Test
    fun choose_nothingTicked() = capture { Choose(ticked.copy(chosen = emptySet())) }

    @Test
    fun choose_nothingTicked_dark() = capture(dark = true) { Choose(ticked.copy(chosen = emptySet())) }

    @Test
    fun choose_ticked() = capture { Choose(ticked) }

    @Test
    fun choose_ticked_dark() = capture(dark = true) { Choose(ticked) }

    @Test
    fun choose_empty() = capture { Choose(ticked.copy(amounts = nothing)) }

    @Test
    fun choose_empty_dark() = capture(dark = true) { Choose(ticked.copy(amounts = nothing)) }

    @Test
    fun review_some() = capture { Review(isStartOver = false) }

    @Test
    fun review_some_dark() = capture(dark = true) { Review(isStartOver = false) }

    @Test
    fun review_startOver() = capture { Review(isStartOver = true) }

    @Test
    fun review_startOver_dark() = capture(dark = true) { Review(isStartOver = true) }

    @Test
    fun confirm_some() = capture { Confirm(previewClear(ClearStep.CONFIRM)) }

    @Test
    fun confirm_some_dark() = capture(dark = true) { Confirm(previewClear(ClearStep.CONFIRM)) }

    @Test
    fun confirm_startOver() = capture { Confirm(previewClear(ClearStep.CONFIRM, isStartOver = true)) }

    @Test
    fun confirm_startOver_dark() = capture(dark = true) { Confirm(previewClear(ClearStep.CONFIRM, isStartOver = true)) }

    @Test
    fun confirm_onlyInDrive() = capture { Confirm(previewClear(ClearStep.CONFIRM, isStartOver = true), onlyDrive) }

    @Test
    fun confirm_onlyInDrive_dark() = capture(dark = true) { Confirm(previewClear(ClearStep.CONFIRM, isStartOver = true), onlyDrive) }

    @Test
    fun confirm_working() = capture { Confirm(previewClear(ClearStep.WORKING)) }

    @Test
    fun confirm_working_dark() = capture(dark = true) { Confirm(previewClear(ClearStep.WORKING)) }

    @Test
    fun pin_entry() = capture { PinQuestion() }

    @Test
    fun pin_entry_dark() = capture(dark = true) { PinQuestion() }

    @Test
    fun pin_wrong() = capture { PinQuestion(isWrong = true) }

    @Test
    fun pin_wrong_dark() = capture(dark = true) { PinQuestion(isWrong = true) }

    @Test
    fun result_some() = capture { Result(previewClear(ClearStep.DONE)) }

    @Test
    fun result_some_dark() = capture(dark = true) { Result(previewClear(ClearStep.DONE)) }

    @Test
    fun result_startOver() = capture { Result(previewClear(ClearStep.DONE, isStartOver = true)) }

    @Test
    fun result_startOver_dark() = capture(dark = true) { Result(previewClear(ClearStep.DONE, isStartOver = true)) }

    @Test
    fun result_failed() = capture { Result(previewClear(ClearStep.FAILED)) }

    @Test
    fun result_failed_dark() = capture(dark = true) { Result(previewClear(ClearStep.FAILED)) }

    @Test
    fun result_finishing() = capture { ClearFinishingScreen() }

    @Test
    fun result_finishing_dark() = capture(dark = true) { ClearFinishingScreen() }

    @Test
    fun review_startOverSignedOut() = capture { Review(isStartOver = true, isSignedIn = false) }

    @Test
    fun confirm_nothingRecorded() =
        capture { Confirm(previewClear(ClearStep.CONFIRM, isStartOver = true).copy(amounts = nothing), SavedPlaces()) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_choose_compact_font200() = capture(fontScale = 2f) { Choose(ticked) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_review_compact_font130() = capture(fontScale = 1.3f) { Review(isStartOver = true) }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_confirm_landscape() = capture { Confirm(previewClear(ClearStep.CONFIRM, isStartOver = true)) }

    @Test
    @Config(qualifiers = "w840dp-h1280dp")
    fun stress_choose_expanded() = capture { Choose(ticked) }

    @Test
    @Config(qualifiers = "my-w360dp-h640dp")
    fun stress_result_burmese() = capture { Result(previewClear(ClearStep.DONE)) }

    @Composable
    private fun PinQuestion(isWrong: Boolean = false) {
        PinEntryScreen(
            state = if (isWrong) previewPinWrong else previewPinEntry.copy(showBiometric = false),
            onDigit = {},
            onBackspace = {},
            onBiometric = {},
            onForgot = {},
            headingRes = AuthR.string.pin_disable_verify_heading,
            helperRes = AuthR.string.pin_clear_verify_helper,
            showForgot = false,
            onBack = {},
            backLabel = stringResource(AuthR.string.pin_disable_verify_cancel),
        )
    }
}
