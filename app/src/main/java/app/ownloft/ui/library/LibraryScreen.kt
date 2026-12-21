package app.ownloft.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ownloft.R
import app.ownloft.data.library.LibrarySort
import app.ownloft.playback.PlayerConnection
import app.ownloft.ui.OwnloftViewModel
import app.ownloft.ui.components.AddMusicActions
import app.ownloft.ui.components.FavoritesArtwork
import app.ownloft.ui.components.PillChip
import app.ownloft.ui.components.PlaylistArtwork
import app.ownloft.ui.components.ScreenHeader
import app.ownloft.ui.components.SongActions
import app.ownloft.ui.components.SongArtwork
import app.ownloft.ui.components.SongMenuAction
import app.ownloft.ui.nav.LibraryTab
import app.ownloft.ui.nav.Routes

/** Uma entrada da Biblioteca, igual em lista e em grelha. */
private class Entry(
    val key: String,
    val title: String,
    val subtitle: String,
    val highlight: Boolean = false,
    val onClick: () -> Unit,
    val image: @Composable (Modifier) -> Unit,
)

@Composable
fun LibraryScreen(
    vm: OwnloftViewModel,
    player: PlayerConnection,
    actions: SongActions,
    initialTab: Int,
    navigate: (String) -> Unit,
    onMenu: () -> Unit,
    onCreate: () -> Unit,
    contentPadding: PaddingValues,
) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(LibraryTab.PLAYLISTS, LibraryTab.FOLDERS)) }
    var byName by rememberSaveable { mutableStateOf(false) }
    var grid by rememberSaveable { mutableStateOf(false) }
    val library by vm.library.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val covers by vm.playlistCovers.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val playerState by player.state.collectAsStateWithLifecycle()

    val tabs = listOf(R.string.playlists, R.string.albums, R.string.artists, R.string.songs_title, R.string.folders)
    val unknownArtist = stringResource(R.string.unknown_artist)
    val unknownAlbum = stringResource(R.string.unknown_album)
    val removeLabel = stringResource(R.string.remove_from_library)

    Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        ScreenHeader(stringResource(R.string.library_title), onMenu) {
            IconButton(onClick = { navigate(Routes.SEARCH) }) {
                Icon(Icons.Rounded.Search, stringResource(R.string.nav_search))
            }
            IconButton(onClick = onCreate) { Icon(Icons.Rounded.Add, stringResource(R.string.nav_create)) }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(tabs) { i, label -> PillChip(stringResource(label), tab == i) { tab = i } }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { byName = !byName }, enabled = tab != LibraryTab.FOLDERS) {
                Icon(Icons.Rounded.SwapVert, null, Modifier.size(18.dp))
                Text(
                    stringResource(if (byName) R.string.sort_alphabetical else R.string.recent),
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            if (tab != LibraryTab.SONGS && tab != LibraryTab.FOLDERS) {
                IconButton(onClick = { grid = !grid }) {
                    Icon(
                        if (grid) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                        stringResource(if (grid) R.string.view_list else R.string.view_grid),
                    )
                }
            }
        }

        val bottom = contentPadding.calculateBottomPadding() + 16.dp
        when (tab) {
            LibraryTab.SONGS -> SongListScreen(
                songs = LibrarySort.songs(library.songs, byName),
                currentMediaId = playerState.currentMediaId,
                favoriteIds = favoriteIds,
                player = player,
                actions = actions,
                contentPadding = PaddingValues(bottom = bottom),
                emptyText = stringResource(R.string.songs_empty),
                header = { AddMusicActions(vm) },
                extraActionsFor = { song ->
                    if (song.id < 0) listOf(SongMenuAction(removeLabel) { vm.removeImported(song) }) else emptyList()
                },
            )

            LibraryTab.ALBUMS -> Entries(
                LibrarySort.albums(library.albums, byName).map { album ->
                    Entry(
                        key = "al${album.id}",
                        title = album.title ?: unknownAlbum,
                        subtitle = "${album.artist ?: unknownArtist} · " +
                            pluralStringResource(R.plurals.song_count, album.songs.size, album.songs.size),
                        onClick = { navigate(Routes.album(album.id)) },
                        image = { m -> SongArtwork(album.songs.firstOrNull(), m, corner = 6.dp, sizePx = 320) },
                    )
                },
                grid, bottom, stringResource(R.string.songs_empty),
            )

            LibraryTab.ARTISTS -> Entries(
                LibrarySort.artists(library.artists, byName).map { artist ->
                    Entry(
                        key = "ar${artist.id}",
                        title = artist.name ?: unknownArtist,
                        subtitle = pluralStringResource(R.plurals.album_count, artist.albumCount, artist.albumCount) + " · " +
                            pluralStringResource(R.plurals.song_count, artist.songs.size, artist.songs.size),
                        onClick = { navigate(Routes.artist(artist.id)) },
                        image = { m -> SongArtwork(artist.songs.firstOrNull(), m, corner = 100.dp, sizePx = 320) },
                    )
                },
                grid, bottom, stringResource(R.string.songs_empty),
            )

            LibraryTab.FOLDERS -> Entries(
                library.folders.map { folder ->
                    Entry(
                        key = "fo${folder.path}",
                        title = folder.name,
                        subtitle = "${folder.path} · " +
                            pluralStringResource(R.plurals.song_count, folder.songs.size, folder.songs.size),
                        onClick = { navigate(Routes.folder(folder.path)) },
                        image = { m ->
                            Box(m, contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Folder, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                    )
                },
                grid = false, bottom, stringResource(R.string.songs_empty),
            )

            else -> {
                val pinned = Entry(
                    key = "favorites",
                    title = stringResource(R.string.favorite_songs),
                    subtitle = pluralStringResource(R.plurals.song_count, favorites.size, favorites.size),
                    highlight = true,
                    onClick = { navigate(Routes.FAVORITES) },
                    image = { m -> FavoritesArtwork(m) },
                )
                Entries(
                    listOf(pinned) + LibrarySort.playlists(playlists, byName).map { p ->
                        val count = pluralStringResource(R.plurals.song_count, p.songCount, p.songCount)
                        Entry(
                            key = "p${p.id}",
                            title = p.name,
                            subtitle = if (p.description.isNotBlank()) "$count · ${p.description}" else count,
                            onClick = { navigate(Routes.playlist(p.id)) },
                            image = { m -> PlaylistArtwork(p.coverPath, covers[p.id].orEmpty(), m) },
                        )
                    },
                    grid, bottom, stringResource(R.string.playlists_empty),
                    footer = if (playlists.isEmpty()) stringResource(R.string.playlists_empty) else null,
                )
            }
        }
    }
}

@Composable
private fun Entries(
    entries: List<Entry>,
    grid: Boolean,
    bottom: androidx.compose.ui.unit.Dp,
    emptyText: String,
    footer: String? = null,
) {
    if (entries.isEmpty()) {
        Text(emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(24.dp))
        return
    }
    if (grid) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(104.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottom),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(entries, key = { it.key }) { e ->
                Column(Modifier.clickable(onClick = e.onClick)) {
                    e.image(Modifier.fillMaxWidth().aspectRatio(1f))
                    EntryTitle(e, Modifier.padding(top = 6.dp))
                }
            }
            if (footer != null) {
                item(span = { GridItemSpan(maxLineSpan) }) { Footer(footer) }
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottom)) {
            itemsIndexed(entries, key = { _, e -> e.key }) { _, e ->
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = e.onClick).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    e.image(Modifier.size(64.dp))
                    EntryTitle(e, Modifier.padding(start = 12.dp).weight(1f))
                }
            }
            if (footer != null) item { Footer(footer) }
        }
    }
}

@Composable
private fun Footer(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
}

@Composable
private fun EntryTitle(entry: Entry, modifier: Modifier) {
    Column(modifier) {
        Text(
            entry.title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (entry.highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            entry.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
