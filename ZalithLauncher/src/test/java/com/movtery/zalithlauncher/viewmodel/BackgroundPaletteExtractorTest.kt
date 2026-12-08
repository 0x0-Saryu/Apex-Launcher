package com.movtery.zalithlauncher.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundPaletteExtractorTest {
    @Test
    fun returnsNullForEmptyOrTransparentPixels() {
        assertNull(extractSeedColorFromArgb(intArrayOf()))
        assertNull(extractSeedColorFromArgb(intArrayOf(0x00FF0000, 0x2000FF00)))
    }

    @Test
    fun prefersVibrantWallpaperAccentOverDarkGrayBackdrop() {
        val darkGray = 0xFF1A1A1E.toInt()
        val warmCrimson = 0xFFD93848.toInt()
        val pixels = IntArray(100) { idx ->
            if (idx < 75) darkGray else warmCrimson
        }

        val seed = extractSeedColorFromArgb(pixels)
        assertNotNull(seed)
        val r = (seed!! ushr 16) and 0xFF
        val g = (seed ushr 8) and 0xFF
        val b = seed and 0xFF
        assertTrue("Expected crimson-dominant red channel, got ($r,$g,$b)", r > 180 && r > g + 80 && r > b + 80)
    }

    @Test
    fun fallsBackCleanlyForMonochromeImage() {
        val midGray = 0xFF646464.toInt()
        val pixels = IntArray(16) { midGray }
        val seed = extractSeedColorFromArgb(pixels)
        assertEquals(midGray, seed)
    }
}
