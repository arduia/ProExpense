package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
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
    private val longName = "Maximiliana Montgomery-Harring"

    private fun photo() =
        ImageBitmap(64, 64).also { bitmap ->
            Canvas(bitmap).apply {
                drawRect(0f, 0f, 64f, 64f, Paint().apply { color = Color(0xFF8FB8A8) })
                drawCircle(
                    androidx.compose.ui.geometry
                        .Offset(32f, 26f),
                    12f,
                    Paint().apply { color = Color(0xFFF3D9C4) },
                )
                drawCircle(
                    androidx.compose.ui.geometry
                        .Offset(32f, 62f),
                    22f,
                    Paint().apply { color = Color(0xFF3E5C76) },
                )
            }
        }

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
    ) = capture(darkTheme, fontScale) { MoreProfileScreen(state, "USD", ProfileActions.None) }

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
    fun corner_photo() = hub(picture = ProfilePictureUi(photo = photo()))

    @Test
    fun corner_photo_dark() = hub(picture = ProfilePictureUi(photo = photo()), darkTheme = true)

    @Test
    fun corner_saved() = hub(picture = ProfilePictureUi(photo = photo()), toast = "Profile saved")

    @Test
    fun corner_saved_dark() =
        hub(
            picture = ProfilePictureUi(photo = photo()),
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
    fun picture_photo() = profile(picking.copy(savedPicture = ProfilePictureUi(photo = photo())))

    @Test
    fun picture_photo_dark() = profile(picking.copy(savedPicture = ProfilePictureUi(photo = photo())), darkTheme = true)

    @Test
    fun picture_refused() = profile(picking.copy(photoRefused = true))

    @Test
    fun picture_refused_dark() = profile(picking.copy(photoRefused = true), darkTheme = true)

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
    }
}
