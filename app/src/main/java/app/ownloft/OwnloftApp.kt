package app.ownloft

import android.app.Application
import app.ownloft.data.db.ImportsDatabase
import app.ownloft.data.db.OwnloftDatabase
import app.ownloft.data.library.CoverStore
import app.ownloft.data.library.DeviceDeleter
import app.ownloft.data.library.ImportedTracksRepository
import app.ownloft.data.library.LibraryRepository
import app.ownloft.data.library.PlaylistRepository
import app.ownloft.data.library.StatsRepository
import app.ownloft.data.media.ArtworkLoader
import app.ownloft.data.media.MediaStoreRepository
import app.ownloft.data.prefs.SettingsStore
import app.ownloft.playback.EqualizerController
import app.ownloft.playback.PlaybackBridge
import app.ownloft.playback.PlayerConnection
import app.ownloft.playback.SleepTimer
import app.ownloft.widget.PlayerWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Ponto de entrada da aplicacao e contentor simples de dependencias. */
class OwnloftApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.appScope.launch { container.statsRepository.prune() }
        // O coracao do widget acompanha os favoritos alterados na app.
        container.appScope.launch {
            container.statsRepository.favoriteIds.drop(1).collect { PlayerWidget.update(this@OwnloftApp, container) }
        }
        // E a biblioteca, para nao oferecer musicas que ja foram apagadas.
        container.appScope.launch {
            container.libraryRepository.library.drop(1).collect { PlayerWidget.update(this@OwnloftApp, container) }
        }
    }
}

class AppContainer(app: Application) {
    /** Ambito que vive enquanto o processo existir (usado pelo servico e pelos temporizadores). */
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database = OwnloftDatabase.create(app)
    val settings = SettingsStore(app)
    val mediaStoreRepository = MediaStoreRepository(app)
    private val importsDatabase = ImportsDatabase.create(app)
    val importedTracks = ImportedTracksRepository(app, importsDatabase.importedTrackDao())
    val deviceDeleter = DeviceDeleter(app, importedTracks)
    val libraryRepository = LibraryRepository(mediaStoreRepository, app.contentResolver, appScope, importedTracks)
    val coverStore = CoverStore(app)
    val playlistRepository = PlaylistRepository(database.playlistDao(), coverStore)
    val statsRepository = StatsRepository(database.favoriteDao(), database.playEventDao())
    val artworkLoader = ArtworkLoader(app)

    val playbackBridge = PlaybackBridge()
    val playerConnection = PlayerConnection(app, playbackBridge)
    val sleepTimer = SleepTimer(playbackBridge, appScope)
    val equalizer = EqualizerController(settings, appScope)
}
