package app.ownloft.data.library

import android.net.Uri
import app.ownloft.data.media.Song

data class Album(
    val id: Long,
    val title: String?,
    val artist: String?,
    val year: Int,
    val artUri: Uri,
    val songs: List<Song>,
)

data class Artist(
    val id: Long,
    val name: String?,
    val albumCount: Int,
    val songs: List<Song>,
)

data class Folder(
    val path: String,
    val name: String,
    val songs: List<Song>,
)

/** Indice em memoria da biblioteca, construido a partir das faixas do MediaStore. */
data class Library(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val folders: List<Folder> = emptyList(),
) {
    private val byId: Map<Long, Song> by lazy { songs.associateBy { it.id } }

    fun song(id: Long): Song? = byId[id]

    fun songs(ids: List<Long>): List<Song> = ids.mapNotNull { byId[it] }

    fun album(id: Long): Album? = albums.firstOrNull { it.id == id }

    fun artist(id: Long): Artist? = artists.firstOrNull { it.id == id }

    fun folder(path: String): Folder? = folders.firstOrNull { it.path == path }

    companion object {
        fun build(songs: List<Song>): Library {
            val sortedSongs = songs.sortedWith(compareBy(TextNormalizer.collator) { it.title })

            val albums = songs.groupBy { it.albumId }.map { (id, list) ->
                val ordered = list.sortedWith(compareBy<Song>({ discOf(it.trackNumber) }, { trackOf(it.trackNumber) }, { it.title }))
                Album(
                    id = id,
                    title = list.firstNotNullOfOrNull { it.album },
                    artist = list.groupingBy { it.artist }.eachCount().maxByOrNull { it.value }?.key,
                    year = list.maxOf { it.year },
                    artUri = list.first().albumArtUri,
                    songs = ordered,
                )
            }.sortedWith(compareBy(TextNormalizer.collator) { it.title ?: "￿" })

            val artists = songs.groupBy { it.artistId }.map { (id, list) ->
                Artist(
                    id = id,
                    name = list.firstNotNullOfOrNull { it.artist },
                    albumCount = list.map { it.albumId }.distinct().size,
                    songs = list.sortedWith(compareBy<Song>({ it.album ?: "" }, { trackOf(it.trackNumber) })),
                )
            }.sortedWith(compareBy(TextNormalizer.collator) { it.name ?: "￿" })

            val folders = songs.groupBy { it.folderPath }.map { (path, list) ->
                Folder(
                    path = path,
                    name = list.first().folderName,
                    songs = list.sortedWith(compareBy(TextNormalizer.collator) { it.title }),
                )
            }.sortedWith(compareBy(TextNormalizer.collator) { it.path })

            return Library(sortedSongs, albums, artists, folders)
        }

        /** O MediaStore codifica o disco nos milhares (1001 = disco 1, faixa 1). */
        internal fun discOf(track: Int): Int = track / 1000
        internal fun trackOf(track: Int): Int = track % 1000
    }
}
