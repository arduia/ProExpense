package com.arduia.expense.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.feature.onboarding.ui.GoogleProfileUi
import com.arduia.expense.feature.onboarding.ui.ProfileSetupActions
import com.arduia.expense.feature.onboarding.ui.ProfileSetupPicture
import com.arduia.expense.feature.onboarding.ui.ProfileSetupScreenContent
import com.arduia.expense.feature.onboarding.ui.ProfileSetupState
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.testing.testPhoto
import com.arduia.expense.ui.design.PictureCropUi
import com.arduia.expense.ui.design.sampleCropPhoto
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-ONB-2: every state of the profile step, the Google sheet and the picture sheet. */
private const val LONG_EMAIL = "maximiliana.montgomery-harrington@example.com"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class ProfileSetupScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val offer = GoogleProfileUi(GoogleProfileState.SignedOut())
    private val photo by lazy { ProfileSetupPicture(photo = testPhoto()) }

    private val cropping by lazy {
        ProfileSetupPicture(pickerOpen = true, crop = PictureCropUi(sampleCropPhoto()))
    }

    private fun signedIn(
        copy: ProfileCopyStatus,
        picture: ProfileSetupPicture = photo,
        records: ProfileCopyStatus = copy,
    ) = ProfileSetupState(
        name = "Maya",
        nameLocked = true,
        picture = picture,
        google = GoogleProfileUi(GoogleProfileState.SignedIn("maya@example.com", copy, records)),
    )

    private fun sheet(
        state: GoogleProfileState.SignedOut = GoogleProfileState.SignedOut(),
        keepProfile: Boolean = true,
        keepRecords: Boolean = true,
        online: Boolean = true,
    ) = ProfileSetupState(google = GoogleProfileUi(state, online, sheetOpen = true, keepProfile, keepRecords))

    private fun show(
        state: ProfileSetupState,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ) {
        // A spinner starts as an empty ring: stop on a frame a person would see.
        val isBusy =
            state.picture.processing ||
                (state.google.state as? GoogleProfileState.SignedOut)?.signingIn == true ||
                (state.google.state as? GoogleProfileState.SignedIn)?.let {
                    it.profileComing || ProfileCopyStatus.CHECKING in listOf(it.copy, it.records)
                } == true ||
                state.picture.crop?.busy == true
        composeTestRule.mainClock.autoAdvance = !isBusy
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale),
                LocalLayoutDirection provides direction,
            ) {
                ProExpenseTheme(darkTheme = darkTheme) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
                        ProfileSetupScreenContent(state = state, actions = ProfileSetupActions())
                    }
                }
            }
        }
        if (isBusy) composeTestRule.mainClock.advanceTimeBy(BUSY_FRAME_MS)
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun profile_start() = show(ProfileSetupState(google = offer))

    @Test
    fun profile_start_dark() = show(ProfileSetupState(google = offer), darkTheme = true)

    private val filled = ProfileSetupState(name = "Maya", selectedCurrencyCode = "EUR", google = offer)

    @Test
    fun profile_filled() = show(filled)

    @Test
    fun profile_filled_dark() = show(filled, darkTheme = true)

    @Test
    fun profile_checking() = show(signedIn(ProfileCopyStatus.CHECKING))

    @Test
    fun profile_checking_dark() = show(signedIn(ProfileCopyStatus.CHECKING), darkTheme = true)

    private val slow =
        GoogleProfileState.SignedIn(
            "maya@example.com",
            ProfileCopyStatus.CHECKING,
            ProfileCopyStatus.CHECKING,
            profileComing = false,
        )

    @Test
    fun profile_slow() = show(signedIn(ProfileCopyStatus.CHECKING).copy(google = GoogleProfileUi(slow)))

    @Test
    fun profile_slow_dark() {
        show(signedIn(ProfileCopyStatus.CHECKING).copy(google = GoogleProfileUi(slow)), darkTheme = true)
    }

    private val photoComing =
        ProfileSetupState(
            google =
                GoogleProfileUi(
                    GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.OFF, profileComing = true),
                ),
        )

    @Test
    fun profile_photo_coming() = show(photoComing)

    @Test
    fun profile_photo_coming_dark() = show(photoComing, darkTheme = true)

    @Test
    fun profile_restored() = show(signedIn(ProfileCopyStatus.RESTORED))

    @Test
    fun profile_restored_dark() = show(signedIn(ProfileCopyStatus.RESTORED), darkTheme = true)

    @Test
    fun profile_records_coming() = show(signedIn(ProfileCopyStatus.RESTORED, records = ProfileCopyStatus.CHECKING))

    @Test
    fun profile_records_coming_dark() {
        show(signedIn(ProfileCopyStatus.RESTORED, records = ProfileCopyStatus.CHECKING), darkTheme = true)
    }

    @Test
    fun profile_records_missing() = show(signedIn(ProfileCopyStatus.RESTORED, records = ProfileCopyStatus.OFFLINE))

    @Test
    fun profile_records_missing_dark() {
        show(signedIn(ProfileCopyStatus.RESTORED, records = ProfileCopyStatus.OFFLINE), darkTheme = true)
    }

    @Test
    fun profile_records_pin() = show(signedIn(ProfileCopyStatus.RESTORED, records = ProfileCopyStatus.PIN_NEEDED))

    @Test
    fun profile_records_pin_dark() {
        show(signedIn(ProfileCopyStatus.RESTORED, records = ProfileCopyStatus.PIN_NEEDED), darkTheme = true)
    }

    @Test
    fun profile_records_only() = show(signedIn(ProfileCopyStatus.OFF, records = ProfileCopyStatus.RESTORED))

    @Test
    fun profile_records_only_dark() {
        show(signedIn(ProfileCopyStatus.OFF, records = ProfileCopyStatus.RESTORED), darkTheme = true)
    }

    @Test
    fun profile_name_open() = show(signedIn(ProfileCopyStatus.RESTORED).copy(nameLocked = false))

    @Test
    fun profile_name_open_dark() = show(signedIn(ProfileCopyStatus.RESTORED).copy(nameLocked = false), darkTheme = true)

    @Test
    fun crop_open() = show(ProfileSetupState(picture = cropping))

    @Test
    fun crop_open_dark() = show(ProfileSetupState(picture = cropping), darkTheme = true)

    @Test
    fun profile_copyon() = show(signedIn(ProfileCopyStatus.ON))

    @Test
    fun profile_copyon_dark() = show(signedIn(ProfileCopyStatus.ON), darkTheme = true)

    @Test
    fun profile_signedin() = show(signedIn(ProfileCopyStatus.OFF))

    @Test
    fun profile_signedin_dark() = show(signedIn(ProfileCopyStatus.OFF), darkTheme = true)

    @Test
    fun profile_nophoto() = show(signedIn(ProfileCopyStatus.RESTORED, ProfileSetupPicture()))

    @Test
    fun profile_nophoto_dark() = show(signedIn(ProfileCopyStatus.RESTORED, ProfileSetupPicture()), darkTheme = true)

    @Test
    fun profile_declined() = show(signedIn(ProfileCopyStatus.NEEDS_PERMISSION))

    @Test
    fun profile_declined_dark() = show(signedIn(ProfileCopyStatus.NEEDS_PERMISSION), darkTheme = true)

    @Test
    fun profile_failed() = show(signedIn(ProfileCopyStatus.OFFLINE))

    @Test
    fun profile_failed_dark() = show(signedIn(ProfileCopyStatus.OFFLINE), darkTheme = true)

    @Test
    fun profile_refused() = show(signedIn(ProfileCopyStatus.FAILED))

    @Test
    fun profile_refused_dark() = show(signedIn(ProfileCopyStatus.FAILED), darkTheme = true)

    @Test
    fun profile_newer() = show(signedIn(ProfileCopyStatus.NEWER_VERSION))

    @Test
    fun profile_newer_dark() = show(signedIn(ProfileCopyStatus.NEWER_VERSION), darkTheme = true)

    @Test
    fun profile_avatar() {
        show(ProfileSetupState(name = "Maya", google = offer, picture = ProfileSetupPicture(avatarIndex = 2)))
    }

    @Test
    fun profile_avatar_dark() =
        show(
            ProfileSetupState(name = "Maya", google = offer, picture = ProfileSetupPicture(avatarIndex = 2)),
            darkTheme = true,
        )

    @Test
    fun profile_processing() {
        show(ProfileSetupState(name = "Maya", google = offer, picture = ProfileSetupPicture(processing = true)))
    }

    @Test
    fun profile_processing_dark() =
        show(
            ProfileSetupState(name = "Maya", google = offer, picture = ProfileSetupPicture(processing = true)),
            darkTheme = true,
        )

    @Test
    fun profile_hidden() = show(ProfileSetupState())

    @Test
    fun profile_hidden_dark() = show(ProfileSetupState(), darkTheme = true)

    @Test
    fun profile_currency_sheet() = show(ProfileSetupState(name = "Maya", showCurrencySheet = true))

    @Test
    fun profile_currency_sheet_dark() {
        show(ProfileSetupState(name = "Maya", showCurrencySheet = true), darkTheme = true)
    }

    @Test
    fun sheet_both_on() = show(sheet())

    @Test
    fun sheet_both_on_dark() = show(sheet(), darkTheme = true)

    @Test
    fun sheet_both_off() = show(sheet(keepProfile = false, keepRecords = false))

    @Test
    fun sheet_both_off_dark() = show(sheet(keepProfile = false, keepRecords = false), darkTheme = true)

    @Test
    fun sheet_opening() = show(sheet(GoogleProfileState.SignedOut(signingIn = true)))

    @Test
    fun sheet_opening_dark() = show(sheet(GoogleProfileState.SignedOut(signingIn = true)), darkTheme = true)

    @Test
    fun sheet_offline() = show(sheet(online = false))

    @Test
    fun sheet_offline_dark() = show(sheet(online = false), darkTheme = true)

    @Test
    fun sheet_failed() = show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.FAILED)))

    @Test
    fun sheet_failed_dark() {
        show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.FAILED)), darkTheme = true)
    }

    @Test
    fun sheet_closed() = show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.CLOSED)))

    @Test
    fun sheet_closed_dark() {
        show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.CLOSED)), darkTheme = true)
    }

    @Test
    fun sheet_unreachable() = show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.OFFLINE)))

    @Test
    fun sheet_unreachable_dark() {
        show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.OFFLINE)), darkTheme = true)
    }

    @Test
    fun sheet_no_account() = show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.NO_ACCOUNT)))

    @Test
    fun sheet_no_account_dark() {
        show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.NO_ACCOUNT)), darkTheme = true)
    }

    @Test
    fun sheet_play_services() = show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.PLAY_SERVICES)))

    @Test
    fun sheet_play_services_dark() {
        show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.PLAY_SERVICES)), darkTheme = true)
    }

    @Test
    fun sheet_not_kept() = show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.NOT_KEPT)))

    @Test
    fun sheet_not_kept_dark() {
        show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.NOT_KEPT)), darkTheme = true)
    }

    @Test
    fun picture_none() = show(ProfileSetupState(google = offer, picture = ProfileSetupPicture(pickerOpen = true)))

    @Test
    fun picture_none_dark() {
        show(ProfileSetupState(google = offer, picture = ProfileSetupPicture(pickerOpen = true)), darkTheme = true)
    }

    @Test
    fun picture_photo() {
        show(ProfileSetupState(name = "Maya", google = offer, picture = photo.copy(pickerOpen = true)))
    }

    @Test
    fun picture_photo_dark() =
        show(
            ProfileSetupState(name = "Maya", google = offer, picture = photo.copy(pickerOpen = true)),
            darkTheme = true,
        )

    @Test
    fun picture_refused() =
        show(
            ProfileSetupState(
                name = "Maya",
                google = offer,
                picture = ProfileSetupPicture(avatarIndex = 2, pickerOpen = true, refused = true),
            ),
        )

    @Test
    fun picture_refused_dark() =
        show(
            ProfileSetupState(
                name = "Maya",
                google = offer,
                picture = ProfileSetupPicture(avatarIndex = 2, pickerOpen = true, refused = true),
            ),
            darkTheme = true,
        )

    @Test
    fun stress_font200() =
        show(
            ProfileSetupState(
                name = "Maximiliana Montgomery-Harring",
                google =
                    GoogleProfileUi(
                        GoogleProfileState.SignedIn(LONG_EMAIL, ProfileCopyStatus.NEEDS_PERMISSION),
                    ),
            ),
            fontScale = 2f,
        )

    @Test
    fun stress_font130() =
        show(
            ProfileSetupState(
                name = "Maximiliana Montgomery-Harring",
                google =
                    GoogleProfileUi(
                        GoogleProfileState.SignedIn(LONG_EMAIL, ProfileCopyStatus.OFFLINE),
                    ),
            ),
            fontScale = 1.3f,
        )

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_small() =
        show(
            ProfileSetupState(
                name = "Maximiliana Montgomery-Harring",
                google =
                    GoogleProfileUi(
                        GoogleProfileState.SignedIn(LONG_EMAIL, ProfileCopyStatus.OFF),
                    ),
            ),
        )

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun stress_landscape() = show(ProfileSetupState(google = offer))

    @Test
    fun stress_rtl() = show(signedIn(ProfileCopyStatus.NEEDS_PERMISSION), direction = LayoutDirection.Rtl)

    @Test
    fun stress_sheet_font200() = show(sheet(online = false), fontScale = 2f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_sheet_small() = show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.FAILED)))

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun stress_sheet_landscape() = show(sheet())

    @Test
    @Config(qualifiers = "my-w427dp-h952dp")
    fun stress_sheet_burmese() {
        show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.PLAY_SERVICES)))
    }

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_sheet_thai() {
        show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.PLAY_SERVICES)))
    }

    @Test
    fun stress_sheet_message_font200() {
        show(sheet(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.PLAY_SERVICES)), fontScale = 2f)
        // Whole, not only its first line: clipped bounds match the full height.
        val message = composeTestRule.onNodeWithText(PLAY_SERVICES, substring = true).fetchSemanticsNode()
        assertEquals(message.size.height.toFloat(), message.boundsInRoot.height, 1f)
    }

    @Test
    @Config(qualifiers = "th-w427dp-h952dp")
    fun stress_thai() = show(signedIn(ProfileCopyStatus.NEEDS_PERMISSION))

    private companion object {
        const val BUSY_FRAME_MS = 600L
        const val PLAY_SERVICES = "Update Google Play services"
    }
}
