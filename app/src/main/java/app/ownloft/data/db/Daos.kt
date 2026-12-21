package app.ownloft.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {

    @Query(
        """
        SELECT p.id, p.name, p.description, p.coverPath, p.updatedAt,
               (SELECT COUNT(*) FROM playlist_songs s WHERE s.playlistId = p.id) AS songCount
        FROM playlists p ORDER BY p.name COLLATE NOCASE
        """,
    )
    fun observeSummaries(): Flow<List<PlaylistSummary>>

    /** Todas as entradas de todas as playlists (para as capas em mosaico). */
    @Query("SELECT * FROM playlist_songs ORDER BY playlistId, position")
    fun observeAllEntries(): Flow<List<PlaylistSongEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun observePlaylist(id: Long): Flow<PlaylistEntity?>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun getPlaylist(id: Long): PlaylistEntity?

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position")
    fun observeEntries(playlistId: Long): Flow<List<PlaylistSongEntity>>

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position")
    suspend fun getEntries(playlistId: Long): List<PlaylistSongEntity>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntries(entries: List<PlaylistSongEntity>)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun deleteEntry(playlistId: Long, songId: Long)

    @Query("UPDATE playlist_songs SET position = :position WHERE entryId = :entryId")
    suspend fun setPosition(entryId: Long, position: Int)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun maxPosition(playlistId: Long): Int

    /** Tira as musicas indicadas de todas as playlists (por exemplo, depois de apagadas do telemovel). */
    @Query("DELETE FROM playlist_songs WHERE songId IN (:songIds)")
    suspend fun deleteSongEntries(songIds: List<Long>)

    @Query("UPDATE playlists SET startSongId = NULL WHERE startSongId IN (:songIds)")
    suspend fun clearStartSongs(songIds: List<Long>)

    @Query("UPDATE playlists SET updatedAt = :time WHERE id = :id")
    suspend fun touch(id: Long, time: Long = System.currentTimeMillis())

    /** Acrescenta faixas ao fim, ignorando as que ja estao na playlist. */
    @Transaction
    suspend fun appendSongs(playlistId: Long, songIds: List<Long>) {
        val existing = getEntries(playlistId).map { it.songId }.toSet()
        var next = maxPosition(playlistId) + 1
        val toInsert = songIds.distinct().filterNot { it in existing }.map {
            PlaylistSongEntity(playlistId = playlistId, songId = it, position = next++)
        }
        insertEntries(toInsert)
        touch(playlistId)
    }

    /** Remove uma faixa e volta a numerar as posicoes de forma continua. */
    @Transaction
    suspend fun removeSong(playlistId: Long, songId: Long) {
        deleteEntry(playlistId, songId)
        getEntries(playlistId).forEachIndexed { index, entry ->
            if (entry.position != index) setPosition(entry.entryId, index)
        }
        touch(playlistId)
    }

    /** Grava uma nova ordem (lista de entryId pela ordem pretendida). */
    @Transaction
    suspend fun reorder(playlistId: Long, orderedEntryIds: List<Long>) {
        orderedEntryIds.forEachIndexed { index, entryId -> setPosition(entryId, index) }
        touch(playlistId)
    }
}

@Dao
interface FavoriteDao {
    @Query("SELECT songId FROM favorites ORDER BY addedAt DESC")
    fun observeIds(): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE songId = :songId")
    suspend fun remove(songId: Long)

    @Query("DELETE FROM favorites WHERE songId IN (:songIds)")
    suspend fun removeAll(songIds: List<Long>)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE songId = :songId)")
    suspend fun isFavorite(songId: Long): Boolean
}

@Dao
interface PlayEventDao {
    @Insert
    suspend fun insert(event: PlayEventEntity)

    /** Faixas ouvidas recentemente (sem repeticoes), da mais recente para a mais antiga. */
    @Query(
        """
        SELECT songId FROM play_events GROUP BY songId
        ORDER BY MAX(playedAt) DESC LIMIT :limit
        """,
    )
    fun observeRecent(limit: Int): Flow<List<Long>>

    @Query(
        """
        SELECT songId, COUNT(*) AS plays FROM play_events GROUP BY songId
        ORDER BY plays DESC, MAX(playedAt) DESC LIMIT :limit
        """,
    )
    fun observeMostPlayed(limit: Int): Flow<List<SongPlayCount>>

    /** Contagem de todas as faixas ouvidas, sem limite (para as estatisticas). */
    @Query("SELECT songId, COUNT(*) AS plays FROM play_events GROUP BY songId ORDER BY plays DESC")
    fun observeAllPlayCounts(): Flow<List<SongPlayCount>>

    @Query("DELETE FROM play_events WHERE songId IN (:songIds)")
    suspend fun deleteForSongs(songIds: List<Long>)

    @Query("DELETE FROM play_events WHERE playedAt < :before")
    suspend fun deleteOlderThan(before: Long)
}
