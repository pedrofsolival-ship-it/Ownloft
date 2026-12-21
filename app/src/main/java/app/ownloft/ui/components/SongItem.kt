package app.ownloft.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.ownloft.R
import app.ownloft.data.media.Song
import app.ownloft.ui.formatDuration

/** Acao extra num menu de faixa. */
data class SongMenuAction(val label: String, val onClick: () -> Unit)

/** Linha de uma faixa com menu de acoes. [onLongClick] serve para iniciar a selecao de varias faixas. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongItem(
    song: Song,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    actions: SongActions,
    modifier: Modifier = Modifier,
    extraActions: List<SongMenuAction> = emptyList(),
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.clickable(onClick = onClick)
                },
            )
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) leading() else SongArtwork(song, Modifier.size(52.dp), corner = 4.dp, sizePx = 160)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                song.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isCurrent) accent else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                supporting ?: listOf(
                    song.artist ?: stringResource(R.string.unknown_artist),
                    formatDuration(song.durationMs),
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isFavorite) {
            Icon(
                Icons.Rounded.Favorite,
                contentDescription = stringResource(R.string.favorites),
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
        if (trailing != null) {
            trailing()
        } else {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.action_more),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        val close: (() -> Unit) -> () -> Unit = { action -> { menuOpen = false; action() } }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_play_next)) },
                            onClick = close { actions.playNext(listOf(song)) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_add_to_queue)) },
                            onClick = close { actions.addToQueue(listOf(song)) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_add_to_playlist)) },
                            onClick = close { actions.addToPlaylist(listOf(song)) },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(stringResource(if (isFavorite) R.string.action_unfavorite else R.string.action_favorite))
                            },
                            onClick = close { actions.toggleFavorite(song.id) },
                        )
                        extraActions.forEach { extra ->
                            DropdownMenuItem(text = { Text(extra.label) }, onClick = close(extra.onClick))
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete_from_device)) },
                            onClick = close { actions.deleteFromDevice(listOf(song)) },
                        )
                    }
                }
        }
    }
}

/** Acoes comuns sobre faixas, fornecidas pelo ecra raiz. */
interface SongActions {
    fun playNext(songs: List<Song>)
    fun addToQueue(songs: List<Song>)
    fun addToPlaylist(songs: List<Song>)
    fun toggleFavorite(songId: Long)

    /** Pede confirmacao e apaga os ficheiros do armazenamento do telemovel. */
    fun deleteFromDevice(songs: List<Song>)
}
