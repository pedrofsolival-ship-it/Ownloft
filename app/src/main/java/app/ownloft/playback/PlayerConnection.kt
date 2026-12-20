package app.ownloft.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.ownloft.data.media.Song
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Uma entrada da fila de reproducao. */
data class QueueItem(
    val index: Int,
    val mediaId: String,
    val title: String,
    val artist: String?,
)

/** Estado do leitor apresentado na interface. */
data class PlayerUiState(
    val connected: Boolean = false,
    val currentMediaId: String? = null,
    val currentIndex: Int = 0,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val isPlaying: Boolean = false,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val queue: List<QueueItem> = emptyList(),
)

/**
 * Ligacao entre a interface e o PlaybackService atraves de um MediaController.
 * Deve ser ligada em onStart e libertada em onStop da Activity.
 */
class PlayerConnection(
    private val context: Context,
    private val bridge: PlaybackBridge,
) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private val pendingActions = ArrayList<(MediaController) -> Unit>()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) =
            publish(player, rebuildQueue = events.contains(Player.EVENT_TIMELINE_CHANGED))
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                val c = runCatching { future.get() }.getOrNull()
                if (c == null || controllerFuture !== future) {
                    if (controllerFuture === future) controllerFuture = null
                    return@addListener
                }
                controller = c
                c.addListener(listener)
                publish(c, rebuildQueue = true)
                val actions = pendingActions.toList()
                pendingActions.clear()
                actions.forEach { it(c) }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun disconnect() {
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        _state.value = _state.value.copy(connected = false)
    }

    /**
     * Substitui a fila pelas faixas indicadas e comeca a tocar em [startIndex].
     * [shuffle] e [repeatMode] null mantem os modos atuais; [playlistId] indica a playlist de origem.
     */
    fun playSongs(
        songs: List<Song>,
        startIndex: Int = 0,
        playlistId: Long? = null,
        shuffle: Boolean? = null,
        repeatMode: Int? = null,
    ) {
        if (songs.isEmpty()) return
        val items = songs.map { it.toMediaItem() }
        bridge.setPlaylistContext(playlistId)
        withController {
            if (shuffle != null) it.shuffleModeEnabled = shuffle
            if (repeatMode != null) it.repeatMode = repeatMode
            it.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
            it.prepare()
            it.play()
        }
    }

    /** Mistura: reproduz todas as faixas por ordem aleatoria. */
    fun shuffleAll(songs: List<Song>, playlistId: Long? = null) {
        if (songs.isEmpty()) return
        playSongs(songs, songs.indices.random(), playlistId, shuffle = true)
    }

    fun playNext(songs: List<Song>) = withController {
        if (it.mediaItemCount == 0) {
            playSongs(songs)
        } else {
            it.addMediaItems(it.currentMediaItemIndex + 1, songs.map { s -> s.toMediaItem() })
        }
    }

    fun addToQueue(songs: List<Song>) = withController {
        if (it.mediaItemCount == 0) playSongs(songs) else it.addMediaItems(songs.map { s -> s.toMediaItem() })
    }

    fun removeFromQueue(index: Int) = withController {
        if (index in 0 until it.mediaItemCount) it.removeMediaItem(index)
    }

    /** Tira da fila as musicas indicadas (por exemplo, depois de apagadas do telemovel). */
    fun removeSongsFromQueue(mediaIds: Set<String>) = withController {
        for (i in it.mediaItemCount - 1 downTo 0) {
            if (it.getMediaItemAt(i).mediaId in mediaIds) it.removeMediaItem(i)
        }
    }

    fun moveInQueue(from: Int, to: Int) = withController {
        val count = it.mediaItemCount
        if (from in 0 until count && to in 0 until count && from != to) it.moveMediaItem(from, to)
    }

    fun skipToQueueIndex(index: Int) = withController {
        if (index in 0 until it.mediaItemCount) {
            it.seekToDefaultPosition(index)
            it.play()
        }
    }

    fun togglePlayPause() = withController {
        if (it.isPlaying) {
            it.pause()
        } else {
            if (it.playbackState == Player.STATE_IDLE) it.prepare()
            if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition(0)
            it.play()
        }
    }

    fun skipToNext() = withController { it.seekToNext() }

    fun skipToPrevious() = withController { it.seekToPrevious() }

    fun seekTo(positionMs: Long) = withController { it.seekTo(positionMs) }

    fun toggleShuffle() = withController { it.shuffleModeEnabled = !it.shuffleModeEnabled }

    /** Desligado -> repetir tudo -> repetir uma -> desligado. */
    fun cycleRepeat() = withController {
        it.repeatMode = when (it.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    /** Posicao atual em milissegundos (para a barra de progresso). */
    fun currentPositionMs(): Long = controller?.currentPosition ?: 0L

    private fun withController(action: (MediaController) -> Unit) {
        val c = controller
        if (c != null) {
            action(c)
        } else {
            pendingActions += action
            connect()
        }
    }

    private fun publish(player: Player, rebuildQueue: Boolean) {
        val metadata = player.mediaMetadata
        val previous = _state.value
        val queue = if (rebuildQueue || previous.queue.size != player.mediaItemCount) {
            (0 until player.mediaItemCount).map { i ->
                val item = player.getMediaItemAt(i)
                QueueItem(
                    index = i,
                    mediaId = item.mediaId,
                    title = item.mediaMetadata.title?.toString() ?: item.mediaId,
                    artist = item.mediaMetadata.artist?.toString(),
                )
            }
        } else {
            previous.queue
        }
        _state.value = PlayerUiState(
            connected = true,
            currentMediaId = player.currentMediaItem?.mediaId,
            currentIndex = player.currentMediaItemIndex,
            title = metadata.title?.toString(),
            artist = metadata.artist?.toString(),
            album = metadata.albumTitle?.toString(),
            isPlaying = player.isPlaying,
            hasNext = player.hasNextMediaItem(),
            hasPrevious = player.hasPreviousMediaItem() || player.currentPosition > 3_000,
            durationMs = player.duration.takeIf { it > 0 } ?: 0L,
            shuffle = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            queue = queue,
        )
    }
}
