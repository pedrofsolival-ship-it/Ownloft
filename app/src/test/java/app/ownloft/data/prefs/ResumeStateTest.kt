package app.ownloft.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Test

class ResumeStateTest {
    @Test
    fun idsRoundTrip() {
        val ids = listOf(5L, 42L, 7L)
        assertEquals(ids, ResumeState.decodeIds(ResumeState.encodeIds(ids)))
    }

    @Test
    fun invalidTextIsIgnored() {
        assertEquals(listOf(1L, 3L), ResumeState.decodeIds("1,x,,3"))
        assertEquals(emptyList<Long>(), ResumeState.decodeIds(null))
    }

    @Test
    fun queueIsCapped() {
        val many = (1L..(ResumeState.MAX_ITEMS + 10L)).toList()
        assertEquals(ResumeState.MAX_ITEMS, ResumeState.decodeIds(ResumeState.encodeIds(many)).size)
    }
}
