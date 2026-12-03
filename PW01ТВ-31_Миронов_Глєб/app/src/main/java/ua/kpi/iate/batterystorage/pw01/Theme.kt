package ua.kpi.iate.batterystorage.pw01

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val EmeraldAccent = Color(0xFF1B5E4A)
val EmeraldSoft = Color(0xFFE8F3EE)
val NeutralBg = Color(0xFFF2F4F3)
val SurfaceWhite = Color(0xFFFFFFFF)
val BorderGray = Color(0xFFC8DAD2)
val TextPrimary = Color(0xFF111514)
val TextSecondary = Color(0xFF4A5753)
val ErrorRed = Color(0xFFB00020)

private val AppColorScheme = lightColorScheme(
    primary = EmeraldAccent,
    onPrimary = Color.White,
    secondary = EmeraldAccent,
    onSecondary = Color.White,
    background = NeutralBg,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    error = ErrorRed,
    onError = Color.White
)

private val RectangularShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp)
)

@Composable
fun BatteryStorageTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        shapes = RectangularShapes,
        content = content
    )
}
