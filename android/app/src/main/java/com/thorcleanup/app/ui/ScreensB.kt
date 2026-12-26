package com.thorcleanup.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import com.thorcleanup.app.Finding
import com.thorcleanup.app.LocalizedReason
import com.thorcleanup.app.R
import com.thorcleanup.app.Risk
import com.thorcleanup.app.data.AppLanguage
import com.thorcleanup.app.formatBytes
import com.thorcleanup.app.formatDate
import com.thorcleanup.app.trash.isDirectDelete
import com.thorcleanup.app.update.UpdateStatus

data class TrashUiEntry(val entry: com.thorcleanup.app.data.TrashLogEntry, val exists: Boolean)

data class Outcome(
    val movedToTrash: Int = 0,
    val directDeleted: Int = 0,
    val restored: Int = 0,
    val movedBytes: Long = 0,
    val failed: List<Pair<Finding?, LocalizedReason>> = emptyList(),
    val skipped: List<Pair<Finding?, LocalizedReason>> = emptyList(),
    val cancelledByUser: Boolean = false,
    val exampleBlocked: Boolean = false,
)

@Composable private fun s(res: Int) = stringResource(res)
@Composable private fun s(res: Int, vararg a: Any) = stringResource(res, *a)
@Composable private fun pl(res: Int, n: Int, vararg a: Any) = pluralStringResource(res, n, *a)

