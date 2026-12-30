package com.arduia.expense.ui.splash

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** US-ONB-5 Scenario 7 (REQ-ONB-1 R57; C56): the place of the splash in every window. */
class SplashMetricsTest {
    private fun metrics(
        height: Int,
        title: Int = 46,
    ) = SplashMetrics.of(height.dp, title.dp)

    @Test
    fun r57_onAUsualPhone_logoAndNameAreOneGroup_inTheExactMiddle() {
        listOf(952, 844, 640).forEach { height ->
            val place = metrics(height)
            assertEquals(92.dp, place.markSize)
            assertEquals(22f, (place.titleTop - place.markTop - place.markSize).value, 0.01f)
            assertEquals("$height", height / 2f, (place.markTop + place.titleTop + 46.dp).value / 2, 0.01f)
        }
    }

    @Test
    fun c56_shortWindow_makesTheLogoSmaller_thenTheGap_andCutsNothing() {
        assertEquals(68.dp, metrics(200).markSize)
        assertEquals(48.dp, metrics(170).markSize)
        assertTrue((metrics(170).titleTop - metrics(170).markTop) < 70.dp)
        listOf(metrics(200) to 200, metrics(170) to 170).forEach { (place, height) ->
            assertTrue("$place", place.markTop >= 32.dp || place.markSize == 48.dp)
            assertTrue("$place", place.markTop >= 0.dp && place.titleTop + 46.dp <= height.dp)
        }
    }
}
