package app.ownloft.data.library

import app.ownloft.data.db.FavoriteDao
import app.ownloft.data.db.FavoriteEntity
import app.ownloft.data.db.PlayEventDao
import app.ownloft.data.db.PlayEventEntity
import app.ownloft.data.db.SongPlayCount
import kotlinx.coroutines.flow.Flow

/** Favoritos, recentes e mais ouvidas (dados guardados apenas no telemovel). */
class StatsRepository(
    private val favorites: FavoriteDao,
    private val plays: PlayEventDao,
) {
    val favoriteIds: Flow<List<Long>> = favorites.observeIds()

    fun recent(limit: Int = 50): Flow<List<Long>> = plays.observeRecent(limit)

    fun mostPlayed(limit: Int = 50): Flow<List<SongPlayCount>> = plays.observeMostPlayed(limit)

    fun allPlayCounts(): Flow<List<SongPlayCount>> = plays.observeAllPlayCounts()

    suspend fun setFavorite(songId: Long, favorite: Boolean) {
        if (favorite) favorites.add(FavoriteEntity(songId)) else favorites.remove(songId)
    }

    suspend fun isFavorite(songId: Long): Boolean = favorites.isFavorite(songId)

    suspend fun toggleFavorite(songId: Long): Boolean {
        val now = !favorites.isFavorite(songId)
        setFavorite(songId, now)
        return now
    }

    suspend fun recordPlay(songId: Long) {
        plays.insert(PlayEventEntity(songId = songId))
    }

    /** Esquece musicas que ja nao existem (apagadas do telemovel). */
    suspend fun forgetSongs(songIds: List<Long>) {
        if (songIds.isEmpty()) return
        favorites.removeAll(songIds)
        plays.deleteForSongs(songIds)
    }

    /** Mantem o historico com no maximo um ano. */
    suspend fun prune() {
        plays.deleteOlderThan(System.currentTimeMillis() - 365L * 24 * 3600 * 1000)
    }
}
