package com.arduia.expense.ui.design

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bugfix guard (2026-07): [sheetHeightCap] used to be `maxHeight * fraction - imeHeight`, which
 * shrinks the sheet by the keyboard's full height on top of a cap already below the full screen —
 * with a typical ~40% keyboard and the 0.78 max-height fraction, the visible sheet collapsed to
 * roughly half the screen instead of filling the room actually left above the keyboard.
 */
class BottomSheetTest {
    @Test
    fun noKeyboard_capIsFractionOfFullHeight() {
        val cap = sheetHeightCap(maxHeight = 800.dp, imeHeight = 0.dp, fraction = 0.78f)

        assertEquals(624.dp, cap)
    }

    @Test
    fun openKeyboard_capIsFractionOfRemainingHeight_notFractionMinusKeyboard() {
        val cap = sheetHeightCap(maxHeight = 800.dp, imeHeight = 300.dp, fraction = 0.78f)

        // (800 - 300) * 0.78, not (800 * 0.78) - 300 — the old formula would give 324.dp here.
        assertEquals(390.dp, cap)
    }

    @Test
    fun openKeyboard_neverOverflowsAboveTheScreen() {
        val maxHeight = 800.dp
        val imeHeight = 300.dp

        val cap = sheetHeightCap(maxHeight = maxHeight, imeHeight = imeHeight, fraction = 0.94f)

        assertTrue(
            "sheet content ($cap) plus keyboard ($imeHeight) must fit within the screen ($maxHeight)",
            cap + imeHeight <= maxHeight,
        )
    }

    @Test
    fun keyboardTallerThanBudget_capClampsToZero_insteadOfGoingNegative() {
        val cap = sheetHeightCap(maxHeight = 800.dp, imeHeight = 900.dp, fraction = 0.78f)

        assertEquals(0.dp, cap)
    }

    @Test
    fun keyboardOpening_capSettlesOnceAtItsTarget_insteadOfShrinkingEveryFrame() {
        val frames = listOf(0.dp, 60.dp, 150.dp, 240.dp, 300.dp)

        val caps = frames.map { sheetHeightCap(800.dp, sheetImeReserve(current = it, target = 300.dp), 0.94f) }

        assertEquals(1, caps.distinct().size)
    }

    @Test
    fun keyboardClosing_capFollowsTheKeyboardDown_soTheSheetNeverOverflows() {
        val frames = listOf(300.dp, 200.dp, 80.dp, 0.dp)

        frames.forEach { ime ->
            val cap = sheetHeightCap(800.dp, sheetImeReserve(current = ime, target = 0.dp), 0.94f)
            assertTrue("cap $cap + keyboard $ime fits 800dp", cap + ime <= 800.dp)
        }
    }

    // The New item sheet looked cut short with the keyboard open: it takes the full fraction of what is left.
    @Test
    fun sheetHeightFraction_keyboardOpenUsesTheFullFraction() {
        assertEquals(0.94f, sheetHeightFraction(fullHeight = false, imeOpen = true, normal = 0.78f, full = 0.94f))
        assertEquals(0.78f, sheetHeightFraction(fullHeight = false, imeOpen = false, normal = 0.78f, full = 0.94f))
        assertEquals(0.94f, sheetHeightFraction(fullHeight = true, imeOpen = false, normal = 0.78f, full = 0.94f))
    }
}
