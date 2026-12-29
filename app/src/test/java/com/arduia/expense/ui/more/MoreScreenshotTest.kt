package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.currency.ui.MoreCurrencyScreen
import com.arduia.expense.feature.currency.ui.preview.previewMoreCurrencies
import com.arduia.expense.feature.sync.ui.CloudSyncRowUi
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.preview.MoreHubUiState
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class MoreScreenshotTest {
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

    @Test
    fun more_hub() =
        capture {
            MoreHubScreen(
                state = previewMoreHub,
                onFeatureClick = {},
                onSettingClick = {},
                onSettingToggle = { _, _ -> },
                selectedTab = HomeNavTab.More,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    @Test
    fun more_hub_dark() =
        capture(darkTheme = true) {
            MoreHubScreen(
                state = previewMoreHub,
                onFeatureClick = {},
                onSettingClick = {},
                onSettingToggle = { _, _ -> },
                selectedTab = HomeNavTab.More,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    private fun captureTaxRow(
        value: String?,
        darkTheme: Boolean = false,
    ) = capture(darkTheme) {
        MoreHubScreen(
            state =
                previewMoreHub.copy(
                    settings = previewMoreHub.settings.map { if (it.id == "tax") it.copy(value = value) else it },
                ),
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
        )
    }

    // REQ-LOG-2 R2
    @Test
    fun more_tax_off() = captureTaxRow("Off")

    @Test
    fun more_tax_off_dark() = captureTaxRow("Off", darkTheme = true)

    @Test
    fun more_tax_on() = captureTaxRow("8%")

    @Test
    fun more_tax_on_dark() = captureTaxRow("8%", darkTheme = true)

    @Test
    fun more_tax_choose_category() = captureTaxRow("Choose category")

    @Test
    fun more_tax_choose_category_dark() = captureTaxRow("Choose category", darkTheme = true)

    /** The whole page at once, so every group is in the picture. */
    private fun captureGroups(
        state: MoreHubUiState,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(darkTheme) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            MoreHubScreen(
                state = state,
                onFeatureClick = {},
                onSettingClick = {},
                onSettingToggle = { _, _ -> },
                selectedTab = HomeNavTab.More,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    @Config(sdk = [33], qualifiers = "w390dp-h1800dp")
    fun more_groups_pin_on() = captureGroups(moreHubPinOn)

    @Test
    @Config(sdk = [33], qualifiers = "w390dp-h1800dp")
    fun more_groups_pin_on_dark() = captureGroups(moreHubPinOn, darkTheme = true)

    @Test
    @Config(sdk = [33], qualifiers = "w390dp-h1640dp")
    fun more_groups_pin_off() = captureGroups(moreHubRemindersBlocked)

    @Test
    @Config(sdk = [33], qualifiers = "w390dp-h1640dp")
    fun more_groups_pin_off_dark() = captureGroups(moreHubRemindersBlocked, darkTheme = true)

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h1800dp")
    fun more_groups_compact() = captureGroups(moreHubPinOn)

    @Test
    @Config(sdk = [33], qualifiers = "w390dp-h2500dp")
    fun more_groups_font200() = captureGroups(moreHubPinOn, fontScale = 2f)

    @Test
    fun more_default_category() =
        capture {
            MoreDefaultCategoryScreen(
                selectedCategoryId = "food",
                onSelect = {},
                onBack = {},
            )
        }

    @Test
    fun more_default_category_dark() =
        capture(darkTheme = true) {
            MoreDefaultCategoryScreen(
                selectedCategoryId = "food",
                onSelect = {},
                onBack = {},
            )
        }

    @Test
    fun more_currency() =
        capture {
            MoreCurrencyScreen(
                items = previewMoreCurrencies,
                selectedCode = "USD",
                onSave = {},
                onBack = {},
            )
        }

    @Test
    fun more_currency_dark() =
        capture(darkTheme = true) {
            MoreCurrencyScreen(
                items = previewMoreCurrencies,
                selectedCode = "USD",
                onSave = {},
                onBack = {},
            )
        }

    @Test
    fun more_language() =
        capture {
            MoreLanguageScreen(
                selectedLanguage = com.arduia.expense.ui.design.AppLanguage.ENGLISH,
                onSelect = {},
                onBack = {},
            )
        }

    @Test
    fun more_language_dark() =
        capture(darkTheme = true) {
            MoreLanguageScreen(
                selectedLanguage = com.arduia.expense.ui.design.AppLanguage.ENGLISH,
                onSelect = {},
                onBack = {},
            )
        }

    @Test
    fun more_theme() =
        capture {
            MoreThemeScreen(
                selectedMode = com.arduia.expense.data.ThemeMode.SYSTEM,
                onSelect = {},
                onBack = {},
            )
        }

    @Test
    fun more_theme_dark() =
        capture(darkTheme = true) {
            MoreThemeScreen(
                selectedMode = com.arduia.expense.data.ThemeMode.SYSTEM,
                onSelect = {},
                onBack = {},
            )
        }

    @Composable
    private fun hubWith(cloud: CloudSyncRowUi) {
        MoreHubScreen(
            state = previewMoreHub.withCloud(cloud),
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
        )
    }

    @Test
    fun more_hub_cloud_pin() = capture { hubWith(previewCloudPin) }

    @Test
    fun more_hub_cloud_pin_dark() = capture(darkTheme = true) { hubWith(previewCloudPin) }

    @Test
    fun more_hub_cloud_synced() = capture { hubWith(previewCloudSynced) }

    @Test
    fun more_hub_cloud_synced_dark() = capture(darkTheme = true) { hubWith(previewCloudSynced) }
}
