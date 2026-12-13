package app.ownloft.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.ownloft.AppContainer
import app.ownloft.R
import app.ownloft.ui.permission.AudioPermission
import app.ownloft.ui.permission.PermissionScreen
import app.ownloft.ui.songs.SongsScreen
import app.ownloft.ui.songs.SongsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnloftRoot(container: AppContainer) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(AudioPermission.isGranted(context)) }
    var denied by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        denied = !ok
    }

    // Ao voltar das definicoes do sistema, verifica de novo a permissao.
    LifecycleResumeEffect(Unit) {
        granted = AudioPermission.isGranted(context)
        onPauseOrDispose { }
    }

    val songsViewModel: SongsViewModel = viewModel(
        factory = viewModelFactory { initializer { SongsViewModel(container.mediaStoreRepository) } },
    )
    val songsState by songsViewModel.state.collectAsStateWithLifecycle()
    val playerState by container.playerConnection.state.collectAsStateWithLifecycle()

    LaunchedEffect(granted) {
        if (granted) songsViewModel.loadIfNeeded()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.songs_title)) }) },
        bottomBar = {
            if (granted && playerState.currentMediaId != null) {
                MiniPlayer(state = playerState, connection = container.playerConnection)
            }
        },
    ) { padding ->
        if (!granted) {
            PermissionScreen(
                denied = denied,
                onRequest = { launcher.launch(AudioPermission.name) },
                modifier = Modifier.padding(padding),
            )
        } else {
            SongsScreen(
                state = songsState,
                currentMediaId = playerState.currentMediaId,
                onPlay = { songs, index -> container.playerConnection.playSongs(songs, index) },
                modifier = Modifier.padding(padding),
            )
        }
    }
}
