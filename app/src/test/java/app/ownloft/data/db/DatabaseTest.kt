package app.ownloft.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DatabaseTest {
    private lateinit var db: OwnloftDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, OwnloftDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun playlistLifecycle() = runTest {
        val dao = db.playlistDao()
        val id = dao.insertPlaylist(PlaylistEntity(name = "Viagem", repeatMode = RepeatModes.ONE, shuffle = true))
        dao.appendSongs(id, listOf(10, 20, 30, 20))
        assertEquals(listOf(10L, 20L, 30L), dao.getEntries(id).map { it.songId })

        // Reordenar: 30 passa para o inicio.
        val entries = dao.getEntries(id)
        dao.reorder(id, listOf(entries[2].entryId, entries[0].entryId, entries[1].entryId))
        assertEquals(listOf(30L, 10L, 20L), dao.getEntries(id).map { it.songId })

        // Remover renumera as posicoes.
        dao.removeSong(id, 10)
        assertEquals(listOf(0, 1), dao.getEntries(id).map { it.position })
        assertEquals(listOf(30L, 20L), dao.getEntries(id).map { it.songId })

        val summary = dao.observeSummaries().first().single()
        assertEquals(2, summary.songCount)
        assertTrue(summary.updatedAt > 0)
        assertEquals(listOf(30L, 20L), dao.observeAllEntries().first().map { it.songId })
        val stored = dao.getPlaylist(id)!!
        assertEquals(RepeatModes.ONE, stored.repeatMode)
        assertTrue(stored.shuffle)

        dao.updatePlaylist(stored.copy(name = "Férias", coverPath = "/x.jpg", startSongId = 20))
        assertEquals("Férias", dao.getPlaylist(id)!!.name)
        assertEquals(20L, dao.getPlaylist(id)!!.startSongId)

        dao.deletePlaylist(id)
        assertNull(dao.getPlaylist(id))
        assertTrue(dao.getEntries(id).isEmpty())
    }

    @Test
    fun recentAndMostPlayed() = runTest {
        val plays = db.playEventDao()
        plays.insert(PlayEventEntity(songId = 1, playedAt = 100))
        plays.insert(PlayEventEntity(songId = 2, playedAt = 200))
        plays.insert(PlayEventEntity(songId = 1, playedAt = 300))
        plays.insert(PlayEventEntity(songId = 3, playedAt = 400))

        assertEquals(listOf(3L, 1L, 2L), plays.observeRecent(10).first())
        assertEquals(3, plays.observeAllPlayCounts().first().size)
        val most = plays.observeMostPlayed(10).first()
        assertEquals(1L, most.first().songId)
        assertEquals(2, most.first().plays)
    }

    @Test
    fun favorites() = runTest {
        val fav = db.favoriteDao()
        fav.add(FavoriteEntity(songId = 5))
        fav.add(FavoriteEntity(songId = 5))
        assertEquals(listOf(5L), fav.observeIds().first())
        fav.remove(5)
        assertTrue(fav.observeIds().first().isEmpty())
    }

    @Test
    fun forgettingDeletedSongsCleansEverything() = runTest {
        val playlists = db.playlistDao()
        val id = playlists.insertPlaylist(PlaylistEntity(name = "Mix", startSongId = 20))
        playlists.appendSongs(id, listOf(10, 20, 30))
        db.favoriteDao().add(FavoriteEntity(songId = 20))
        db.favoriteDao().add(FavoriteEntity(songId = 30))
        db.playEventDao().insert(PlayEventEntity(songId = 20))
        db.playEventDao().insert(PlayEventEntity(songId = 30))

        playlists.deleteSongEntries(listOf(20))
        playlists.clearStartSongs(listOf(20))
        db.favoriteDao().removeAll(listOf(20))
        db.playEventDao().deleteForSongs(listOf(20))

        assertEquals(listOf(10L, 30L), playlists.getEntries(id).map { it.songId })
        assertNull(playlists.getPlaylist(id)!!.startSongId)
        assertEquals(listOf(30L), db.favoriteDao().observeIds().first())
        assertEquals(listOf(30L), db.playEventDao().observeRecent(10).first())
    }
}
