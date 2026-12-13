package app.ownloft.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.ownloft.data.media.Song
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Estado do leitor apresentado na interface. */
data class PlayerUiState(
    val connected: Boolean = false,
    val currentMediaId: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val isPlaying: Boolean = false,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val durationMs: Long = 0L,
)

/**
 * Ligacao entre a interface e o PlaybackService atraves de um MediaController.
 * Deve ser ligada em onStart e libertada em onStop da Activity.
 */
class PlayerConnection(private val context: Context) {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private val pendingActions = ArrayList<(MediaController) -> Unit>()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = publish(player)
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
                publish(c)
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

    /** Substitui a fila pelas faixas indicadas e comeca a tocar em [startIndex]. */
    fun playSongs(songs: List<Song>, startIndex: Int) {
        if (songs.isEmpty()) return
        val items = songs.map { it.toMediaItem() }
        withController {
            it.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
            it.prepare()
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

    private fun publish(player: Player) {
        val metadata: MediaMetadata = player.mediaMetadata
        _state.value = PlayerUiState(
            connected = true,
            currentMediaId = player.currentMediaItem?.mediaId,
            title = metadata.title?.toString(),
            artist = metadata.artist?.toString(),
            isPlaying = player.isPlaying,
            hasNext = player.hasNextMediaItem(),
            hasPrevious = player.hasPreviousMediaItem() || player.currentPosition > 3_000,
            durationMs = player.duration.takeIf { it > 0 } ?: 0L,
        )
    }
}
