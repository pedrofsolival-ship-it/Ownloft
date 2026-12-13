package app.ownloft.playback

import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Partilha de estado entre o servico e a interface (mesmo processo):
 * o leitor ativo e o contexto de reproducao (playlist de origem).
 */
class PlaybackBridge {
    @Volatile
    var player: ExoPlayer? = null

    private val _playlistId = MutableStateFlow<Long?>(null)
    /** Playlist que originou a fila atual (para mostrar a imagem de fundo). */
    val playlistId: StateFlow<Long?> = _playlistId.asStateFlow()

    fun setPlaylistContext(id: Long?) {
        _playlistId.value = id
    }
}
