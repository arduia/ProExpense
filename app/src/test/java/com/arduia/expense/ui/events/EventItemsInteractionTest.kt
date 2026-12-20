package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.plan.ui.events.EventItemUi
import com.arduia.expense.feature.plan.ui.events.EventItemsSection
import com.arduia.expense.feature.plan.ui.events.previewEventItems
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// REQ-PLN-1 E3, E5, E7 — tapping a row opens it for editing; a closed plan makes rows read-only.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class EventItemsInteractionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun tappingATitleOpensThatItem() {
        var edited: EventItemUi? = null
        rule.setContent {
            ProExpenseTheme {
                EventItemsSection(
                    previewEventItems,
                    readOnly = false,
                    onToggle = {},
                    onEdit = { edited = it },
                    onAdd = {},
                )
            }
        }
        rule.onNodeWithText("Catering").performClick()
        assertEquals("2", edited?.id)
    }

    @Test
    fun readOnlyPlanDoesNotOpenItems() {
        var edited: EventItemUi? = null
        rule.setContent {
            ProExpenseTheme {
                EventItemsSection(
                    previewEventItems,
                    readOnly = true,
                    onToggle = {},
                    onEdit = { edited = it },
                    onAdd = {},
                )
            }
        }
        rule.onNodeWithText("Catering").performClick()
        assertEquals(null, edited)
    }
}
