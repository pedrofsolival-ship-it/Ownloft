package app.ownloft.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Paleta escura fixa da Ownloft, com verde-azulado como cor principal. */
object OwnloftColors {
    val Teal = Color(0xFF26A69A)
    val TealLight = Color(0xFF80CBC4)
    val TealDark = Color(0xFF00695C)
    val Background = Color(0xFF101414)
    val Surface = Color(0xFF161C1C)
    val SurfaceHigh = Color(0xFF1F2827)
    val OnSurface = Color(0xFFE0E6E5)
    val OnSurfaceVariant = Color(0xFFA7B3B1)
}

private val OwnloftDarkScheme = darkColorScheme(
    primary = OwnloftColors.Teal,
    onPrimary = Color(0xFF00201C),
    primaryContainer = OwnloftColors.TealDark,
    onPrimaryContainer = Color(0xFFB2DFDB),
    secondary = OwnloftColors.TealLight,
    onSecondary = Color(0xFF00201C),
    background = OwnloftColors.Background,
    onBackground = OwnloftColors.OnSurface,
    surface = OwnloftColors.Surface,
    onSurface = OwnloftColors.OnSurface,
    surfaceVariant = OwnloftColors.SurfaceHigh,
    onSurfaceVariant = OwnloftColors.OnSurfaceVariant,
    surfaceContainer = OwnloftColors.Surface,
    surfaceContainerHigh = OwnloftColors.SurfaceHigh,
    outline = Color(0xFF3B4948),
)

@Composable
fun OwnloftTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OwnloftDarkScheme,
        content = content,
    )
}
