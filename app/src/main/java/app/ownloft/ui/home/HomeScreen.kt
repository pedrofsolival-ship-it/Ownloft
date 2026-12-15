package app.ownloft.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ownloft.R
import app.ownloft.data.media.Song
import app.ownloft.playback.PlayerConnection
import app.ownloft.ui.OwnloftViewModel
import app.ownloft.ui.components.AddMusicActions
import app.ownloft.ui.components.PlaylistArtwork
import app.ownloft.ui.components.SectionHeader
import app.ownloft.ui.components.SongArtwork
import app.ownloft.ui.components.Tile
import app.ownloft.ui.components.TileRow
import app.ownloft.ui.nav.Routes
import app.ownloft.ui.permission.AudioPermission

@Composable
fun HomeScreen(
    vm: OwnloftViewModel,
    player: PlayerConnection,
    navigate: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val library by vm.library.collectAsStateWithLifecycle()
    val loaded by vm.libraryLoaded.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val recent by vm.recent.collectAsStateWithLifecycle()
    val mostPlayed by vm.mostPlayed.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val unknownArtist = stringResource(R.string.unknown_artist)

    val songTile: @Composable (Song, List<Song>, Long?) -> Unit = { song, list, _ ->
        Tile(
            title = song.title,
            subtitle = song.artist ?: unknownArtist,
            onClick = { player.playSongs(list, list.indexOf(song)) },
            image = { m -> SongArtwork(song, m, corner = 14.dp, sizePx = 320) },
        )
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item {
            Text(
                stringResource(R.string.home_greeting),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FilledTonalButton(
                    onClick = { player.shuffleAll(library.songs) },
                    enabled = library.songs.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Shuffle, null)
                    Text(stringResource(R.string.action_shuffle_all), modifier = Modifier.padding(start = 6.dp))
                }
                FilledTonalButton(
                    onClick = { navigate(Routes.FAVORITES) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Favorite, null)
                    Text(stringResource(R.string.favorites), modifier = Modifier.padding(start = 6.dp))
                }
            }
        }

        if (library.songs.isEmpty() && (loaded || !AudioPermission.isGranted(context))) {
            item(key = "empty") {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(
                        stringResource(R.string.library_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    AddMusicActions(vm)
                }
            }
        }

        if (recent.isNotEmpty()) {
            item {
                SectionHeader(stringResource(R.string.recent), stringResource(R.string.see_all)) { navigate(Routes.RECENT) }
                TileRow(recent.take(20), key = { it.id }) { songTile(it, recent, null) }
            }
        }
        if (mostPlayed.isNotEmpty()) {
            item {
                val songs = mostPlayed.map { it.first }
                SectionHeader(stringResource(R.string.most_played), stringResource(R.string.see_all)) { navigate(Routes.MOST_PLAYED) }
                TileRow(songs.take(20), key = { it.id }) { songTile(it, songs, null) }
            }
        }
        if (playlists.isNotEmpty()) {
            item {
                SectionHeader(stringResource(R.string.playlists), stringResource(R.string.see_all)) { navigate(Routes.library(4)) }
                TileRow(playlists, key = { it.id }) { p ->
                    Tile(
                        title = p.name,
                        subtitle = pluralStringResource(R.plurals.song_count, p.songCount, p.songCount),
                        onClick = { navigate(Routes.playlist(p.id)) },
                        image = { m -> PlaylistArtwork(p.coverPath, null, m, corner = 14.dp) },
                    )
                }
            }
        }
        if (favorites.isNotEmpty()) {
            item {
                SectionHeader(stringResource(R.string.favorites), stringResource(R.string.see_all)) { navigate(Routes.FAVORITES) }
                TileRow(favorites.take(20), key = { it.id }) { songTile(it, favorites, null) }
            }
        }
        if (library.albums.isNotEmpty()) {
            item {
                SectionHeader(stringResource(R.string.albums), stringResource(R.string.see_all)) { navigate(Routes.library(1)) }
                TileRow(library.albums.shuffledStable().take(15), key = { it.id }) { a ->
                    Tile(
                        title = a.title ?: stringResource(R.string.unknown_album),
                        subtitle = a.artist ?: unknownArtist,
                        onClick = { navigate(Routes.album(a.id)) },
                        image = { m -> SongArtwork(a.songs.firstOrNull(), m, corner = 14.dp, sizePx = 320) },
                    )
                }
            }
        }
        if (recent.isEmpty() && favorites.isEmpty() && library.songs.isNotEmpty()) {
            item {
                Text(
                    stringResource(R.string.home_empty_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

/** Ordem variada mas estavel durante a sessao (sem mudar a cada recomposicao). */
private fun <T> List<T>.shuffledStable(): List<T> = shuffled(java.util.Random(SESSION_SEED))

private val SESSION_SEED = System.currentTimeMillis() / (1000L * 60 * 60)
