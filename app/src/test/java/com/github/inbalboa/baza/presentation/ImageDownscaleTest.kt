package com.github.inbalboa.baza.presentation

import com.github.inbalboa.baza.presentation.component.note.downscale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageDownscaleTest {

    @Test
    fun smallImagesStayAndBigOnesShrinkUnderTheDrawLimit() {
        assertEquals(1.0, downscale(800, 600, maxWidth = 1080), 0.0)
        assertEquals(0.5, downscale(2160, 1000, maxWidth = 1080), 1e-9)
        // A 50 MP photo and a long screenshot: narrow enough for the width, still too many pixels to draw
        for ([width, height] in listOf(8160 to 6120, 1080 to 40_000)) {
            val scale = downscale(width, height, maxWidth = 10_000)
            assertTrue("$width × $height", width * scale * height * scale * 8 <= 100 shl 20)
        }
    }
}
