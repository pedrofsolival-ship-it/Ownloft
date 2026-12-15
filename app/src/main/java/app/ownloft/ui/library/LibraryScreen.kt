package app.ownloft.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ownloft.R
import app.ownloft.playback.PlayerConnection
import app.ownloft.ui.OwnloftViewModel
import app.ownloft.ui.components.AddMusicActions
import app.ownloft.ui.components.PlaylistArtwork
import app.ownloft.ui.components.PlaylistEditDialog
import app.ownloft.ui.components.SongActions
import app.ownloft.ui.components.SongArtwork
import app.ownloft.ui.components.SongMenuAction
import app.ownloft.ui.nav.Routes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    vm: OwnloftViewModel,
    player: PlayerConnection,
    actions: SongActions,
    initialTab: Int,
    navigate: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    val library by vm.library.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val playerState by player.state.collectAsStateWithLifecycle()
    var creating by rememberSaveable { mutableStateOf(false) }

    val tabs = listOf(
        R.string.songs_title,
        R.string.albums,
        R.string.artists,
        R.string.folders,
        R.string.playlists,
    )
    val unknownArtist = stringResource(R.string.unknown_artist)
    val removeLabel = stringResource(R.string.remove_from_library)
    val listColors = ListItemDefaults.colors(containerColor = Color.Transparent)

    Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        PrimaryScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
            tabs.forEachIndexed { i, label ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(stringResource(label)) })
            }
        }
        val listPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 80.dp)
        Box(Modifier.fillMaxSize()) {
            when (tab) {
                0 -> SongListScreen(
                    songs = library.songs,
                    currentMediaId = playerState.currentMediaId,
                    favoriteIds = favoriteIds,
                    player = player,
                    actions = actions,
                    contentPadding = listPadding,
                    emptyText = stringResource(R.string.songs_empty),
                    header = { AddMusicActions(vm) },
                    extraActionsFor = { song ->
                        if (song.id < 0) listOf(SongMenuAction(removeLabel) { vm.removeImported(song) }) else emptyList()
                    },
                )

                1 -> LazyColumn(contentPadding = listPadding) {
                    items(library.albums, key = { it.id }) { album ->
                        ListItem(
                            modifier = Modifier.clickable { navigate(Routes.album(album.id)) },
                            colors = listColors,
                            leadingContent = { SongArtwork(album.songs.firstOrNull(), Modifier.size(56.dp), sizePx = 168) },
                            headlineContent = {
                                Text(album.title ?: stringResource(R.string.unknown_album), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            supportingContent = {
                                Text(
                                    "${album.artist ?: unknownArtist} · ${pluralStringResource(R.plurals.song_count, album.songs.size, album.songs.size)}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }

                2 -> LazyColumn(contentPadding = listPadding) {
                    items(library.artists, key = { it.id }) { artist ->
                        ListItem(
                            modifier = Modifier.clickable { navigate(Routes.artist(artist.id)) },
                            colors = listColors,
                            leadingContent = {
                                Box(
                                    Modifier.size(56.dp).clip(CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SongArtwork(artist.songs.firstOrNull(), Modifier.size(56.dp), corner = 28.dp, sizePx = 168)
                                }
                            },
                            headlineContent = { Text(artist.name ?: unknownArtist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = {
                                Text(
                                    "${pluralStringResource(R.plurals.album_count, artist.albumCount, artist.albumCount)} · " +
                                        pluralStringResource(R.plurals.song_count, artist.songs.size, artist.songs.size),
                                )
                            },
                        )
                    }
                }

                3 -> LazyColumn(contentPadding = listPadding) {
                    items(library.folders, key = { it.path }) { folder ->
                        ListItem(
                            modifier = Modifier.clickable { navigate(Routes.folder(folder.path)) },
                            colors = listColors,
                            leadingContent = { Icon(Icons.Rounded.Folder, null, tint = MaterialTheme.colorScheme.primary) },
                            headlineContent = { Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = {
                                Text(
                                    "${folder.path} · ${pluralStringResource(R.plurals.song_count, folder.songs.size, folder.songs.size)}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }

                else -> LazyColumn(contentPadding = listPadding) {
                    if (playlists.isEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.playlists_empty),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(24.dp),
                            )
                        }
                    }
                    items(playlists, key = { it.id }) { p ->
                        ListItem(
                            modifier = Modifier.clickable { navigate(Routes.playlist(p.id)) },
                            colors = listColors,
                            leadingContent = { PlaylistArtwork(p.coverPath, null, Modifier.size(56.dp)) },
                            headlineContent = { Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = {
                                Text(
                                    if (p.description.isNotBlank()) {
                                        "${pluralStringResource(R.plurals.song_count, p.songCount, p.songCount)} · ${p.description}"
                                    } else {
                                        pluralStringResource(R.plurals.song_count, p.songCount, p.songCount)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
            if (tab == 4) {
                ExtendedFloatingActionButton(
                    onClick = { creating = true },
                    icon = { Icon(Icons.Rounded.Add, null) },
                    text = { Text(stringResource(R.string.playlist_new)) },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
                )
            }
        }
    }

    if (creating) {
        PlaylistEditDialog(
            title = stringResource(R.string.playlist_new),
            initialName = "",
            initialDescription = "",
            onDismiss = { creating = false },
            onConfirm = { name, description ->
                creating = false
                vm.createPlaylist(name, description) { id -> navigate(Routes.playlist(id)) }
            },
        )
    }
}
