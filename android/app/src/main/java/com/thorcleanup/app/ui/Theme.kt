package com.thorcleanup.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.thorcleanup.app.data.ThemeMode

// Designer-tokens (geen dynamic color in v1).
private val LightColors = lightColorScheme(
    primary = Color(0xFF24457E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E3F2),
    onPrimaryContainer = Color(0xFF122A4E),
    background = Color(0xFFF4F6F9),
    onBackground = Color(0xFF17233B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17233B),
    surfaceVariant = Color(0xFFE9EEF5),
    onSurfaceVariant = Color(0xFF4A5A73),
    outline = Color(0xFF8FA0B5),
    outlineVariant = Color(0xFFC9D2DE),
    error = Color(0xFFB42318),
    onError = Color(0xFFFFFFFF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA8C0E8),
    onPrimary = Color(0xFF0B1D3A),
    primaryContainer = Color(0xFF2C4A7C),
    onPrimaryContainer = Color(0xFFDCE8FA),
    background = Color(0xFF121A2C),
    onBackground = Color(0xFFEAF0FA),
    surface = Color(0xFF1B2740),
    onSurface = Color(0xFFEAF0FA),
    surfaceVariant = Color(0xFF26344F),
    onSurfaceVariant = Color(0xFFA9B8CC),
    outline = Color(0xFF5B7295),
    outlineVariant = Color(0xFF33496E),
    error = Color(0xFFFF6B5E),
    onError = Color(0xFF0B1D3A),
)

/** Accent-geel: alleen vulling/icoon, nooit tekst op licht. */
val AccentYellow = Color(0xFFFFC61A)

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun ThorTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val typography = Typography().let { base ->
        // Systeemfont (FontFamily.Default) met M3-schaal — Typography() default is dat al.
        base.copy(bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.Default))
    }
    MaterialTheme(
        colorScheme = if (isDark(mode)) DarkColors else LightColors,
        typography = typography,
        content = content,
    )
}

object BadgeColors {
    fun container(risk: String, dark: Boolean): Color = when (risk) {
        "SAFE" -> if (dark) Color(0xFF14301F) else Color(0xFFE6F4EA)
        "REVIEW" -> if (dark) Color(0xFF3A2E08) else Color(0xFFFEF3C7)
        else -> if (dark) Color(0xFF351417) else Color(0xFFFDECEA)
    }
    fun text(risk: String, dark: Boolean): Color = when (risk) {
        "SAFE" -> if (dark) Color(0xFF7ED491) else Color(0xFF137333)
        "REVIEW" -> if (dark) Color(0xFFFFD97A) else Color(0xFF7A4A00)
        else -> if (dark) Color(0xFFFF9A9A) else Color(0xFFA4262C)
    }
}
