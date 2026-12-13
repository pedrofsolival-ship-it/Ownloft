package app.ownloft.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import app.ownloft.R
import app.ownloft.data.db.PlaylistEntity
import app.ownloft.playback.PlaybackBridge
import app.ownloft.playback.PlayerConnection
import app.ownloft.playback.SleepTimer
import app.ownloft.ui.OwnloftViewModel
import app.ownloft.ui.components.BlurredBackdrop
import app.ownloft.ui.components.SleepTimerDialog
import app.ownloft.ui.components.SongActions
import app.ownloft.ui.components.SongArtwork
import app.ownloft.ui.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf

/** Ecra de reproducao com capa, progresso e todos os controlos. */
@Composable
fun NowPlayingScreen(
    vm: OwnloftViewModel,
    player: PlayerConnection,
    bridge: PlaybackBridge,
    sleepTimer: SleepTimer,
    actions: SongActions,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    contentPadding: PaddingValues,
) {
    val state by player.state.collectAsStateWithLifecycle()
    val library by vm.library.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val timer by sleepTimer.state.collectAsStateWithLifecycle()
    val playlistId by bridge.playlistId.collectAsStateWithLifecycle()
    val playlistFlow = remember(playlistId) { playlistId?.let { vm.playlistDetail(it) } ?: flowOf(null) }
    val playlistDetail by playlistFlow.collectAsStateWithLifecycle(initialValue = null)
    val playlist: PlaylistEntity? = playlistDetail?.playlist

    val songId = state.currentMediaId?.toLongOrNull()
    val song = songId?.let { library.song(it) }
    val isFavorite = songId != null && songId in favoriteIds

    var positionMs by remember { mutableLongStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    var showTimer by remember { mutableStateOf(false) }

    LaunchedEffect(state.isPlaying, state.currentMediaId) {
        positionMs = player.currentPositionMs()
        while (true) {
            delay(if (state.isPlaying) 250 else 1_000)
            positionMs = player.currentPositionMs()
        }
    }

    Box(Modifier.fillMaxSize()) {
        // Fundo: imagem da playlist em reproducao (desfocada), se existir.
        BlurredBackdrop(playlist?.coverPath)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (playlist != null) {
                Text(
                    stringResource(R.string.playing_from_playlist, playlist.name),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.weight(0.5f))
            SongArtwork(
                song,
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .aspectRatio(1f),
                corner = 24.dp,
                sizePx = 1024,
            )
            Spacer(Modifier.weight(0.5f))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        state.title ?: stringResource(R.string.nothing_playing),
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        listOfNotNull(state.artist ?: stringResource(R.string.unknown_artist), state.album).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { song?.let { actions.addToPlaylist(listOf(it)) } }, enabled = song != null) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.action_add_to_playlist))
                }
                IconButton(onClick = { songId?.let(vm::toggleFavorite) }, enabled = songId != null) {
                    Icon(
                        if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        stringResource(if (isFavorite) R.string.action_unfavorite else R.string.action_favorite),
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val duration = state.durationMs.coerceAtLeast(1L)
            Slider(
                value = if (dragging) dragValue else (positionMs.toFloat() / duration).coerceIn(0f, 1f),
                onValueChange = { dragging = true; dragValue = it },
                onValueChangeFinished = {
                    player.seekTo((dragValue * duration).toLong())
                    positionMs = (dragValue * duration).toLong()
                    dragging = false
                },
                enabled = state.durationMs > 0,
            )
            Row(Modifier.fillMaxWidth()) {
                Text(
                    formatDuration(if (dragging) (dragValue * duration).toLong() else positionMs),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(formatDuration(state.durationMs), style = MaterialTheme.typography.labelMedium)
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = player::toggleShuffle) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        stringResource(R.string.mode_shuffle),
                        tint = if (state.shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = player::skipToPrevious, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.action_previous), Modifier.size(36.dp))
                }
                FilledIconButton(
                    onClick = player::togglePlayPause,
                    modifier = Modifier.size(76.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        stringResource(if (state.isPlaying) R.string.action_pause else R.string.action_play),
                        Modifier.size(44.dp),
                    )
                }
                IconButton(onClick = player::skipToNext, modifier = Modifier.size(56.dp), enabled = state.hasNext) {
                    Icon(Icons.Rounded.SkipNext, stringResource(R.string.action_next), Modifier.size(36.dp))
                }
                IconButton(onClick = player::cycleRepeat) {
                    Icon(
                        if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        stringResource(repeatLabel(state.repeatMode)),
                        tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                LabeledIcon(Icons.Rounded.Bedtime, stringResource(R.string.sleep_timer), active = timer.active) { showTimer = true }
                LabeledIcon(Icons.Rounded.Equalizer, stringResource(R.string.equalizer), active = false, onClick = onOpenEqualizer)
                LabeledIcon(Icons.AutoMirrored.Rounded.QueueMusic, stringResource(R.string.queue), active = false, onClick = onOpenQueue)
            }
        }
    }

    if (showTimer) {
        SleepTimerDialog(
            state = timer,
            onDismiss = { showTimer = false },
            onMinutes = { sleepTimer.start(it); showTimer = false },
            onEndOfTrack = { sleepTimer.startEndOfTrack(); showTimer = false },
            onCancelTimer = { sleepTimer.cancel(); showTimer = false },
        )
    }
}

@Composable
private fun LabeledIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick) {
            Icon(icon, label, tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.primary else Color.Unspecified,
            textAlign = TextAlign.Center,
        )
    }
}

fun repeatLabel(mode: Int): Int = when (mode) {
    Player.REPEAT_MODE_ALL -> R.string.mode_repeat_all
    Player.REPEAT_MODE_ONE -> R.string.mode_repeat_one
    else -> R.string.mode_repeat_off
}
