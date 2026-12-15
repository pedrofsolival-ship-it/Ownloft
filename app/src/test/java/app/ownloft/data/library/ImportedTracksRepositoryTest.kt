package app.ownloft.data.library

import app.ownloft.data.db.ImportedTrackEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ImportedTracksRepositoryTest {

    @Test
    fun audioIsDetectedByMimeOrExtension() {
        assertTrue(ImportedTracksRepository.isAudioFile("audio/mpeg", "a.mp3"))
        assertTrue(ImportedTracksRepository.isAudioFile("application/octet-stream", "faixa.FLAC"))
        assertTrue(ImportedTracksRepository.isAudioFile(null, "x.opus"))
        assertTrue(ImportedTracksRepository.isAudioFile("application/ogg", "x.ogg"))
        assertFalse(ImportedTracksRepository.isAudioFile("image/jpeg", "capa.jpg"))
        assertFalse(ImportedTracksRepository.isAudioFile("application/octet-stream", "notas.txt"))
        assertFalse(ImportedTracksRepository.isAudioFile("application/octet-stream", "semextensao"))
        assertFalse(ImportedTracksRepository.isAudioFile(null, null))
    }

    @Test
    fun groupIdsAreNegativeStableAndCaseInsensitive() {
        val a = ImportedTracksRepository.groupId("Disco A")
        assertTrue(a < 0)
        assertEquals(a, ImportedTracksRepository.groupId("disco a"))
        assertNotEquals(a, ImportedTracksRepository.groupId("Disco B"))
        assertTrue(ImportedTracksRepository.groupId("") < 0)
    }

    @Test
    fun importedSongsUseNegativeIdsAndKeepMetadata() {
        val entity = ImportedTrackEntity(
            id = 7,
            uri = "content://com.android.externalstorage.documents/tree/primary%3AMusic/document/primary%3AMusic%2Fa.mp3",
            title = "Canção",
            artist = "Ana",
            album = "Disco A",
            durationMs = 123_000,
            trackNumber = 3,
            folder = "Music/Rock/",
            addedAt = 5_000,
        )
        val song = ImportedTracksRepository.toSong(entity)
        assertEquals(-7L, song.id)
        assertEquals("Canção", song.title)
        assertEquals("Ana", song.artist)
        assertEquals("Disco A", song.album)
        assertEquals(123_000L, song.durationMs)
        assertEquals("Music/Rock/", song.folderPath)
        assertEquals("Rock", song.folderName)
        assertEquals(5L, song.dateAddedSec)
        assertEquals(entity.uri, song.uri.toString())
    }

    @Test
    fun songsOfTheSameImportedAlbumAreGrouped() {
        fun entity(id: Long, title: String) = ImportedTrackEntity(
            id = id, uri = "content://x/$id", title = title, artist = "Ana", album = "Disco A", folder = "Music/",
        )
        val songs = listOf(entity(1, "Um"), entity(2, "Dois")).map { ImportedTracksRepository.toSong(it) }
        val lib = Library.build(songs)
        assertEquals(1, lib.albums.size)
        assertEquals(1, lib.artists.size)
        assertEquals(2, lib.albums.first().songs.size)
        assertEquals(songs[0], lib.song(-1))
    }
}
