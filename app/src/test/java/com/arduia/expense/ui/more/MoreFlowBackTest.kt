package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-NAV-1 C2 (R3, R4): back from a More sub-screen returns to the More hub, not Home. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class MoreFlowBackTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun systemBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun c2_languageStep_systemBack_returnsToHub() {
        var tabChanges = 0
        rule.setContent {
            KoinApplication(application = { modules(moreFlowTestModule()) }) {
                ProExpenseTheme {
                    MoreFlow(
                        features = FeatureUiRegistry(),
                        selectedTab = HomeNavTab.More,
                        onTabSelected = { tabChanges++ },
                        onAddClick = {},
                        onDebtClick = {},
                        onSharedClick = {},
                        pinConfigured = false,
                    )
                }
            }
        }
        rule.onNodeWithText("Language").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithText("ไทย").assertIsDisplayed()

        systemBack()
        rule.waitForIdle()

        rule.onNodeWithText("ไทย").assertDoesNotExist()
        rule.onNodeWithText("Language").assertIsDisplayed()
        assert(tabChanges == 0) { "back from a sub-step must not switch tabs" }
    }
}
