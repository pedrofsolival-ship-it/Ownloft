package app.ownloft.data.library

import app.ownloft.TestSongs.song
import app.ownloft.data.db.PlaylistSort
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlaylistOrderingTest {

    private val a = song(1, "Zebra", artist = "Beta")
    private val b = song(2, "Árvore", artist = "Alfa")
    private val c = song(3, "maçã", artist = "Alfa")

    @Test
    fun moveItem() {
        assertEquals(listOf(3, 1, 2), PlaylistOrdering.move(listOf(1, 2, 3), 2, 0))
        assertEquals(listOf(2, 3, 1), PlaylistOrdering.move(listOf(1, 2, 3), 0, 2))
        assertEquals(listOf(1, 2, 3), PlaylistOrdering.move(listOf(1, 2, 3), 5, 0))
    }

    @Test
    fun manualOrderIsKept() {
        assertEquals(listOf(a, b, c), PlaylistOrdering.sort(listOf(a, b, c), PlaylistSort.MANUAL))
    }

    @Test
    fun sortByTitleIgnoresAccentsAndCase() {
        assertEquals(listOf(b, c, a), PlaylistOrdering.sort(listOf(a, b, c), PlaylistSort.TITLE))
    }

    @Test
    fun sortByArtistThenTitle() {
        assertEquals(listOf(b, c, a), PlaylistOrdering.sort(listOf(a, c, b), PlaylistSort.ARTIST))
    }

    @Test
    fun sortByDateAddedNewestFirst() {
        val added = mapOf(1L to 100L, 2L to 300L, 3L to 200L)
        assertEquals(listOf(b, c, a), PlaylistOrdering.sort(listOf(a, b, c), PlaylistSort.DATE_ADDED, added))
    }

    @Test
    fun startIndexUsesChosenSong() {
        assertEquals(2, PlaylistOrdering.startIndex(listOf(a, b, c), 3))
        assertEquals(0, PlaylistOrdering.startIndex(listOf(a, b, c), null))
        assertEquals(0, PlaylistOrdering.startIndex(listOf(a, b, c), 99))
    }
}
