package app.ownloft.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.view.KeyEvent
import android.widget.RemoteViews
import app.ownloft.AppContainer
import app.ownloft.MainActivity
import app.ownloft.R
import app.ownloft.data.media.ArtworkColor
import app.ownloft.playback.PlaybackService
import androidx.media3.common.Player
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Desenha o widget do ecra principal (capa, titulo e controlos) com a cor da capa. */
object PlayerWidget {
    const val ACTION_PAUSE = "app.ownloft.widget.PAUSE"
    const val ACTION_PREVIOUS = "app.ownloft.widget.PREVIOUS"
    const val ACTION_NEXT = "app.ownloft.widget.NEXT"
    const val ACTION_FAVORITE = "app.ownloft.widget.FAVORITE"

    private val lock = Mutex()

    /**
     * Deve ser chamado na thread principal (o leitor so pode ser lido nela). Um desenho de cada vez,
     * para um mais antigo nao acabar depois do mais recente.
     */
    suspend fun update(context: Context, container: AppContainer) = lock.withLock { draw(context, container) }

    private suspend fun draw(context: Context, container: AppContainer) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, PlayerWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val resume = container.settings.loadResume()
        val liveId = { container.playbackBridge.player?.currentMediaItem?.mediaId?.toLongOrNull() }
        val first = WidgetLogic.currentSongId(liveId(), resume)
        val library = if (first != null) container.libraryRepository.ensureLoaded() else null
        // Lido de novo depois das esperas: o leitor pode ter mudado entretanto.
        val songId = WidgetLogic.currentSongId(liveId(), resume)
        val song = songId?.let { library?.song(it) }
        val cover = song?.let { container.artworkLoader.songArtwork(it, 192) }
        val color = song?.let { container.artworkLoader.artworkColor(it) } ?: ArtworkColor.FALLBACK
        val favorite = songId != null && container.statsRepository.isFavorite(songId)
        val player = container.playbackBridge.player
        val playing = player != null && player.playWhenReady &&
            player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED

        val views = RemoteViews(context.packageName, R.layout.widget_player)
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        views.setOnClickPendingIntent(R.id.widget_root, openApp)
        views.setInt(R.id.widget_background, "setColorFilter", color)
        views.setTextViewText(R.id.widget_title, song?.title ?: context.getString(R.string.widget_empty))
        views.setTextViewText(R.id.widget_artist, if (song != null) song.artist ?: context.getString(R.string.unknown_artist) else "")
        if (cover != null) {
            views.setImageViewBitmap(R.id.widget_cover, rounded(cover))
        } else {
            views.setImageViewResource(R.id.widget_cover, R.drawable.ic_logo)
        }
        views.setImageViewResource(R.id.widget_play, if (playing) R.drawable.ic_widget_pause else R.drawable.ic_widget_play)
        views.setContentDescription(
            R.id.widget_play,
            context.getString(if (playing) R.string.action_pause else R.string.action_play),
        )
        views.setImageViewResource(
            R.id.widget_favorite,
            if (favorite) R.drawable.ic_widget_favorite else R.drawable.ic_widget_favorite_border,
        )

        if (song == null) {
            // Sem fila valida nada ha para retomar: todos os botoes abrem a app.
            listOf(R.id.widget_play, R.id.widget_previous, R.id.widget_next, R.id.widget_favorite)
                .forEach { views.setOnClickPendingIntent(it, openApp) }
        } else {
            views.setOnClickPendingIntent(R.id.widget_play, if (playing) broadcast(context, ACTION_PAUSE) else startPlayback(context))
            views.setOnClickPendingIntent(R.id.widget_previous, broadcast(context, ACTION_PREVIOUS))
            views.setOnClickPendingIntent(R.id.widget_next, broadcast(context, ACTION_NEXT))
            views.setOnClickPendingIntent(R.id.widget_favorite, broadcast(context, ACTION_FAVORITE))
        }
        manager.updateAppWidget(ids, views)
    }

    private fun broadcast(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, PlayerWidgetProvider::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Botao multimedia "reproduzir" enviado ao servico, que retoma a fila se for preciso. */
    private fun startPlayback(context: Context): PendingIntent {
        val intent = Intent(Intent.ACTION_MEDIA_BUTTON)
            .setComponent(ComponentName(context, PlaybackService::class.java))
            .putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY))
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        return PendingIntent.getForegroundService(context, 1, intent, flags)
    }

    private fun rounded(source: Bitmap): Bitmap {
        val soft = if (source.config == Bitmap.Config.HARDWARE) {
            source.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            source
        }
        val size = minOf(soft.width, soft.height)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = BitmapShader(soft, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        Canvas(output).drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), size * 0.08f, size * 0.08f, paint)
        return output
    }
}
