package app.ownloft.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.ownloft.R
import app.ownloft.data.media.Song
import app.ownloft.playback.PlayerConnection
import app.ownloft.playback.PlayerUiState
import app.ownloft.ui.components.SongArtwork
import app.ownloft.ui.components.rememberArtworkColor
import kotlinx.coroutines.delay

/** Cartao flutuante com a cor da capa. Toque abre o leitor; deslizar muda de faixa. */
@Composable
fun MiniPlayer(
    state: PlayerUiState,
    song: Song?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    connection: PlayerConnection,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var positionMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(state.isPlaying, state.currentMediaId) {
        positionMs = connection.currentPositionMs()
        while (state.isPlaying) {
            delay(500)
            positionMs = connection.currentPositionMs()
        }
    }
    val previousLabel = stringResource(R.string.action_previous)
    val nextLabel = stringResource(R.string.action_next)

    Surface(
        color = rememberArtworkColor(song),
        contentColor = Color.White,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .pointerInput(connection) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        val threshold = 72.dp.toPx()
                        if (total <= -threshold) connection.skipToNext()
                        if (total >= threshold) connection.skipToPrevious()
                    },
                ) { _, amount -> total += amount }
            }
            .clickable(onClick = onOpen)
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(previousLabel) { connection.skipToPrevious(); true },
                    CustomAccessibilityAction(nextLabel) { connection.skipToNext(); true },
                )
            },
    ) {
        Column {
            Row(
                modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SongArtwork(song, Modifier.size(42.dp), corner = 6.dp, sizePx = 132)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(
                        text = state.title ?: stringResource(R.string.nothing_playing),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.artist ?: stringResource(R.string.unknown_artist),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onToggleFavorite, enabled = song != null) {
                    Icon(
                        if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        stringResource(if (isFavorite) R.string.action_unfavorite else R.string.action_favorite),
                    )
                }
                IconButton(onClick = connection::togglePlayPause) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        stringResource(if (state.isPlaying) R.string.action_pause else R.string.action_play),
                        Modifier.size(32.dp),
                    )
                }
            }
            LinearProgressIndicator(
                progress = {
                    if (state.durationMs > 0) (positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(2.dp),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.25f),
            )
        }
    }
}
