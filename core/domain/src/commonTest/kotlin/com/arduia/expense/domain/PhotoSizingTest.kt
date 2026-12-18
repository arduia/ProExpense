package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PhotoSizingTest {
    @Test fun landscapeIsCentreCroppedAndScaledDown() {
        val c = PhotoSizing.crop(4000, 3000)!!
        assertEquals(PhotoCrop(500, 0, 3000, 512), c)
    }

    @Test fun portraitCropsTopAndBottom() = assertEquals(PhotoCrop(0, 100, 800, 512), PhotoSizing.crop(800, 1000))

    @Test fun smallImageIsNotUpscaled() = assertEquals(300, PhotoSizing.crop(300, 400)!!.outputSide)

    @Test fun emptyImageIsRefused() = assertNull(PhotoSizing.crop(0, 10))
}
