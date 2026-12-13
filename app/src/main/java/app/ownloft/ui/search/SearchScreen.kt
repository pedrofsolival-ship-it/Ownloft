package app.ownloft.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ownloft.R
import app.ownloft.playback.PlayerConnection
import app.ownloft.ui.OwnloftViewModel
import app.ownloft.ui.components.PlaylistArtwork
import app.ownloft.ui.components.SectionHeader
import app.ownloft.ui.components.SongActions
import app.ownloft.ui.components.SongArtwork
import app.ownloft.ui.components.SongItem
import app.ownloft.ui.nav.Routes

@Composable
fun SearchScreen(
    vm: OwnloftViewModel,
    player: PlayerConnection,
    actions: SongActions,
    navigate: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val playerState by player.state.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    val unknownArtist = stringResource(R.string.unknown_artist)
    val colors = ListItemDefaults.colors(containerColor = Color.Transparent)

    LaunchedEffect(Unit) { if (query.isEmpty()) runCatching { focus.requestFocus() } }

    Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        OutlinedTextField(
            value = query,
            onValueChange = vm::setQuery,
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Rounded.Clear, stringResource(R.string.action_clear)) }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .focusRequester(focus),
        )

        if (results.query.isNotEmpty() && results.isEmpty) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.TopCenter) {
                Text(stringResource(R.string.search_no_results), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Column
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
        ) {
            if (results.playlists.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.playlists)) }
                items(results.playlists, key = { "p${it.id}" }) { p ->
                    ListItem(
                        modifier = Modifier.clickable { navigate(Routes.playlist(p.id)) },
                        colors = colors,
                        leadingContent = { PlaylistArtwork(p.coverPath, null, Modifier.size(48.dp)) },
                        headlineContent = { Text(p.name) },
                        supportingContent = { Text(pluralStringResource(R.plurals.song_count, p.songCount, p.songCount)) },
                    )
                }
            }
            if (results.artists.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.artists)) }
                items(results.artists, key = { "ar${it.id}" }) { a ->
                    ListItem(
                        modifier = Modifier.clickable { navigate(Routes.artist(a.id)) },
                        colors = colors,
                        leadingContent = { SongArtwork(a.songs.firstOrNull(), Modifier.size(48.dp), corner = 24.dp, sizePx = 144) },
                        headlineContent = { Text(a.name ?: unknownArtist) },
                        supportingContent = { Text(pluralStringResource(R.plurals.song_count, a.songs.size, a.songs.size)) },
                    )
                }
            }
            if (results.albums.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.albums)) }
                items(results.albums, key = { "al${it.id}" }) { a ->
                    ListItem(
                        modifier = Modifier.clickable { navigate(Routes.album(a.id)) },
                        colors = colors,
                        leadingContent = { SongArtwork(a.songs.firstOrNull(), Modifier.size(48.dp), sizePx = 144) },
                        headlineContent = { Text(a.title ?: stringResource(R.string.unknown_album), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = { Text(a.artist ?: unknownArtist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            if (results.songs.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.songs_title)) }
                items(results.songs, key = { "s${it.id}" }) { song ->
                    SongItem(
                        song = song,
                        isCurrent = song.id.toString() == playerState.currentMediaId,
                        isFavorite = song.id in favoriteIds,
                        onClick = { player.playSongs(results.songs, results.songs.indexOf(song)) },
                        actions = actions,
                    )
                }
            }
        }
    }
}
