package app.ownloft.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import app.ownloft.AppContainer
import app.ownloft.MainActivity
import app.ownloft.OwnloftApp
import app.ownloft.data.prefs.ResumeState
import app.ownloft.widget.PlayerWidget
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Servico de reproducao em segundo plano.
 *
 * - Controlos na notificacao, no ecra bloqueado e em dispositivos Bluetooth: fornecidos pela MediaSession.
 * - Pausa durante chamadas: gestao automatica do foco de audio (handleAudioFocus = true).
 * - Pausa ao desligar os auscultadores: setHandleAudioBecomingNoisy(true).
 * - Sem silencio entre faixas: o ExoPlayer reproduz a lista de forma continua (gapless).
 * - Retoma: a fila, a faixa e a posicao sao guardadas e repostas no arranque.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var container: AppContainer
    private var periodicSave: Job? = null
    private var restoreJob: Job? = null
    private var pendingPlayRecord = false

    override fun onCreate() {
        super.onCreate()
        container = (application as OwnloftApp).container

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.addListener(PlayerEvents(player))
        container.playbackBridge.player = player
        container.equalizer.attach(player.audioSessionId)

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCallback(SessionCallback())
            .build()

        restoreLastSession(player)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    /** Ao fechar a app nas recentes: se nada estiver a tocar, termina o servico. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        periodicSave?.cancel()
        restoreJob?.cancel()
        mediaSession?.run {
            saveState(player)
            container.sleepTimer.cancel()
            container.equalizer.release()
            container.playbackBridge.player = null
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    // ---------------------------------------------------------------- retoma

    private fun restoreLastSession(player: ExoPlayer) {
        restoreJob = container.appScope.launch {
            val resume = loadResumeItems() ?: return@launch
            if (player.mediaItemCount > 0) return@launch // o utilizador ja escolheu outra musica
            container.playbackBridge.setPlaylistContext(resume.playlistId)
            player.setMediaItems(resume.mediaItems, resume.startIndex, resume.startPositionMs)
            player.shuffleModeEnabled = resume.shuffle
            player.repeatMode = resume.repeatMode
            player.prepare()
        }
    }

    private data class ResumeItems(
        val mediaItems: List<MediaItem>,
        val startIndex: Int,
        val startPositionMs: Long,
        val shuffle: Boolean,
        val repeatMode: Int,
        val playlistId: Long?,
    )

    /** Converte o estado guardado em MediaItem, ignorando faixas que ja nao existem. */
    private suspend fun loadResumeItems(): ResumeItems? {
        val state = container.settings.loadResume()
        if (state.isEmpty) return null
        val library = container.libraryRepository.ensureLoaded()
        val savedCurrent = state.mediaIds.getOrNull(state.index)
        val songs = state.mediaIds.mapNotNull { library.song(it) }
        if (songs.isEmpty()) return null
        val index = songs.indexOfFirst { it.id == savedCurrent }
        return ResumeItems(
            mediaItems = songs.map { it.toMediaItem() },
            startIndex = index.coerceAtLeast(0),
            startPositionMs = if (index >= 0) state.positionMs else 0L,
            shuffle = state.shuffle,
            repeatMode = state.repeatMode,
            playlistId = state.playlistId,
        )
    }

    private fun saveState(player: Player, refreshWidget: Boolean = true) {
        if (player.mediaItemCount == 0) return
        val ids = (0 until player.mediaItemCount).mapNotNull { player.getMediaItemAt(it).mediaId.toLongOrNull() }
        if (ids.isEmpty()) return
        val state = ResumeState(
            mediaIds = ids,
            index = player.currentMediaItemIndex.coerceIn(0, ids.lastIndex),
            positionMs = player.currentPosition.coerceAtLeast(0L),
            shuffle = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            playlistId = container.playbackBridge.playlistId.value,
        )
        container.appScope.launch {
            container.settings.saveResume(state)
            // Depois de gravar, para o widget ler o estado novo.
            if (refreshWidget) PlayerWidget.update(applicationContext, container)
        }
    }

    // ---------------------------------------------------------------- eventos

    private inner class PlayerEvents(private val player: ExoPlayer) : Player.Listener {

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            pendingPlayRecord = mediaItem != null
            recordPlayIfNeeded()
            saveState(player)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            recordPlayIfNeeded()
            if (isPlaying) startPeriodicSave() else periodicSave?.cancel()
            saveState(player)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = saveState(player)

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) saveState(player)
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = saveState(player)

        override fun onRepeatModeChanged(repeatMode: Int) = saveState(player)

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            container.equalizer.attach(audioSessionId)
        }

        /** Regista uma reproducao (para recentes e mais ouvidas) quando a faixa comeca a tocar. */
        private fun recordPlayIfNeeded() {
            if (!pendingPlayRecord || !player.isPlaying) return
            val id = player.currentMediaItem?.mediaId?.toLongOrNull() ?: return
            pendingPlayRecord = false
            container.appScope.launch { container.statsRepository.recordPlay(id) }
        }

        private fun startPeriodicSave() {
            periodicSave?.cancel()
            periodicSave = container.appScope.launch {
                while (isActive) {
                    delay(15_000)
                    saveState(player, refreshWidget = false)
                }
            }
        }
    }

    // ---------------------------------------------------------------- sessao

    private inner class SessionCallback : MediaSession.Callback {
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> =
            Futures.immediateFuture(mediaItems.map { it.withPlayableUri() }.toMutableList())

        /** Retoma pedida pelo sistema ou por um dispositivo Bluetooth com a app fechada. */
        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> =
            container.appScope.future {
                val resume = loadResumeItems() ?: throw UnsupportedOperationException("Nada para retomar")
                container.playbackBridge.setPlaylistContext(resume.playlistId)
                mediaSession.player.shuffleModeEnabled = resume.shuffle
                mediaSession.player.repeatMode = resume.repeatMode
                MediaSession.MediaItemsWithStartPosition(resume.mediaItems, resume.startIndex, resume.startPositionMs)
            }
    }
}
