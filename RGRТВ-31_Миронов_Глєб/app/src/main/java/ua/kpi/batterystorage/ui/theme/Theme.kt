package ua.kpi.batterystorage.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Фірмова палітра: зелений — енергія та заряд, бурштиновий — розряд, червоний — аварії. */
object EnergyColors {
    val Charge = Color(0xFF1B8A5A)
    val Discharge = Color(0xFFE08A00)
    val Idle = Color(0xFF6F7A75)
    val Critical = Color(0xFFBA1A1A)
    val Warning = Color(0xFFE6A100)
    val Info = Color(0xFF2F6FB0)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF00694F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF8DF7CE),
    onPrimaryContainer = Color(0xFF002116),
    secondary = Color(0xFF4C6358),
    secondaryContainer = Color(0xFFCEE9DA),
    onSecondaryContainer = Color(0xFF092017),
    tertiary = Color(0xFF8A5100),
    tertiaryContainer = Color(0xFFFFDCBE),
    background = Color(0xFFF7FBF7),
    surface = Color(0xFFF7FBF7),
    surfaceVariant = Color(0xFFDBE5DE),
    error = Color(0xFFBA1A1A)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF70DBB3),
    onPrimary = Color(0xFF003827),
    primaryContainer = Color(0xFF00513B),
    onPrimaryContainer = Color(0xFF8DF7CE),
    secondary = Color(0xFFB3CCBF),
    secondaryContainer = Color(0xFF354B40),
    tertiary = Color(0xFFFFB870),
    tertiaryContainer = Color(0xFF693C00)
)

@Composable
fun BatteryStorageTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
