package app.ownloft

import android.app.Application
import app.ownloft.data.media.MediaStoreRepository
import app.ownloft.playback.PlayerConnection

/** Ponto de entrada da aplicacao e contentor simples de dependencias. */
class OwnloftApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(app: Application) {
    val mediaStoreRepository = MediaStoreRepository(app)
    val playerConnection = PlayerConnection(app)
}