// ---------------------------------------------------------------- Confirm

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfirmScreen(
    selected: List<Finding>,
    neverSkipped: Int,
    exampleMode: Boolean,
    dark: Boolean,
    revalidate: (List<Finding>) -> Pair<List<Finding>, List<Pair<Finding, LocalizedReason>>>,
    onCancel: () -> Unit,
    onConfirm: (valid: List<Finding>, skipped: List<Pair<Finding, LocalizedReason>>) -> Unit,
) {
    var reviewAck by remember { mutableStateOf(false) }
    val confirmHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var expandedSkipped by remember { mutableStateOf(false) }
    val locale = activeLocale()
    val (validPreview, skippedPreview) = remember(selected) { revalidate(selected) }
    val hasReview = selected.any { it.risk == Risk.REVIEW }
    val directItems = validPreview.filter { isDirectDelete(it) }
    val reportOnlyItems = validPreview.filter { !isDirectDelete(it) && !it.trashableViaMediaStore }
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { cancelFocus.requestFocus() } }
    val reduce = rememberReduceMotion()

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenHeader(s(R.string.confirm_title))
        Column(
            Modifier.widthIn(max = 840.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(ThorSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ThorSpacing.md),
        ) {
            if (exampleMode) ExampleChip()
            Text(s(R.string.confirm_intro))
            HonestTextRes(R.string.honest_trash)

            HeroCard(dark = dark) {
                val total = validPreview.sumOf { it.sizeBytes }
                Text(pl(R.plurals.selected_count, validPreview.size, validPreview.size), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = HeroOn)
                Text(formatBytes(total, locale), style = MaterialTheme.typography.titleLarge, color = HeroOnMuted)
                Spacer(Modifier.size(ThorSpacing.sm))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                    listOf(Risk.SAFE, Risk.REVIEW).forEach { r ->
                        val items = validPreview.filter { it.risk == r }
                        if (items.isNotEmpty()) GlassPill(s(riskLabelRes(r)) + ": " + pl(R.plurals.items_count, items.size, items.size))
                    }
                }
            }

            Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                    Text(s(R.string.confirm_summary), fontWeight = FontWeight.Bold)
                    listOf(Risk.SAFE, Risk.REVIEW).forEach { r ->
                        val items = validPreview.filter { it.risk == r }
                        if (items.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                                RiskBadge(r, dark); Text(pl(R.plurals.items_count, items.size, items.size) + " · " + formatBytes(items.sumOf { it.sizeBytes }, locale))
                            }
                            items.take(3).forEach { Text("• ${it.name}", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                            if (items.size > 3) Text(s(R.string.confirm_and_more, items.size - 3), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (validPreview.isEmpty()) Text(s(R.string.confirm_no_valid))
                }
            }

            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null); RiskBadge(Risk.NEVER, dark)
                    }
                    Text(pl(R.plurals.confirm_never_skipped, neverSkipped, neverSkipped))
                }
            }

            if (skippedPreview.isNotEmpty()) {
                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Row {
                        Box(Modifier.size(width = 4.dp, height = 64.dp).background(categoryTint("junk_editor", dark).content))
                        Column(Modifier.padding(ThorSpacing.md).weight(1f), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                        IconTile(Icons.Filled.Warning, null, sizeDp = 44, tint = categoryTint("junk_editor", dark))
                        Text(s(R.string.confirm_skipped_title, skippedPreview.size), fontWeight = FontWeight.Bold)
                        Text(s(R.string.confirm_skipped_sub))
                        OutlinedButton(onClick = { expandedSkipped = !expandedSkipped }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text(s(if (expandedSkipped) R.string.confirm_hide_details else R.string.confirm_show_details))
                        }
                        AnimatedVisibility(visible = expandedSkipped) {
                            Column(verticalArrangement = Arrangement.spacedBy(ThorSpacing.xs)) {
                                skippedPreview.forEach { (f, why) ->
                                    Row {
                                        Text("• ${f.name} — ", style = MaterialTheme.typography.bodySmall)
                                        ReasonText(why)
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }

            if (directItems.isNotEmpty()) {
                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Row {
                        Box(Modifier.size(width = 4.dp, height = 64.dp).background(categoryTint("partial_downloads", dark).content))
                        Column(Modifier.padding(ThorSpacing.md).weight(1f), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                        IconTile(Icons.Filled.DeleteOutline, null, sizeDp = 44, tint = categoryTint("partial_downloads", dark))
                        Text(s(R.string.confirm_direct_title), fontWeight = FontWeight.Bold)
                        Text(pl(R.plurals.direct_delete_count, directItems.size, directItems.size))
                        }
                    }
                }
            }

            if (reportOnlyItems.isNotEmpty()) {
                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Row {
                        Box(Modifier.size(width = 4.dp, height = 64.dp).background(categoryTint("rotated_logs", dark).content))
                        Column(Modifier.padding(ThorSpacing.md).weight(1f), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                        IconTile(Icons.Filled.Lock, null, sizeDp = 44, tint = categoryTint("rotated_logs", dark))
                        Text(s(R.string.confirm_not_movable_title, reportOnlyItems.size), fontWeight = FontWeight.Bold)
                        Text(s(R.string.confirm_not_movable_text))
                        Text(pl(R.plurals.not_movable_count, reportOnlyItems.size, reportOnlyItems.size), style = MaterialTheme.typography.bodySmall)
                        reportOnlyItems.take(5).forEach { Text("• ${it.name}", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }

            if (hasReview) {
                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = reviewAck, onCheckedChange = { reviewAck = it })
                        Text(s(R.string.confirm_review_ack), modifier = Modifier.weight(1f))
                    }
                }
            }

            if (exampleMode) Text(s(R.string.confirm_example_note), color = MaterialTheme.colorScheme.error)

            // Stacked buttons: primary full width first, cancel below (first focus stays cancel).
            Button(
                onClick = {
                    // Haptiek-moment 2/3: verplaats-knop vóór het systeemscherm (Confirm; LongPress-fallback).
                    runCatching { confirmHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress) }
                    onConfirm(validPreview, skippedPreview)
                },
                enabled = validPreview.any { it.trashableViaMediaStore || isDirectDelete(it) } && (!hasReview || reviewAck) && !exampleMode,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(s(R.string.confirm_move_to_trash)) }
            OutlinedButton(
                onClick = onCancel, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).focusRequester(cancelFocus),
            ) { Text(s(R.string.common_cancel)) }
            Text(s(R.string.confirm_first_focus_note), style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ---------------------------------------------------------------- Result

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    selectedTotal: Int,
    outcome: Outcome,
    onViewTrash: () -> Unit,
    onRestoreLastBatch: () -> Unit,
    onBackToOverview: () -> Unit,
) {
    var showFailed by remember { mutableStateOf(false) }
    val moved = outcome.movedToTrash + outcome.directDeleted + outcome.restored
    val accounted = moved + outcome.failed.size + outcome.skipped.size
    val reduce = rememberReduceMotion()
    val locale = activeLocale()
    val darkNow = currentDark()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
        Modifier.widthIn(max = 640.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(ThorSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(ThorSpacing.md),
    ) {
        val partial = outcome.failed.isNotEmpty() || outcome.skipped.isNotEmpty()
        val fullyOk = !outcome.exampleBlocked && !outcome.cancelledByUser && outcome.failed.isEmpty() && outcome.skipped.isEmpty()
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (fullyOk) {
                AnimatedCheck(reduceMotion = reduce, partial = false)
            } else if (outcome.exampleBlocked) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(96.dp), tint = MaterialTheme.colorScheme.primary)
            } else {
                AnimatedCheck(reduceMotion = reduce, partial = true)
            }
        }
        val title = when {
            outcome.exampleBlocked -> s(R.string.result_example_title)
            outcome.cancelledByUser -> s(R.string.result_cancelled_title)
            outcome.failed.isNotEmpty() && moved == 0 -> s(R.string.result_failed)
            partial -> s(R.string.result_partial)
            else -> s(R.string.result_done)
        }
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)

        if (outcome.movedBytes > 0) {
            Text(s(R.string.result_freed_amount, formatBytes(outcome.movedBytes, locale)), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm), modifier = Modifier.fillMaxWidth()) {
            StatTile(s(R.string.stat_moved), outcome.movedToTrash + outcome.directDeleted, tint = categoryTint("own_cache", darkNow))
            StatTile(s(R.string.result_failed), outcome.failed.size, tint = categoryTint("partial_downloads", darkNow))
            StatTile(s(R.string.stat_restored), outcome.restored, tint = categoryTint("dev_artifacts", darkNow))
        }
        Text(s(R.string.result_counts, selectedTotal, outcome.movedToTrash, outcome.directDeleted, outcome.restored, outcome.failed.size, outcome.skipped.size))
        Text(s(if (accounted == selectedTotal || selectedTotal == 0) R.string.result_counts_ok else R.string.result_counts_warn))
        if (outcome.cancelledByUser) Text(s(R.string.result_cancelled_text))
        if (outcome.exampleBlocked) Text(s(R.string.example_chip))
        HonestTextRes(R.string.honest_trash)
        if (outcome.failed.isNotEmpty() || outcome.skipped.isNotEmpty()) {
            OutlinedButton(onClick = { showFailed = !showFailed }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(s(if (showFailed) R.string.result_hide_failed else R.string.result_show_failed))
            }
            AnimatedVisibility(visible = showFailed) {
                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                        outcome.failed.forEach { (f, why) -> Text(s(R.string.result_failed_line, f?.name ?: s(R.string.result_unknown_name), reasonResolved(why)), style = MaterialTheme.typography.bodySmall) }
                        outcome.skipped.forEach { (f, why) -> Text(s(R.string.result_skipped_line, f?.name ?: s(R.string.result_unknown_name), reasonResolved(why)), style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
        Button(onClick = onRestoreLastBatch, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(s(R.string.result_restore_trash)) }
        OutlinedButton(onClick = onViewTrash, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(s(R.string.result_view_trash)) }
        val resultFocus = remember { FocusRequester() }
        val touchExplRes = touchExplorationEnabled()
        LaunchedEffect(Unit) { if (!touchExplRes) runCatching { resultFocus.requestFocus() } }
        OutlinedButton(onClick = onBackToOverview, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).thorFocusRing().focusRequester(resultFocus)) { Text(s(R.string.result_back_overview)) }
    }
    }
}

@Composable
private fun reasonResolved(r: LocalizedReason): String =
    if (r.args.isEmpty()) stringResource(r.res) else stringResource(r.res, *r.args.toTypedArray())


// ---------------------------------------------------------------- Trash

@Composable
fun TrashScreen(
    entries: List<TrashUiEntry>,
    exampleMode: Boolean,
    onRestore: (TrashUiEntry) -> Unit,
    onRestoreLastBatch: () -> Unit,
    onBack: () -> Unit,
) {
    val locale = activeLocale()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenHeader(s(R.string.trash_title), onBack = onBack)
        Column(Modifier.widthIn(max = 680.dp).fillMaxSize().padding(horizontal = ThorSpacing.lg).padding(bottom = ThorSpacing.lg), verticalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
            if (exampleMode) ExampleChip()
            HonestTextRes(R.string.honest_trash_log)
            HonestTextRes(R.string.honest_trash)
            Text(s(R.string.trash_no_empty_button))
            if (entries.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(vertical = ThorSpacing.xxl), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                        IllustratedEmpty(IllustrationKind.TRASH_EMPTY)
                        Text(s(R.string.trash_empty), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            } else {
                val trashFocus = remember { FocusRequester() }
                val touchExplT = touchExplorationEnabled()
                LaunchedEffect(Unit) { if (!touchExplT) runCatching { trashFocus.requestFocus() } }
                OutlinedButton(onClick = onRestoreLastBatch, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).thorFocusRing().focusRequester(trashFocus)) { Text(s(R.string.trash_restore_last_batch)) }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm), modifier = Modifier.weight(1f)) {
                    items(entries, key = { it.entry.uri + it.entry.trashedAtMs }) { e ->
                        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                        IconTile(typeIconForName(e.entry.name), null, sizeDp = 44)
                                        Box(Modifier.size(10.dp).align(Alignment.BottomEnd).clip(androidx.compose.foundation.shape.CircleShape).background(typeDotColorForName(e.entry.name)))
                                    }
                                    Text(e.entry.name, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                }
                                Text(e.entry.displayPath, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(s(R.string.trash_moved_on, formatDate(e.entry.trashedAtMs, locale), e.entry.batchId), style = MaterialTheme.typography.bodySmall)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                    Surface(shape = androidx.compose.foundation.shape.CircleShape, color = if (e.exists) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer, modifier = Modifier.heightIn(min = 28.dp)) {
                                        Text(s(if (e.exists) R.string.trash_restorable else R.string.trash_not_available), modifier = Modifier.padding(horizontal = ThorSpacing.sm, vertical = ThorSpacing.xs), style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.4.sp), fontWeight = FontWeight.Bold)
                                    }
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                                        Text(s(R.string.trash_batch_chip, e.entry.batchId.takeLast(6)), modifier = Modifier.padding(horizontal = ThorSpacing.sm, vertical = ThorSpacing.xs), style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (e.exists) OutlinedButton(onClick = { onRestore(e) }, enabled = !exampleMode) { Text(s(R.string.trash_restore)) }
                                }
                                if (!e.exists) Text(s(R.string.trash_gone_note), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Settings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    themeLabel: String, onThemeChange: (String) -> Unit,
    appLanguage: AppLanguage, onLanguageChange: (AppLanguage) -> Unit,
    currentVersion: String, updateStatus: UpdateStatus, lastCheckedMs: Long,
    onCheckUpdate: () -> Unit, onDownloadUpdate: () -> Unit, onInstallUpdate: () -> Unit,
    canRequestInstalls: Boolean, onAllowInstallSettings: () -> Unit,
    confirmBeforeMove: Boolean, onConfirmBeforeMoveChange: (Boolean) -> Unit,
    notificationsOn: Boolean, onNotificationsChange: (Boolean) -> Unit,
    minAgeDays: Int, onMinAgeChange: (Int) -> Unit,
    minSizeMb: Int, onMinSizeChange: (Int) -> Unit,
    hasMediaPermission: Boolean, hasAllFiles: Boolean, hasUsageAccess: Boolean, notifGranted: Boolean,
    safTreeLabels: List<Pair<String, String>>,
    onPickSaf: () -> Unit, onRevokeSaf: (String) -> Unit,
    onOpenMediaSettings: () -> Unit, onOpenAllFilesSettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit, onOpenNotificationSettings: () -> Unit,
    onBack: () -> Unit,
    onResetOnboarding: () -> Unit,
    excludedNamesText: String,
    onExcludedSave: (String) -> Unit,
    logText: String,
    perceptualOn: Boolean = true, onPerceptualChange: (Boolean) -> Unit = {},
    scheduledOn: Boolean = false, onScheduledChange: (Boolean) -> Unit = {},
    scheduledWeekday: Int = 1, onScheduledWeekdayChange: (Int) -> Unit = {},
    lastScheduledRunMs: Long = 0L, lastScheduledFreedBytes: Long = 0L,
) {
    var excludedText by remember(excludedNamesText) { mutableStateOf(excludedNamesText) }
    var showLog by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    val locale = activeLocale()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenHeader(s(R.string.settings_title), onBack = onBack)
        Column(
            Modifier.widthIn(max = 680.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(ThorSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ThorSpacing.md),
        ) {
            // Language first
            SettingsGroupCard(s(R.string.settings_language)) {
                LanguageRadioRows(appLanguage, onLanguageChange)
            }

            // Updates right after language
            SettingsGroupCard(s(R.string.settings_updates)) {
                Text(s(R.string.settings_current_version, currentVersion), fontWeight = FontWeight.SemiBold)
                Text(s(R.string.update_honest), style = MaterialTheme.typography.bodySmall)
                Text(
                    if (lastCheckedMs > 0) s(R.string.update_last_checked, formatDate(lastCheckedMs, locale)) else s(R.string.update_never_checked),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                when (val st = updateStatus) {
                    is UpdateStatus.Idle -> {}
                    is UpdateStatus.Checking -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                            LinearProgressIndicator(modifier = Modifier.weight(1f))
                            Text(s(R.string.update_checking))
                        }
                    }
                    is UpdateStatus.UpToDate -> Row(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary); Text(s(R.string.update_up_to_date))
                    }
                    is UpdateStatus.Available -> {
                        Text(s(R.string.update_available_title, st.version), fontWeight = FontWeight.Bold)
                        if (st.notes.isNotBlank()) {
                            OutlinedButton(onClick = { showNotes = !showNotes }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(s(R.string.update_notes)) }
                            AnimatedVisibility(visible = showNotes) {
                                Text(st.notes.take(2000), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Button(onClick = onDownloadUpdate, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text(if (st.sizeBytes != null && st.sizeBytes > 0) s(R.string.update_download_size, formatBytes(st.sizeBytes, locale)) else s(R.string.update_download))
                        }
                    }
                    is UpdateStatus.Downloading -> {
                        Text(s(R.string.update_downloading, st.percent), fontWeight = FontWeight.SemiBold)
                        LinearProgressIndicator(progress = { st.percent / 100f }, modifier = Modifier.fillMaxWidth())
                    }
                    is UpdateStatus.Downloaded -> {
                        Text(s(R.string.update_downloaded))
                        if (!canRequestInstalls) {
                            Text(s(R.string.update_install_permission_hint), style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = onAllowInstallSettings, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(s(R.string.update_allow_install)) }
                        } else {
                            Button(onClick = onInstallUpdate, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(s(R.string.update_install)) }
                        }
                    }
                    is UpdateStatus.Installing -> Text(s(R.string.update_install))
                    is UpdateStatus.Error -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(st.message, modifier = Modifier.weight(1f))
                        }
                        OutlinedButton(onClick = onCheckUpdate, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(s(R.string.update_retry)) }
                    }
                }
                if (updateStatus !is UpdateStatus.Checking && updateStatus !is UpdateStatus.Downloading) {
                    OutlinedButton(onClick = onCheckUpdate, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(s(R.string.settings_check_updates)) }
                }
            }

            SettingsGroupCard(s(R.string.settings_thresholds)) {
                Text(s(R.string.settings_thresholds_text))
                StepperRow(s(R.string.settings_min_age), minAgeDays, listOf(0, 7, 14, 30, 60, 90, 180, 365)) { onMinAgeChange(it) }
                StepperRow(s(R.string.settings_min_size), minSizeMb, listOf(0, 256, 512, 1024, 2048, 4096)) { onMinSizeChange(it) }
                SwitchRow(s(R.string.settings_perceptual), perceptualOn, onPerceptualChange, s(R.string.settings_perceptual_hint))
                Text(s(R.string.perceptual_explain), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            SettingsGroupCard(s(R.string.scheduled_title)) {
                SwitchRow(s(R.string.scheduled_toggle), scheduledOn, onScheduledChange, s(R.string.scheduled_note_honest))
                if (scheduledOn) {
                    Text(s(R.string.scheduled_choose_weekday), fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                        val dowRes = listOf(R.string.scheduled_dow_1, R.string.scheduled_dow_2, R.string.scheduled_dow_3, R.string.scheduled_dow_4, R.string.scheduled_dow_5, R.string.scheduled_dow_6, R.string.scheduled_dow_7)
                        dowRes.forEachIndexed { idx, res ->
                            FilterChip(selected = scheduledWeekday == idx + 1, onClick = { onScheduledWeekdayChange(idx + 1) }, label = { Text(s(res)) })
                        }
                    }
                }
                Text(
                    if (lastScheduledRunMs > 0) s(R.string.scheduled_last_run, formatDate(lastScheduledRunMs, locale), formatBytes(lastScheduledFreedBytes, locale))
                    else s(R.string.scheduled_never_run),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsGroupCard(s(R.string.settings_theme)) {
                val themeOpts = listOf(
                    Triple("SYSTEM", s(R.string.settings_theme_system), Triple(androidx.compose.ui.graphics.Color(0xFFF3F6FB), androidx.compose.ui.graphics.Color(0xFFFFFFFF), androidx.compose.ui.graphics.Color(0xFF101A2C))),
                    Triple("LIGHT", s(R.string.settings_theme_light), Triple(androidx.compose.ui.graphics.Color(0xFFF3F6FB), androidx.compose.ui.graphics.Color(0xFFFFFFFF), androidx.compose.ui.graphics.Color(0xFF24457E))),
                    Triple("DARK", s(R.string.settings_theme_dark), Triple(androidx.compose.ui.graphics.Color(0xFF101A2C), androidx.compose.ui.graphics.Color(0xFF18263F), androidx.compose.ui.graphics.Color(0xFFA8C4F0))),
                    Triple("AMOLED", s(R.string.settings_theme_amoled), Triple(androidx.compose.ui.graphics.Color(0xFF000000), androidx.compose.ui.graphics.Color(0xFF0A0F1A), androidx.compose.ui.graphics.Color(0xFFA8C4F0))),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                    themeOpts.forEach { (k, lbl, cols) ->
                        val sel = themeLabel == k
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = if (sel) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier.fillMaxWidth(0.47f).clickable { onThemeChange(k) },
                        ) {
                            Column(Modifier.padding(ThorSpacing.md), verticalArrangement = Arrangement.spacedBy(ThorSpacing.sm)) {
                                Box(Modifier.size(width = 44.dp, height = 28.dp).clip(MaterialTheme.shapes.extraSmall)) {
                                    Column {
                                        Box(Modifier.fillMaxWidth().weight(1f).background(cols.first))
                                        Box(Modifier.fillMaxWidth().weight(1f).background(cols.second))
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.xs)) {
                                    Text(lbl, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f), maxLines = 2)
                                    if (sel) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                Text(s(R.string.settings_theme_note), style = MaterialTheme.typography.bodySmall)
                Text(s(R.string.settings_theme_amoled_note), style = MaterialTheme.typography.bodySmall)
                SwitchRow(s(R.string.settings_confirm_before), confirmBeforeMove, onConfirmBeforeMoveChange, s(R.string.settings_confirm_before_hint))
                SwitchRow(s(R.string.settings_notifications), notificationsOn, onNotificationsChange, s(R.string.settings_notifications_hint))
            }

            SettingsGroupCard(s(R.string.settings_permissions)) {
                PermissionRow(s(R.string.settings_perm_media), hasMediaPermission, onOpenMediaSettings)
                PermissionRow(s(R.string.settings_perm_allfiles), hasAllFiles, onOpenAllFilesSettings)
                PermissionRow(s(R.string.settings_perm_usage), hasUsageAccess, onOpenUsageAccessSettings)
                PermissionRow(s(R.string.settings_perm_notifications), notifGranted, onOpenNotificationSettings)
            }

            SettingsGroupCard(s(R.string.settings_saf)) {
                if (safTreeLabels.isEmpty()) Text(s(R.string.settings_saf_none))
                safTreeLabels.forEach { (uri, label) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(label, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        OutlinedButton(onClick = { onRevokeSaf(uri) }) { Text(s(R.string.settings_saf_revoke)) }
                    }
                }
                OutlinedButton(onClick = onPickSaf, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(s(R.string.onboarding_choose_folder)) }
                Text(s(R.string.settings_saf_note))
            }

            SettingsGroupCard(s(R.string.settings_excluded)) {
                Text(s(R.string.settings_excluded_text))
                OutlinedTextField(
                    value = excludedText, onValueChange = { excludedText = it },
                    label = { Text(s(R.string.settings_excluded_label)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                )
                OutlinedButton(onClick = { onExcludedSave(excludedText) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(s(R.string.common_save)) }
                Text(s(R.string.settings_excluded_apply_note), style = MaterialTheme.typography.bodySmall)
            }

            SettingsGroupCard(s(R.string.settings_about)) {
                Text(s(R.string.settings_about_text))
                HonestTextRes(R.string.honest_scope)
                OutlinedButton(onClick = { showLog = !showLog }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(s(if (showLog) R.string.settings_hide_log else R.string.settings_show_log))
                }
                AnimatedVisibility(visible = showLog) { Text(logText, style = MaterialTheme.typography.bodySmall) }
                OutlinedButton(onClick = onResetOnboarding, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(s(R.string.settings_reset_onboarding)) }
            }
            Spacer(Modifier.size(ThorSpacing.xxl))
        }
    }
}

@Composable
private fun SettingsGroupCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, tint: CategoryTintColors? = null, content: @Composable () -> Unit) {
    Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(ThorSpacing.lg), verticalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ThorSpacing.md)) {
                if (icon != null) {
                    if (tint != null) IconTile(icon, null, sizeDp = 44, tint = tint) else IconTile(icon, null, sizeDp = 44)
                }
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun StepperRow(label: String, value: Int, options: List<Int>, onChange: (Int) -> Unit) {
    val idx = options.indexOf(value).let { if (it < 0) 0 else it }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        IconButton(onClick = { onChange(options[maxOf(0, idx - 1)]) }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.Remove, contentDescription = s(R.string.settings_stepper_decrease, label))
        }
        Text("$value", fontWeight = FontWeight.Bold)
        IconButton(onClick = { onChange(options[minOf(options.lastIndex, idx + 1)]) }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.Add, contentDescription = s(R.string.settings_stepper_increase, label))
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, hint: String) {
    Column(verticalArrangement = Arrangement.spacedBy(ThorSpacing.xs)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Switch(checked = checked, onCheckedChange = onChange)
        }
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), horizontalArrangement = Arrangement.spacedBy(ThorSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
        if (granted) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        else Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.SemiBold)
            Text(s(if (granted) R.string.settings_granted else R.string.settings_not_granted), style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(onClick = onOpen) { Text(s(R.string.settings_open_settings)) }
    }
}
