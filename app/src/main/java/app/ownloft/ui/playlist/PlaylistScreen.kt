package app.ownloft.ui.playlist

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ownloft.R
import app.ownloft.data.db.PlaylistEntity
import app.ownloft.data.db.PlaylistSort
import app.ownloft.data.db.RepeatModes
import app.ownloft.data.library.PlaylistOrdering
import app.ownloft.data.media.Song
import app.ownloft.playback.PlayerConnection
import app.ownloft.ui.OwnloftViewModel
import app.ownloft.ui.PlaylistDetail
import app.ownloft.ui.components.BlurredBackdrop
import app.ownloft.ui.components.ConfirmDialog
import app.ownloft.ui.components.PlaylistArtwork
import app.ownloft.ui.components.PlaylistEditDialog
import app.ownloft.ui.components.SongActions
import app.ownloft.ui.components.SongArtwork
import app.ownloft.ui.components.SongItem
import app.ownloft.ui.components.SongMenuAction
import app.ownloft.ui.components.rememberArtworkColor

/**
 * Ecra de uma playlist personalizavel: nome, descricao, imagem (capa e fundo), ordem manual,
 * musica inicial, mistura (aleatorio), repeticao (tudo / uma so) e ordenacao.
 */
@Composable
fun PlaylistScreen(
    playlistId: Long,
    vm: OwnloftViewModel,
    player: PlayerConnection,
    actions: SongActions,
    onDeleted: () -> Unit,
    contentPadding: PaddingValues,
) {
    val detailFlow = remember(playlistId) { vm.playlistDetail(playlistId) }
    val detail by detailFlow.collectAsStateWithLifecycle(initialValue = null)
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val playerState by player.state.collectAsStateWithLifecycle()
    val covers by vm.playlistCovers.collectAsStateWithLifecycle()

    var editing by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var reorderMode by rememberSaveable { mutableStateOf(false) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setPlaylistCover(playlistId, uri)
    }

    val d = detail ?: return
    val p = d.playlist
    val tint = rememberArtworkColor(d.tracks.firstOrNull()?.song)

    Box(Modifier.fillMaxSize()) {
        if (p.coverPath != null) {
            BlurredBackdrop(p.coverPath, height = 420.dp)
        } else {
            Box(Modifier.fillMaxWidth().height(380.dp).background(Brush.verticalGradient(listOf(tint, Color.Transparent))))
        }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
            item(key = "header") {
                PlaylistHeader(
                    detail = d,
                    coverSongs = covers[p.id].orEmpty(),
                    onPlay = { vm.playPlaylist(d) },
                    onShuffle = { vm.playPlaylist(d, forceShuffle = true) },
                    onEdit = { editing = true },
                    onPickImage = {
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRemoveImage = { vm.removePlaylistCover(playlistId) },
                    onDelete = { confirmDelete = true },
                    reorderMode = reorderMode,
                    onToggleReorder = {
                        if (!reorderMode && p.sortOrder != PlaylistSort.MANUAL) {
                            vm.updatePlaylist(p.copy(sortOrder = PlaylistSort.MANUAL))
                        }
                        reorderMode = !reorderMode
                    },
                    onUpdate = vm::updatePlaylist,
                )
            }

            if (d.tracks.isEmpty()) {
                item(key = "empty") {
                    Text(
                        stringResource(R.string.playlist_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }

            itemsIndexed(d.tracks, key = { _, t -> t.entry.entryId }) { index, track ->
                val song = track.song
                val isStart = p.startSongId == song.id
                val startLabel = stringResource(R.string.playlist_start_here_badge)
                SongItem(
                    song = song,
                    isCurrent = song.id.toString() == playerState.currentMediaId,
                    isFavorite = song.id in favoriteIds,
                    onClick = { if (!reorderMode) vm.playPlaylist(d, fromSongId = song.id) },
                    actions = actions,
                    supporting = if (isStart) "$startLabel · ${song.artist ?: stringResource(R.string.unknown_artist)}" else null,
                    extraActions = listOf(
                        SongMenuAction(
                            stringResource(if (isStart) R.string.playlist_unset_start else R.string.playlist_set_start),
                        ) { vm.updatePlaylist(p.copy(startSongId = if (isStart) null else song.id)) },
                        SongMenuAction(stringResource(R.string.playlist_move_top)) {
                            vm.updatePlaylist(p.copy(sortOrder = PlaylistSort.MANUAL))
                            vm.reorderPlaylist(p.id, PlaylistOrdering.move(d.tracks, index, 0))
                        },
                        SongMenuAction(stringResource(R.string.playlist_remove_song)) {
                            vm.removeFromPlaylist(p.id, song.id)
                        },
                    ),
                    trailing = if (reorderMode) {
                        {
                            Row {
                                IconButton(
                                    onClick = { vm.reorderPlaylist(p.id, PlaylistOrdering.move(d.tracks, index, 0)) },
                                    enabled = index > 0,
                                ) { Icon(Icons.Rounded.VerticalAlignTop, stringResource(R.string.playlist_move_top)) }
                                IconButton(
                                    onClick = { vm.reorderPlaylist(p.id, PlaylistOrdering.move(d.tracks, index, index - 1)) },
                                    enabled = index > 0,
                                ) { Icon(Icons.Rounded.ArrowUpward, stringResource(R.string.action_move_up)) }
                                IconButton(
                                    onClick = { vm.reorderPlaylist(p.id, PlaylistOrdering.move(d.tracks, index, index + 1)) },
                                    enabled = index < d.tracks.lastIndex,
                                ) { Icon(Icons.Rounded.ArrowDownward, stringResource(R.string.action_move_down)) }
                            }
                        }
                    } else {
                        null
                    },
                    leading = if (isStart) {
                        {
                            Box {
                                SongArtwork(song, Modifier.size(48.dp), sizePx = 144)
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = startLabel,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp).align(Alignment.TopEnd),
                                )
                            }
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }

    if (editing) {
        PlaylistEditDialog(
            title = stringResource(R.string.playlist_edit),
            initialName = p.name,
            initialDescription = p.description,
            onDismiss = { editing = false },
            onConfirm = { name, description ->
                editing = false
                vm.renamePlaylist(p.id, name, description)
            },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.playlist_delete),
            message = stringResource(R.string.playlist_delete_message, p.name),
            confirmLabel = stringResource(R.string.action_delete),
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                vm.deletePlaylist(p.id)
                onDeleted()
            },
        )
    }
}

@Composable
private fun PlaylistHeader(
    detail: PlaylistDetail,
    coverSongs: List<Song>,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onEdit: () -> Unit,
    onPickImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onDelete: () -> Unit,
    reorderMode: Boolean,
    onToggleReorder: () -> Unit,
    onUpdate: (PlaylistEntity) -> Unit,
) {
    val p = detail.playlist
    var menuOpen by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PlaylistArtwork(p.coverPath, coverSongs, Modifier.size(220.dp), corner = 6.dp)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f, fill = false))
            Box {
                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.action_more)) }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.playlist_edit)) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                        onClick = { menuOpen = false; onEdit() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.playlist_change_image)) },
                        leadingIcon = { Icon(Icons.Rounded.Image, null) },
                        onClick = { menuOpen = false; onPickImage() },
                    )
                    if (p.coverPath != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.playlist_remove_image)) },
                            onClick = { menuOpen = false; onRemoveImage() },
                        )
                    }
                    if (p.startSongId != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.playlist_unset_start)) },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                            onClick = { menuOpen = false; onUpdate(p.copy(startSongId = null)) },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.playlist_delete)) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                        onClick = { menuOpen = false; onDelete() },
                    )
                }
            }
        }
        if (p.description.isNotBlank()) {
            Text(
                p.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            pluralStringResource(R.plurals.song_count, detail.tracks.size, detail.tracks.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onShuffle, enabled = detail.tracks.isNotEmpty()) {
                Icon(Icons.Rounded.Shuffle, stringResource(R.string.action_shuffle), tint = MaterialTheme.colorScheme.primary)
            }
            FilledIconButton(onClick = onPlay, enabled = detail.tracks.isNotEmpty(), modifier = Modifier.size(60.dp)) {
                Icon(Icons.Rounded.PlayArrow, stringResource(R.string.action_play), Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(8.dp))

        // Modos guardados nesta playlist (aplicados sempre que for reproduzida).
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
            item {
                FilterChip(
                    selected = p.shuffle,
                    onClick = { onUpdate(p.copy(shuffle = !p.shuffle)) },
                    label = { Text(stringResource(R.string.mode_shuffle)) },
                    leadingIcon = { Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp)) },
                )
            }
            item {
                FilterChip(
                    selected = p.repeatMode == RepeatModes.ALL,
                    onClick = {
                        onUpdate(p.copy(repeatMode = if (p.repeatMode == RepeatModes.ALL) RepeatModes.OFF else RepeatModes.ALL))
                    },
                    label = { Text(stringResource(R.string.mode_repeat_all)) },
                    leadingIcon = { Icon(Icons.Rounded.Repeat, null, Modifier.size(18.dp)) },
                )
            }
            item {
                FilterChip(
                    selected = p.repeatMode == RepeatModes.ONE,
                    onClick = {
                        onUpdate(p.copy(repeatMode = if (p.repeatMode == RepeatModes.ONE) RepeatModes.OFF else RepeatModes.ONE))
                    },
                    label = { Text(stringResource(R.string.mode_repeat_one)) },
                    leadingIcon = { Icon(Icons.Rounded.RepeatOne, null, Modifier.size(18.dp)) },
                )
            }
            item {
                Box {
                    FilterChip(
                        selected = p.sortOrder != PlaylistSort.MANUAL,
                        onClick = { sortMenuOpen = true },
                        label = { Text(stringResource(sortLabel(p.sortOrder))) },
                        leadingIcon = { Icon(Icons.Rounded.SwapVert, null, Modifier.size(18.dp)) },
                    )
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                        listOf(PlaylistSort.MANUAL, PlaylistSort.TITLE, PlaylistSort.ARTIST, PlaylistSort.DATE_ADDED).forEach { s ->
                            DropdownMenuItem(
                                text = { Text(stringResource(sortLabel(s))) },
                                trailingIcon = { if (s == p.sortOrder) Icon(Icons.Rounded.Check, null) },
                                onClick = { sortMenuOpen = false; onUpdate(p.copy(sortOrder = s)) },
                            )
                        }
                    }
                }
            }
        }
        TextButton(onClick = onToggleReorder, enabled = detail.tracks.size > 1) {
            Text(stringResource(if (reorderMode) R.string.playlist_reorder_done else R.string.playlist_reorder))
        }
    }
}

private fun sortLabel(sort: Int): Int = when (sort) {
    PlaylistSort.TITLE -> R.string.sort_title
    PlaylistSort.ARTIST -> R.string.sort_artist
    PlaylistSort.DATE_ADDED -> R.string.sort_date_added
    else -> R.string.sort_manual
}
