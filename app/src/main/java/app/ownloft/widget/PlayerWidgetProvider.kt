package app.ownloft.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import app.ownloft.AppContainer
import app.ownloft.OwnloftApp
import kotlinx.coroutines.launch

/** Recebe as atualizacoes do sistema e os toques nos botoes do widget. */
class PlayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        runAsync(context) { }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (val action = intent.action) {
            PlayerWidget.ACTION_PAUSE,
            PlayerWidget.ACTION_PREVIOUS,
            PlayerWidget.ACTION_NEXT,
            PlayerWidget.ACTION_FAVORITE,
            -> runAsync(context) { handle(action, it) }
            else -> super.onReceive(context, intent)
        }
    }

    private suspend fun handle(action: String, container: AppContainer) {
        val player = container.playbackBridge.player?.takeIf { it.mediaItemCount > 0 }
        when (action) {
            PlayerWidget.ACTION_PAUSE -> player?.pause()
            PlayerWidget.ACTION_PREVIOUS, PlayerWidget.ACTION_NEXT -> {
                val forward = action == PlayerWidget.ACTION_NEXT
                if (player != null) {
                    if (forward) player.seekToNext() else player.seekToPrevious()
                } else {
                    // Sem servico ativo, muda so o estado guardado; "reproduzir" retoma a partir dai.
                    val resume = container.settings.loadResume()
                    if (!resume.isEmpty) container.settings.saveResume(WidgetLogic.step(resume, if (forward) 1 else -1))
                }
            }
            PlayerWidget.ACTION_FAVORITE -> {
                val songId = WidgetLogic.currentSongId(
                    player?.currentMediaItem?.mediaId?.toLongOrNull(),
                    container.settings.loadResume(),
                )
                if (songId != null) container.statsRepository.toggleFavorite(songId)
            }
        }
    }

    /** Mantem o processo vivo enquanto se trabalha, na thread principal (exigencia do leitor). */
    private fun runAsync(context: Context, block: suspend (AppContainer) -> Unit) {
        val app = context.applicationContext as OwnloftApp
        val pending = goAsync()
        app.container.appScope.launch {
            try {
                block(app.container)
                PlayerWidget.update(app, app.container)
            } finally {
                pending.finish()
            }
        }
    }
}
