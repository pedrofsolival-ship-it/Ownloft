package app.ownloft.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/** Lista de faixas generica (album, artista, pasta, favoritos, recentes, mais ouvidas). */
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
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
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
                FilledTonalButton(onClick = { player.shuffleAll(songs) }, enabled = songs.isNotEmpty()) {
                    Icon(Icons.Rounded.Shuffle, stringResource(R.string.action_shuffle))
                }
                Button(onClick = { player.playSongs(songs, 0, shuffle = false) }, enabled = songs.isNotEmpty()) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Text(stringResource(R.string.action_play))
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
                onClick = { player.playSongs(songs, index) },
                actions = actions,
                supporting = supportingFor?.invoke(song),
                extraActions = extraActionsFor(song),
            )
        }
    }
}
