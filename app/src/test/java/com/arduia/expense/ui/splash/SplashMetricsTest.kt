package com.arduia.expense.ui.splash

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** REQ-ONB-1 R48, R49 (C48): the place of the splash in every window. */
class SplashMetricsTest {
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
