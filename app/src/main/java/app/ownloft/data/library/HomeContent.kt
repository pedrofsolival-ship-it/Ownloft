package app.ownloft.data.library

import app.ownloft.data.db.PlaylistSongEntity
import app.ownloft.data.db.PlaylistSummary
import app.ownloft.data.db.SongPlayCount
import app.ownloft.data.media.Song

/** Entrada da grelha de acesso rapido do Inicio. */
sealed interface QuickItem {
    data object Favorites : QuickItem
    data class OfPlaylist(val playlist: PlaylistSummary) : QuickItem
    data class OfAlbum(val album: Album) : QuickItem
}

object QuickAccess {
    /** Favoritos, depois playlists mexidas ha menos tempo e albuns ouvidos ha menos tempo. */
    fun build(
        hasFavorites: Boolean,
        playlists: List<PlaylistSummary>,
        recent: List<Song>,
        library: Library,
        limit: Int = 8,
    ): List<QuickItem> {
        val head: List<QuickItem> = if (hasFavorites) listOf(QuickItem.Favorites) else emptyList()
        val lists = playlists.sortedByDescending { it.updatedAt }.map { QuickItem.OfPlaylist(it) }
        val albums = recent.map { it.albumId }.distinct().mapNotNull { library.album(it) }.map { QuickItem.OfAlbum(it) }
        val first: List<QuickItem> = head + lists.take(4) + albums
        val rest: List<QuickItem> = lists.drop(4)
        return (first + rest).take(limit)
    }
}

object PlaylistCovers {
    fun build(entries: List<PlaylistSongEntity>, library: Library): Map<Long, List<Song>> =
        entries.groupBy { it.playlistId }.mapValues { (_, list) ->
            list.sortedBy { it.position }
                .mapNotNull { library.song(it.songId) }
                .distinctBy { it.albumId }
                .take(4)
        }
}

/** Ordenacao das listas da Biblioteca: por nome ou pelas mais recentes. */
object LibrarySort {
    fun playlists(list: List<PlaylistSummary>, byName: Boolean): List<PlaylistSummary> =
        if (byName) {
            list.sortedWith(compareBy(TextNormalizer.collator) { it.name })
        } else {
            list.sortedByDescending { it.updatedAt }
        }

    fun albums(list: List<Album>, byName: Boolean): List<Album> =
        if (byName) list else list.sortedByDescending { a -> a.songs.maxOfOrNull { it.dateAddedSec } ?: 0L }

    fun artists(list: List<Artist>, byName: Boolean): List<Artist> =
        if (byName) list else list.sortedByDescending { a -> a.songs.maxOfOrNull { it.dateAddedSec } ?: 0L }

    fun songs(list: List<Song>, byName: Boolean): List<Song> =
        if (byName) list else list.sortedByDescending { it.dateAddedSec }
}

data class ArtistPlays(val artistId: Long, val name: String?, val plays: Int)

/** Reproducoes guardadas no telemovel (o historico tem no maximo um ano). */
data class ListeningStats(
    val totalPlays: Int = 0,
    val songs: List<Pair<Song, Int>> = emptyList(),
    val artists: List<ArtistPlays> = emptyList(),
) {
    companion object {
        fun build(counts: List<SongPlayCount>, library: Library, limit: Int = 10): ListeningStats {
            val known = counts.mapNotNull { c -> library.song(c.songId)?.let { it to c.plays } }
                .sortedByDescending { it.second }
            val artists = known.groupBy { it.first.artistId }
                .map { (id, list) -> ArtistPlays(id, list.first().first.artist, list.sumOf { it.second }) }
                .sortedByDescending { it.plays }
            return ListeningStats(known.sumOf { it.second }, known.take(limit), artists.take(limit))
        }
    }
}
