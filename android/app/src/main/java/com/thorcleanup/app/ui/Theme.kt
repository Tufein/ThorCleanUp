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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thorcleanup.app.data.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF24457E), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE7FA), onPrimaryContainer = Color(0xFF152E57),
    background = Color(0xFFF3F6FB), onBackground = Color(0xFF17233B),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF17233B),
    surfaceVariant = Color(0xFFE9EFF7), onSurfaceVariant = Color(0xFF465B7A),
    outline = Color(0xFF8FA0B5), outlineVariant = Color(0xFFC9D2DE),
    error = Color(0xFFB42318), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDECEA), onErrorContainer = Color(0xFF410E0B),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFA8C4F0), onPrimary = Color(0xFF0B1D3A),
    primaryContainer = Color(0xFF2C4A7C), onPrimaryContainer = Color(0xFFDCE8FA),
    background = Color(0xFF101A2C), onBackground = Color(0xFFE8EFFB),
    surface = Color(0xFF18263F), onSurface = Color(0xFFE8EFFB),
    surfaceVariant = Color(0xFF22314E), onSurfaceVariant = Color(0xFFA9BCD6),
    outline = Color(0xFF5B7295), outlineVariant = Color(0xFF33496E),
    error = Color(0xFFFF6B5E), onError = Color(0xFF0B1D3A),
    errorContainer = Color(0xFF4A1B18), onErrorContainer = Color(0xFFFFDAD6),
)
private val AmoledColors = DarkColors.copy(
    background = Color(0xFF000000), surface = Color(0xFF0A0F1A),
    surfaceVariant = Color(0xFF111827), outlineVariant = Color(0xFF263449),
)

val AccentYellow = Color(0xFFFFC61A)
val OnAccent = Color(0xFF17233B)
val HeroOn = Color(0xFFFFFFFF)
val HeroOnMuted = Color(0xFFC9D2DE)

val accentGradient: Brush = Brush.horizontalGradient(listOf(Color(0xFFFFD83D), Color(0xFFFFB300)))

/** HeroBrush diagonaal 3 stops; AMOLED herkend aan puur zwarte achtergrond. */
@Composable
fun heroGradient(dark: Boolean): Brush {
    val bg = MaterialTheme.colorScheme.background
    return when {
        bg == Color.Black -> Brush.linearGradient(listOf(Color(0xFF050B18), Color(0xFF12264A), Color(0xFF1B3560)))
        dark -> Brush.linearGradient(listOf(Color(0xFF0A1836), Color(0xFF1D3A6B), Color(0xFF2E4F8A)))
        else -> Brush.linearGradient(listOf(Color(0xFF16294F), Color(0xFF24457E), Color(0xFF2F559E)))
    }
}

fun heroBrush(dark: Boolean, amoled: Boolean = false): Brush = when {
    amoled -> Brush.linearGradient(listOf(Color(0xFF050B18), Color(0xFF12264A), Color(0xFF1B3560)))
    dark -> Brush.linearGradient(listOf(Color(0xFF0A1836), Color(0xFF1D3A6B), Color(0xFF2E4F8A)))
    else -> Brush.linearGradient(listOf(Color(0xFF16294F), Color(0xFF24457E), Color(0xFF2F559E)))
}

@Composable
fun ringTrackColor(dark: Boolean): Color = if (dark) Color(0xFF33496E) else Color(0xFFD9E3F2)

val ThorShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object ThorSpacing {
    val xs = 4.dp; val sm = 8.dp; val md = 12.dp; val lg = 16.dp; val xl = 20.dp; val xxl = 24.dp; val xxxl = 32.dp
}

object ThorMotion {
    val emphasized = androidx.compose.animation.core.FastOutSlowInEasing
    const val durShort = 150; const val durMedium = 300; const val durLong = 600; const val durHero = 800
    val spring = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.85f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow)
}

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK, ThemeMode.AMOLED -> true
}

@Composable
fun isAmoled(mode: ThemeMode): Boolean = mode == ThemeMode.AMOLED

@Composable
fun rememberReduceMotion(): Boolean {
    val ctx = LocalContext.current
    return remember {
        runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }
}

/** Landscape-variant (>=600dp): bodyLarge 18sp, bodySmall 13sp; rest gelijk aan thorTypography. */
fun thorTypographyLandscape() = thorTypography().let { base ->
    Typography(
        displaySmall = base.displaySmall, headlineMedium = base.headlineMedium, headlineSmall = base.headlineSmall,
        titleLarge = base.titleLarge, titleMedium = base.titleMedium,
        bodyLarge = base.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
        bodyMedium = base.bodyMedium,
        bodySmall = base.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
        labelMedium = base.labelMedium, labelLarge = base.labelLarge,
    )
}

private fun thorTypography() = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Default, fontSize = 12.sp, lineHeight = 16.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
)

@Composable
fun ThorTheme(mode: ThemeMode, landscape: Boolean? = null, content: @Composable () -> Unit) {
    val isLandscape = landscape ?: (LocalConfiguration.current.screenWidthDp >= 600)
    MaterialTheme(
        colorScheme = when (mode) {
            ThemeMode.AMOLED -> AmoledColors
            else -> if (isDark(mode)) DarkColors else LightColors
        },
        typography = if (isLandscape) thorTypographyLandscape() else thorTypography(), shapes = ThorShapes, content = content,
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

data class CategoryTintColors(val container: Color, val content: Color)

/** 7 tint-families (licht/donker) uit het v2-palet. */
fun categoryTint(categoryId: String, dark: Boolean): CategoryTintColors {
    return when (categoryId) {
        "own_cache" -> if (dark) CategoryTintColors(Color(0xFF223A63), Color(0xFFA8C4F0)) else CategoryTintColors(Color(0xFFDCE7FA), Color(0xFF1D4E89))
        "thumbnails", "duplicates", "perceptual_duplicates", "screenshots" ->
            if (dark) CategoryTintColors(Color(0xFF34275C), Color(0xFFCDBFF5)) else CategoryTintColors(Color(0xFFEAE3FF), Color(0xFF4B2E83))
        "junk_cross_os", "empty_dirs", "old_downloads" ->
            if (dark) CategoryTintColors(Color(0xFF12322E), Color(0xFF8FD8CC)) else CategoryTintColors(Color(0xFFD3EFEA), Color(0xFF0B4F4A))
        "rotated_logs", "desktop_ini", "__never__" ->
            if (dark) CategoryTintColors(Color(0xFF26344F), Color(0xFFB9C9DE)) else CategoryTintColors(Color(0xFFE4EAF2), Color(0xFF33465E))
        "junk_editor", "old_apks" ->
            if (dark) CategoryTintColors(Color(0xFF4A3508), Color(0xFFFFD97A)) else CategoryTintColors(Color(0xFFFCE8C8), Color(0xFF7A4A00))
        "partial_downloads", "large_old", "large_videos" ->
            if (dark) CategoryTintColors(Color(0xFF4A1E2E), Color(0xFFF5A8C0)) else CategoryTintColors(Color(0xFFFDE3EC), Color(0xFF8A1F3D))
        "dev_artifacts" ->
            if (dark) CategoryTintColors(Color(0xFF1E3A22), Color(0xFF9ED6A5)) else CategoryTintColors(Color(0xFFDCEDD8), Color(0xFF1B5E20))
        else -> if (dark) CategoryTintColors(Color(0xFF26344F), Color(0xFFB9C9DE)) else CategoryTintColors(Color(0xFFE4EAF2), Color(0xFF33465E))
    }
}
