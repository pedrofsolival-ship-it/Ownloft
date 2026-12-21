package app.ownloft.data.library

import app.ownloft.TestSongs.song
import app.ownloft.data.db.PlaylistSongEntity
import app.ownloft.data.db.PlaylistSummary
import app.ownloft.data.db.SongPlayCount
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeContentTest {
    private val songs = listOf(
        song(1, "Um", albumId = 1, artistId = 1, dateAdded = 10),
        song(2, "Dois", albumId = 1, artistId = 1, dateAdded = 30),
        song(3, "Tres", albumId = 2, artistId = 2, artist = "Outra", dateAdded = 20),
    )
    private val library = Library.build(songs)

    private fun playlist(id: Long, updated: Long) = PlaylistSummary(id, "P$id", "", null, 0, updated)

    @Test
    fun quickAccessPutsFavouritesThenRecentPlaylistsThenAlbums() {
        val items = QuickAccess.build(true, listOf(playlist(1, 1), playlist(2, 5)), listOf(songs[2], songs[0]), library)
        assertEquals(QuickItem.Favorites, items[0])
        assertEquals(2L, (items[1] as QuickItem.OfPlaylist).playlist.id)
        assertEquals(2L, (items[3] as QuickItem.OfAlbum).album.id)
        assertEquals(5, items.size)
    }

    @Test
    fun quickAccessRespectsTheLimit() {
        val many = (1L..20L).map { playlist(it, it) }
        assertEquals(8, QuickAccess.build(true, many, songs, library).size)
    }

    @Test
    fun coversSkipRepeatedAlbumsAndMissingSongs() {
        val entries = listOf(99L, 2L, 1L, 3L).mapIndexed { i, id ->
            PlaylistSongEntity(entryId = i + 1L, playlistId = 7, songId = id, position = i)
        }
        assertEquals(listOf(2L, 3L), PlaylistCovers.build(entries, library)[7L]!!.map { it.id })
    }

    @Test
    fun statsAddPlaysByArtistAndIgnoreUnknownSongs() {
        val counts = listOf(SongPlayCount(1, 2), SongPlayCount(2, 3), SongPlayCount(3, 4), SongPlayCount(99, 50))
        val stats = ListeningStats.build(counts, library)
        assertEquals(9, stats.totalPlays)
        assertEquals(3L, stats.songs.first().first.id)
        assertEquals(1L, stats.artists.first().artistId)
        assertEquals(5, stats.artists.first().plays)
    }

    @Test
    fun librarySortByRecent() {
        assertEquals(listOf(2L, 3L, 1L), LibrarySort.songs(library.songs, byName = false).map { it.id })
        assertEquals(listOf(2L, 1L), LibrarySort.playlists(listOf(playlist(1, 1), playlist(2, 5)), byName = false).map { it.id })
    }
}
