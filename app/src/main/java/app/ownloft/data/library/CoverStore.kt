package app.ownloft.data.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Copia imagens escolhidas pelo utilizador para o armazenamento privado da app,
 * reduzidas para no maximo 1080 px. O ficheiro original nunca e alterado.
 */
class CoverStore(private val context: Context) {

    private val dir: File get() = File(context.filesDir, "covers").apply { mkdirs() }

    suspend fun importImage(source: Uri, baseName: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sample = 1
            while (bounds.outWidth / (sample * 2) >= MAX_SIZE || bounds.outHeight / (sample * 2) >= MAX_SIZE) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: return@runCatching null

            val file = File(dir, "${baseName}_${System.currentTimeMillis()}.jpg")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            bitmap.recycle()
            file.absolutePath
        }.getOrNull()
    }

    fun delete(path: String) {
        val file = File(path)
        // So apaga ficheiros criados pela propria app, dentro da sua pasta privada.
        if (file.parentFile?.canonicalPath == dir.canonicalPath) file.delete()
    }

    private companion object {
        const val MAX_SIZE = 1080
    }
}
