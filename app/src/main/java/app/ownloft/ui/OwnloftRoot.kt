package app.ownloft.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.ownloft.AppContainer
import app.ownloft.R
import app.ownloft.data.media.Song
import app.ownloft.ui.components.AddToPlaylistDialog
import app.ownloft.ui.components.ConfirmDialog
import app.ownloft.ui.components.LocalArtworkLoader
import app.ownloft.ui.components.PlaylistEditDialog
import app.ownloft.ui.components.SongActions
import app.ownloft.ui.components.UpdateAppDialog
import app.ownloft.ui.home.HomeScreen
import app.ownloft.ui.library.LibraryScreen
import app.ownloft.ui.library.SongListScreen
import app.ownloft.ui.nav.Routes
import app.ownloft.ui.permission.AudioPermission
import app.ownloft.ui.permission.PermissionScreen
import app.ownloft.ui.player.EqualizerScreen
import app.ownloft.ui.player.NowPlayingScreen
import app.ownloft.ui.player.QueueScreen
import app.ownloft.ui.playlist.PlaylistScreen
import app.ownloft.ui.search.SearchScreen
import kotlinx.coroutines.launch

private data class TopLevel(val route: String, val baseRoute: String, val label: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnloftRoot(container: AppContainer) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(AudioPermission.isGranted(context)) }
    var denied by remember { mutableStateOf(false) }
    // Permite usar a app so com ficheiros e pastas escolhidos manualmente (sem permissao de audio).
    var continueWithout by rememberSaveable { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        denied = !ok
    }

    // Ao voltar das definicoes do sistema, verifica de novo a permissao.
    LifecycleResumeEffect(Unit) {
        granted = AudioPermission.isGranted(context)
        onPauseOrDispose { }
    }

    LaunchedEffect(Unit) { container.libraryRepository.start() }
    LaunchedEffect(granted) {
        if (granted) container.libraryRepository.refresh()
    }

    if (!granted && !continueWithout) {
        Scaffold { padding ->
            PermissionScreen(
                denied = denied,
                onRequest = { launcher.launch(AudioPermission.name) },
                onContinueWithout = { continueWithout = true },
                modifier = Modifier.padding(padding),
            )
        }
        return
    }

    val vm: OwnloftViewModel = viewModel(factory = viewModelFactory { initializer { OwnloftViewModel(container) } })
    val player = container.playerConnection
    val playerState by player.state.collectAsStateWithLifecycle()
    val library by vm.library.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()

    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Dialogos partilhados: adicionar a playlist (e criar playlist a partir dai).
    var pendingAdd by remember { mutableStateOf<List<Song>?>(null) }
    var creatingWith by remember { mutableStateOf<List<Song>?>(null) }
    LaunchedEffect(vm) {
        val res = context.resources
        vm.importResults.collect { r ->
            val parts = buildList {
                if (r.added > 0) add(res.getQuantityString(R.plurals.import_added, r.added, r.added))
                if (r.duplicates > 0) add(res.getQuantityString(R.plurals.import_duplicates, r.duplicates, r.duplicates))
                if (r.failed > 0) add(res.getQuantityString(R.plurals.import_failed, r.failed, r.failed))
                if (isEmpty()) add(res.getString(R.string.import_nothing))
            }
            snackbar.showSnackbar(parts.joinToString(" · "))
        }
    }
    // Apagar musicas do telemovel: confirmacao nossa e, depois, a do sistema.
    var confirmDelete by remember { mutableStateOf<List<Song>?>(null) }
    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        vm.onDeleteUserActionResult(result.resultCode == android.app.Activity.RESULT_OK)
    }
    val writePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        vm.onWritePermissionResult(ok)
    }
    LaunchedEffect(vm) {
        val res = context.resources
        vm.deleteEvents.collect { event ->
            when (event) {
                is DeleteEvent.UserAction -> deleteLauncher.launch(IntentSenderRequest.Builder(event.sender).build())
                DeleteEvent.NeedsWritePermission ->
                    writePermissionLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                is DeleteEvent.Finished -> {
                    val parts = buildList {
                        if (event.deleted > 0) add(res.getQuantityString(R.plurals.delete_device_done, event.deleted, event.deleted))
                        if (event.failed > 0) {
                            add(res.getQuantityString(R.plurals.delete_device_failed, event.failed, event.failed))
                            add(res.getString(R.string.delete_device_hint))
                        }
                        if (isEmpty()) add(res.getString(R.string.delete_device_cancelled))
                    }
                    snackbar.showSnackbar(
                        message = parts.joinToString(" · "),
                        duration = if (event.failed > 0) SnackbarDuration.Long else SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    var showUpdate by rememberSaveable { mutableStateOf(false) }
    val noBrowserMessage = stringResource(R.string.update_no_browser)
    val addedMessage = stringResource(R.string.added_to_playlist)
    val queuedMessage = stringResource(R.string.added_to_queue)

    val actions = remember(player) {
        object : SongActions {
            override fun playNext(songs: List<Song>) {
                player.playNext(songs)
                scope.launch { snackbar.showSnackbar(queuedMessage) }
            }

            override fun addToQueue(songs: List<Song>) {
                player.addToQueue(songs)
                scope.launch { snackbar.showSnackbar(queuedMessage) }
            }

            override fun addToPlaylist(songs: List<Song>) {
                pendingAdd = songs
            }

            override fun toggleFavorite(songId: Long) = vm.toggleFavorite(songId)

            override fun deleteFromDevice(songs: List<Song>) {
                confirmDelete = songs
            }
        }
    }

    val topLevel = listOf(
        TopLevel(Routes.HOME, Routes.HOME, R.string.nav_home, Icons.Rounded.Home),
        TopLevel(Routes.SEARCH, Routes.SEARCH, R.string.nav_search, Icons.Rounded.Search),
        TopLevel(Routes.library(0), "library", R.string.nav_library, Icons.Rounded.LibraryMusic),
    )
    val isTopLevel = route == Routes.HOME || route == Routes.SEARCH || route == Routes.LIBRARY
    val isPlayer = route == Routes.PLAYER

    val title: String = when (route) {
        Routes.HOME -> stringResource(R.string.app_name)
        Routes.SEARCH -> stringResource(R.string.nav_search)
        Routes.LIBRARY -> stringResource(R.string.nav_library)
        Routes.ALBUM -> backStack?.arguments?.getLong("id")?.let { library.album(it)?.title } ?: stringResource(R.string.unknown_album)
        Routes.ARTIST -> backStack?.arguments?.getLong("id")?.let { library.artist(it)?.name } ?: stringResource(R.string.unknown_artist)
        Routes.FOLDER -> backStack?.arguments?.getString("path")?.let { library.folder(it)?.name } ?: ""
        Routes.PLAYLIST -> ""
        Routes.PLAYER -> stringResource(R.string.now_playing)
        Routes.QUEUE -> stringResource(R.string.queue)
        Routes.EQUALIZER -> stringResource(R.string.equalizer)
        Routes.FAVORITES -> stringResource(R.string.favorites)
        Routes.RECENT -> stringResource(R.string.recent)
        Routes.MOST_PLAYED -> stringResource(R.string.most_played)
        else -> ""
    }

    CompositionLocalProvider(LocalArtworkLoader provides container.artworkLoader) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    title = {
                        if (route == Routes.HOME) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Icon(
                                    painter = painterResource(R.drawable.ic_logo),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.height(28.dp).width(24.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    navigationIcon = {
                        if (!isTopLevel) {
                            IconButton(onClick = { nav.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back))
                            }
                        }
                    },
                    actions = {
                        if (route == Routes.HOME) {
                            IconButton(onClick = { showUpdate = true }) {
                                Icon(Icons.Rounded.SystemUpdate, stringResource(R.string.update_app))
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (route == Routes.PLAYLIST || isPlayer) Color.Transparent else androidx.compose.material3.MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                Column {
                    if (playerState.currentMediaId != null && !isPlayer) {
                        MiniPlayer(
                            state = playerState,
                            song = playerState.currentMediaId?.toLongOrNull()?.let { library.song(it) },
                            connection = player,
                            onOpen = { nav.navigate(Routes.PLAYER) { launchSingleTop = true } },
                        )
                    }
                    if (!isPlayer) {
                        NavigationBar {
                            topLevel.forEach { item ->
                                val selected = route?.startsWith(item.baseRoute) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        nav.navigate(item.route) {
                                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(item.icon, null) },
                                    label = { Text(stringResource(item.label)) },
                                )
                            }
                        }
                    }
                }
            },
        ) { padding ->
            NavHost(navController = nav, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    HomeScreen(vm, player, { nav.navigate(it) }, padding)
                }
                composable(Routes.SEARCH) {
                    SearchScreen(vm, player, actions, { nav.navigate(it) }, padding)
                }
                composable(
                    Routes.LIBRARY,
                    arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 }),
                ) { entry ->
                    LibraryScreen(vm, player, actions, entry.arguments?.getInt("tab") ?: 0, { nav.navigate(it) }, padding)
                }
                composable(Routes.ALBUM, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                    val album = library.album(entry.arguments?.getLong("id") ?: -1)
                    DetailSongs(album?.songs.orEmpty(), vm, container, actions, padding)
                }
                composable(Routes.ARTIST, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                    val artist = library.artist(entry.arguments?.getLong("id") ?: -1)
                    DetailSongs(artist?.songs.orEmpty(), vm, container, actions, padding)
                }
                composable(
                    Routes.FOLDER,
                    arguments = listOf(navArgument("path") { type = NavType.StringType; defaultValue = "" }),
                ) { entry ->
                    val folder = library.folder(entry.arguments?.getString("path").orEmpty())
                    DetailSongs(folder?.songs.orEmpty(), vm, container, actions, padding)
                }
                composable(Routes.PLAYLIST, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                    PlaylistScreen(
                        playlistId = entry.arguments?.getLong("id") ?: -1,
                        vm = vm,
                        player = player,
                        actions = actions,
                        onDeleted = { nav.popBackStack() },
                        contentPadding = padding,
                    )
                }
                composable(Routes.FAVORITES) {
                    val favorites by vm.favorites.collectAsStateWithLifecycle()
                    DetailSongs(favorites, vm, container, actions, padding, stringResource(R.string.favorites_empty))
                }
                composable(Routes.RECENT) {
                    val recent by vm.recent.collectAsStateWithLifecycle()
                    DetailSongs(recent, vm, container, actions, padding, stringResource(R.string.recent_empty))
                }
                composable(Routes.MOST_PLAYED) {
                    val most by vm.mostPlayed.collectAsStateWithLifecycle()
                    val counts = most.associate { it.first.id to it.second }
                    val label = stringResource(R.string.play_count_format)
                    DetailSongs(
                        most.map { it.first }, vm, container, actions, padding, stringResource(R.string.recent_empty),
                    ) { song -> "${song.artist ?: ""} · ${String.format(label, counts[song.id] ?: 0)}" }
                }
                composable(Routes.PLAYER) {
                    NowPlayingScreen(
                        vm = vm,
                        player = player,
                        bridge = container.playbackBridge,
                        sleepTimer = container.sleepTimer,
                        actions = actions,
                        onOpenQueue = { nav.navigate(Routes.QUEUE) },
                        onOpenEqualizer = { nav.navigate(Routes.EQUALIZER) },
                        contentPadding = padding,
                    )
                }
                composable(Routes.QUEUE) { QueueScreen(player, padding) }
                composable(Routes.EQUALIZER) { EqualizerScreen(container.equalizer, padding) }
            }
        }

        confirmDelete?.let { songs ->
            ConfirmDialog(
                title = stringResource(R.string.delete_device_title),
                message = if (songs.size == 1) {
                    stringResource(R.string.delete_device_message, songs.first().title)
                } else {
                    pluralStringResource(R.plurals.delete_device_message_many, songs.size, songs.size)
                },
                confirmLabel = stringResource(R.string.action_delete),
                onDismiss = { confirmDelete = null },
                onConfirm = {
                    confirmDelete = null
                    vm.deleteFromDevice(songs)
                },
            )
        }

        if (showUpdate) {
            UpdateAppDialog(
                versionName = appVersionName(context),
                onDismiss = { showUpdate = false },
                onOpen = {
                    showUpdate = false
                    val opened = runCatching {
                        context.startActivity(
                            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(AppLinks.PROJECT_PAGE))
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }.isSuccess
                    if (!opened) scope.launch { snackbar.showSnackbar(noBrowserMessage) }
                },
            )
        }

        pendingAdd?.let { songs ->
            AddToPlaylistDialog(
                playlists = playlists,
                onDismiss = { pendingAdd = null },
                onPick = { id ->
                    vm.addToPlaylist(id, songs.map { it.id })
                    pendingAdd = null
                    scope.launch { snackbar.showSnackbar(addedMessage) }
                },
                onCreateNew = {
                    creatingWith = songs
                    pendingAdd = null
                },
            )
        }
        creatingWith?.let { songs ->
            PlaylistEditDialog(
                title = stringResource(R.string.playlist_new),
                initialName = "",
                initialDescription = "",
                onDismiss = { creatingWith = null },
                onConfirm = { name, description ->
                    vm.createPlaylist(name, description, songs.map { it.id })
                    creatingWith = null
                    scope.launch { snackbar.showSnackbar(addedMessage) }
                },
            )
        }
    }
}

@Composable
private fun DetailSongs(
    songs: List<Song>,
    vm: OwnloftViewModel,
    container: AppContainer,
    actions: SongActions,
    padding: PaddingValues,
    emptyText: String? = null,
    supportingFor: ((Song) -> String?)? = null,
) {
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val playerState by container.playerConnection.state.collectAsStateWithLifecycle()
    SongListScreen(
        songs = songs,
        currentMediaId = playerState.currentMediaId,
        favoriteIds = favoriteIds,
        player = container.playerConnection,
        actions = actions,
        contentPadding = padding,
        supportingFor = supportingFor,
        emptyText = emptyText,
    )
}

/** Ligacoes externas abertas pelo navegador do sistema (a app em si nao usa a rede). */
object AppLinks {
    const val PROJECT_PAGE = "https://github.com/pedrofsolival-ship-it/Ownloft"
}

@Suppress("DEPRECATION")
private fun appVersionName(context: android.content.Context): String = runCatching {
    val pm = context.packageManager
    val info = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
    } else {
        pm.getPackageInfo(context.packageName, 0)
    }
    info.versionName
}.getOrNull() ?: "?"
