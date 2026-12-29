package com.arduia.expense.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.onboarding.ui.OnboardingScreenContent
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** US-ONB-1 Scenario 12 (REQ-ONB-1 R42, R44, R45; C40–C42): the lifetime-free features by name. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class LifetimeFreeCardTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val english =
        listOf("Quick Log", "Journal", "Budgets and events", "Splits and loans", "Reports", "PIN and backup")

    private fun show(fontScale: Float = 1f) =
        rule.setContent {
            ProExpenseTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    OnboardingScreenContent(onGetStarted = {})
                }
            }
        }

    private fun bounds(name: String) = rule.onNodeWithText(name).getUnclippedBoundsInRoot()

    private fun startsOf(names: List<String>) = names.map { Math.round(bounds(it).left.value) }.distinct()

    private fun assertReadableInFull(names: List<String>) =
        names.forEach { name ->
            rule.onNodeWithText(name).performScrollTo().assertIsDisplayed()
            val layouts = mutableListOf<TextLayoutResult>()
            rule
                .onNodeWithText(name)
                .fetchSemanticsNode()
                .config[SemanticsActions.GetTextLayoutResult]
                .action
                ?.invoke(layouts)
            val text = layouts.single()
            // hasVisualOverflow compares with the width on offer and is true for any short text here.
            repeat(text.lineCount) { line ->
                assertTrue(name, text.getLineRight(line) <= text.size.width + 1)
                assertFalse(name, text.isLineEllipsized(line))
            }
            assertTrue(name, text.getLineBottom(text.lineCount - 1) <= text.size.height + 1)
        }

    @Test
    fun c40_sixNames_rowByRow_inTheAgreedOrder() {
        show()
        english.forEach { rule.onNodeWithText(it).assertIsDisplayed() }
        val places = english.map { bounds(it) }
        assertEquals(english, english.sortedWith(compareBy({ bounds(it).top }, { bounds(it).left })))
        listOf(0, 2, 4).forEach { assertEquals(places[it].top, places[it + 1].top) }
        assertEquals(2, startsOf(english).size)
    }

    @Test
    fun c41_theListOnlyInforms() {
        show()
        (english + "Core features are lifetime free. No ads.").forEach { name ->
            rule.onNodeWithText(name).assertHasNoClickAction().performClick()
        }
        rule.onNodeWithText("Welcome").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun c42_aSmallPhone_showsTheWholeListWithoutScrolling() {
        show()
        val scroll = rule.onNode(SemanticsMatcher.keyIsDefined(VerticalScrollAxisRange))
        assertEquals(
            0f,
            scroll
                .fetchSemanticsNode()
                .config[VerticalScrollAxisRange]
                .maxValue(),
        )
        assertEquals(2, startsOf(english).size)
    }

    @Test
    @Config(sdk = [33], qualifiers = "w320dp-h568dp")
    fun c42_theSmallestPhone_everyNameCanBeRead() {
        show()
        assertReadableInFull(english)
    }

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h728dp")
    fun c42_somewhatLargerText_everyNameCanBeRead() {
        show(fontScale = 1.3f)
        assertReadableInFull(english)
    }

    @Test
    fun c42_largeText_oneColumn_everyNameCanBeRead() {
        show(fontScale = 2f)
        assertEquals(1, startsOf(english).size)
        assertReadableInFull(english)
    }

    @Test
    @Config(sdk = [33], qualifiers = "th-w360dp-h728dp")
    fun c42_thai_everyNameCanBeRead() {
        show()
        assertReadableInFull(
            listOf("บันทึกด่วน", "บันทึก", "งบประมาณและกิจกรรม", "หารบิลและเงินยืม", "รายงาน", "PIN และข้อมูลสำรอง"),
        )
    }

    @Test
    @Config(sdk = [33], qualifiers = "my-w390dp-h844dp")
    fun c42_burmese_keepsTwoColumnsOnAUsualPhone() {
        show()
        assertEquals(bounds("အမြန်မှတ်တမ်းတင်ခြင်း").top, bounds("မှတ်တမ်း").top)
    }

    @Test
    @Config(sdk = [33], qualifiers = "my-w360dp-h728dp")
    fun c42_burmese_everyNameCanBeRead() {
        show()
        assertReadableInFull(
            listOf(
                "အမြန်မှတ်တမ်းတင်ခြင်း",
                "မှတ်တမ်း",
                "ဘတ်ဂျက်နှင့် ပွဲများ",
                "ဘေလ်ခွဲခြင်း၊ ချေးငွေ",
                "အစီရင်ခံစာ",
                "PIN နှင့် ဘက်ခ်အပ်",
            ),
        )
    }
}
