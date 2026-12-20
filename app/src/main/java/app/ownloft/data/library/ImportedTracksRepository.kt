package app.ownloft.data.library

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import app.ownloft.data.db.ImportedTrackDao
import app.ownloft.data.db.ImportedTrackEntity
import app.ownloft.data.media.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.Locale

/** Resultado de uma importacao. */
data class ImportResult(val added: Int = 0, val duplicates: Int = 0, val failed: Int = 0)

/**
 * Musicas escolhidas pelo utilizador no armazenamento do telemovel, atraves do seletor de
 * ficheiros do sistema. Nao precisa da permissao de audio, nunca copia nem altera ficheiros
 * e funciona sem Internet.
 */
class ImportedTracksRepository(
    private val context: Context,
    private val dao: ImportedTrackDao,
) {
    private val resolver: ContentResolver get() = context.contentResolver

    val songs: Flow<List<Song>> = dao.observeAll().map { list -> list.map { toSong(it) } }

    suspend fun current(): List<Song> = dao.getAll().map { toSong(it) }

    /** Importa ficheiros escolhidos um a um. */
    suspend fun importFiles(uris: List<Uri>): ImportResult = withContext(Dispatchers.IO) {
        val known = dao.allUris().toHashSet()
        var duplicates = 0
        var failed = 0
        val pending = ArrayList<Candidate>()
        for (uri in uris.distinct()) {
            when {
                uri.toString() in known -> duplicates++
                !persistAccess(uri) -> failed++
                else -> pending += Candidate(uri, null, FILES_FOLDER)
            }
        }
        val tracks = readAll(pending)
        failed += pending.size - tracks.size
        ImportResult(added = insert(tracks), duplicates = duplicates, failed = failed)
    }

    /** Procura recursivamente musicas numa pasta escolhida e importa as que ainda nao existem. */
    suspend fun importFolder(treeUri: Uri): ImportResult = withContext(Dispatchers.IO) {
        if (!persistAccess(treeUri)) return@withContext ImportResult(failed = 1)
        val rootId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return@withContext ImportResult(failed = 1)
        val rootName = displayName(DocumentsContract.buildDocumentUriUsingTree(treeUri, rootId))
            ?: rootId.substringAfterLast(':').substringAfterLast('/').ifEmpty { rootId }

        val found = ArrayList<Candidate>()
        walk(treeUri, rootId, "$rootName/", 0, found)

        val known = dao.allUris().toHashSet()
        var duplicates = 0
        val fresh = found.filter { c ->
            val isNew = c.uri.toString() !in known
            if (!isNew) duplicates++
            isNew
        }
        val tracks = readAll(fresh)
        ImportResult(added = insert(tracks), duplicates = duplicates, failed = fresh.size - tracks.size)
    }

    /** Remove a musica da biblioteca da Ownloft. O ficheiro no telemovel nao e apagado. */
    suspend fun remove(song: Song) {
        if (song.id >= 0) return
        dao.delete(-song.id)
        runCatching { resolver.releasePersistableUriPermission(song.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    /**
     * Apaga o ficheiro do armazenamento do telemovel e tira a musica da biblioteca.
     * Falha (devolve falso) se a app nao tiver permissao de escrita sobre o ficheiro.
     */
    suspend fun deleteFromDevice(song: Song): Boolean = withContext(Dispatchers.IO) {
        if (song.id >= 0) return@withContext false
        val deleted = runCatching { DocumentsContract.deleteDocument(resolver, song.uri) }.getOrDefault(false)
        if (deleted) remove(song)
        deleted
    }

    // ------------------------------------------------------------------ interno

    private data class Candidate(val uri: Uri, val displayName: String?, val folder: String)

    private suspend fun insert(tracks: List<ImportedTrackEntity>): Int =
        if (tracks.isEmpty()) 0 else dao.insertAll(tracks).count { it != -1L }

    private suspend fun readAll(candidates: List<Candidate>): List<ImportedTrackEntity> = coroutineScope {
        val gate = Semaphore(4)
        candidates.map { c -> async { gate.withPermit { readTrack(c) } } }.awaitAll().filterNotNull()
    }

    private fun walk(treeUri: Uri, parentId: String, path: String, depth: Int, out: MutableList<Candidate>) {
        if (depth > MAX_DEPTH || out.size >= MAX_FILES) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        val dirs = ArrayList<Pair<String, String>>()
        runCatching {
            resolver.query(childrenUri, projection, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0) ?: continue
                    val name = c.getString(1) ?: id
                    val mime = c.getString(2)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        dirs += id to name
                    } else if (out.size < MAX_FILES && isAudioFile(mime, name)) {
                        out += Candidate(DocumentsContract.buildDocumentUriUsingTree(treeUri, id), name, path)
                    }
                }
            }
        }
        for ((id, name) in dirs) walk(treeUri, id, "$path$name/", depth + 1, out)
    }

    private fun readTrack(c: Candidate): ImportedTrackEntity? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, c.uri)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
            if (!hasAudio && duration <= 0L) return null

            val name = c.displayName ?: displayName(c.uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).cleanTag()
                ?: name?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                ?: DEFAULT_TITLE
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).cleanTag()
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST).cleanTag()
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).cleanTag()
            val track = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.substringBefore('/')?.trim()?.toIntOrNull() ?: 0

            ImportedTrackEntity(
                uri = c.uri.toString(),
                title = title,
                artist = artist,
                album = album,
                durationMs = duration,
                trackNumber = track,
                folder = c.folder,
            )
        } catch (e: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun displayName(uri: Uri): String? = runCatching {
        resolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    /**
     * Mantem o acesso ao ficheiro ou pasta depois de a app ser fechada ou o telemovel reiniciado.
     * Pede leitura e escrita (a escrita so e usada se o utilizador mandar apagar); se o fornecedor
     * so permitir leitura, fica so a leitura.
     */
    private fun persistAccess(uri: Uri): Boolean =
        runCatching {
            resolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }.isSuccess || runCatching {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }.isSuccess

    private fun String?.cleanTag(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    companion object {
        /** Pasta de apresentacao dos ficheiros escolhidos um a um. */
        const val FILES_FOLDER = "Ownloft/"
        private const val DEFAULT_TITLE = "Audio"
        private const val MAX_DEPTH = 12
        private const val MAX_FILES = 20_000

        private val AUDIO_EXTENSIONS = setOf(
            "mp3", "flac", "ogg", "oga", "opus", "m4a", "aac", "wav", "wma", "alac", "aif", "aiff", "mka", "amr", "mid",
        )

        /** Verifica se um ficheiro e audio pelo tipo MIME ou, se o tipo for generico, pela extensao. */
        fun isAudioFile(mime: String?, name: String?): Boolean {
            if (mime != null && mime.startsWith("audio/")) return true
            val ext = name?.substringAfterLast('.', "")?.lowercase(Locale.ROOT) ?: return false
            if (ext.isEmpty()) return false
            val generic = mime == null || mime == "application/octet-stream" || mime == "application/ogg"
            return generic && ext in AUDIO_EXTENSIONS
        }

        /** Identificador negativo e estavel por nome, para agrupar albuns/artistas sem colidir com o MediaStore. */
        fun groupId(name: String): Long =
            -((name.lowercase(Locale.ROOT).hashCode().toLong() and 0x7fffffffL) + 1)

        /** As musicas importadas usam identificadores negativos, distintos dos do MediaStore. */
        fun toSong(e: ImportedTrackEntity): Song = Song(
            id = -e.id,
            title = e.title,
            artist = e.artist,
            album = e.album,
            albumId = groupId(e.album ?: e.folder),
            artistId = groupId(e.artist ?: ""),
            durationMs = e.durationMs,
            trackNumber = e.trackNumber,
            year = 0,
            dateAddedSec = e.addedAt / 1000,
            folderPath = e.folder,
            uri = Uri.parse(e.uri),
            albumArtUri = Uri.EMPTY,
        )
    }
}
