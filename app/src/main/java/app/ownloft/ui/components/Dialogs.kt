package app.ownloft.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ownloft.R
import app.ownloft.data.db.PlaylistSummary
import app.ownloft.data.media.Song
import app.ownloft.playback.SleepTimerState
import app.ownloft.ui.formatDuration

/** Criar ou editar o nome e a descricao de uma playlist. */
@Composable
fun PlaylistEditDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text(stringResource(R.string.playlist_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(300) },
                    label = { Text(stringResource(R.string.playlist_description)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, description) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** Escolher a playlist onde adicionar faixas (ou criar uma nova). */
@Composable
fun AddToPlaylistDialog(
    playlists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
    onCreateNew: () -> Unit,
    covers: Map<Long, List<Song>> = emptyMap(),
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_add_to_playlist)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                item {
                    ListItem(
                        modifier = Modifier.clickable(onClick = onCreateNew),
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = { Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary) },
                        headlineContent = { Text(stringResource(R.string.playlist_new)) },
                    )
                }
                items(playlists, key = { it.id }) { p ->
                    ListItem(
                        modifier = Modifier.clickable { onPick(p.id) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = { PlaylistArtwork(p.coverPath, covers[p.id].orEmpty(), Modifier.size(40.dp), corner = 4.dp) },
                        headlineContent = { Text(p.name) },
                        supportingContent = { Text(pluralStringResource(R.plurals.song_count, p.songCount, p.songCount)) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** Temporizador de sono: duracoes fixas, fim da faixa ou cancelar. */
@Composable
fun SleepTimerDialog(
    state: SleepTimerState,
    onDismiss: () -> Unit,
    onMinutes: (Int) -> Unit,
    onEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit,
) {
    val options = listOf(5, 15, 30, 45, 60, 90, 120)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sleep_timer)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                if (state.active) {
                    item {
                        val remaining = state.endsAtMs?.let { (it - System.currentTimeMillis()).coerceAtLeast(0) }
                        Text(
                            if (remaining != null) {
                                stringResource(R.string.sleep_timer_remaining, formatDuration(remaining))
                            } else {
                                stringResource(R.string.sleep_timer_end_of_track_active)
                            },
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                items(options) { minutes ->
                    ListItem(
                        modifier = Modifier.clickable { onMinutes(minutes) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text(pluralStringResource(R.plurals.minutes, minutes, minutes)) },
                    )
                }
                item {
                    ListItem(
                        modifier = Modifier.clickable(onClick = onEndOfTrack),
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text(stringResource(R.string.sleep_timer_end_of_track)) },
                    )
                }
            }
        },
        confirmButton = {
            if (state.active) {
                TextButton(onClick = onCancelTimer) { Text(stringResource(R.string.sleep_timer_cancel)) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

/** Confirmacao de uma acao destrutiva. */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/**
 * Atualizar a app: abre a pagina do projeto no navegador, onde se descarrega o APK novo.
 * A Ownloft continua sem acesso a Internet; quem descarrega e o navegador.
 */
@Composable
fun UpdateAppDialog(
    versionName: String,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_app)) },
        text = {
            Column {
                Text(stringResource(R.string.update_installed_version, versionName), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.update_steps))
            }
        },
        confirmButton = { TextButton(onClick = onOpen) { Text(stringResource(R.string.update_open)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
