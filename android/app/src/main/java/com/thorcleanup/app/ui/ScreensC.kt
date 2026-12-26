package com.thorcleanup.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thorcleanup.app.R
import com.thorcleanup.app.analyzer.AnalyzerData
import com.thorcleanup.app.analyzer.AnalyzerLoader
import com.thorcleanup.app.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable private fun sc(res: Int) = stringResource(res)
@Composable private fun sc(res: Int, vararg a: Any) = stringResource(res, *a)

// ---------------------------------------------------------------- Meer-hub

@Composable
fun MoreScreen(
    currentVersion: String,
    updateAvailableVersion: String?,
    trashCount: Int,
    onTrash: () -> Unit,
    onSettings: () -> Unit,
    onStorage: () -> Unit,
) {
    val darkNow = currentDark()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ThorSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(ThorSpacing.md),
    ) {
        Text(sc(R.string.nav_more), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        // Prullenbak (Slate)
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth(), onClick = onTrash) {
            Row(Modifier.padding(ThorSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                IconTile(Icons.Filled.DeleteOutline, null, sizeDp = 48, tint = categoryTint("rotated_logs", darkNow))
                Column(Modifier.weight(1f)) {
                    Text(sc(R.string.common_trash), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                    if (trashCount > 0) Text(sc(R.plurals.items_count, trashCount, trashCount), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        // Instellingen (Teal)
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth(), onClick = onSettings) {
            Row(Modifier.padding(ThorSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                IconTile(Icons.Filled.Settings, null, sizeDp = 48, tint = categoryTint("junk_cross_os", darkNow))
                Text(sc(R.string.common_settings), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            }
        }
        // Opslag (alias naar analyser; handig vanaf Meer)
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth(), onClick = onStorage) {
            Row(Modifier.padding(ThorSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                IconTile(Icons.Filled.PhotoLibrary, null, sizeDp = 48, tint = categoryTint("own_cache", darkNow))
                Text(sc(R.string.nav_storage), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            }
        }
        // Updates-statusrij (Blauw)
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth(), onClick = onSettings) {
            Row(Modifier.padding(ThorSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                IconTile(Icons.Filled.Update, null, sizeDp = 48, tint = categoryTint("own_cache", darkNow))
                Column(Modifier.weight(1f)) {
                    Text(sc(R.string.settings_updates), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (updateAvailableVersion != null) sc(R.string.update_available_title, updateAvailableVersion)
                        else sc(R.string.settings_current_version, currentVersion),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        // Widget-previewkaart (nog geen echte widget in v1.3)
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(ThorSpacing.lg), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                Text(sc(R.string.widget_title), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                Box(Modifier.fillMaxWidth().heightIn(min = 112.dp).clip(MaterialTheme.shapes.large).background(heroGradient(darkNow))) {
                    Row(Modifier.padding(ThorSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                        Canvas(Modifier.size(56.dp)) {
                            val stroke = 7.dp.toPx()
                            val inset = stroke / 2
                            drawArc(color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.16f), startAngle = -90f, sweepAngle = 360f, useCenter = false,
                                topLeft = Offset(inset, inset), size = Size(size.width - 2 * inset, size.height - 2 * inset), style = Stroke(stroke, cap = StrokeCap.Round))
                            drawArc(color = AccentYellow, startAngle = -90f, sweepAngle = 220f, useCenter = false,
                                topLeft = Offset(inset, inset), size = Size(size.width - 2 * inset, size.height - 2 * inset), style = Stroke(stroke, cap = StrokeCap.Round))
                        }
                        Column {
                            Text(sc(R.string.widget_preview_text), color = HeroOn, fontWeight = FontWeight.Bold)
                            Text(sc(R.string.widget_preview_junk), color = HeroOnMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Text(sc(R.string.widget_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        // Over-kaart
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(ThorSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                IconTile(Icons.Filled.Info, null, sizeDp = 48)
                Column {
                    Text("ThorCleanUp", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                    Text(sc(R.string.dashboard_version, currentVersion), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.size(ThorSpacing.xxl))
    }
}

// ---------------------------------------------------------------- Opslag-analyzer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorageAnalysisScreen(
    hasMediaPermission: Boolean,
    hasUsageAccess: Boolean,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenAppDetails: (String) -> Unit,
    onOpenInResults: (String) -> Unit,
    onRegisterActions: ((primary: () -> Unit, secondary: () -> Unit) -> Unit)? = null,
) {
    val ctx = LocalContext.current
    val locale = activeLocale()
    var data by remember { mutableStateOf<AnalyzerData?>(null) }
    var loading by remember { mutableStateOf(true) }
    var segment by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("MEDIA") }
    val darkNow = currentDark()

    LaunchedEffect(hasMediaPermission, hasUsageAccess) {
        loading = true
        data = withContext(Dispatchers.IO) { runCatching { AnalyzerLoader.load(ctx, hasMediaPermission) }.getOrNull() }
        loading = false
    }

    Column(Modifier.fillMaxSize().padding(horizontal = ThorSpacing.lg).padding(top = ThorSpacing.lg, bottom = ThorSpacing.lg)) {
        Text(sc(R.string.storage_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.size(ThorSpacing.sm))
        if (!hasMediaPermission) HonestTextRes(R.string.storage_permission_text)
        val d = data
        if (d != null && d.incomplete) HonestTextRes(R.string.storage_incomplete)

        // Glas-segmenten in mini-hero
        HeroCard(dark = darkNow, modifier = Modifier.padding(vertical = ThorSpacing.md)) {
            Text(sc(R.string.storage_title), style = MaterialTheme.typography.titleMedium, color = HeroOnMuted)
            val total = d?.media?.total ?: 0L
            Text(formatBytes(total, locale), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = HeroOn)
            Spacer(Modifier.size(ThorSpacing.sm))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                val segFocus = remember { androidx.compose.ui.focus.FocusRequester() }
                val touchExplA = touchExplorationEnabled()
                LaunchedEffect(Unit) { if (!touchExplA) runCatching { segFocus.requestFocus() } }
                listOf("MEDIA" to sc(R.string.storage_segment_media), "FOLDERS" to sc(R.string.storage_segment_folders), "APPS" to sc(R.string.storage_segment_apps)).forEachIndexed { chipIdx, (k, lbl) ->
                    androidx.compose.material3.FilterChip(
                        selected = segment == k, onClick = { segment = k },
                        modifier = Modifier.thorFocusRing().then(if (chipIdx == 0) Modifier.focusRequester(segFocus) else Modifier),
                        label = { Text(lbl) },
                        leadingIcon = {
                            Icon(when (k) { "MEDIA" -> Icons.Filled.PhotoLibrary; "FOLDERS" -> Icons.Filled.FolderOpen; else -> Icons.Filled.Apps }, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                    )
                }
            }
        }

        if (loading && d == null) {
            Text(sc(R.string.scan_media_library), style = MaterialTheme.typography.bodyMedium)
        } else if (d != null) {
            // ---- Tweepanelen (breed): links lijst, rechts detailkaart van geselecteerde slice ----
            val twoPaneAnalyzer = windowWidthDp() >= 640 && androidx.compose.ui.platform.LocalDensity.current.fontScale < 1.5f
            var selectedSlice by androidx.compose.runtime.saveable.rememberSaveable(segment) { mutableStateOf(0) }
            if (twoPaneAnalyzer && d != null) {
                data class SliceRow(val label: String, val sub: String, val bytes: Long, val share: Int, val tintKey: String)
                val mediaRows = listOf(
                    sc(R.string.storage_media_images) to d.media.images,
                    sc(R.string.storage_media_video) to d.media.video,
                    sc(R.string.storage_media_audio) to d.media.audio,
                    sc(R.string.storage_media_downloads) to d.media.downloads,
                )
                val rowsDesc: List<SliceRow> = when (segment) {
                    "FOLDERS" -> d.folders.map { (path, bytes) ->
                        SliceRow(path, sc(R.string.storage_filter_label, path), bytes,
                            if (d.media.total > 0) ((bytes * 100) / d.media.total).toInt() else 0, "junk_cross_os")
                    }
                    "APPS" -> if (d.hasUsageAccess) {
                        val appsTotal = d.apps.sumOf { it.totalBytes }
                        d.apps.map { app ->
                            SliceRow(app.pkg, sc(R.string.storage_app_total_cache, formatBytes(app.totalBytes, locale), formatBytes(app.cacheBytes, locale)), app.totalBytes,
                                if (appsTotal > 0) ((app.totalBytes * 100) / appsTotal).toInt() else 0, "own_cache")
                        }
                    } else emptyList()
                    else -> {
                        val tintKeys2 = listOf("thumbnails", "large_videos", "perceptual_duplicates", "old_downloads")
                        mediaRows.mapIndexed { idx, (label, bytes) ->
                            SliceRow(label, "", bytes, if (d.media.total > 0) ((bytes * 100) / d.media.total).toInt() else 0, tintKeys2.getOrElse(idx) { "own_cache" })
                        }
                    }
                }
                val sel = rowsDesc.getOrNull(selectedSlice.coerceIn(0, maxOf(0, rowsDesc.lastIndex)))
                val selApp = if (segment == "APPS" && d.hasUsageAccess) d.apps.getOrNull(selectedSlice) else null
                val primaryAction: () -> Unit = {
                    when {
                        segment == "APPS" && selApp != null -> onOpenAppDetails(selApp.pkg)
                        sel != null -> onOpenInResults(sel.label)
                    }
                }
                val secondaryAction: () -> Unit = {
                    if (segment == "APPS" && selApp != null) {
                        runCatching { ctx.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:" + selApp.pkg))) }
                    } else if (sel != null) onOpenInResults(sel.label)
                }
                LaunchedEffect(segment, selectedSlice, d) { onRegisterActions?.invoke(primaryAction, secondaryAction) }
                if (segment == "APPS" && !d.hasUsageAccess) {
                    Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(ThorSpacing.lg), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                            Text(sc(R.string.analyzer_no_access), fontWeight = FontWeight.SemiBold)
                            Text(sc(R.string.analyzer_unknown_cache))
                            OutlinedButton(onClick = onOpenUsageAccessSettings, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(sc(R.string.analyzer_open_usage)) }
                        }
                    }
                } else if (rowsDesc.isEmpty()) {
                    Text(sc(R.string.storage_permission_text))
                } else {
                    val maxB = rowsDesc.maxOfOrNull { it.bytes } ?: 1L
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                        Column(Modifier.weight(0.45f).fillMaxSize()) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm), modifier = Modifier.fillMaxSize()) {
                                items(rowsDesc.size) { idx ->
                                    val r = rowsDesc[idx]
                                    val isSel = idx == selectedSlice
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth().thorFocusRing()
                                            .onFocusChangedCompat { if (it) selectedSlice = idx }
                                            .thorGamepadActivate { selectedSlice = idx }
                                            .clickable { selectedSlice = idx },
                                    ) {
                                        Column(Modifier.padding(horizontal = ThorSpacing.sm, vertical = ThorSpacing.xs)) {
                                            RankedBarRow(
                                                rank = idx + 1, label = r.label,
                                                valueText = formatBytes(r.bytes, locale),
                                                fraction = if (maxB > 0) r.bytes.toFloat() / maxB.toFloat() else 0f,
                                                tint = categoryTint(r.tintKey, darkNow),
                                                sharePercent = r.share,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Column(
                            Modifier.weight(0.55f).fillMaxSize().verticalScroll(rememberScrollState()).padding(ThorSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(ThorSpacing.md),
                        ) {
                            Text(sc(R.string.analyzer_detail_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            if (sel != null) {
                                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                        Text(sel.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (sel.sub.isNotBlank()) Text(sel.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(formatBytes(sel.bytes, locale), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                        Text(sc(R.string.results_share_semantics, sel.share), style = MaterialTheme.typography.bodyMedium)
                                        if (segment == "APPS" && selApp != null) {
                                            OutlinedButton(onClick = { onOpenAppDetails(selApp.pkg) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(sc(R.string.analyzer_details)) }
                                            OutlinedButton(onClick = secondaryAction, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(sc(R.string.analyzer_uninstall)) }
                                        } else {
                                            OutlinedButton(onClick = primaryAction, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(sc(R.string.analyzer_open_in_results)) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else when (segment) {
                "FOLDERS" -> {
                    if (d.folders.isEmpty()) {
                        Text(sc(R.string.storage_permission_text))
                    } else {
                        val max = d.folders.maxOfOrNull { it.second } ?: 1L
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(ThorSpacing.md), modifier = Modifier.weight(1f)) {
                            items(d.folders.size) { idx ->
                                val (path, bytes) = d.folders[idx]
                                Column(verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                    RankedBarRow(
                                        rank = idx + 1, label = path, valueText = formatBytes(bytes, locale),
                                        fraction = if (max > 0) bytes.toFloat() / max.toFloat() else 0f,
                                        tint = categoryTint("junk_cross_os", darkNow),
                                        sharePercent = if (d.media.total > 0) ((bytes * 100) / d.media.total).toInt() else 0,
                                        trailing = {
                                            OutlinedButton(onClick = { onOpenInResults(path) }) { Text(sc(R.string.analyzer_open_in_results)) }
                                        },
                                    )
                                    Text(sc(R.string.storage_filter_label, path), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                "APPS" -> {
                    if (!d.hasUsageAccess) {
                        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(ThorSpacing.lg), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                Text(sc(R.string.analyzer_no_access), fontWeight = FontWeight.SemiBold)
                                Text(sc(R.string.analyzer_unknown_cache))
                                OutlinedButton(onClick = onOpenUsageAccessSettings, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(sc(R.string.analyzer_open_usage)) }
                            }
                        }
                    } else if (d.apps.isEmpty()) {
                        Text(sc(R.string.analyzer_unknown_cache))
                    } else {
                        val max = d.apps.maxOfOrNull { it.totalBytes } ?: 1L
                        val now = System.currentTimeMillis()
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(ThorSpacing.md), modifier = Modifier.weight(1f)) {
                            items(d.apps.size) { idx ->
                                val app = d.apps[idx]
                                val unused30 = app.lastUsedMs > 0 && (now - app.lastUsedMs) > 30L * 86_400_000L
                                Column(verticalArrangement = Arrangement.spacedBy(ThorSpacing.xs)) {
                                    RankedBarRow(
                                        rank = idx + 1, label = app.pkg,
                                        valueText = sc(R.string.storage_app_total_cache, formatBytes(app.totalBytes, locale), formatBytes(app.cacheBytes, locale)),
                                        fraction = if (max > 0) app.totalBytes.toFloat() / max.toFloat() else 0f,
                                        tint = categoryTint("own_cache", darkNow),
                                        sharePercent = if (max > 0) ((app.totalBytes * 100) / max).coerceAtMost(100).toInt() else 0,
                                    )
                                    if (unused30) {
                                        Text(sc(R.string.storage_last_used_badge, com.thorcleanup.app.formatDate(app.lastUsedMs, locale)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                        OutlinedButton(onClick = { onOpenAppDetails(app.pkg) }) { Text(sc(R.string.analyzer_details)) }
                                        OutlinedButton(onClick = {
                                            runCatching {
                                                ctx.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:" + app.pkg)))
                                            }
                                        }) { Text(sc(R.string.analyzer_uninstall)) }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val rows = listOf(
                        sc(R.string.storage_media_images) to d.media.images,
                        sc(R.string.storage_media_video) to d.media.video,
                        sc(R.string.storage_media_audio) to d.media.audio,
                        sc(R.string.storage_media_downloads) to d.media.downloads,
                    )
                    val max = rows.maxOfOrNull { it.second } ?: 1L
                    val tintKeys = listOf("thumbnails", "large_videos", "perceptual_duplicates", "old_downloads")
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(ThorSpacing.md), modifier = Modifier.weight(1f)) {
                        items(rows.size) { idx ->
                            val (label, bytes) = rows[idx]
                            RankedBarRow(
                                rank = idx + 1, label = label, valueText = formatBytes(bytes, locale),
                                fraction = if (max > 0) bytes.toFloat() / max.toFloat() else 0f,
                                tint = categoryTint(tintKeys.getOrElse(idx) { "own_cache" }, darkNow),
                                sharePercent = if (d.media.total > 0) ((bytes * 100) / d.media.total).toInt() else 0,
                            )
                        }
                    }
                }
            }
        }
    }
}
