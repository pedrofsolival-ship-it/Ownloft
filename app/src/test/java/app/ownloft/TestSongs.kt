package app.ownloft

import android.net.Uri
import app.ownloft.data.media.Song

/** Faixas ficticias para testes (sem ficheiros reais). */
object TestSongs {
    fun song(
        id: Long,
        title: String,
        artist: String? = "Artista",
        album: String? = "Album",
        albumId: Long = 1,
        artistId: Long = 1,
        track: Int = 0,
        folder: String = "Music/",
        dateAdded: Long = 0,
    ) = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        artistId = artistId,
        durationMs = 180_000,
        trackNumber = track,
        year = 2020,
        dateAddedSec = dateAdded,
        folderPath = folder,
        uri = Uri.parse("content://media/external/audio/media/$id"),
        albumArtUri = Uri.parse("content://media/external/audio/albumart/$albumId"),
    )
}
