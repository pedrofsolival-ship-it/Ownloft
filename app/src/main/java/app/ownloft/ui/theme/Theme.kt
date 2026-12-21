package app.ownloft.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Paleta escura da Ownloft: violeta sobre um fundo quase preto. */
object OwnloftColors {
    val Violet = Color(0xFF9B6CFF)
    val VioletLight = Color(0xFFCBB8FF)
    val VioletDark = Color(0xFF3D2475)
    val Lilac = Color(0xFFEDE5FF)
    val Background = Color(0xFF0F0E13)
    val Surface = Color(0xFF1B1922)
    val SurfaceHigh = Color(0xFF272432)
    val OnSurface = Color(0xFFF1EEF8)
    val OnSurfaceVariant = Color(0xFFADA8BC)
}

private val OwnloftDarkScheme = darkColorScheme(
    primary = OwnloftColors.Violet,
    onPrimary = Color(0xFF14072E),
    primaryContainer = OwnloftColors.VioletDark,
    onPrimaryContainer = OwnloftColors.Lilac,
    secondary = OwnloftColors.VioletLight,
    onSecondary = Color(0xFF14072E),
    secondaryContainer = OwnloftColors.VioletDark,
    onSecondaryContainer = OwnloftColors.Lilac,
    background = OwnloftColors.Background,
    onBackground = OwnloftColors.OnSurface,
    surface = OwnloftColors.Background,
    onSurface = OwnloftColors.OnSurface,
    surfaceVariant = OwnloftColors.SurfaceHigh,
    onSurfaceVariant = OwnloftColors.OnSurfaceVariant,
    surfaceContainerLow = OwnloftColors.Surface,
    surfaceContainer = OwnloftColors.Surface,
    surfaceContainerHigh = OwnloftColors.SurfaceHigh,
    surfaceContainerHighest = OwnloftColors.SurfaceHigh,
    outline = Color(0xFF4A4560),
)

private val base = Typography()
private val OwnloftTypography = base.copy(
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
)

private val OwnloftShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun OwnloftTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OwnloftDarkScheme,
        typography = OwnloftTypography,
        shapes = OwnloftShapes,
        content = content,
    )
}
