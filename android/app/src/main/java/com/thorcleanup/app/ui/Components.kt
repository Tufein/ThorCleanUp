package com.thorcleanup.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thorcleanup.app.AgeParts
import com.thorcleanup.app.AgeUnit
import com.thorcleanup.app.Categories
import com.thorcleanup.app.Finding
import com.thorcleanup.app.LocalizedReason
import com.thorcleanup.app.R
import com.thorcleanup.app.Risk
import com.thorcleanup.app.ageParts
import com.thorcleanup.app.data.AppLanguage
import java.util.Locale

@Composable
fun riskLabelRes(risk: Risk): Int = when (risk) {
    Risk.SAFE -> R.string.risk_safe
    Risk.REVIEW -> R.string.risk_review
    Risk.NEVER -> R.string.risk_never
}

@Composable
fun RiskBadge(risk: Risk, dark: Boolean, modifier: Modifier = Modifier) {
    val icon = when (risk) {
        Risk.SAFE -> Icons.Filled.CheckCircle
        Risk.REVIEW -> Icons.Filled.Warning
        Risk.NEVER -> Icons.Filled.Block
    }
    Surface(color = BadgeColors.container(risk.name, dark), shape = MaterialTheme.shapes.small, modifier = modifier) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = BadgeColors.text(risk.name, dark), modifier = Modifier.size(14.dp))
            Text(stringResource(riskLabelRes(risk)), color = BadgeColors.text(risk.name, dark), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ExampleChip() {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.example_chip), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(ThorSpacing.md))
    }
}

@Composable
fun HonestTextRes(res: Int) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(res), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(ThorSpacing.md))
    }
}
@Composable
fun HonestText(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(ThorSpacing.md))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null, subtitle: String? = null, backDescription: String? = null) {
    TopAppBar(
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backDescription ?: stringResource(R.string.common_back))
                }
            }
        },
    )
}

@Composable
fun IconTile(icon: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, sizeDp: Int = 40) {
    Box(
        modifier.size(sizeDp.dp).clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size((sizeDp * 0.55f).dp))
    }
}

