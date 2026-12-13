package app.ownloft.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun formatsMinutesAndSeconds() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("0:59", formatDuration(59_999))
        assertEquals("3:05", formatDuration(185_000))
    }

    @Test
    fun formatsHours() {
        assertEquals("1:02:03", formatDuration(3_723_000))
    }

    @Test
    fun negativeIsZero() {
        assertEquals("0:00", formatDuration(-5))
    }
}
