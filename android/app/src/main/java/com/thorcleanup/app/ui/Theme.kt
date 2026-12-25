package com.thorcleanup.app.ui

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.thorcleanup.app.data.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF24457E), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E3F2), onPrimaryContainer = Color(0xFF122A4E),
    background = Color(0xFFF4F6F9), onBackground = Color(0xFF17233B),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF17233B),
    surfaceVariant = Color(0xFFE9EEF5), onSurfaceVariant = Color(0xFF4A5A73),
    outline = Color(0xFF8FA0B5), outlineVariant = Color(0xFFC9D2DE),
    error = Color(0xFFB42318), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDECEA), onErrorContainer = Color(0xFF410E0B),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFA8C0E8), onPrimary = Color(0xFF0B1D3A),
    primaryContainer = Color(0xFF2C4A7C), onPrimaryContainer = Color(0xFFDCE8FA),
    background = Color(0xFF121A2C), onBackground = Color(0xFFEAF0FA),
    surface = Color(0xFF1B2740), onSurface = Color(0xFFEAF0FA),
    surfaceVariant = Color(0xFF26344F), onSurfaceVariant = Color(0xFFA9B8CC),
    outline = Color(0xFF5B7295), outlineVariant = Color(0xFF33496E),
    error = Color(0xFFFF6B5E), onError = Color(0xFF0B1D3A),
    errorContainer = Color(0xFF4A1B18), onErrorContainer = Color(0xFFFFDAD6),
)

val AccentYellow = Color(0xFFFFC61A)
val OnAccent = Color(0xFF17233B)
val HeroOn = Color(0xFFFFFFFF)
val HeroOnMuted = Color(0xFFC9D2DE)

@Composable
fun heroGradient(dark: Boolean): Brush = Brush.linearGradient(
    if (dark) listOf(Color(0xFF0B1D3A), Color(0xFF2C4A7C)) else listOf(Color(0xFF1D2B4A), Color(0xFF24457E))
)
@Composable
fun ringTrackColor(dark: Boolean): Color = if (dark) Color(0xFF33496E) else Color(0xFFD9E3F2)

val ThorShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object ThorSpacing {
    val xs = 4.dp; val sm = 8.dp; val md = 12.dp; val lg = 16.dp; val xl = 20.dp; val xxl = 24.dp
}

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun rememberReduceMotion(): Boolean {
    val ctx = LocalContext.current
    return remember {
        runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }
}

@Composable
fun ThorTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val typography = Typography().let { base ->
        base.copy(bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.Default))
    }
    MaterialTheme(
        colorScheme = if (isDark(mode)) DarkColors else LightColors,
        typography = typography, shapes = ThorShapes, content = content,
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
