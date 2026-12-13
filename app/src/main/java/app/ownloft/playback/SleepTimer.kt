package app.ownloft.playback

import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado do temporizador: hora de fim (epoch ms) ou "no fim da faixa". */
data class SleepTimerState(val endsAtMs: Long? = null, val endOfTrack: Boolean = false) {
    val active: Boolean get() = endsAtMs != null || endOfTrack
}

/** Temporizador de sono: pausa a reproducao ao fim de X minutos ou no fim da faixa atual. */
@OptIn(UnstableApi::class)
class SleepTimer(
    private val bridge: PlaybackBridge,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    private var job: Job? = null
    private var endOfTrackListener: Player.Listener? = null

    fun start(minutes: Int) {
        cancel()
        val endsAt = System.currentTimeMillis() + minutes * 60_000L
        _state.value = SleepTimerState(endsAtMs = endsAt)
        job = scope.launch {
            delay(minutes * 60_000L)
            bridge.player?.pause()
            _state.value = SleepTimerState()
        }
    }

    fun startEndOfTrack() {
        cancel()
        val player = bridge.player ?: return
        player.pauseAtEndOfMediaItems = true
        val listener = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) cancel()
            }
        }
        player.addListener(listener)
        endOfTrackListener = listener
        _state.value = SleepTimerState(endOfTrack = true)
    }

    fun cancel() {
        job?.cancel()
        job = null
        endOfTrackListener?.let { l ->
            bridge.player?.let {
                it.removeListener(l)
                it.pauseAtEndOfMediaItems = false
            }
        }
        endOfTrackListener = null
        _state.value = SleepTimerState()
    }
}
