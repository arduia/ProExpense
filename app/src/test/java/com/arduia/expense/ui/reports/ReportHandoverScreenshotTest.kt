package com.arduia.expense.ui.reports

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.arduia.expense.feature.reports.ui.ReportsFlowContent
import com.arduia.expense.feature.reports.ui.ReportsPageSetup
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What Reports says after the save window closed (REQ-REP-2 C23, C24). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h800dp")
@Category(ScreenshotTests::class)
class ReportHandoverScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        place: String?,
        dark: Boolean = false,
    ) {
        val outcome = ReportHandover.Outcome("May 2026 report.pdf", place, "application/pdf")
        rule.setContent {
            ProExpenseTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
                    ReportsFlowContent(ReportSample.state(), ReportsPageSetup(), false, {}, {})
                    ReportHandoverToast(ReportHandover(outcome = outcome))
                }
            }
        }
        rule.onRoot().captureRoboImageWithTolerance()
    }

    @Test fun saved() = capture(PLACE)

    @Test fun saved_dark() = capture(PLACE, dark = true)

    @Test fun not_saved() = capture(place = null)

    @Test fun not_saved_dark() = capture(place = null, dark = true)

    private companion object {
        const val PLACE = "content://documents/report"
    }
}
