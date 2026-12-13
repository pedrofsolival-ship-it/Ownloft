package app.ownloft.data.media

import android.net.Uri

/** Uma faixa de audio lida do MediaStore (apenas leitura). */
data class Song(
    val id: Long,
    val title: String,
    val artist: String?,
    val album: String?,
    val albumId: Long,
    val artistId: Long,
    val durationMs: Long,
    val trackNumber: Int,
    val year: Int,
    val dateAddedSec: Long,
    /** Caminho da pasta, por exemplo "Music/Rock/". */
    val folderPath: String,
    val uri: Uri,
    val albumArtUri: Uri,
) {
    /** Nome curto da pasta, por exemplo "Rock". */
    val folderName: String get() = MediaPaths.folderName(folderPath)
}
