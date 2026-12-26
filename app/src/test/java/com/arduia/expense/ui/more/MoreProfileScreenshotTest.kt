package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.feature.onboarding.ui.GoogleProfileUi
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.shared.CropSquare
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.testing.testPhoto
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.PictureCropUi
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.sampleCropPhoto
import com.arduia.expense.ui.preview.previewMoreHub
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-MORE-3: every state of the corner of More, Your profile and its picture sheet. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class MoreProfileScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val opened = previewProfileOpened
    private val editing = opened.copy(name = "Maya T")
    private val picking = opened.copy(pickerOpen = true)
    private val cropping = picking.copy(crop = PictureCropUi(sampleCropPhoto()))
    private val part = CropSquare(0.2f, 0.42f, 0.59f)
    private val longName = "Maximiliana Montgomery-Harring"

    // Spinners start as an empty ring: stop the clock a little later, on a frame a person would see.
    private fun busy(
        state: ProfileEditorState,
        darkTheme: Boolean = false,
    ) {
        composeTestRule.mainClock.autoAdvance = false
        profile(state, darkTheme)
    }

    private fun capture(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ProExpenseTheme(darkTheme = darkTheme) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        if (!composeTestRule.mainClock.autoAdvance) composeTestRule.mainClock.advanceTimeBy(BUSY_FRAME_MS)
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    private fun profile(
        state: ProfileEditorState,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        google: GoogleProfileUi = GoogleProfileUi(),
        drive: GoogleDriveUiState = GoogleDriveUiState.Unavailable,
    ) = capture(darkTheme, fontScale) {
        MoreProfileScreen(state, "USD", ProfileActions.None, google = google, drive = drive)
    }

    private val offer = GoogleProfileUi(GoogleProfileState.SignedOut())

    private fun hub(
        name: String = "Maya",
        picture: ProfilePictureUi = ProfilePictureUi(),
        darkTheme: Boolean = false,
        toast: String? = null,
    ) = capture(darkTheme) {
        MoreHubScreen(
            state = previewMoreHub.copy(profile = previewMoreHub.profile.copy(name = name)),
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
            profilePicture = picture,
        )
        ProToastHost(toast = toast?.let { remember(it) { ProToastData(ProToastKind.Done, it) } }, onDismiss = {})
    }

    @Test
    fun corner_initial() = hub()

    @Test
    fun corner_initial_dark() = hub(darkTheme = true)

    @Test
    fun corner_noname() = hub(name = "")

    @Test
    fun corner_noname_dark() = hub(name = "", darkTheme = true)

    @Test
    fun corner_avatar() = hub(picture = ProfilePictureUi(avatarIndex = 2))

    @Test
    fun corner_avatar_dark() = hub(picture = ProfilePictureUi(avatarIndex = 2), darkTheme = true)

    @Test
    fun corner_photo() = hub(picture = ProfilePictureUi(photo = testPhoto()))

    @Test
    fun corner_photo_dark() = hub(picture = ProfilePictureUi(photo = testPhoto()), darkTheme = true)

    @Test
    fun corner_saved() = hub(picture = ProfilePictureUi(photo = testPhoto()), toast = "Profile saved")

    @Test
    fun corner_saved_dark() =
        hub(
            picture = ProfilePictureUi(photo = testPhoto()),
            toast = "Profile saved",
            darkTheme = true,
        )

    @Test
    fun profile_default() = profile(opened)

    @Test
    fun profile_default_dark() = profile(opened, darkTheme = true)

    @Test
    fun profile_editing() = profile(editing)

    @Test
    fun profile_editing_dark() = profile(editing, darkTheme = true)

    @Test
    fun profile_empty() = profile(ProfileEditorState(isOpen = true))

    @Test
    fun profile_empty_dark() = profile(ProfileEditorState(isOpen = true), darkTheme = true)

    @Test
    fun profile_long() = profile(opened.copy(name = longName))

    @Test
    fun profile_long_dark() = profile(opened.copy(name = longName), darkTheme = true)

    @Test
    fun profile_processing() = busy(opened.copy(processing = true))

    @Test
    fun profile_processing_dark() = busy(opened.copy(processing = true), darkTheme = true)

    @Test
    fun profile_saving() = busy(editing.copy(saving = true))

    @Test
    fun profile_saving_dark() = busy(editing.copy(saving = true), darkTheme = true)

    @Test
    fun profile_failed() = profile(editing.copy(saveFailed = true))

    @Test
    fun profile_failed_dark() = profile(editing.copy(saveFailed = true), darkTheme = true)

    @Test
    fun picture_avatar() = profile(picking)

    @Test
    fun picture_avatar_dark() = profile(picking, darkTheme = true)

    @Test
    fun picture_none() = profile(picking.copy(name = "", savedPicture = ProfilePictureUi()))

    @Test
    fun picture_none_dark() = profile(picking.copy(name = "", savedPicture = ProfilePictureUi()), darkTheme = true)

    @Test
    fun picture_photo() = profile(picking.copy(savedPicture = ProfilePictureUi(photo = testPhoto())))

    @Test
    fun picture_photo_dark() {
        profile(picking.copy(savedPicture = ProfilePictureUi(photo = testPhoto())), darkTheme = true)
    }

    @Test
    fun picture_refused() = profile(picking.copy(photoRefused = true))

    @Test
    fun picture_refused_dark() = profile(picking.copy(photoRefused = true), darkTheme = true)

    @Test
    fun google_offer() = profile(opened, google = offer)

    @Test
    fun google_offer_dark() = profile(opened, google = offer, darkTheme = true)

    @Test
    fun google_on() = profile(opened, drive = previewDrive(DriveLine.DONE))

    @Test
    fun google_on_dark() = profile(opened, drive = previewDrive(DriveLine.DONE), darkTheme = true)

    @Test
    fun name_open() = profile(editing.copy(chosen = ProfileChoices(name = true)), drive = previewDrive(DriveLine.DONE))

    @Test
    fun name_open_dark() =
        profile(
            editing.copy(chosen = ProfileChoices(name = true)),
            drive = previewDrive(DriveLine.DONE),
            darkTheme = true,
        )

    @Test
    fun name_locked_long_font200() {
        profile(opened.copy(name = longName), drive = previewDrive(DriveLine.DONE), fontScale = 2f)
    }

    @Test
    fun crop_open() = profile(cropping)

    @Test
    fun crop_open_dark() = profile(cropping, darkTheme = true)

    @Test
    fun crop_moved() = profile(cropping.withCrop { it.copy(square = part) })

    @Test
    fun crop_moved_dark() = profile(cropping.withCrop { it.copy(square = part) }, darkTheme = true)

    @Test
    fun crop_busy() = busy(cropping.withCrop { it.copy(square = part, busy = true) })

    @Test
    fun crop_busy_dark() = busy(cropping.withCrop { it.copy(square = part, busy = true) }, darkTheme = true)

    @Test
    fun crop_wide() = profile(opened.copy(crop = PictureCropUi(sampleCropPhoto(WIDE, HIGH))))

    @Test
    fun crop_tall() = profile(opened.copy(crop = PictureCropUi(sampleCropPhoto(HIGH, WIDE))))

    @Test
    fun crop_font200() = profile(cropping, fontScale = 2f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun crop_compact() = profile(cropping)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun crop_compact_font200() = profile(cropping, fontScale = 2f)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun crop_landscape() = profile(cropping)

    private fun ProfileEditorState.withCrop(change: (PictureCropUi) -> PictureCropUi) = copy(crop = change(crop!!))

    @Test
    fun google_checking() = profile(opened, drive = previewDrive(DriveLine.WORKING))

    @Test
    fun google_checking_dark() = profile(opened, drive = previewDrive(DriveLine.WORKING), darkTheme = true)

    @Test
    fun google_off() = profile(opened, drive = previewDrive(DriveLine.NONE))

    @Test
    fun google_off_dark() = profile(opened, drive = previewDrive(DriveLine.NONE), darkTheme = true)

    @Test
    fun google_no_access() = profile(opened, drive = previewDrive(DriveLine.ACCESS_NEEDED))

    @Test
    fun google_no_access_dark() = profile(opened, drive = previewDrive(DriveLine.ACCESS_NEEDED), darkTheme = true)

    @Test
    fun google_failed() = profile(opened, drive = previewDrive(DriveLine.NO_CONNECTION))

    @Test
    fun google_failed_dark() = profile(opened, drive = previewDrive(DriveLine.NO_CONNECTION), darkTheme = true)

    @Test
    fun google_refused() = profile(opened, drive = previewDrive(DriveLine.REFUSED))

    @Test
    fun google_refused_dark() = profile(opened, drive = previewDrive(DriveLine.REFUSED), darkTheme = true)

    @Test
    fun google_newer() = profile(opened, drive = previewDrive(DriveLine.NEWER_APP))

    @Test
    fun google_newer_dark() = profile(opened, drive = previewDrive(DriveLine.NEWER_APP), darkTheme = true)

    @Test
    fun stress_google_font200() = profile(opened, fontScale = 2f, drive = previewDrive(DriveLine.ACCESS_NEEDED))

    @Test
    fun stress_profile_font200() {
        profile(editing.copy(name = longName, saveFailed = true), fontScale = 2f)
        saveIsWhole()
    }

    @Test
    fun stress_profile_font130() = profile(editing.copy(saveFailed = true), fontScale = 1.3f)

    @Test
    fun stress_picture_font200() = profile(picking.copy(photoRefused = true), fontScale = 2f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_profile_compact() {
        profile(editing.copy(saveFailed = true))
        saveIsWhole()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_picture_compact() = profile(picking.copy(photoRefused = true))

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun stress_profile_landscape() {
        profile(editing.copy(saveFailed = true))
        saveIsWhole()
    }

    private fun saveIsWhole() {
        composeTestRule.onNodeWithTag("profile-save").assertIsDisplayed().assertHeightIsAtLeast(44.dp)
    }

    private companion object {
        const val BUSY_FRAME_MS = 900L
        const val WIDE = 800
        const val HIGH = 300
    }
}
