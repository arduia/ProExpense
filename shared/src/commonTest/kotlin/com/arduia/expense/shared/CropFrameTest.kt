package com.arduia.expense.shared

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** REQ-MORE-3 R7: the square starts as large as it can, and always stays square and inside the photo. */
class CropFrameTest {
    private val portrait = CropFrame(height = 1.5f)
    private val landscape = CropFrame(height = 0.5f)
    private val middle = CropSquare(0.25f, 0.5f, 0.5f)

    private fun assertSame(
        expected: CropSquare,
        actual: CropSquare,
    ) = assertTrue(
        abs(expected.left - actual.left) < 0.001f &&
            abs(expected.top - actual.top) < 0.001f &&
            abs(expected.side - actual.side) < 0.001f,
        "expected $expected but was $actual",
    )

    @Test
    fun opensWithTheLargestCentredSquare() {
        assertSame(CropSquare(0f, 0.25f, 1f), portrait.largest())
        assertSame(CropSquare(0.25f, 0f, 0.5f), landscape.largest())
        assertSame(CropSquare(0f, 0f, 1f), CropFrame(1f).largest())
    }

    @Test
    fun moving_followsTheFinger_andStopsAtTheEdges() {
        assertSame(CropSquare(0.35f, 0.4f, 0.5f), portrait.moved(middle, 0.1f, -0.1f))
        assertSame(CropSquare(0f, 1f, 0.5f), portrait.moved(middle, -5f, 5f))
    }

    @Test
    fun everyCorner_keepsTheOppositeCornerInPlace() {
        CropCorner.entries.forEach { corner ->
            val dx = if (corner.isRight) -0.1f else 0.1f
            val dy = if (corner.isBottom) -0.1f else 0.1f
            val smaller = portrait.resized(middle, corner, dx, dy)
            assertEquals(0.4f, smaller.side, 0.001f)
            if (corner.isRight) {
                assertEquals(middle.left, smaller.left, 0.001f)
            } else {
                assertEquals(middle.left + middle.side, smaller.left + smaller.side, 0.001f)
            }
            if (corner.isBottom) {
                assertEquals(middle.top, smaller.top, 0.001f)
            } else {
                assertEquals(middle.top + middle.side, smaller.top + smaller.side, 0.001f)
            }
        }
    }

    @Test
    fun resizing_neverLeavesThePhoto_norGoesBelowTheSmallestSize() {
        assertSame(CropSquare(0.25f, 0.5f, 0.75f), portrait.resized(middle, CropCorner.BOTTOM_RIGHT, 9f, 9f))
        assertSame(CropSquare(0.5f, 0.75f, 0.25f), portrait.resized(middle, CropCorner.TOP_LEFT, 9f, 9f))
        assertEquals(0.125f, landscape.resized(landscape.largest(), CropCorner.TOP_RIGHT, -9f, 9f).side, 0.001f)
    }

    @Test
    fun scaling_worksAroundTheMiddle_andStaysInside() {
        assertSame(CropSquare(0.3f, 0.55f, 0.4f), portrait.scaled(middle, 0.8f))
        assertSame(portrait.largest(), portrait.scaled(middle, 9f))
        assertEquals(0.25f, portrait.scaled(middle, 0.01f).side, 0.001f)
    }
}
