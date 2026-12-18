package com.kineapps.flutter_image_utilities

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageUtilsTest {
    @Test
    fun getSampleSize_sourceSmallerThanMaximum() {
        assertEquals(1, getSampleSize(Size(800, 600), Size(1920, 1080)))
    }

    @Test
    fun getSampleSize_sourceEqualToMaximum() {
        assertEquals(1, getSampleSize(Size(1920, 1080), Size(1920, 1080)))
    }

    @Test
    fun getSampleSize_noMaximum() {
        assertEquals(1, getSampleSize(Size(4000, 3000), Size(null, null)))
    }

    @Test
    fun getSampleSize_onlyOneMaximum() {
        assertEquals(4, getSampleSize(Size(4000, 3000), Size(1000, null)))
        assertEquals(4, getSampleSize(Size(4000, 3000), Size(null, 750)))
    }

    @Test
    fun getSampleSize_exactPowerOfTwo() {
        assertEquals(2, getSampleSize(Size(3840, 2160), Size(1920, 1080)))
        assertEquals(8, getSampleSize(Size(8000, 6000), Size(1000, 750)))
    }

    @Test
    fun getSampleSize_roundsDownToPowerOfTwo() {
        assertEquals(1, getSampleSize(Size(3839, 2159), Size(1920, 1080)))
        assertEquals(2, getSampleSize(Size(3000, 2000), Size(1000, 1000)))
        assertEquals(4, getSampleSize(Size(7999, 5999), Size(1000, 1000)))
    }

    @Test
    fun getSampleSize_usesTheMoreLimitingMaximum() {
        assertEquals(8, getSampleSize(Size(4000, 3000), Size(4000, 375)))
        assertEquals(8, getSampleSize(Size(4000, 3000), Size(500, 3000)))
    }

    @Test
    fun getSampleSize_sampledSizeIsNotSmallerThanDestination() {
        val maxSize = Size(200, 400)
        for (width in 1..2000 step 7) {
            for (height in 1..2000 step 11) {
                val sourceSize = Size(width, height)
                val sampleSize = getSampleSize(sourceSize, maxSize)
                val destinationSize = getDestinationSize(sourceSize, maxSize, false)
                assertTrue("$sourceSize", width / sampleSize >= destinationSize.width!!)
                assertTrue("$sourceSize", height / sampleSize >= destinationSize.height!!)
            }
        }
    }

    @Test
    fun getDestinationSize_scalesDownToFitMaximum() {
        assertEquals(Size(1920, 1080), getDestinationSize(Size(3840, 2160), Size(1920, 1200), false))
        assertEquals(Size(1000, 750), getDestinationSize(Size(4000, 3000), Size(1000, null), false))
        assertEquals(Size(1000, 750), getDestinationSize(Size(4000, 3000), Size(null, 750), false))
    }

    @Test
    fun getDestinationSize_scalesUpOnlyWhenAllowed() {
        assertEquals(Size(1024, 768), getDestinationSize(Size(1024, 768), Size(1920, 1080), false))
        assertEquals(Size(1440, 1080), getDestinationSize(Size(1024, 768), Size(1920, 1080), true))
    }

    @Test
    fun getDestinationSize_keepsSourceSize() {
        assertEquals(Size(1920, 1080), getDestinationSize(Size(1920, 1080), Size(1920, 1080), true))
        assertEquals(Size(4000, 3000), getDestinationSize(Size(4000, 3000), Size(null, null), false))
    }
}
