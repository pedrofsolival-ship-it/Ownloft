package app.ownloft.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ownloft.R
import app.ownloft.data.library.Library
import app.ownloft.ui.components.SongArtwork
import app.ownloft.playback.PlayerConnection

/** Fila de reproducao: saltar, remover e mover faixas. */
@Composable
fun QueueScreen(player: PlayerConnection, library: Library, contentPadding: PaddingValues) {
    val state by player.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val queue = state.queue

    LaunchedEffect(state.currentIndex, queue.size) {
        if (queue.isNotEmpty()) listState.scrollToItem(state.currentIndex.coerceIn(0, queue.lastIndex))
    }

    if (queue.isEmpty()) {
        Text(
            stringResource(R.string.queue_empty),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(contentPadding).padding(24.dp),
        )
        return
    }

    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = contentPadding) {
        items(queue, key = { "${it.index}_${it.mediaId}" }) { item ->
            val current = item.index == state.currentIndex
            ListItem(
                modifier = Modifier.clickable { player.skipToQueueIndex(item.index) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                leadingContent = {
                    if (current) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = MaterialTheme.colorScheme.primary)
                    } else {
                        SongArtwork(
                            item.mediaId.toLongOrNull()?.let { library.song(it) },
                            Modifier.size(44.dp),
                            corner = 4.dp,
                            sizePx = 132,
                        )
                    }
                },
                headlineContent = {
                    Text(
                        item.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                },
                supportingContent = {
                    Text(item.artist ?: stringResource(R.string.unknown_artist), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                trailingContent = {
                    Row {
                        IconButton(onClick = { player.moveInQueue(item.index, item.index - 1) }, enabled = item.index > 0) {
                            Icon(Icons.Rounded.ArrowUpward, stringResource(R.string.action_move_up))
                        }
                        IconButton(
                            onClick = { player.moveInQueue(item.index, item.index + 1) },
                            enabled = item.index < queue.lastIndex,
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, stringResource(R.string.action_move_down))
                        }
                        IconButton(onClick = { player.removeFromQueue(item.index) }) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.action_remove))
                        }
                    }
                },
            )
        }
    }
}
