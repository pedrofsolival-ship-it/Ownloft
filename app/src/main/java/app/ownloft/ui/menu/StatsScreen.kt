package app.ownloft.ui.menu

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ownloft.R
import app.ownloft.playback.PlayerConnection
import app.ownloft.ui.OwnloftViewModel
import app.ownloft.ui.components.SectionHeader
import app.ownloft.ui.components.SongArtwork

/** Estatisticas de audicao, calculadas so com o historico guardado no telemovel. */
@Composable
fun StatsScreen(vm: OwnloftViewModel, player: PlayerConnection, padding: PaddingValues) {
    val stats by vm.listeningStats.collectAsStateWithLifecycle()
    val playsFormat = stringResource(R.string.play_count_format)
    val songs = stats.songs.map { it.first }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
        item {
            Text(
                if (stats.totalPlays == 0) stringResource(R.string.stats_empty) else stringResource(R.string.stats_period, stats.totalPlays),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp),
            )
        }
        if (songs.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.stats_top_songs)) }
            itemsIndexed(stats.songs, key = { _, s -> "s${s.first.id}" }) { index, (song, plays) ->
                ListItem(
                    modifier = Modifier.clickable { player.playSongs(songs, index) },
                    leadingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}", modifier = Modifier.width(28.dp))
                            SongArtwork(song, Modifier.size(48.dp), corner = 4.dp, sizePx = 144)
                        }
                    },
                    headlineContent = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { Text(String.format(playsFormat, plays)) },
                )
            }
            item { SectionHeader(stringResource(R.string.stats_top_artists)) }
            itemsIndexed(stats.artists, key = { _, a -> "a${a.artistId}" }) { index, artist ->
                ListItem(
                    leadingContent = { Text("${index + 1}") },
                    headlineContent = { Text(artist.name ?: stringResource(R.string.unknown_artist)) },
                    supportingContent = { Text(String.format(playsFormat, artist.plays)) },
                )
            }
        }
    }
}
