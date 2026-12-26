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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.text.style.TextAlign as TcTextAlign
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
    Surface(color = BadgeColors.container(risk.name, dark), shape = androidx.compose.foundation.shape.CircleShape, modifier = modifier.heightIn(min = 28.dp)) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = BadgeColors.text(risk.name, dark), modifier = Modifier.size(16.dp))
            Text(stringResource(riskLabelRes(risk)), color = BadgeColors.text(risk.name, dark), style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.4.sp), fontWeight = FontWeight.Bold)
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
    IconTile(icon, contentDescription, modifier, sizeDp,
        CategoryTintColors(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer))
}

@Composable
fun IconTile(icon: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, sizeDp: Int = 40, tint: CategoryTintColors) {
    Box(
        modifier.size(sizeDp.dp).clip(MaterialTheme.shapes.small)
            .background(tint.container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint.content, modifier = Modifier.size((sizeDp * 0.55f).dp))
    }
}

@Composable
fun currentDark(): Boolean {
    val bg = MaterialTheme.colorScheme.background
    return (0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue) < 0.5f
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
    Categories.SCREENSHOTS -> Icons.Filled.Image
    Categories.LARGE_VIDEOS -> Icons.Filled.Movie
    Categories.OLD_DOWNLOADS -> Icons.Filled.Download
    Categories.PERCEPTUAL_DUPLICATES -> Icons.Filled.ContentCopy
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
fun StorageRing(usedFraction: Float, dark: Boolean, scanning: Boolean, reduceMotion: Boolean, percentText: String, semanticsText: String, junkFraction: Float = 0f, centreLabel: String? = null) {
    val target = usedFraction.coerceIn(0f, 1f)
    val junkTarget = junkFraction.coerceIn(0f, 1f)
    val anim = remember { Animatable(0f) }
    val junkAnim = remember { Animatable(0f) }
    LaunchedEffect(target, scanning) {
        if (!scanning) anim.animateTo(target, tween(if (reduceMotion) 0 else 700, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(junkTarget, scanning) {
        if (!scanning) junkAnim.animateTo(junkTarget, tween(if (reduceMotion) 0 else 700, delayMillis = if (reduceMotion) 0 else 120, easing = FastOutSlowInEasing))
    }
    val spin = if (scanning && !reduceMotion) {
        val tr = rememberInfiniteTransition(label = "scanring2")
        val a by tr.animateFloat(0f, 360f, infiniteRepeatable(tween(1200), RepeatMode.Restart), label = "rot2")
        a
    } else 0f
    Box(Modifier.fillMaxWidth().padding(vertical = ThorSpacing.md), contentAlignment = Alignment.Center) {
        val ringSize = if (LocalConfiguration.current.screenWidthDp >= 600) 168.dp else 208.dp
        Canvas(
            Modifier.size(ringSize).semantics(mergeDescendants = true) {
                contentDescription = semanticsText
                progressBarRangeInfo = androidx.compose.ui.semantics.ProgressBarRangeInfo(target, 0f..1f)
            }
        ) {
            val outerStroke = 14.dp.toPx()
            val insetO = outerStroke / 2
            val sizeO = Size(size.width - 2 * insetO, size.height - 2 * insetO)
            // Buitenring: effen #EAF1FF op track White .16
            drawArc(color = Color.White.copy(alpha = 0.16f), startAngle = -90f, sweepAngle = 360f, useCenter = false, topLeft = Offset(insetO, insetO), size = sizeO, style = Stroke(outerStroke, cap = StrokeCap.Round))
            drawArc(color = Color(0xFFEAF1FF), startAngle = -90f, sweepAngle = 360f * anim.value, useCenter = false, topLeft = Offset(insetO, insetO), size = sizeO, style = Stroke(outerStroke, cap = StrokeCap.Round))
            // Binnenring: junk, sweepGradient accent; tijdens scannen spin
            val innerStroke = 12.dp.toPx()
            val insetI = insetO + outerStroke + 6.dp.toPx() + innerStroke / 2
            val sizeI = Size(size.width - 2 * insetI, size.height - 2 * insetI)
            val brush = Brush.sweepGradient(listOf(Color(0xFFFFD83D), Color(0xFFFFB300), Color(0xFFFFD83D)),
                center = Offset(size.width / 2, size.height / 2))
            if (scanning) {
                drawArc(brush = brush, startAngle = -90f + spin, sweepAngle = 120f, useCenter = false, topLeft = Offset(insetI, insetI), size = sizeI, style = Stroke(innerStroke, cap = StrokeCap.Round))
            } else if (junkAnim.value > 0f) {
                drawArc(brush = brush, startAngle = -90f, sweepAngle = 360f * junkAnim.value.coerceIn(0f, 1f), useCenter = false, topLeft = Offset(insetI, insetI), size = sizeI, style = Stroke(innerStroke, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(percentText, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = HeroOn, textAlign = TextAlign.Center)
            if (centreLabel != null) Text(centreLabel, style = MaterialTheme.typography.labelLarge, color = HeroOnMuted, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun AnimatedCheck(reduceMotion: Boolean, partial: Boolean) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(if (reduceMotion) 0 else 700, easing = FastOutSlowInEasing))
    }
    val p = progress.value
    val errColor = MaterialTheme.colorScheme.error
    Canvas(Modifier.size(112.dp)) {
        val cx = size.width / 2; val cy = size.height / 2; val r = size.minDimension / 2 - 14.dp.toPx()
        if (!partial && !reduceMotion) {
            // 2 expansieringen, offset 0 / 180ms (~0.26 van 700ms)
            for ((delay, maxR) in listOf(0f to 1.18f, 0.26f to 1.42f)) {
                val local = ((p - delay) / (1f - delay)).coerceIn(0f, 1f)
                if (local > 0f) {
                    drawCircle(color = Color(0xFFFFC61A).copy(alpha = 0.45f * (1f - local)),
                        radius = r * (1f + (maxR - 1f) * local), center = Offset(cx, cy),
                        style = Stroke(2.dp.toPx()))
                }
            }
        }
        if (partial) {
            drawCircle(color = errColor, radius = r, center = Offset(cx, cy))
            val s = r * 0.42f
            val col = Color.White
            // kruis (donker-wit op rood schijf)
            drawLine(col, Offset(cx - s, cy - s), Offset(cx + s, cy + s), strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
            drawLine(col, Offset(cx + s, cy - s), Offset(cx - s, cy + s), strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
        } else {
            drawCircle(brush = Brush.horizontalGradient(listOf(Color(0xFFFFD83D), Color(0xFFFFB300)),
                startX = cx - r, endX = cx + r), radius = r, center = Offset(cx, cy))
            val s1 = Offset(cx - r * 0.55f, cy + 2.dp.toPx()); val mid = Offset(cx - r * 0.12f, cy + r * 0.4f); val e = Offset(cx + r * 0.6f, cy - r * 0.42f)
            fun lerp(a: Offset, b: Offset, tt: Float) = Offset(a.x + (b.x - a.x) * tt, a.y + (b.y - a.y) * tt)
            val col = OnAccent
            if (p <= 0.5f) {
                val end = lerp(s1, mid, p * 2)
                drawLine(col, s1, end, strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
            } else {
                drawLine(col, s1, mid, strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
                val end = lerp(mid, e, (p - 0.5f) * 2)
                drawLine(col, mid, end, strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
            }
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
            val langFocus = remember { androidx.compose.ui.focus.FocusRequester() }
            val touchExplL = touchExplorationEnabled()
            LaunchedEffect(selected) { if (selected && !touchExplL) runCatching { langFocus.requestFocus() } }
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).thorFocusRing()
                    .focusRequester(langFocus)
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

// ---------------------------------------------------------------- v2 componenten

@Composable
fun ThorBoltMark(modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color) {
    Canvas(modifier) {
        val pts = listOf(0.55f to 0.02f, 0.28f to 0.54f, 0.46f to 0.54f, 0.38f to 0.98f, 0.74f to 0.42f, 0.54f to 0.42f)
        val path = Path()
        pts.forEachIndexed { i, (fx, fy) ->
            val o = Offset(fx * size.width, fy * size.height)
            if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
        }
        path.close()
        drawPath(path, color)
    }
}

@Composable
fun HeroCard(modifier: Modifier = Modifier, dark: Boolean = false, content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge)
            .background(heroGradient(dark))
            .border(1.dp, Color.White.copy(alpha = 0.14f), MaterialTheme.shapes.extraLarge)
    ) {
        Canvas(Modifier.matchParentSize()) {
            // zachte cirkel linksboven
            drawCircle(color = Color.White.copy(alpha = 0.05f), radius = size.minDimension * 0.45f,
                center = Offset(size.width * 0.08f, size.height * 0.05f))
            // grote ThorBoltMark rechts buiten frame (deels weggesneden door clip)
            val bw = size.width * 0.55f; val bh = size.height * 1.15f
            val left = size.width - bw * 0.55f; val top = -bh * 0.08f
            val pts = listOf(0.55f to 0.02f, 0.28f to 0.54f, 0.46f to 0.54f, 0.38f to 0.98f, 0.74f to 0.42f, 0.54f to 0.42f)
            val path = Path()
            pts.forEachIndexed { i, (fx, fy) ->
                val o = Offset(left + fx * bw, top + fy * bh)
                if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
            }
            path.close()
            drawPath(path, Color.White.copy(alpha = 0.08f))
            // sheen bovenste 45%
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), androidx.compose.ui.graphics.Color.Transparent),
                    startY = 0f, endY = size.height * 0.45f),
                topLeft = Offset(0f, 0f), size = Size(size.width, size.height * 0.45f)
            )
        }
        Column(Modifier.padding(ThorSpacing.xxl)) { content() }
    }
}

@Composable
fun GlassPill(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color(0xFF12264A).copy(alpha = 0.45f),
        shape = androidx.compose.foundation.shape.CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        modifier = modifier,
    ) {
        Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = ThorSpacing.md, vertical = ThorSpacing.sm))
    }
}

@Composable
fun rememberCountUp(target: Long, reduceMotion: Boolean = false, durationMs: Int = 700): Long {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) {
        if (reduceMotion) anim.snapTo(target.toFloat())
        else anim.animateTo(target.toFloat(), tween(if (reduceMotion) 0 else durationMs, easing = FastOutSlowInEasing))
    }
    return kotlin.math.round(anim.value).toLong()
}

@Composable
fun StatTile(label: String, value: Int, tint: CategoryTintColors? = null, modifier: Modifier = Modifier) {
    val c = tint ?: CategoryTintColors(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
    Surface(color = c.container, shape = MaterialTheme.shapes.medium, modifier = modifier) {
        Column(Modifier.padding(ThorSpacing.md).heightIn(min = 64.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("$value", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = c.content)
            Text(label, style = MaterialTheme.typography.labelMedium, color = c.content)
        }
    }
}

@Composable
fun RankedBarRow(rank: Int, label: String, valueText: String, fraction: Float, tint: CategoryTintColors, sharePercent: Int, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    val semanticsText = stringResource(R.string.rank_semantics, label, sharePercent)
    Row(modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = semanticsText },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
        Box(Modifier.size(32.dp).clip(androidx.compose.foundation.shape.CircleShape)
            .background(if (rank in 1..3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center) {
            Text("$rank", color = if (rank in 1..3) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ThorSpacing.xs)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(valueText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 8.dp).clip(MaterialTheme.shapes.extraSmall).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).heightIn(min = 8.dp).clip(MaterialTheme.shapes.extraSmall)
                    .background(Brush.horizontalGradient(listOf(tint.content, tint.content.copy(alpha = 0.55f)))))
            }
        }
        trailing?.invoke()
    }
}

fun typeIconForName(name: String): ImageVector {
    val n = name.lowercase()
    return when {
        n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp") || n.endsWith(".gif") -> Icons.Filled.Image
        n.endsWith(".mp4") || n.endsWith(".mkv") || n.endsWith(".webm") || n.endsWith(".3gp") || n.endsWith(".mov") -> Icons.Filled.Movie
        n.endsWith(".mp3") || n.endsWith(".m4a") || n.endsWith(".aac") || n.endsWith(".ogg") -> Icons.Filled.MusicNote
        n.endsWith(".zip") || n.endsWith(".gz") || n.endsWith(".apk") || n.endsWith(".tar") -> Icons.Filled.Archive
        else -> Icons.Filled.Article
    }
}

@Composable
fun typeDotColorForName(name: String): androidx.compose.ui.graphics.Color {
    val n = name.lowercase()
    val darkNow = currentDark()
    return when {
        n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp") || n.endsWith(".gif") -> Color(0xFF0B4F4A).let { if (darkNow) Color(0xFF8FD8CC) else it }
        n.endsWith(".mp4") || n.endsWith(".mkv") || n.endsWith(".webm") || n.endsWith(".3gp") || n.endsWith(".mov") -> if (darkNow) Color(0xFFF5A8C0) else Color(0xFF8A1F3D)
        n.endsWith(".mp3") || n.endsWith(".m4a") || n.endsWith(".aac") || n.endsWith(".ogg") -> if (darkNow) Color(0xFFCDBFF5) else Color(0xFF4B2E83)
        n.endsWith(".zip") || n.endsWith(".gz") || n.endsWith(".apk") || n.endsWith(".tar") -> if (darkNow) Color(0xFFFFD97A) else Color(0xFF7A4A00)
        else -> if (darkNow) Color(0xFFB9C9DE) else Color(0xFF33465E)
    }
}

enum class IllustrationKind { EMPTY_RESULT, TRASH_EMPTY, ONBOARDING_HERO, SCAN_DONE }

/**
 * Brand-illustraties op 120-grid (Canvas schaalt): disc (60,60) r46 zacht vlak;
 * telefoon rechthoek r10 stroke 5 primary; scherm surfaceVariant; vinkbadge gele
 * cirkel + donker vinkpad; sparkels 4-punt ster R, binnenradius 0.28R.
 */
@Composable
fun IllustratedEmpty(kind: IllustrationKind, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier.size(120.dp)) {
        val s = size.minDimension / 120f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        fun sparkle(cx: Float, cy: Float, r: Float, color: androidx.compose.ui.graphics.Color) {
            val inner = r * 0.28f
            val path = Path()
            val pts = listOf(0f to -r, inner to -inner, r to 0f, inner to inner, 0f to r, -inner to inner, -r to 0f, -inner to -inner)
            pts.forEachIndexed { i, (dx, dy) ->
                val p = o(cx + dx, cy + dy)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            path.close()
            drawPath(path, color)
        }
        // zachte disc
        drawCircle(color = surfaceVariant, radius = 46 * s, center = o(60f, 60f))
        when (kind) {
            IllustrationKind.TRASH_EMPTY -> {
                // bak: trapezium + deksel
                val body = Path()
                body.moveTo(o(42f, 48f).x, o(42f, 48f).y); body.lineTo(o(78f, 48f).x, o(78f, 48f).y)
                body.lineTo(o(74f, 90f).x, o(74f, 90f).y); body.lineTo(o(46f, 90f).x, o(46f, 90f).y); body.close()
                drawPath(body, primary, style = Stroke(5 * s))
                drawLine(primary, o(38f, 42f), o(82f, 42f), strokeWidth = 5 * s, cap = StrokeCap.Round)
                drawLine(primary, o(54f, 42f), o(66f, 42f), strokeWidth = 5 * s, cap = StrokeCap.Round)
                // vinkbadge rechtsboven
                drawCircle(color = AccentYellow, radius = 13 * s, center = o(82f, 38f))
                drawLine(OnAccent, o(76f, 38f), o(81f, 43f), strokeWidth = 3.5f * s, cap = StrokeCap.Round)
                drawLine(OnAccent, o(81f, 43f), o(89f, 33f), strokeWidth = 3.5f * s, cap = StrokeCap.Round)
                sparkle(30f, 34f, 7f, AccentYellow); sparkle(92f, 72f, 5f, onSurfaceVariant)
            }
            IllustrationKind.ONBOARDING_HERO -> {
                drawRoundRect(color = primary, topLeft = o(40f, 22f), size = Size(40 * s, 76 * s),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10 * s, 10 * s), style = Stroke(5 * s))
                drawRoundRect(color = surfaceVariant, topLeft = o(46f, 30f), size = Size(28 * s, 52 * s),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6 * s, 6 * s))
                // opslagbalk die krimpt: vol deel + gestippeld verdwenen deel
                drawRoundRect(color = primary, topLeft = o(50f, 44f), size = Size(12 * s, 6 * s),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3 * s, 3 * s))
                for (i in 0 until 3) {
                    drawCircle(color = onSurfaceVariant, radius = 1.6f * s, center = o(66f + i * 3.5f, 47f))
                }
                drawCircle(color = AccentYellow, radius = 11 * s, center = o(84f, 84f))
                drawLine(OnAccent, o(79f, 84f), o(83f, 88f), strokeWidth = 3f * s, cap = StrokeCap.Round)
                drawLine(OnAccent, o(83f, 88f), o(90f, 79f), strokeWidth = 3f * s, cap = StrokeCap.Round)
                sparkle(28f, 36f, 6f, AccentYellow); sparkle(94f, 30f, 5f, onSurfaceVariant)
            }
            else -> {
                // telefoon + vinkbadge + sparkels (leeg resultaat / scan klaar)
                drawRoundRect(color = primary, topLeft = o(42f, 24f), size = Size(36 * s, 72 * s),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10 * s, 10 * s), style = Stroke(5 * s))
                drawRoundRect(color = surfaceVariant, topLeft = o(48f, 32f), size = Size(24 * s, 50 * s),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6 * s, 6 * s))
                drawCircle(color = AccentYellow, radius = 14 * s, center = o(84f, 86f))
                drawLine(OnAccent, o(77f, 86f), o(83f, 92f), strokeWidth = 4 * s, cap = StrokeCap.Round)
                drawLine(OnAccent, o(83f, 92f), o(92f, 80f), strokeWidth = 4 * s, cap = StrokeCap.Round)
                sparkle(28f, 34f, 7f, AccentYellow); sparkle(94f, 44f, 5f, onSurfaceVariant); sparkle(30f, 84f, 5f, AccentYellow)
            }
        }
    }
}
