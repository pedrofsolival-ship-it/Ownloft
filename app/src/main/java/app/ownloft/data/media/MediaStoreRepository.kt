package app.ownloft.data.media

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Le as faixas de musica do telemovel atraves do MediaStore.
 * So faz consultas: nunca escreve, altera nem apaga ficheiros.
 */
class MediaStoreRepository(private val context: Context) {

    suspend fun loadSongs(): List<Song> = withContext(Dispatchers.IO) {
        val collection = audioCollection()
        val useRelativePath = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.ARTIST_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            if (useRelativePath) add(MediaStore.Audio.Media.RELATIVE_PATH)
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
        }.toTypedArray()

        // Musicas assinaladas como tal, mais ficheiros de audio comuns (por exemplo descarregados)
        // que o sistema nao marcou como musica, excluindo toques, notificacoes, alarmes e clipes curtos.
        val selection = "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR (" +
            "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND " +
            "${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND " +
            "${MediaStore.Audio.Media.IS_ALARM} = 0 AND " +
            "${MediaStore.Audio.Media.DURATION} >= 30000))"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val songs = ArrayList<Song>()
        context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val artistIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
            val durationCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val trackCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val dateAddedCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val displayNameCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val relPathCol = if (useRelativePath) c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH) else -1
            @Suppress("DEPRECATION")
            val dataCol = c.getColumnIndex(MediaStore.Audio.Media.DATA)

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val albumId = c.getLong(albumIdCol)
                val title = c.stringOrNull(titleCol)?.takeIf { it.isNotBlank() }
                    ?: c.stringOrNull(displayNameCol)?.substringBeforeLast('.')
                    ?: id.toString()
                songs += Song(
                    id = id,
                    title = title,
                    artist = c.stringOrNull(artistCol).cleanTag(),
                    album = c.stringOrNull(albumCol).cleanTag(),
                    albumId = albumId,
                    artistId = c.getLong(artistIdCol),
                    durationMs = c.getLong(durationCol),
                    trackNumber = c.getInt(trackCol),
                    year = c.getInt(yearCol),
                    dateAddedSec = c.getLong(dateAddedCol),
                    folderPath = MediaPaths.folderPath(
                        relativePath = if (relPathCol >= 0) c.stringOrNull(relPathCol) else null,
                        absoluteData = if (dataCol >= 0) c.stringOrNull(dataCol) else null,
                    ),
                    uri = ContentUris.withAppendedId(collection, id),
                    albumArtUri = ContentUris.withAppendedId(ALBUM_ART_BASE, albumId),
                )
            }
        }
        songs
    }

    companion object {
        private val ALBUM_ART_BASE: Uri = Uri.parse("content://media/external/audio/albumart")

        fun audioCollection(): Uri =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

        /** URI de leitura de uma faixa a partir do seu identificador no MediaStore. */
        fun songUri(id: Long): Uri = ContentUris.withAppendedId(audioCollection(), id)

        private fun Cursor.stringOrNull(index: Int): String? = if (isNull(index)) null else getString(index)

        /** O MediaStore usa "<unknown>" quando a etiqueta nao existe. */
        private fun String?.cleanTag(): String? =
            this?.trim()?.takeIf { it.isNotEmpty() && it != MediaStore.UNKNOWN_STRING }
    }
}
