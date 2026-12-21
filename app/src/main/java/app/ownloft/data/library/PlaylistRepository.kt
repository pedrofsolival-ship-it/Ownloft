package app.ownloft.data.library

import app.ownloft.data.db.PlaylistDao
import app.ownloft.data.db.PlaylistEntity
import app.ownloft.data.db.PlaylistSongEntity
import app.ownloft.data.db.PlaylistSummary
import kotlinx.coroutines.flow.Flow

class PlaylistRepository(
    private val dao: PlaylistDao,
    private val covers: CoverStore,
) {
    val summaries: Flow<List<PlaylistSummary>> = dao.observeSummaries()

    val allEntries: Flow<List<PlaylistSongEntity>> = dao.observeAllEntries()

    fun playlist(id: Long): Flow<PlaylistEntity?> = dao.observePlaylist(id)

    fun entries(id: Long): Flow<List<PlaylistSongEntity>> = dao.observeEntries(id)

    suspend fun get(id: Long): PlaylistEntity? = dao.getPlaylist(id)

    suspend fun entriesNow(id: Long): List<PlaylistSongEntity> = dao.getEntries(id)

    suspend fun create(name: String, description: String = "", songIds: List<Long> = emptyList()): Long {
        val id = dao.insertPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))
        if (songIds.isNotEmpty()) dao.appendSongs(id, songIds)
        return id
    }

    suspend fun update(playlist: PlaylistEntity) =
        dao.updatePlaylist(playlist.copy(updatedAt = System.currentTimeMillis()))

    suspend fun rename(id: Long, name: String, description: String) {
        val p = dao.getPlaylist(id) ?: return
        update(p.copy(name = name.trim(), description = description.trim()))
    }

    suspend fun delete(id: Long) {
        dao.getPlaylist(id)?.coverPath?.let { covers.delete(it) }
        dao.deletePlaylist(id)
    }

    suspend fun addSongs(id: Long, songIds: List<Long>) = dao.appendSongs(id, songIds)

    suspend fun removeSong(id: Long, songId: Long) {
        dao.removeSong(id, songId)
        val p = dao.getPlaylist(id)
        if (p?.startSongId == songId) update(p.copy(startSongId = null))
    }

    /** Esquece musicas que ja nao existem (apagadas do telemovel). */
    suspend fun forgetSongs(songIds: List<Long>) {
        if (songIds.isEmpty()) return
        dao.deleteSongEntries(songIds)
        dao.clearStartSongs(songIds)
    }

    suspend fun reorder(id: Long, orderedEntryIds: List<Long>) = dao.reorder(id, orderedEntryIds)

    /** Guarda uma imagem escolhida pelo utilizador como capa/fundo da playlist. */
    suspend fun setCover(id: Long, source: android.net.Uri): Boolean {
        val p = dao.getPlaylist(id) ?: return false
        val path = covers.importImage(source, "playlist_$id") ?: return false
        p.coverPath?.let { covers.delete(it) }
        update(p.copy(coverPath = path))
        return true
    }

    suspend fun removeCover(id: Long) {
        val p = dao.getPlaylist(id) ?: return
        p.coverPath?.let { covers.delete(it) }
        update(p.copy(coverPath = null))
    }
}
