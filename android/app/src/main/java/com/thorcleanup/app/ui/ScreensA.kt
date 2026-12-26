package com.thorcleanup.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thorcleanup.app.Finding
import com.thorcleanup.app.R
import com.thorcleanup.app.Risk
import com.thorcleanup.app.ScopeKind
import com.thorcleanup.app.SourceType
import com.thorcleanup.app.data.AppLanguage
import com.thorcleanup.app.formatBytes
import com.thorcleanup.app.formatDate
import com.thorcleanup.app.formatGbDecimal
import com.thorcleanup.app.scanner.ScanResult

// ---------------------------------------------------------------- Onboarding

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    hasMediaPermission: Boolean,
    safTreeCount: Int,
    hasAllFiles: Boolean,
    appLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onRequestMedia: () -> Unit,
    onPickSaf: () -> Unit,
    onOpenAllFilesSettings: () -> Unit,
    onExampleMode: () -> Unit,
    onDone: () -> Unit,
) {
    var step by remember { mutableStateOf(0) }
    val reduce = rememberReduceMotion()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
        modifier = Modifier.widthIn(max = 680.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(ThorSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(ThorSpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
            Box(Modifier.size(56.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).background(accentGradient), contentAlignment = Alignment.Center) {
                Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.size(84.dp))
            }
            Column {
                Text("ThorCleanUp", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text(stringResourceStep(step), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        // step pills
        Row(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
            for (i in 0..2) {
                Box(
                    Modifier.heightIn(min = 8.dp).weight(if (i == step) 2f else 1f)
                        .clip(MaterialTheme.shapes.small)
                        .background(if (i == step) AccentYellow else MaterialTheme.colorScheme.surfaceVariant)
                ) { Spacer(Modifier.size(8.dp)) }
            }
        }
        LanguageChipsRow(appLanguage, onLanguageChange)
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (reduce) fadeIn() togetherWith fadeOut()
                else (slideInHorizontally { it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
            },
            label = "onboarding-step",
        ) { s ->
            Column(verticalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                when (s) {
                    0 -> {
                        Text(string(R.string.onboarding_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { IllustratedEmpty(IllustrationKind.ONBOARDING_HERO) }
                        Text(string(R.string.onboarding_intro))
                        Text(string(R.string.onboarding_how_labels), fontWeight = FontWeight.Bold)
                        RiskInfoRow(Risk.SAFE, string(R.string.onboarding_safe_text))
                        RiskInfoRow(Risk.REVIEW, string(R.string.onboarding_review_text), labelOverride = string(R.string.onboarding_review_label))
                        RiskInfoRow(Risk.NEVER, string(R.string.onboarding_never_text), labelOverride = string(R.string.onboarding_never_label))
                        HonestTextRes(R.string.honest_trash)
                        Button(onClick = onExampleMode, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(string(R.string.onboarding_example_only)) }
                        Text(string(R.string.onboarding_example_note), style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { step = 1 }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(string(R.string.common_continue)) }
                    }
                    1 -> {
                        Text(string(R.string.onboarding_access_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(string(R.string.onboarding_access_intro))
                        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                Text(string(R.string.onboarding_media_title), fontWeight = FontWeight.Bold)
                                Text(string(R.string.onboarding_media_text))
                                Text(string(R.string.onboarding_media_cannot))
                                Text(string(if (hasMediaPermission) R.string.onboarding_status_granted else R.string.onboarding_status_not_granted))
                                if (!hasMediaPermission) Button(onClick = onRequestMedia, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(string(R.string.onboarding_request_media)) }
                            }
                        }
                        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                Text(string(R.string.onboarding_saf_title), fontWeight = FontWeight.Bold)
                                Text(string(R.string.onboarding_saf_text))
                                Text(plural(R.plurals.chosen_folders, safTreeCount, safTreeCount))
                                OutlinedButton(onClick = onPickSaf, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(string(R.string.onboarding_choose_folder)) }
                            }
                        }
                        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                Text(string(R.string.onboarding_allfiles_title), fontWeight = FontWeight.Bold)
                                Text(string(R.string.onboarding_allfiles_text))
                                HonestTextRes(R.string.honest_all_files)
                                Text(string(if (hasAllFiles) R.string.onboarding_status_granted else R.string.onboarding_status_not_granted))
                                Text(string(if (hasAllFiles) R.string.allfiles_granted_note else R.string.allfiles_not_granted_note), style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = onOpenAllFilesSettings, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(string(R.string.onboarding_allfiles_open)) }
                                var showAllFilesHelp by remember { mutableStateOf(false) }
                                OutlinedButton(onClick = { showAllFilesHelp = !showAllFilesHelp }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(string(R.string.allfiles_help_title)) }
                                AnimatedVisibility(visible = showAllFilesHelp) {
                                    Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                            Text(string(R.string.allfiles_help_route_a))
                                            Text(string(R.string.allfiles_help_route_b))
                                        }
                                    }
                                }
                            }
                        }
                        HonestTextRes(R.string.honest_scope)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                            OutlinedButton(onClick = { step = 0 }, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text(string(R.string.common_back)) }
                            Button(onClick = { step = 2 }, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text(string(R.string.common_continue)) }
                        }
                    }
                    else -> {
                        Text(string(R.string.onboarding_ready_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(string(R.string.onboarding_ready_text))
                        HonestTextRes(R.string.honest_scope)
                        HonestTextRes(R.string.honest_trash)
                        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(string(R.string.onboarding_to_overview)) }
                        OutlinedButton(onClick = onExampleMode, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(string(R.string.onboarding_example_only)) }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun RiskInfoRow(risk: Risk, text: String, labelOverride: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(ThorSpacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
            RiskBadge(risk, dark = MaterialTheme.colorScheme.background.luminanceDark())
            if (labelOverride != null) Text(labelOverride, fontWeight = FontWeight.SemiBold)
        }
        Text(text)
    }
}
private fun androidx.compose.ui.graphics.Color.luminanceDark(): Boolean {
    val lum = 0.299f * red + 0.587f * green + 0.114f * blue
    return lum < 0.5f
}
@Composable private fun string(res: Int) = androidx.compose.ui.res.stringResource(res)
@Composable private fun string(res: Int, vararg args: Any) = androidx.compose.ui.res.stringResource(res, *args)
@Composable private fun plural(res: Int, count: Int, vararg args: Any) = androidx.compose.ui.res.pluralStringResource(res, count, *args)
@Composable private fun stringResourceStep(step: Int) = androidx.compose.ui.res.stringResource(R.string.onboarding_step_of, step + 1)

// ---------------------------------------------------------------- Dashboard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    freeBytes: Long, totalBytes: Long,
    lastScanMs: Long, scopes: List<ScopeKind>, safCount: Int,
    countSafe: Int, countReview: Int, neverSkipped: Int,
    scanning: Boolean, progress: Float, progressLabelRes: Int, progressLabelArg: String?,
    limitedAccess: Boolean, incompleteBanner: Boolean,
    exampleMode: Boolean, dark: Boolean,
    updateBannerVersion: String?, onViewUpdate: () -> Unit, onDismissUpdateBanner: () -> Unit,
    onScan: () -> Unit, onStop: () -> Unit,
    onResults: () -> Unit, onTrash: () -> Unit, onSettings: () -> Unit, onUpdates: () -> Unit,
    reclaimableBytes: Long = 0L, trashCount: Int = 0, currentVersion: String = "",
    topCategories: List<Triple<String, String, Long>> = emptyList(),
    onOpenCategory: (String) -> Unit = {},
) {
    val locale = activeLocale()
    val reduce = rememberReduceMotion()
    val reclaimShown = rememberCountUp(reclaimableBytes, reduce)
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    val scanFocus = remember { FocusRequester() }
    val touchExplD = touchExplorationEnabled()
    val dashWidth = windowWidthDp()
    LaunchedEffect(dashWidth) { if (!touchExplD) runCatching { scanFocus.requestFocus() } }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ThorSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(ThorSpacing.md),
    ) {
        Text(string(R.string.dashboard_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (exampleMode) ExampleChip()
        if (updateBannerVersion != null) {
            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(ThorSpacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                    Text(string(R.string.update_banner, updateBannerVersion), modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = onDismissUpdateBanner) { Text(string(R.string.update_dismiss)) }
                    Button(onClick = onViewUpdate) { Text(string(R.string.update_view)) }
                }
            }
        }
        if (limitedAccess && !exampleMode) {
            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                Text(string(R.string.dashboard_limited), modifier = Modifier.padding(ThorSpacing.md), color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
        if (incompleteBanner) HonestTextRes(R.string.honest_incomplete)

        HeroCard(dark = dark) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                val usedPct = if (totalBytes > 0) ((totalBytes - freeBytes) * 100 / totalBytes).toInt().coerceIn(0, 100) else 0
                val junkFrac = if (totalBytes > 0) reclaimableBytes.toFloat() / totalBytes.toFloat() else 0f
                StorageRing(
                    usedFraction = if (totalBytes > 0) (totalBytes - freeBytes).toFloat() / totalBytes.toFloat() else 0f,
                    dark = dark, scanning = scanning, reduceMotion = reduce,
                    percentText = "$usedPct%",
                    semanticsText = string(R.string.dashboard_storage_semantics, usedPct) + ". " +
                        string(R.string.dashboard_free_of, formatGbDecimal(freeBytes, locale), formatGbDecimal(totalBytes, locale)) + ". " +
                        string(R.string.dashboard_junk_found, formatBytes(reclaimableBytes, locale)),
                    junkFraction = junkFrac,
                    centreLabel = string(R.string.dashboard_storage),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                    GlassPill(string(R.string.dashboard_free_of, formatGbDecimal(freeBytes, locale), formatGbDecimal(totalBytes, locale)))
                    if (reclaimableBytes > 0) GlassPill(string(R.string.dashboard_junk_found, formatBytes(reclaimShown, locale)))
                    else GlassPill(string(R.string.dashboard_no_junk_yet))
                    if (currentVersion.isNotBlank()) GlassPill(string(R.string.dashboard_version, currentVersion))
                }
                if (scanning) {
                    val label = if (progressLabelArg != null && progressLabelRes != 0) string(progressLabelRes, progressLabelArg)
                    else if (progressLabelRes != 0) string(progressLabelRes) else ""
                    Text(label, color = HeroOnMuted, style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = AccentYellow, trackColor = ringTrackColor(dark))
                    Spacer(Modifier.size(ThorSpacing.sm))
                    OutlinedButton(onClick = onStop, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(string(R.string.common_stop)) }
                } else {
                    Spacer(Modifier.size(ThorSpacing.sm))
                    Button(
                        onClick = onScan, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).thorFocusRing(darkOutline = true).focusRequester(scanFocus),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = AccentYellow, contentColor = OnAccent),
                    ) {
                        Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_broom), contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(ThorSpacing.sm))
                        Text(string(if (exampleMode) R.string.dashboard_scan_example else R.string.dashboard_scan), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }

        if (dashWidth >= 600 && topCategories.isNotEmpty()) {
            Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                    Text(string(R.string.dashboard_largest_chances), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    topCategories.forEach { (catId, catLabel, catBytes) ->
                        Surface(
                            shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().thorFocusRing().thorGamepadActivate { onOpenCategory(catId) }.clickable { onOpenCategory(catId) },
                        ) {
                            Row(Modifier.padding(ThorSpacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(catLabel, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(formatBytes(catBytes, locale), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                Text(string(R.string.dashboard_last_scan), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                if (lastScanMs > 0 || scopes.isNotEmpty()) {
                    if (lastScanMs > 0) Text(string(R.string.dashboard_time, formatDate(lastScanMs, locale)))
                    var scopeText = ""
                    for (i in scopes.indices) { if (i > 0) scopeText += ", "; scopeText += scopeLabel(scopes[i], safCount) }
                    if (scopeText.isNotBlank()) Text(string(R.string.dashboard_scope, scopeText))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                        StatMiniTile(Risk.SAFE, countSafe, dark)
                        StatMiniTile(Risk.REVIEW, countReview, dark)
                        StatMiniTile(Risk.NEVER, neverSkipped, dark)
                    }
                } else {
                    IllustratedEmpty(IllustrationKind.SCAN_DONE)
                    Text(string(R.string.dashboard_no_scan))
                }
            }
        }

        // Actiegrid 2x2 (>=88dp); bij <360dp of fontScale>=1.5 1-koloms.
        val oneCol = fontScale >= 1.5f
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val tiles: List<Triple<String, androidx.compose.ui.graphics.vector.ImageVector, () -> Unit>> = listOf(
                Triple(string(R.string.results_title), Icons.AutoMirrored.Filled.List, onResults),
                Triple(string(R.string.common_trash), androidx.compose.material.icons.Icons.Filled.DeleteOutline, onTrash),
                Triple(string(R.string.settings_updates), Icons.Filled.Update, onUpdates),
                Triple(string(R.string.common_settings), androidx.compose.material.icons.Icons.Filled.Settings, onSettings),
            )
            val tintKeys = listOf("thumbnails", "rotated_logs", "own_cache", "junk_cross_os")
            if (oneCol || maxWidth < 360.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                    tiles.forEachIndexed { i, (label, icon, act) -> ActionTile(label, icon, categoryTint(tintKeys[i], dark), act) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                        Box(Modifier.weight(1f)) { ActionTile(tiles[0].first, tiles[0].second, categoryTint(tintKeys[0], dark), tiles[0].third) }
                        Box(Modifier.weight(1f)) { ActionTile(tiles[1].first, tiles[1].second, categoryTint(tintKeys[1], dark), tiles[1].third) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                        Box(Modifier.weight(1f)) { ActionTile(tiles[2].first, tiles[2].second, categoryTint(tintKeys[2], dark), tiles[2].third) }
                        Box(Modifier.weight(1f)) { ActionTile(tiles[3].first, tiles[3].second, categoryTint(tintKeys[3], dark), tiles[3].third) }
                    }
                }
            }
        }
        HonestTextRes(R.string.honest_trash)
    }
}

@Composable
private fun StatMiniTile(risk: Risk, count: Int, dark: Boolean) {
    Surface(color = BadgeColors.container(risk.name, dark), shape = MaterialTheme.shapes.medium) {
        Row(Modifier.padding(horizontal = ThorSpacing.sm, vertical = ThorSpacing.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.xs)) {
            RiskBadge(risk, dark)
            Text("$count", fontWeight = FontWeight.Bold, color = BadgeColors.text(risk.name, dark), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun ActionTile(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: CategoryTintColors, onClick: () -> Unit) {
    Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp), onClick = onClick) {
        Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
            IconTile(icon, null, sizeDp = 44, tint = tint)
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BadgeCountRow(risk: Risk, count: Int, dark: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
        RiskBadge(risk, dark); Text(plural(R.plurals.items_count, count, count))
    }
}

@Composable
private fun TileButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Icon(icon, contentDescription = null); Spacer(Modifier.size(ThorSpacing.sm)); Text(label)
    }
}

@Composable
fun scopeLabel(kind: ScopeKind, safCount: Int): String = when (kind) {
    ScopeKind.MEDIA_LIBRARY -> string(R.string.scope_media_library)
    ScopeKind.MEDIA_LIMITED -> string(R.string.scope_media_limited)
    ScopeKind.OWN_CACHE -> string(R.string.scope_own_cache)
    ScopeKind.TOP_LEVEL_ALL_FILES -> string(R.string.scope_top_level)
    ScopeKind.SAF_FOLDERS -> plural(R.plurals.chosen_folders, safCount, safCount)
    ScopeKind.EXAMPLE_PREVIEW -> string(R.string.scope_example_preview)
}

// ---------------------------------------------------------------- Results

data class CategorySummary(
    val categoryId: String,
    val labelRes: Int,
    val count: Int,
    val totalBytes: Long,
    val oldestMs: Long,
    val risk: Risk,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultsScreen(
    summaries: List<CategorySummary>,
    neverCount: Int,
    neverSample: Finding?,
    filter: String,
    onFilterChange: (String) -> Unit,
    search: String, onSearchChange: (String) -> Unit,
    onCategory: (String) -> Unit,
    selectedCount: Int,
    onViewSelection: () -> Unit,
    incomplete: Boolean,
    showThumbnailsHint: Boolean,
    exampleMode: Boolean,
    dark: Boolean,
    hasUsageAccess: Boolean,
    otherAppCaches: List<Pair<String, Long>>,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenAppDetails: (String) -> Unit,
    onBack: () -> Unit,
    twoPane: Boolean = false,
    previewCategory: String? = null,
    onPreviewCategory: ((String) -> Unit)? = null,
    categoryFocusRequesterFor: ((String) -> FocusRequester)? = null,
    detailFocusRequester: FocusRequester? = null,
    resultsSort: String = "DEFAULT",
    onResultsSortChange: ((String) -> Unit)? = null,
    onSearchFocusChange: ((Boolean) -> Unit)? = null,
) {
    var showNeverSheet by remember { mutableStateOf(false) }
    var internalSort by remember { mutableStateOf("DEFAULT") }
    val sortMode = if (onResultsSortChange != null) resultsSort else internalSort
    fun setSort(v: String) { internalSort = v; onResultsSortChange?.invoke(v) }
    val reduce = rememberReduceMotion()
    val locale = activeLocale()
    val totalBytes = summaries.sumOf { it.totalBytes }
    val labelsById = summaries.associate { it.categoryId to string(it.labelRes) }
    val internalFocusers = remember { mutableMapOf<String, FocusRequester>() }
    val focuserFor: (String) -> FocusRequester = categoryFocusRequesterFor ?: { id -> internalFocusers.getOrPut(id) { FocusRequester() } }
    val touchExplR = touchExplorationEnabled()
    val firstWithFindings = summaries.firstOrNull { it.count > 0 && it.risk != Risk.NEVER }?.categoryId
    LaunchedEffect(firstWithFindings, twoPane) {
        if (!touchExplR && firstWithFindings != null) runCatching { focuserFor(firstWithFindings).requestFocus() }
    }
    Scaffold(
        bottomBar = {
            AnimatedVisibility(visible = selectedCount > 0) {
                Surface(shadowElevation = 8.dp) {
                    Row(Modifier.fillMaxWidth().padding(ThorSpacing.md), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(plural(R.plurals.selected_count, selectedCount, selectedCount), style = MaterialTheme.typography.titleMedium)
                        Button(onClick = onViewSelection, modifier = Modifier.heightIn(min = 52.dp)) { Text(string(R.string.dashboard_view_results)) }
                    }
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ScreenHeader(string(R.string.results_title), onBack = onBack)
            Column(Modifier.fillMaxSize().padding(horizontal = ThorSpacing.lg).padding(bottom = ThorSpacing.lg), verticalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                if (exampleMode) ExampleChip()
                if (incomplete) HonestTextRes(R.string.honest_incomplete)
                if (showThumbnailsHint) HonestTextRes(R.string.results_thumbnails_hint)

                HeroCard(dark = dark) {
                    Text(string(R.string.results_reclaimable, formatBytes(rememberCountUp(totalBytes, reduce), locale)), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = HeroOn)
                    Spacer(Modifier.size(ThorSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                        GlassPill(plural(R.plurals.results_never_short, neverCount, neverCount))
                    }
                }

                OutlinedTextField(
                    value = search, onValueChange = onSearchChange,
                    label = { Text(string(R.string.results_search_label)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            androidx.compose.material3.IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = string(R.string.common_clear))
                            }
                        }
                    },
                    singleLine = true, modifier = Modifier.fillMaxWidth().onFocusChangedCompat { onSearchFocusChange?.invoke(it) },
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                    listOf("ALLES" to string(R.string.results_filter_all), "SAFE" to string(R.string.results_filter_safe), "REVIEW" to string(R.string.results_filter_review), "NEVER" to string(R.string.results_filter_never)).forEach { (k, lbl) ->
                        val sel = filter == k
                        Surface(
                            color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = androidx.compose.foundation.shape.CircleShape,
                            modifier = Modifier.heightIn(min = 40.dp).clickable { onFilterChange(k) },
                        ) {
                            Row(Modifier.padding(horizontal = ThorSpacing.md, vertical = ThorSpacing.sm), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.xs)) {
                                if (sel) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                                if (k == "NEVER") Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Text(lbl, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, color = if (sel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                    listOf("DEFAULT" to string(R.string.results_sort_default), "SIZE" to string(R.string.results_sort_size), "NAME" to string(R.string.results_sort_name)).forEach { (k, lbl) ->
                        FilterChip(selected = sortMode == k, onClick = { setSort(k) }, label = { Text(lbl) }, modifier = Modifier.thorFocusRing())
                    }
                }

                val visibleSummaries = summaries.filter { s ->
                        (filter == "ALLES" || s.risk.name == filter) &&
                            (search.isBlank() || (labelsById[s.categoryId] ?: "").contains(search, true) || s.categoryId.contains(search, true))
                    }.let { list ->
                        when (sortMode) {
                            "SIZE" -> list.sortedByDescending { it.totalBytes }
                            "NAME" -> list.sortedBy { (labelsById[it.categoryId] ?: "").lowercase() }
                            else -> list
                        }
                    }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(ThorSpacing.md), modifier = Modifier.weight(1f)) {
                    if (visibleSummaries.isEmpty()) {
                        item {
                            Column(Modifier.fillMaxWidth().padding(ThorSpacing.xxl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                                if (search.isNotBlank() || filter != "ALLES") {
                                    IllustratedEmpty(IllustrationKind.EMPTY_RESULT)
                                    Text(string(R.string.results_empty_filter), style = MaterialTheme.typography.bodyLarge)
                                } else {
                                    IllustratedEmpty(IllustrationKind.EMPTY_RESULT)
                                    Text(string(R.string.detail_empty), style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                    items(visibleSummaries, key = { it.categoryId }) { s ->
                        val neverRow = s.risk == Risk.NEVER
                        val share = if (totalBytes > 0) ((s.totalBytes * 100) / totalBytes).toInt() else 0
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = when {
                                neverRow -> CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                twoPane && previewCategory == s.categoryId -> CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                                else -> CardDefaults.cardColors()
                            },
                            onClick = {
                                if (neverRow) showNeverSheet = true
                                else if (twoPane) { onPreviewCategory?.invoke(s.categoryId); runCatching { detailFocusRequester?.requestFocus() } }
                                else onCategory(s.categoryId)
                            },
                            modifier = Modifier.fillMaxWidth().thorFocusRing()
                                .focusRequester(focuserFor(s.categoryId))
                                .onFocusChangedCompat { has -> if (has && !neverRow) onPreviewCategory?.invoke(s.categoryId) }
                                .then(if (twoPane && !neverRow) Modifier.thorGamepadActivate {
                                    onPreviewCategory?.invoke(s.categoryId); runCatching { detailFocusRequester?.requestFocus() }
                                } else Modifier),
                        ) {
                            Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                                    if (neverRow) IconTile(Icons.Filled.Lock, null, sizeDp = 48, tint = categoryTint("__never__", dark)) else IconTile(categoryIcon(s.categoryId), null, sizeDp = 48, tint = categoryTint(s.categoryId, dark))
                                    Column(Modifier.weight(1f)) {
                                        Text(string(s.labelRes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            plural(R.plurals.items_count, s.count, s.count) +
                                                if (s.oldestMs > 0) " · " + string(R.string.results_oldest, formatDate(s.oldestMs, locale)) else "",
                                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(ThorSpacing.xs)) {
                                        Text(formatBytes(s.totalBytes, locale), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold)
                                        RiskBadge(s.risk, dark)
                                    }
                                }
                                if (!neverRow && totalBytes > 0) {
                                    val shareText = string(R.string.results_share_semantics, share)
                                    val tint = categoryTint(s.categoryId, dark)
                                    Box(
                                        Modifier.fillMaxWidth().heightIn(min = 10.dp).clip(MaterialTheme.shapes.extraSmall)
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .semantics { contentDescription = shareText },
                                    ) {
                                        Box(Modifier.fillMaxWidth(share / 100f).heightIn(min = 10.dp).clip(MaterialTheme.shapes.extraSmall)
                                            .background(Brush.horizontalGradient(listOf(tint.content, tint.content.copy(alpha = 0.55f)))))
                                    }
                                }
                            }
                        }
                    }

                    item { Text(string(R.string.results_suggestions), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    item {
                        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                Text(string(R.string.results_other_cache), fontWeight = FontWeight.Bold)
                                HonestTextRes(R.string.honest_cache_suggestion)
                                if (!hasUsageAccess) {
                                    Text(string(R.string.results_no_usage_access))
                                    OutlinedButton(onClick = onOpenUsageAccessSettings, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(string(R.string.results_open_usage)) }
                                } else if (otherAppCaches.isEmpty()) {
                                    Text(string(R.string.results_no_cache_data))
                                } else {
                                    val maxCache = otherAppCaches.maxOfOrNull { it.second } ?: 1L
                                    otherAppCaches.forEachIndexed { idx, (pkg, bytes) ->
                                        RankedBarRow(
                                            rank = idx + 1, label = pkg, valueText = formatBytes(bytes, locale),
                                            fraction = if (maxCache > 0) bytes.toFloat() / maxCache.toFloat() else 0f,
                                            tint = categoryTint("own_cache", dark),
                                            sharePercent = if (maxCache > 0) ((bytes * 100) / maxCache).toInt() else 0,
                                            trailing = { OutlinedButton(onClick = { onOpenAppDetails(pkg) }) { Text(string(R.string.results_open_in_settings)) } },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                Text(string(R.string.results_browser_cache_title), fontWeight = FontWeight.Bold)
                                HonestTextRes(R.string.honest_cache_suggestion)
                                Text(string(R.string.results_browser_cache_text))
                            }
                        }
                    }
                    if (neverCount > 0) {
                        item {
                            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Lock, contentDescription = null); RiskBadge(Risk.NEVER, dark)
                                    }
                                    Text(plural(R.plurals.never_skipped_denylist, neverCount, neverCount))
                                    if (neverSample != null) {
                                        Text(string(R.string.results_example_sample, neverSample.name, reasonTextResolved(neverSample)), style = MaterialTheme.typography.bodySmall)
                                    }
                                    OutlinedButton(onClick = { showNeverSheet = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(string(R.string.results_never_title)) }
                                }
                            }
                        }
                    }
                    if (showNeverSheet) {
                        item {
                            Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                    Text(string(R.string.results_never_title), fontWeight = FontWeight.Bold)
                                    Text(string(R.string.results_never_explain))
                                    Text(string(R.string.results_never_explain2))
                                    OutlinedButton(onClick = { showNeverSheet = false }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(string(R.string.common_close)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun reasonTextResolved(f: Finding): String {
    var t = if (f.reasonArgs.isEmpty()) string(f.reasonRes) else string(f.reasonRes, *f.reasonArgs.toTypedArray())
    if (f.reasonSuffixRes != 0) t += string(f.reasonSuffixRes)
    return t
}

// ---------------------------------------------------------------- Detail

enum class SortMode { SIZE, OLDEST, NAME }

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun DetailScreen(
    categoryLabel: String,
    categoryId: String,
    items: List<Finding>,
    totalInCategory: Int,
    selectedIds: Set<String>,
    onToggle: (Finding, Boolean) -> Unit,
    onSelectSafe: () -> Unit,
    onBack: () -> Unit,
    exampleMode: Boolean,
    nowMs: Long,
    risk: Risk,
    dark: Boolean,
    onClearSelection: (() -> Unit)? = null,
) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(categoryLabel, onBack = onBack, subtitle = string(R.string.detail_visible_of, items.size, totalInCategory))
        DetailPane(
            categoryLabel = categoryLabel, categoryId = categoryId, items = items,
            totalInCategory = totalInCategory, selectedIds = selectedIds, onToggle = onToggle,
            onSelectSafe = onSelectSafe, onClearSelection = onClearSelection,
            exampleMode = exampleMode, nowMs = nowMs, risk = risk, dark = dark,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Paneel-variant van Detail (list-detail breed): zelfde filter/selectie/NEVER-gedrag, zonder ScreenHeader. */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun DetailPane(
    categoryLabel: String,
    categoryId: String,
    items: List<Finding>,
    totalInCategory: Int,
    selectedIds: Set<String>,
    onToggle: (Finding, Boolean) -> Unit,
    onSelectSafe: () -> Unit,
    exampleMode: Boolean,
    nowMs: Long,
    risk: Risk,
    dark: Boolean,
    modifier: Modifier = Modifier,
    onClearSelection: (() -> Unit)? = null,
    firstFocusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    onFocusWithinChange: ((Boolean) -> Unit)? = null,
) {
    var sortMode by androidx.compose.runtime.saveable.rememberSaveable(categoryId) { mutableStateOf(SortMode.SIZE) }
    val locale = activeLocale()
    val sorted = remember(items, sortMode) {
        when (sortMode) {
            SortMode.SIZE -> items.sortedByDescending { it.sizeBytes }
            SortMode.OLDEST -> items.sortedBy { it.modifiedMs }
            SortMode.NAME -> items.sortedBy { it.name.lowercase() }
        }
    }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotion()
    val maxBytes = items.maxOfOrNull { it.sizeBytes } ?: 1L
    val touchExpl = touchExplorationEnabled()
    val widthDp = windowWidthDp()
    LaunchedEffect(categoryId, widthDp) {
        // Initiële focus: Selecteer veilige indien SAFE, anders eerste sorteerchip (eerste bedienbare).
        if (!touchExpl) runCatching { firstFocusRequester?.requestFocus() }
    }
    Column(modifier
        .then(if (onFocusWithinChange != null) Modifier.onFocusChangedCompat { onFocusWithinChange(it) } else Modifier)
        .focusGroup()) {
        Column(Modifier.fillMaxSize().padding(horizontal = ThorSpacing.lg).padding(bottom = ThorSpacing.lg), verticalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
            if (categoryLabel.isNotBlank()) {
                Text(categoryLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Surface(color = categoryTint(categoryId, dark).container, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(ThorSpacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                    IconTile(categoryIcon(categoryId), null, sizeDp = 56, tint = categoryTint(categoryId, dark))
                    Column(Modifier.weight(1f)) {
                        Text(formatBytes(items.sumOf { it.sizeBytes }, locale), style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, color = categoryTint(categoryId, dark).content)
                        val selCount = items.count { it.id in selectedIds }
                        if (selCount > 0) Text(plural(R.plurals.detail_selected_in_category, selCount, selCount), style = MaterialTheme.typography.bodySmall)
                    }
                    RiskBadge(risk, dark)
                }
            }
            if (exampleMode) ExampleChip()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                listOf(SortMode.SIZE to string(R.string.detail_sort_size), SortMode.OLDEST to string(R.string.detail_sort_oldest), SortMode.NAME to string(R.string.detail_sort_name)).forEachIndexed { idxChip, (m, lbl) ->
                    var chipModifier = Modifier.thorFocusRing()
                    if (idxChip == 0 && risk != Risk.SAFE && firstFocusRequester != null) chipModifier = chipModifier.focusRequester(firstFocusRequester)
                    FilterChip(selected = sortMode == m, onClick = { sortMode = m }, label = { Text(lbl) }, modifier = chipModifier)
                }
            }
            if (risk == Risk.SAFE) {
                var ssModifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).thorFocusRing()
                if (firstFocusRequester != null) ssModifier = ssModifier.focusRequester(firstFocusRequester)
                OutlinedButton(onClick = onSelectSafe, modifier = ssModifier) { Text(string(R.string.detail_select_safe)) }
            }
            if (onClearSelection != null) {
                OutlinedButton(onClick = onClearSelection, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(string(R.string.detail_deselect_all)) }
            }
            if (risk == Risk.NEVER) HonestTextRes(R.string.detail_never_note)
            if (items.isEmpty()) {
                Text(string(R.string.detail_empty), style = MaterialTheme.typography.bodyLarge)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm), modifier = Modifier.weight(1f)) {
                items(sorted, key = { it.id }) { f ->
                    val isNever = f.risk == Risk.NEVER
                    val selColor by androidx.compose.animation.animateColorAsState(
                        targetValue = if (f.id in selectedIds && !isNever) MaterialTheme.colorScheme.primaryContainer else if (isNever) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                        animationSpec = if (reduceMotion) androidx.compose.animation.core.tween(0) else androidx.compose.animation.core.spring<androidx.compose.ui.graphics.Color>(dampingRatio = 0.85f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
                        label = "sel"
                    )
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = selColor),
                        modifier = Modifier.fillMaxWidth().then(if (!reduceMotion) Modifier.animateItem() else Modifier).then(if (isNever) Modifier.clickable {
                            // Reject-haptiek; valt terug op LongPress indien Reject niet compileert (zie Components-opmerking in rapport).
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        } else Modifier),
                    ) {
                        Row(Modifier.padding(ThorSpacing.sm).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                            if (isNever) {
                                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { Icon(Icons.Filled.Lock, contentDescription = string(R.string.risk_never)) }
                            } else {
                                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    Checkbox(
                                        checked = f.id in selectedIds,
                                        onCheckedChange = { onToggle(f, it) },
                                    )
                                }
                            }
                            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                IconTile(typeIconVector(f), null, sizeDp = 44)
                                Box(Modifier.size(10.dp).align(Alignment.BottomEnd).clip(androidx.compose.foundation.shape.CircleShape).background(typeDotColorForName(f.name)))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ThorSpacing.xs)) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                    Text(f.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    RiskBadge(f.risk, dark)
                                }
                                Text(f.displayPath, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    formatBytes(f.sizeBytes, locale) + " · " + formatAgeLocalized(f.modifiedMs, nowMs) + " · " + formatDate(f.modifiedMs, locale),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (f.sizeBytes >= 1_000_000_000L) Text(formatBytes(f.sizeBytes, locale), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                FindingReasonText(f)
                                if (maxBytes > 0 && f.sizeBytes > 0) {
                                    Box(Modifier.fillMaxWidth().heightIn(min = 6.dp).clip(MaterialTheme.shapes.extraSmall).background(MaterialTheme.colorScheme.surfaceVariant)) {
                                        Box(Modifier.fillMaxWidth((f.sizeBytes.toFloat() / maxBytes.toFloat()).coerceIn(0f, 1f)).heightIn(min = 6.dp).clip(MaterialTheme.shapes.extraSmall).background(categoryTint(categoryId, dark).content))
                                    }
                                }
                                if (!f.trashableViaMediaStore && f.sourceType == SourceType.SAF) {
                                    Text(string(R.string.detail_report_only), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
