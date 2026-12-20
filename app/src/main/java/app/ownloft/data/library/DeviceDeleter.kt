package app.ownloft.data.library

import android.Manifest
import android.app.RecoverableSecurityException
import android.content.Context
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import app.ownloft.data.media.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Apaga musicas do armazenamento do telemovel, sempre depois de o utilizador o confirmar.
 *
 * - Android 11 ou superior: o proprio sistema pede a confirmacao (MediaStore.createDeleteRequest).
 * - Android 10: o sistema pede a confirmacao ficheiro a ficheiro (RecoverableSecurityException).
 * - Android 8 e 9: precisa da permissao de escrita no armazenamento.
 * - Musicas adicionadas com o seletor de ficheiros: apaga-se o documento com a permissao guardada.
 */
class DeviceDeleter(
    private val context: Context,
    private val imported: ImportedTracksRepository,
) {
    /**
     * Resultado de um passo. Se [action] ou [needsWritePermission] estiver definido, a interface
     * tem de pedir algo ao utilizador e voltar a chamar [step] com [remaining] (ou, quando
     * [systemDeletesAll], dar [remaining] por apagadas se o utilizador aceitar).
     */
    data class Step(
        val deleted: List<Song> = emptyList(),
        val failed: Int = 0,
        val action: IntentSender? = null,
        val remaining: List<Song> = emptyList(),
        val systemDeletesAll: Boolean = false,
        val needsWritePermission: Boolean = false,
        /** Musicas que ficam para um novo passo depois de o lote atual ser confirmado. */
        val later: List<Song> = emptyList(),
    )

    suspend fun step(songs: List<Song>): Step = withContext(Dispatchers.IO) {
        val deleted = ArrayList<Song>()
        var failed = 0
        val media = ArrayList<Song>()
        for (song in songs) {
            if (song.id < 0) {
                if (imported.deleteFromDevice(song)) deleted += song else failed++
            } else {
                media += song
            }
        }
        if (media.isEmpty()) return@withContext Step(deleted, failed)

        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                // O sistema recebe no maximo BATCH_SIZE de cada vez; as restantes seguem num passo seguinte.
                val batch = media.take(BATCH_SIZE)
                val later = media.drop(BATCH_SIZE)
                val request = runCatching {
                    MediaStore.createDeleteRequest(context.contentResolver, batch.map { it.uri })
                }.getOrNull()
                if (request == null) {
                    Step(deleted, failed + media.size)
                } else {
                    Step(
                        deleted,
                        failed,
                        action = request.intentSender,
                        remaining = batch,
                        systemDeletesAll = true,
                        later = later,
                    )
                }
            }

            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !hasLegacyWritePermission() ->
                Step(deleted, failed, remaining = media, needsWritePermission = true)

            else -> deleteOneByOne(media, deleted, failed)
        }
    }

    private fun deleteOneByOne(media: List<Song>, deleted: MutableList<Song>, failedSoFar: Int): Step {
        var failed = failedSoFar
        for ((index, song) in media.withIndex()) {
            try {
                if (context.contentResolver.delete(song.uri, null, null) > 0) deleted += song else failed++
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                    return Step(
                        deleted = deleted,
                        failed = failed,
                        action = e.userAction.actionIntent.intentSender,
                        remaining = media.subList(index, media.size).toList(),
                    )
                }
                failed++
            }
        }
        return Step(deleted, failed)
    }

    private fun hasLegacyWritePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED

    private companion object {
        const val BATCH_SIZE = 100
    }
}