@Composable
fun DrawableIconTile(res: Int, contentDescription: String?) {
    Box(
        Modifier.size(40.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(res), contentDescription = contentDescription, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
    }
}

fun categoryIcon(categoryId: String): ImageVector = when (categoryId) {
    Categories.OWN_CACHE -> Icons.Filled.CleaningServices
    Categories.THUMBNAILS -> Icons.Filled.Image
    Categories.JUNK_CROSS_OS -> Icons.Filled.FolderSpecial
    Categories.ROTATED_LOGS -> Icons.Filled.History
    Categories.JUNK_EDITOR -> Icons.Filled.EditNote
    Categories.DESKTOP_INI -> Icons.Filled.DesktopWindows
    Categories.PARTIAL_DOWNLOADS -> Icons.Filled.Download
    Categories.DUPLICATES -> Icons.Filled.ContentCopy
    Categories.LARGE_OLD -> Icons.Filled.Movie
    Categories.OLD_APKS -> Icons.Filled.Inventory2
    Categories.EMPTY_DIRS -> Icons.Filled.FolderOpen
    Categories.DEV_ARTIFACTS -> Icons.Filled.Code
    else -> Icons.Filled.Lock
}

fun typeIconVector(f: Finding): ImageVector = when {
    f.categoryId == Categories.DUPLICATES -> Icons.Filled.ContentCopy
    f.categoryId == Categories.LARGE_OLD -> Icons.Filled.Movie
    f.categoryId == Categories.OLD_APKS -> Icons.Filled.Inventory2
    f.categoryId == Categories.EMPTY_DIRS || f.categoryId == Categories.DEV_ARTIFACTS -> Icons.Filled.FolderOpen
    f.name.lowercase().let { it.endsWith(".jpg") || it.endsWith(".png") || it.endsWith(".webp") || it.contains(".thumbnails") } -> Icons.Filled.Image
    f.name.lowercase().let { it.endsWith(".mp4") || it.endsWith(".mkv") || it.endsWith(".3gp") } -> Icons.Filled.Movie
    f.name.lowercase().let { it.endsWith(".mp3") || it.endsWith(".m4a") || it.endsWith(".aac") } -> Icons.Filled.MusicNote
    f.name.lowercase().let { it.endsWith(".zip") || it.endsWith(".gz") || it.endsWith(".apk") } -> Icons.Filled.Archive
    f.name.lowercase().let { it.endsWith(".log.1") || it.endsWith(".log.gz") || it.contains(".log.") || it.endsWith(".txt") || it.endsWith(".ini") } -> Icons.Filled.Article
    else -> Icons.Filled.Article
}

@Composable
fun activeLocale(): Locale = LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()

@Composable
fun formatAgeLocalized(modifiedMs: Long, nowMs: Long): String {
    val p: AgeParts = ageParts(modifiedMs, nowMs)
    return when (p.unit) {
        AgeUnit.TODAY -> stringResource(R.string.age_today)
        AgeUnit.DAYS -> pluralStringResource(R.plurals.age_days, p.amount.toInt(), p.amount)
        AgeUnit.MONTHS -> pluralStringResource(R.plurals.age_months, p.amount.toInt(), p.amount)
        AgeUnit.YEARS -> pluralStringResource(R.plurals.age_years, p.amount.toInt(), p.amount)
    }
}

@Composable
fun ReasonText(reason: LocalizedReason, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodySmall, color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified) {
    val text = if (reason.args.isEmpty()) stringResource(reason.res)
    else stringResource(reason.res, *reason.args.toTypedArray())
    Text(text, style = style, color = color)
}

@Composable
fun FindingReasonText(f: Finding, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodySmall) {
    var text = if (f.reasonArgs.isEmpty()) stringResource(f.reasonRes) else stringResource(f.reasonRes, *f.reasonArgs.toTypedArray())
    if (f.reasonSuffixRes != 0) text += stringResource(f.reasonSuffixRes)
    Text(text, style = style)
}

@Composable
fun StorageRing(usedFraction: Float, dark: Boolean, scanning: Boolean, reduceMotion: Boolean, percentText: String, semanticsText: String) {
    val target = usedFraction.coerceIn(0f, 1f)
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target, scanning) {
        if (!scanning) anim.animateTo(target, tween(if (reduceMotion) 0 else 600, easing = FastOutSlowInEasing))
    }
    val spin = if (scanning && !reduceMotion) {
        val t = rememberInfiniteTransition(label = "scanring")
        val a by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1400), RepeatMode.Restart), label = "rot")
        a
    } else 0f
    Box(Modifier.fillMaxWidth().padding(vertical = ThorSpacing.md), contentAlignment = Alignment.Center) {
        val trackColor = ringTrackColor(dark)
        Canvas(
            Modifier.size(196.dp).semantics(mergeDescendants = true) {
                contentDescription = semanticsText
                progressBarRangeInfo = androidx.compose.ui.semantics.ProgressBarRangeInfo(target, 0f..1f)
            }
        ) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - 2 * inset, size.height - 2 * inset)
            drawArc(color = trackColor, startAngle = -90f, sweepAngle = 360f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (scanning) {
                drawArc(color = AccentYellow, startAngle = -90f + spin, sweepAngle = 100f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            } else {
                drawArc(color = AccentYellow, startAngle = -90f, sweepAngle = 360f * anim.value, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Text(percentText, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = HeroOn, textAlign = TextAlign.Center)
    }
}

@Composable
fun AnimatedCheck(reduceMotion: Boolean, partial: Boolean) {
    val progress = remember { Animatable(0f) }
    val dotsAlpha = remember { Animatable(if (reduceMotion) 0f else 1f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(if (reduceMotion) 0 else 550, easing = FastOutSlowInEasing))
        if (!reduceMotion && !partial) dotsAlpha.animateTo(0f, tween(500))
    }
    val okColor = AccentYellow
    val errColor = MaterialTheme.colorScheme.error
    val useColor = if (partial) errColor else okColor
    Canvas(Modifier.size(96.dp)) {
        val cx = size.width / 2; val cy = size.height / 2; val r = size.minDimension / 2 - 8.dp.toPx()
        if (!partial && !reduceMotion) {
            for (i in 0 until 12) {
                val ang = (i * 30f - 90f) * (Math.PI / 180f).toFloat()
                val rr = r + 6.dp.toPx()
                drawCircle(
                    color = AccentYellow.copy(alpha = dotsAlpha.value),
                    radius = 3.dp.toPx(),
                    center = Offset(cx + rr * kotlin.math.cos(ang), cy + rr * kotlin.math.sin(ang)),
                )
            }
        }
        drawCircle(color = useColor, radius = r, center = Offset(cx, cy), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
        // check path length-interpolated
        val p = progress.value
        val s1 = Offset(cx - r * 0.55f, cy + 2.dp.toPx()); val mid = Offset(cx - r * 0.12f, cy + r * 0.4f); val e = Offset(cx + r * 0.6f, cy - r * 0.42f)
        fun lerp(a: Offset, b: Offset, t: Float) = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
        if (p <= 0.5f) {
            val end = lerp(s1, mid, p * 2)
            drawLine(useColor, s1, end, strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
        } else {
            drawLine(useColor, s1, mid, strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
            val end = lerp(mid, e, (p - 0.5f) * 2)
            drawLine(useColor, mid, end, strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageChipsRow(current: AppLanguage, onSelect: (AppLanguage) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
        AppLanguage.entries.forEach { lang ->
            val label = when (lang) {
                AppLanguage.SYSTEM -> stringResource(R.string.settings_language_system)
                AppLanguage.NL -> stringResource(R.string.settings_language_nl)
                AppLanguage.EN -> stringResource(R.string.settings_language_en)
                AppLanguage.DE -> stringResource(R.string.settings_language_de)
            }
            val code = when (lang) {
                AppLanguage.SYSTEM -> "SYS"; AppLanguage.NL -> "NL"; AppLanguage.EN -> "EN"; AppLanguage.DE -> "DE"
            }
            Surface(
                color = if (current == lang) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp).selectable(selected = current == lang, role = Role.RadioButton) { onSelect(lang) },
            ) {
                Row(Modifier.padding(horizontal = ThorSpacing.md, vertical = ThorSpacing.sm), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                    Text(code, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(label, fontWeight = if (current == lang) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageRadioRows(current: AppLanguage, onSelect: (AppLanguage) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
        AppLanguage.entries.forEach { lang ->
            val label = when (lang) {
                AppLanguage.SYSTEM -> stringResource(R.string.settings_language_system)
                AppLanguage.NL -> stringResource(R.string.settings_language_nl)
                AppLanguage.EN -> stringResource(R.string.settings_language_en)
                AppLanguage.DE -> stringResource(R.string.settings_language_de)
            }
            val code = when (lang) {
                AppLanguage.SYSTEM -> "SYS"; AppLanguage.NL -> "NL"; AppLanguage.EN -> "EN"; AppLanguage.DE -> "DE"
            }
            val selected = current == lang
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .selectable(selected = selected, role = Role.RadioButton) { onSelect(lang) },
            ) {
                Row(Modifier.padding(ThorSpacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                    Box(Modifier.size(32.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Text(code, color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
                    if (selected) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
    Spacer(Modifier.size(ThorSpacing.xs))
}
