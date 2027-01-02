package com.arduia.expense.ui.people

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.ui.LoanFormActions
import com.arduia.expense.feature.loan.ui.LoanFormScreen
import com.arduia.expense.feature.loan.ui.LoanFriendFieldState
import com.arduia.expense.feature.loan.ui.people.ContactInfoSheet
import com.arduia.expense.feature.loan.ui.people.FriendEditScreen
import com.arduia.expense.feature.loan.ui.people.FriendFormActions
import com.arduia.expense.feature.loan.ui.people.FriendFormUi
import com.arduia.expense.feature.loan.ui.people.FriendPictureSheet
import com.arduia.expense.feature.loan.ui.people.NewFriendContent
import com.arduia.expense.feature.loan.ui.people.NewFriendSheet
import com.arduia.expense.feature.loan.ui.people.PeopleActions
import com.arduia.expense.feature.loan.ui.people.PeopleScreen
import com.arduia.expense.feature.loan.ui.people.PersonDetailScreen
import com.arduia.expense.feature.loan.ui.people.PersonDetailUi
import com.arduia.expense.feature.loan.ui.people.previewFriendErrors
import com.arduia.expense.feature.loan.ui.people.previewFriendFilled
import com.arduia.expense.feature.loan.ui.people.previewPeopleListPictures
import com.arduia.expense.feature.loan.ui.people.previewPersonDetail
import com.arduia.expense.feature.loan.ui.people.previewPersonDetailInfo
import com.arduia.expense.feature.loan.ui.preview.previewLoanAddLent
import com.arduia.expense.shared.CropSquare
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.FriendOption
import com.arduia.expense.ui.design.FriendPhotoLoader
import com.arduia.expense.ui.design.PictureCropActions
import com.arduia.expense.ui.design.PictureCropUi
import com.arduia.expense.ui.design.PictureCropWording
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProPictureCropScreen
import com.arduia.expense.ui.design.ProPicturePicker
import com.arduia.expense.ui.design.ProProvideFriendPhotos
import com.arduia.expense.ui.design.sampleCropPhoto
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
    private fun List() = PeopleScreen(previewPeopleListPictures, PeopleActions())

    @Composable
    private fun Sheet(content: @Composable () -> Unit) =
        Box(Modifier.fillMaxSize().padding(ProExpenseTheme.dimensions.space18)) { content() }

    @Test
    fun friends_list_pictures() = capture { List() }

    @Test
    fun friends_list_pictures_dark() = capture(darkTheme = true) { List() }

    @Test
    fun friends_list_pictures_font200() = capture(fontScale = 2f) { List() }

    @Composable
    private fun Detail(
        detail: PersonDetailUi,
        infoOpen: Boolean = false,
    ) {
        Box(Modifier.fillMaxSize()) {
            PersonDetailScreen(detail, onSettleUp = {}, onBack = {}, onEdit = {}, onInfo = {})
            ContactInfoSheet(infoOpen, detail, onPhone = {}, onEmail = {}, onCopy = {}, onEdit = {}, onClose = {})
        }
    }

    @Test
    fun friend_detail() = capture { Detail(previewPersonDetailInfo) }

    @Test
    fun friend_detail_dark() = capture(darkTheme = true) { Detail(previewPersonDetailInfo) }

    @Test
    fun friend_detail_font200() = capture(fontScale = 2f) { Detail(previewPersonDetailInfo) }

    @Test
    fun friend_contact_info() = capture { Detail(previewPersonDetailInfo, infoOpen = true) }

    @Test
    fun friend_contact_info_dark() = capture(darkTheme = true) { Detail(previewPersonDetailInfo, infoOpen = true) }

    @Test
    fun friend_contact_info_one() =
        capture {
            Detail(previewPersonDetailInfo.copy(email = null, note = null), infoOpen = true)
        }

    @Test
    fun friend_contact_info_empty() = capture { Detail(previewPersonDetail, infoOpen = true) }

    @Test
    fun friend_contact_info_empty_dark() = capture(darkTheme = true) { Detail(previewPersonDetail, infoOpen = true) }

    @Test
    fun friend_contact_info_font200() = capture(fontScale = 2f) { Detail(previewPersonDetailInfo, infoOpen = true) }

    @Composable
    private fun DeleteInfoDialog() =
        ProAlertDialog(
            visible = true,
            icon = ProIconGlyph.Trash,
            iconTint = ProExpenseTheme.colors.danger,
            iconBackground = ProExpenseTheme.colors.dangerSoft,
            title = stringResource(R.string.friends_delete_title, "Ken"),
            body = AnnotatedString(stringResource(R.string.friends_delete_body, "Ken")),
            confirmLabel = stringResource(R.string.friends_delete_confirm),
            onConfirm = {},
            dismissLabel = stringResource(R.string.friends_delete_cancel),
            onDismiss = {},
            confirmVariant = ProButtonVariant.Danger,
        )

    @Test
    fun friend_delete_info_confirm() =
        capture {
            FriendEditScreen(previewFriendFilled.copy(canDelete = true), FriendFormActions.None, onBack = {})
            DeleteInfoDialog()
        }

    @Test
    fun friend_delete_info_confirm_dark() =
        capture(darkTheme = true) {
            FriendEditScreen(previewFriendFilled.copy(canDelete = true), FriendFormActions.None, onBack = {})
            DeleteInfoDialog()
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

    // REQ-PRD-3 R23–R26: a friend's photo is cropped by hand.
    private val aiko =
        FriendFormUi(
            name = "Aiko",
            phone = "+66 81 234 5678",
            expanded = true,
            canSave = true,
            friendId = "f2",
            hasStoredPhoto = true,
            canDelete = true,
        )
    private val stored = sampleCropPhoto(SIDE, SIDE)
    private val part = CropSquare(0.2f, 0.42f, 0.59f)
    private val opening = aiko.copy(processing = true, canSave = false)
    private val preparing = PictureCropUi(sampleCropPhoto(), part, busy = true)

    @Composable
    private fun EditInfo(form: FriendFormUi) =
        ProProvideFriendPhotos(remember { FriendPhotoLoader { stored } }) {
            FriendEditScreen(form, FriendFormActions.None, onBack = {})
        }

    @Composable
    private fun PictureSheet(
        form: FriendFormUi,
        refused: Boolean = false,
    ) = ProProvideFriendPhotos(remember { FriendPhotoLoader { stored } }) {
        FriendEditScreen(form, FriendFormActions.None, onBack = {})
        FriendPictureSheet(true, form, refused, {}, {}, {}, {})
    }

    @Composable
    private fun Crop(crop: PictureCropUi) {
        ProPictureCropScreen(crop, PictureCropActions(), wording = PictureCropWording.Friend)
    }

    /** The ring turns for ever, so the clock is held at one frame. */
    private fun captureBusy(
        darkTheme: Boolean,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent { ProExpenseTheme(darkTheme = darkTheme) { content() } }
        composeTestRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun friend_edit_saved_photo() = capture { EditInfo(aiko.copy(canSave = false)) }

    @Test
    fun friend_edit_saved_photo_dark() = capture(darkTheme = true) { EditInfo(aiko.copy(canSave = false)) }

    @Test
    fun friend_edit_photo_opening() = captureBusy(false) { EditInfo(opening) }

    @Test
    fun friend_crop_busy() = captureBusy(false) { Crop(preparing) }

    @Test
    fun friend_edit_photo_opening_dark() = captureBusy(true) { EditInfo(opening) }

    @Test
    fun friend_crop_busy_dark() = captureBusy(true) { Crop(preparing) }

    @Test
    fun friend_edit_part_chosen() = capture { EditInfo(aiko.copy(photo = stored)) }

    @Test
    fun friend_edit_part_chosen_dark() = capture(darkTheme = true) { EditInfo(aiko.copy(photo = stored)) }

    @Test
    fun friend_edit_picture_removed() = capture { EditInfo(aiko.copy(hasStoredPhoto = false)) }

    @Test
    fun friend_edit_picture_removed_dark() = capture(darkTheme = true) { EditInfo(aiko.copy(hasStoredPhoto = false)) }

    private val typedFriend = FriendFormUi(name = "Mira", avatarIndex = 14, canSave = true)

    @Composable
    private fun NewFriend(state: FriendFormUi) = NewFriendSheet(true, state, FriendFormActions.None, {})

    @Test
    fun friend_new_opens() = capture(darkTheme = false) { NewFriend(FriendFormUi(avatarIndex = 14)) }

    @Test
    fun friend_new_opens_dark() = capture(darkTheme = true) { NewFriend(FriendFormUi(avatarIndex = 14)) }

    @Test
    fun friend_new_typed() = capture(darkTheme = false) { NewFriend(typedFriend) }

    @Test
    fun friend_new_typed_dark() = capture(darkTheme = true) { NewFriend(typedFriend) }

    @Test
    fun friend_new_removed() = capture(darkTheme = false) { NewFriend(typedFriend.copy(avatarIndex = null)) }

    @Test
    fun friend_new_removed_dark() = capture(darkTheme = true) { NewFriend(typedFriend.copy(avatarIndex = null)) }

    @Test
    fun friend_new_part_chosen() =
        capture {
            NewFriendSheet(true, FriendFormUi(name = "Mir", photo = stored, canSave = true), FriendFormActions.None, {})
        }

    @Test
    fun friend_new_part_chosen_dark() =
        capture(darkTheme = true) {
            NewFriendSheet(true, FriendFormUi(name = "Mir", photo = stored, canSave = true), FriendFormActions.None, {})
        }

    @Test
    fun friend_picture_saved_photo() = capture { PictureSheet(aiko) }

    @Test
    fun friend_picture_saved_photo_dark() = capture(darkTheme = true) { PictureSheet(aiko) }

    @Test
    fun friend_picture_refused() = capture { PictureSheet(aiko, refused = true) }

    @Test
    fun friend_picture_refused_dark() = capture(darkTheme = true) { PictureSheet(aiko, refused = true) }

    @Test
    fun friend_crop_open() = capture { Crop(PictureCropUi(sampleCropPhoto())) }

    @Test
    fun friend_crop_open_dark() = capture(darkTheme = true) { Crop(PictureCropUi(sampleCropPhoto())) }

    @Test
    fun friend_crop_moved() = capture { Crop(PictureCropUi(sampleCropPhoto(), part)) }

    @Test
    fun friend_crop_moved_dark() = capture(darkTheme = true) { Crop(PictureCropUi(sampleCropPhoto(), part)) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun friend_picture_saved_photo_compact() = capture { PictureSheet(aiko) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun friend_crop_compact() = capture { Crop(PictureCropUi(sampleCropPhoto())) }

    @Test
    fun friend_crop_font200() = capture(fontScale = 2f) { Crop(PictureCropUi(sampleCropPhoto())) }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun friend_crop_landscape() = capture { Crop(PictureCropUi(sampleCropPhoto())) }

    @Test
    fun friend_crop_wide() = capture { Crop(PictureCropUi(sampleCropPhoto(width = 520, height = 292))) }

    private fun loanForm(
        person: String,
        field: LoanFriendFieldState,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(darkTheme = darkTheme, fontScale = fontScale) {
        LoanFormScreen(
            form = previewLoanAddLent.copy(person = person),
            actions = LoanFormActions(),
            friendField = field,
        )
    }

    private val ai = FriendOption("f2", "Aiko", "A", 9)

    @Test
    fun loan_person_suggestions() =
        loanForm(
            "Ai",
            LoanFriendFieldState(listOf(ai, FriendOption("f5", "Maiko", "M")), "Ai", null, false, {}, {}, {}),
        )

    @Test
    fun loan_person_new_name() = loanForm("Mira", LoanFriendFieldState(emptyList(), "Mira", null, false, {}, {}, {}))

    @Test
    fun loan_person_selected() = loanForm("Aiko", LoanFriendFieldState(emptyList(), null, ai, false, {}, {}, {}))

    // REQ-PRD-5 R33: with two friends of one name the user says who is meant.
    private val kens =
        LoanFriendFieldState(
            suggestions =
                listOf(
                    FriendOption("k1", "Ken", "K", 3, caption = "Connected Jan 5"),
                    FriendOption("k2", "Ken", "K", caption = "Connected Jan 9"),
                ),
            sameName = "Two friends are called Ken. Choose one.",
        )

    @Test
    fun loan_person_same_name() = loanForm("Ken", kens)

    @Test
    fun loan_person_same_name_dark() = loanForm("Ken", kens, darkTheme = true)

    @Test
    fun loan_person_same_name_font200() = loanForm("Ken", kens, fontScale = 2f)

    @Test
    fun loan_person_same_name_chosen() = loanForm("Ken", LoanFriendFieldState(selected = kens.suggestions.first()))

    private companion object {
        const val SIDE = 256
        const val SETTLE_MILLIS = 600L
    }
}
