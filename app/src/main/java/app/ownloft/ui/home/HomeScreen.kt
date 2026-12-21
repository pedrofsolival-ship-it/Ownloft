package app.ownloft.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ownloft.R
import app.ownloft.data.library.QuickAccess
import app.ownloft.data.library.QuickItem
import app.ownloft.data.media.Song
import app.ownloft.playback.PlayerConnection
import app.ownloft.ui.OwnloftViewModel
import app.ownloft.ui.components.AddMusicActions
import app.ownloft.ui.components.FavoritesArtwork
import app.ownloft.ui.components.PillChip
import app.ownloft.ui.components.PlaylistArtwork
import app.ownloft.ui.components.ScreenHeader
import app.ownloft.ui.components.SectionHeader
import app.ownloft.ui.components.SongArtwork
import app.ownloft.ui.components.Tile
import app.ownloft.ui.components.TileRow
import app.ownloft.ui.nav.LibraryTab
import app.ownloft.ui.nav.Routes
import app.ownloft.ui.permission.AudioPermission

private const val ALL = 0
private const val ONLY_PLAYLISTS = 1
private const val ONLY_ALBUMS = 2

@Composable
fun HomeScreen(
    vm: OwnloftViewModel,
    player: PlayerConnection,
    navigate: (String) -> Unit,
    onMenu: () -> Unit,
    contentPadding: PaddingValues,
) {
    val library by vm.library.collectAsStateWithLifecycle()
    val loaded by vm.libraryLoaded.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val recent by vm.recent.collectAsStateWithLifecycle()
    val mostPlayed by vm.mostPlayed.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val covers by vm.playlistCovers.collectAsStateWithLifecycle()
    val unknownArtist = stringResource(R.string.unknown_artist)
    var filter by rememberSaveable { mutableIntStateOf(ALL) }

    val quick = QuickAccess.build(favorites.isNotEmpty(), playlists, recent, library)
        .filter {
            when (filter) {
                ONLY_PLAYLISTS -> it !is QuickItem.OfAlbum
                ONLY_ALBUMS -> it is QuickItem.OfAlbum
                else -> true
            }
        }

    val songTile: @Composable (Song, List<Song>) -> Unit = { song, list ->
        Tile(
            title = song.title,
            subtitle = song.artist ?: unknownArtist,
            onClick = { player.playSongs(list, list.indexOf(song)) },
            image = { m -> SongArtwork(song, m, corner = 6.dp, sizePx = 320) },
        )
    }

    Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        ScreenHeader(title = null, onMenu = onMenu) {
            Row(
                Modifier.weight(1f).padding(start = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PillChip(stringResource(R.string.chip_all), filter == ALL) { filter = ALL }
                PillChip(stringResource(R.string.playlists), filter == ONLY_PLAYLISTS) { filter = ONLY_PLAYLISTS }
                PillChip(stringResource(R.string.albums), filter == ONLY_ALBUMS) { filter = ONLY_ALBUMS }
            }
            IconButton(onClick = { player.shuffleAll(library.songs) }, enabled = library.songs.isNotEmpty()) {
                Icon(
                    Icons.Rounded.Shuffle,
                    stringResource(R.string.action_shuffle_all),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 16.dp),
        ) {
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

            if (quick.isNotEmpty()) {
                item(key = "quick") {
                    Column(
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quick.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { item ->
                                    val cell = Modifier.weight(1f)
                                    when (item) {
                                        QuickItem.Favorites -> QuickCard(
                                            stringResource(R.string.favorite_songs), cell, { navigate(Routes.FAVORITES) },
                                        ) { FavoritesArtwork(it, corner = 0.dp) }
                                        is QuickItem.OfPlaylist -> QuickCard(
                                            item.playlist.name, cell, { navigate(Routes.playlist(item.playlist.id)) },
                                        ) {
                                            PlaylistArtwork(item.playlist.coverPath, covers[item.playlist.id].orEmpty(), it, corner = 0.dp)
                                        }
                                        is QuickItem.OfAlbum -> QuickCard(
                                            item.album.title ?: stringResource(R.string.unknown_album),
                                            cell,
                                            { navigate(Routes.album(item.album.id)) },
                                        ) { SongArtwork(item.album.songs.firstOrNull(), it, corner = 0.dp, sizePx = 160) }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (filter == ALL && recent.isNotEmpty()) {
                item(key = "recent") {
                    SectionHeader(stringResource(R.string.listen_again), stringResource(R.string.see_all)) { navigate(Routes.RECENT) }
                    TileRow(recent.take(20), key = { it.id }) { songTile(it, recent) }
                }
            }
            if (filter == ALL && mostPlayed.isNotEmpty()) {
                item(key = "most") {
                    val songs = mostPlayed.map { it.first }
                    SectionHeader(stringResource(R.string.most_played), stringResource(R.string.see_all)) { navigate(Routes.MOST_PLAYED) }
                    TileRow(songs.take(20), key = { it.id }) { songTile(it, songs) }
                }
            }
            if (filter != ONLY_ALBUMS && playlists.isNotEmpty()) {
                item(key = "playlists") {
                    SectionHeader(stringResource(R.string.playlists), stringResource(R.string.see_all)) {
                        navigate(Routes.library(LibraryTab.PLAYLISTS))
                    }
                    TileRow(playlists, key = { it.id }) { p ->
                        Tile(
                            title = p.name,
                            subtitle = pluralStringResource(R.plurals.song_count, p.songCount, p.songCount),
                            onClick = { navigate(Routes.playlist(p.id)) },
                            image = { m -> PlaylistArtwork(p.coverPath, covers[p.id].orEmpty(), m) },
                        )
                    }
                }
            }
            if (filter != ONLY_PLAYLISTS && library.albums.isNotEmpty()) {
                item(key = "albums") {
                    SectionHeader(stringResource(R.string.albums), stringResource(R.string.see_all)) {
                        navigate(Routes.library(LibraryTab.ALBUMS))
                    }
                    TileRow(library.albums.shuffledStable().take(15), key = { it.id }) { a ->
                        Tile(
                            title = a.title ?: stringResource(R.string.unknown_album),
                            subtitle = a.artist ?: unknownArtist,
                            onClick = { navigate(Routes.album(a.id)) },
                            image = { m -> SongArtwork(a.songs.firstOrNull(), m, corner = 6.dp, sizePx = 320) },
                        )
                    }
                }
            }
            if (recent.isEmpty() && favorites.isEmpty() && library.songs.isNotEmpty()) {
                item(key = "hint") {
                    Text(
                        stringResource(R.string.home_empty_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}

/** Cartao baixo da grelha de acesso rapido: imagem a esquerda, nome em duas linhas. */
@Composable
private fun QuickCard(title: String, modifier: Modifier, onClick: () -> Unit, image: @Composable (Modifier) -> Unit) {
    Row(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        image(Modifier.size(56.dp))
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

/** Ordem variada mas estavel durante a sessao (sem mudar a cada recomposicao). */
private fun <T> List<T>.shuffledStable(): List<T> = shuffled(java.util.Random(SESSION_SEED))

private val SESSION_SEED = System.currentTimeMillis() / (1000L * 60 * 60)
