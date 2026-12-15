package app.ownloft.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import app.ownloft.data.media.MediaStoreRepository
import app.ownloft.data.media.Song

/** Converte uma faixa em MediaItem do Media3 (o mediaId e o identificador do MediaStore). */
fun Song.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setRequestMetadata(
            MediaItem.RequestMetadata.Builder()
                .setMediaUri(uri)
                .build(),
        )
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(albumArtUri.takeIf { it != Uri.EMPTY })
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .build(),
        )
        .build()

/**
 * Os MediaItem enviados por um MediaController chegam a sessao sem URI de reproducao;
 * esta funcao repoe-na a partir dos metadados do pedido ou do identificador do MediaStore.
 */
fun MediaItem.withPlayableUri(): MediaItem {
    if (localConfiguration != null) return this
    val uri = requestMetadata.mediaUri
        ?: mediaId.toLongOrNull()?.let { MediaStoreRepository.songUri(it) }
        ?: return this
    return buildUpon().setUri(uri).build()
}
