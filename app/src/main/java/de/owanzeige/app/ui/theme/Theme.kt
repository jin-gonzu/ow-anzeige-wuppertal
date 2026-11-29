package de.owanzeige.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Statische Farbschemata als Fallback (ältere Geräte ohne Material You).
private val LightColors = lightColorScheme(
    primary = SeedGreen,
    onPrimary = Color.White,
    secondary = SeedGreenLight,
    background = SeedBackground,
    surface = Color.White
)

private val DarkColors = darkColorScheme(
    primary = SeedGreenLight,
    onPrimary = Color.Black,
    secondary = SeedGreen,
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E1E)
)

/**
 * Das App-Theme (Material 3).
 * Auf Android 12+ verwenden wir die dynamischen Farben des Systems
 * (damit die App zum Rest des Telefons passt), sonst unser Grün-Schema.
 */
@Composable
fun OWAnzeigeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
