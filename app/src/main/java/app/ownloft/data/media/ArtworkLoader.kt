package app.ownloft.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Le a capa embutida nos ficheiros de audio (apenas leitura, sem rede) e as imagens das playlists,
 * com cache em memoria.
 */
class ArtworkLoader(private val context: Context) {

    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val missing = HashSet<String>()

    suspend fun songArtwork(song: Song, sizePx: Int = 512): Bitmap? {
        val key = "a${song.albumId}_$sizePx"
        cache.get(key)?.let { return it }
        if (synchronized(missing) { key in missing }) return null
        val bitmap = withContext(Dispatchers.IO) { loadEmbedded(song, sizePx) }
        if (bitmap != null) cache.put(key, bitmap) else synchronized(missing) { missing += key }
        return bitmap
    }

    /** Cor de fundo tirada da capa (escurecida para o texto branco se ler). */
    suspend fun artworkColor(song: Song): Int {
        val bitmap = songArtwork(song, 96) ?: return ArtworkColor.FALLBACK
        return withContext(Dispatchers.Default) {
            runCatching {
                val readable = if (bitmap.config == Bitmap.Config.HARDWARE) {
                    bitmap.copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    bitmap
                }
                val pixels = IntArray(readable.width * readable.height)
                readable.getPixels(pixels, 0, readable.width, 0, 0, readable.width, readable.height)
                ArtworkColor.backdrop(ArtworkColor.dominant(pixels))
            }.getOrDefault(ArtworkColor.FALLBACK)
        }
    }

    suspend fun fileImage(path: String, sizePx: Int = 1080): Bitmap? {
        val key = "f${path}_$sizePx"
        cache.get(key)?.let { return it }
        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= sizePx && bounds.outHeight / (sample * 2) >= sizePx) sample *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            }.getOrNull()
        }
        if (bitmap != null) cache.put(key, bitmap)
        return bitmap
    }

    private fun loadEmbedded(song: Song, sizePx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                return context.contentResolver.loadThumbnail(song.uri, Size(sizePx, sizePx), null)
            }
        }
        return runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, song.uri)
                val bytes = retriever.embeddedPicture ?: return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= sizePx && bounds.outHeight / (sample * 2) >= sizePx) sample *= 2
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            } finally {
                retriever.release()
            }
        }.getOrNull()
    }
}
