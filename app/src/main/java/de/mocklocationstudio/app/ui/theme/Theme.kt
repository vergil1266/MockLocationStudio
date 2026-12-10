package de.mocklocationstudio.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Cyan = Color(0xFF0E7490)
private val CyanBright = Color(0xFF22D3EE)
private val DeepNavy = Color(0xFF0B1120)
private val NavySurface = Color(0xFF111C31)
private val SoftWhite = Color(0xFFF8FAFC)

private val LightColors = lightColorScheme(
    primary = Cyan,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFFAFE),
    onPrimaryContainer = Color(0xFF083344),
    secondary = Color(0xFF4F46E5),
    onSecondary = Color.White,
    tertiary = Color(0xFF0F766E),
    background = SoftWhite,
    onBackground = Color(0xFF0F172A),
    surface = SoftWhite,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF334155),
    outline = Color(0xFF94A3B8)
)

private val DarkColors = darkColorScheme(
    primary = CyanBright,
    onPrimary = DeepNavy,
    primaryContainer = Color(0xFF164E63),
    onPrimaryContainer = Color(0xFFCFFAFE),
    secondary = Color(0xFFA5B4FC),
    onSecondary = DeepNavy,
    tertiary = Color(0xFF5EEAD4),
    background = DeepNavy,
    onBackground = Color(0xFFE2E8F0),
    surface = DeepNavy,
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = NavySurface,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF64748B)
)

@Composable
fun MockLocationStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
