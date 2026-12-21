package app.ownloft.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import app.ownloft.ui.components.ScreenHeader
import app.ownloft.ui.nav.LibraryTab
import app.ownloft.ui.theme.OwnloftColors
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    onMenu: () -> Unit,
    contentPadding: PaddingValues,
) {
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val covers by vm.playlistCovers.collectAsStateWithLifecycle()
    val playerState by player.state.collectAsStateWithLifecycle()
    val unknownArtist = stringResource(R.string.unknown_artist)
    val colors = ListItemDefaults.colors(containerColor = Color.Transparent)

    Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        ScreenHeader(stringResource(R.string.nav_search), onMenu)
        TextField(
            value = query,
            onValueChange = vm::setQuery,
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_placeholder)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Rounded.Clear, stringResource(R.string.action_clear)) }
                }
            },
            shape = RoundedCornerShape(8.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black,
                cursorColor = OwnloftColors.VioletDark,
                focusedLeadingIconColor = Color.Black,
                unfocusedLeadingIconColor = Color.Black,
                focusedTrailingIconColor = Color.Black,
                unfocusedTrailingIconColor = Color.Black,
                focusedPlaceholderColor = Color(0xFF55505F),
                unfocusedPlaceholderColor = Color(0xFF55505F),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )

        if (query.isBlank()) {
            Categories(navigate, contentPadding.calculateBottomPadding())
            return@Column
        }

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
                        leadingContent = { PlaylistArtwork(p.coverPath, covers[p.id].orEmpty(), Modifier.size(48.dp)) },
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

private class Category(val label: Int, val icon: ImageVector, val color: Color, val route: String)

/** Cartoes coloridos para explorar a biblioteca (quando a caixa de pesquisa esta vazia). */
@Composable
private fun Categories(navigate: (String) -> Unit, bottom: Dp) {
    val categories = listOf(
        Category(R.string.songs_title, Icons.Rounded.MusicNote, Color(0xFF8E2DE2), Routes.library(LibraryTab.SONGS)),
        Category(R.string.albums, Icons.Rounded.Album, Color(0xFFB0135B), Routes.library(LibraryTab.ALBUMS)),
        Category(R.string.artists, Icons.Rounded.Person, Color(0xFF27449E), Routes.library(LibraryTab.ARTISTS)),
        Category(R.string.folders, Icons.Rounded.Folder, Color(0xFF00695C), Routes.library(LibraryTab.FOLDERS)),
        Category(R.string.favorites, Icons.Rounded.Favorite, Color(0xFF5B3FD6), Routes.FAVORITES),
        Category(R.string.most_played, Icons.Rounded.Whatshot, Color(0xFF9A3B12), Routes.MOST_PLAYED),
    )
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottom + 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.browse), style = MaterialTheme.typography.titleLarge)
        categories.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { c ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(100.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(c.color)
                            .clickable { navigate(c.route) },
                    ) {
                        Text(
                            stringResource(c.label),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(12.dp),
                        )
                        Icon(
                            c.icon,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 8.dp, y = 8.dp)
                                .rotate(25f)
                                .size(60.dp),
                        )
                    }
                }
            }
        }
    }
}
