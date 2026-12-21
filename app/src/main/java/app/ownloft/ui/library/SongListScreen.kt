package app.ownloft.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ownloft.R
import app.ownloft.data.media.Song
import app.ownloft.playback.PlayerConnection
import app.ownloft.ui.components.SongActions
import app.ownloft.ui.components.SongItem
import app.ownloft.ui.components.SongMenuAction

/**
 * Lista de faixas generica (musicas, album, artista, pasta, favoritos, recentes, mais ouvidas).
 * Um toque longo (ou "Selecionar" no menu) inicia a selecao de varias faixas, que se podem apagar do telemovel.
 */
@Composable
fun SongListScreen(
    songs: List<Song>,
    currentMediaId: String?,
    favoriteIds: Set<Long>,
    player: PlayerConnection,
    actions: SongActions,
    contentPadding: PaddingValues,
    header: (@Composable () -> Unit)? = null,
    supportingFor: ((Song) -> String?)? = null,
    emptyText: String? = null,
    extraActionsFor: (Song) -> List<SongMenuAction> = { emptyList() },
) {
    var selected by remember { mutableStateOf(emptySet<Long>()) }
    val selecting = selected.isNotEmpty()
    val selectLabel = stringResource(R.string.action_select)

    // Esquece da selecao as musicas que ja nao estao na lista (por exemplo, depois de apagadas).
    LaunchedEffect(songs) {
        val present = songs.mapTo(HashSet()) { it.id }
        if (selected.any { it !in present }) selected = selected.filterTo(HashSet()) { it in present }
    }
    BackHandler(enabled = selecting) { selected = emptySet() }

    // A barra de selecao fica fixa no topo (por cima da lista); a lista ganha o espaco correspondente.
    val listPadding = if (selecting) {
        PaddingValues(
            top = contentPadding.calculateTopPadding() + SELECTION_BAR_HEIGHT,
            bottom = contentPadding.calculateBottomPadding(),
        )
    } else {
        contentPadding
    }

    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding) {
        if (header != null) item(key = "header") { header() }
        item(key = "actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    pluralStringResource(R.plurals.song_count, songs.size, songs.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { player.shuffleAll(songs) }, enabled = songs.isNotEmpty()) {
                    Icon(Icons.Rounded.Shuffle, stringResource(R.string.action_shuffle), tint = MaterialTheme.colorScheme.primary)
                }
                FilledIconButton(
                    onClick = { player.playSongs(songs, 0, shuffle = false) },
                    enabled = songs.isNotEmpty(),
                    modifier = Modifier.size(52.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, stringResource(R.string.action_play), Modifier.size(30.dp))
                }
            }
        }
        if (songs.isEmpty() && emptyText != null) {
            item(key = "empty") {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        itemsIndexed(songs, key = { i, s -> "${s.id}_$i" }) { index, song ->
            SongItem(
                song = song,
                isCurrent = song.id.toString() == currentMediaId,
                isFavorite = song.id in favoriteIds,
                onClick = {
                    if (selecting) selected = selected.toggled(song.id) else player.playSongs(songs, index)
                },
                onLongClick = { selected = selected.toggled(song.id) },
                actions = actions,
                supporting = supportingFor?.invoke(song),
                extraActions = extraActionsFor(song) + SongMenuAction(selectLabel) { selected = selected + song.id },
                trailing = if (selecting) {
                    { Checkbox(checked = song.id in selected, onCheckedChange = null) }
                } else {
                    null
                },
            )
        }
    }
    if (selecting) {
        SelectionBar(
            count = selected.size,
            onClose = { selected = emptySet() },
            onSelectAll = { selected = songs.mapTo(HashSet()) { it.id } },
            onDelete = { actions.deleteFromDevice(songs.filter { it.id in selected }) },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = contentPadding.calculateTopPadding()),
        )
    }
    }
}

private val SELECTION_BAR_HEIGHT = 56.dp

private fun Set<Long>.toggled(id: Long): Set<Long> = if (id in this) this - id else this + id

/** Barra fixa no topo da lista enquanto ha musicas selecionadas. */
@Composable
private fun SelectionBar(
    count: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .height(SELECTION_BAR_HEIGHT)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, stringResource(R.string.action_cancel_selection)) }
            Text(
                pluralStringResource(R.plurals.selected_count, count, count),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onSelectAll) { Icon(Icons.Rounded.SelectAll, stringResource(R.string.action_select_all)) }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, stringResource(R.string.action_delete_from_device)) }
        }
    }
}
