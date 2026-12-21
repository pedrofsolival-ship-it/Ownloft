package app.ownloft.data.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkColorTest {
    @Test
    fun vividPixelsDominateGreyOnes() {
        val red = 0xFFC02020.toInt()
        val grey = 0xFF808080.toInt()
        val result = ArtworkColor.dominant(intArrayOf(red, grey, grey))
        assertTrue(((result shr 16) and 0xFF) > ((result shr 8) and 0xFF) + 40)
    }

    @Test
    fun transparentOrEmptyUsesFallback() {
        assertEquals(ArtworkColor.FALLBACK, ArtworkColor.dominant(IntArray(0)))
        assertEquals(ArtworkColor.FALLBACK, ArtworkColor.dominant(intArrayOf(0x00FFFFFF)))
    }

    @Test
    fun backdropKeepsWhiteTextReadable() {
        val dark = ArtworkColor.backdrop(0xFFFFFFFF.toInt())
        val contrast = 1.05 / (ArtworkColor.luminance(dark) + 0.05)
        assertTrue(contrast >= 4.5)
        assertEquals(ArtworkColor.FALLBACK, ArtworkColor.backdrop(0xFF000000.toInt()))
    }
}
