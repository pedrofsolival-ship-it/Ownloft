package app.ownloft.data.library

import app.ownloft.TestSongs.song
import app.ownloft.data.db.PlaylistSummary
import app.ownloft.ui.OwnloftViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LibraryTest {

    private val songs = listOf(
        song(1, "Faixa 2", album = "Disco A", albumId = 10, artist = "Ana", artistId = 100, track = 2, folder = "Music/A/"),
        song(2, "Faixa 1", album = "Disco A", albumId = 10, artist = "Ana", artistId = 100, track = 1, folder = "Music/A/"),
        song(3, "Outra", album = "Disco B", albumId = 20, artist = "Bruno", artistId = 200, track = 1, folder = "Download/"),
    )

    @Test
    fun groupsAlbumsArtistsAndFolders() {
        val lib = Library.build(songs)
        assertEquals(2, lib.albums.size)
        assertEquals(listOf(2L, 1L), lib.album(10)!!.songs.map { it.id }) // ordem das faixas
        assertEquals(2, lib.artists.size)
        assertEquals(1, lib.artist(100)!!.albumCount)
        assertEquals(setOf("Music/A/", "Download/"), lib.folders.map { it.path }.toSet())
        assertEquals("A", lib.folder("Music/A/")!!.name)
    }

    @Test
    fun discAndTrackNumbers() {
        assertEquals(1, Library.discOf(1003))
        assertEquals(3, Library.trackOf(1003))
        assertEquals(0, Library.discOf(7))
    }

    @Test
    fun searchFindsSongsAlbumsArtistsAndPlaylists() {
        val lib = Library.build(songs)
        val playlists = listOf(PlaylistSummary(1, "Viagem", "para o carro", null, 0))
        val r = OwnloftViewModel.search("ana", lib, playlists)
        assertEquals(2, r.songs.size)
        assertEquals(1, r.artists.size)
        assertTrue(OwnloftViewModel.search("carro", lib, playlists).playlists.isNotEmpty())
        assertTrue(OwnloftViewModel.search("", lib, playlists).isEmpty)
    }
}
