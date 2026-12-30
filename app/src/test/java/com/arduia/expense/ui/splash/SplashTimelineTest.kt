package com.arduia.expense.ui.splash

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** REQ-ONB-1 R48, R49, R51 (C46, C48): the parts of the splash over time, and its place in every window. */
class SplashTimelineTest {
    private val end = SplashTimeline.END_MILLIS.toFloat()

    @Test
    fun c46_itStartsEmpty_andEndsFinished() {
        val start = SplashTimeline.at(0f)
        assertEquals(listOf(0f, 0f, 0f, 0f), listOf(start.rise, start.markAlpha, start.aroundAlpha, start.ring))
        assertEquals(SplashTimeline(1f, 1f, 1f, 1f, 1f), SplashTimeline.at(end))
    }

    @Test
    fun c46_theMarkArrivesFirst_thenTheRingCloses_andNothingGoesBack() {
        val arrived = SplashTimeline.at(280f)
        assertEquals(1f, arrived.rise, 0f)
        assertTrue(arrived.ring > 0f && arrived.ring < 1f)
        val moments = (0..SplashTimeline.END_MILLIS step 10).map { SplashTimeline.at(it.toFloat()) }
        moments.zipWithNext { before, after ->
            assertTrue(after.rise >= before.rise && after.ring >= before.ring && after.markAlpha >= before.markAlpha)
        }
    }

    private fun metrics(
        width: Int,
        height: Int,
        title: Int = 40,
    ) = SplashMetrics.of(width.dp, height.dp, title.dp, 24.dp)

    @Test
    fun r49_onAUsualPhone_theGroupIsCentred_and28Up() {
        listOf(427 to 952, 390 to 844, 360 to 728).forEach { (width, height) ->
            val place = metrics(width, height)
            assertEquals(280.dp, place.pictureSize)
            assertEquals(192.dp, place.markImageSize)
            val top = place.pictureTop.value + 7f / 214f * 280f
            assertEquals("$width x $height", height / 2f - 28f, (top + place.titleTop.value + 40f) / 2, 0.1f)
        }
    }

    @Test
    fun c48_shortWindow_givesUpTheWayUpFirst_thenThePicture() {
        val shorter = metrics(360, 420)
        assertEquals(280.dp, shorter.pictureSize)
        assertTrue(metrics(844, 340).pictureSize < 280.dp)
        listOf(metrics(360, 420), metrics(844, 340), metrics(360, 592, title = 160)).forEach {
            // The ring reaches 6 units over the picture.
            assertTrue("$it", it.pictureTop.value - 6f / 214f * it.pictureSize.value >= 0f)
        }
        assertEquals(96.dp, metrics(320, 150).pictureSize)
    }
}
