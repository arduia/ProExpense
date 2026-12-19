package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.ui.PlanRecapCard
import com.arduia.expense.feature.plan.ui.preview.PlanRecapUi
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

// REQ-PLN-1 E9 / REQ-PLN-2 T10 — closed recap card.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h300dp")
@Category(ScreenshotTests::class)
class PlanRecapScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val recap = PlanRecapUi(7, "Catering", "$850", "$242.50")

    @Test
    fun recapCard() {
        rule.setContent {
            ProExpenseTheme { Box(Modifier.padding(16.dp)) { PlanRecapCard(recap) } }
        }
        rule.onRoot().captureRoboImageWithTolerance()
    }
}
