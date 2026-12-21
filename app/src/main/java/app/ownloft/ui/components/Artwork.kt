package app.ownloft.ui.components

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.Favorite
import app.ownloft.data.media.ArtworkColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.ownloft.data.media.ArtworkLoader
import app.ownloft.data.media.Song
import app.ownloft.ui.theme.OwnloftColors

val LocalArtworkLoader = compositionLocalOf<ArtworkLoader> { error("ArtworkLoader nao fornecido") }

@Composable
private fun rememberSongBitmap(song: Song?, sizePx: Int): Bitmap? {
    val loader = LocalArtworkLoader.current
    val bitmap by produceState<Bitmap?>(initialValue = null, song?.albumId, sizePx) {
        value = song?.let { loader.songArtwork(it, sizePx) }
    }
    return bitmap
}

@Composable
fun rememberFileBitmap(path: String?, sizePx: Int = 1080): Bitmap? {
    val loader = LocalArtworkLoader.current
    val bitmap by produceState<Bitmap?>(initialValue = null, path, sizePx) {
        value = path?.let { loader.fileImage(it, sizePx) }
    }
    return bitmap
}

/** Capa de uma faixa/album (imagem embutida) ou um marcador violeta. */
@Composable
fun SongArtwork(
    song: Song?,
    modifier: Modifier = Modifier,
    corner: Dp = 10.dp,
    sizePx: Int = 256,
) {
    val bitmap = rememberSongBitmap(song, sizePx)
    ArtworkBox(bitmap, modifier, corner) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

/** Capa de uma playlist: imagem escolhida, mosaico de quatro capas, capa unica ou gradiente. */
@Composable
fun PlaylistArtwork(
    coverPath: String?,
    songs: List<Song>,
    modifier: Modifier = Modifier,
    corner: Dp = 6.dp,
) {
    val custom = rememberFileBitmap(coverPath, 512)
    when {
        coverPath != null && custom != null -> ArtworkBox(custom, modifier, corner) {}
        songs.size >= 4 -> Column(modifier.clip(RoundedCornerShape(corner))) {
            listOf(songs.take(2), songs.subList(2, 4)).forEach { pair ->
                Row(Modifier.weight(1f)) {
                    pair.forEach { SongArtwork(it, Modifier.weight(1f).fillMaxHeight(), corner = 0.dp, sizePx = 160) }
                }
            }
        }
        songs.isNotEmpty() -> SongArtwork(songs.first(), modifier, corner, sizePx = 320)
        else -> Box(
            modifier
                .clip(RoundedCornerShape(corner))
                .background(Brush.linearGradient(listOf(OwnloftColors.VioletDark, OwnloftColors.Violet))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = Color.White)
        }
    }
}

/** Capa das musicas favoritas: coracao sobre um degrade violeta. */
@Composable
fun FavoritesArtwork(modifier: Modifier = Modifier, corner: Dp = 6.dp) {
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(Color(0xFF4B1FD1), OwnloftColors.VioletLight))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White)
    }
}

/** Cor de fundo tirada da capa da faixa (violeta escuro quando nao ha capa). */
@Composable
fun rememberArtworkColor(song: Song?): Color {
    val loader = LocalArtworkLoader.current
    val argb by produceState(ArtworkColor.FALLBACK, song?.albumId) {
        value = song?.let { loader.artworkColor(it) } ?: ArtworkColor.FALLBACK
    }
    return animateColorAsState(Color(argb), label = "artworkColor").value
}

@Composable
private fun ArtworkBox(
    bitmap: Bitmap?,
    modifier: Modifier,
    corner: Dp,
    placeholder: @Composable () -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            placeholder()
        }
    }
}

/**
 * Imagem de fundo desfocada (imagem da playlist), escurecida em direcao ao fundo.
 * O desfoque so existe no Android 12+; nas versoes anteriores a imagem e apenas escurecida.
 */
@Composable
fun BlurredBackdrop(path: String?, modifier: Modifier = Modifier, height: Dp? = null) {
    val bitmap = rememberFileBitmap(path, 720) ?: return
    val base = if (height != null) modifier.fillMaxWidth().height(height) else modifier.fillMaxSize()
    Box(base) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(28.dp) else Modifier),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            OwnloftColors.Background.copy(alpha = 0.45f),
                            OwnloftColors.Background.copy(alpha = 0.80f),
                            OwnloftColors.Background,
                        ),
                    ),
                ),
        )
    }
}
