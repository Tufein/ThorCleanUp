package com.thorcleanup.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thorcleanup.app.Finding
import com.thorcleanup.app.Risk
import com.thorcleanup.app.SourceType
import com.thorcleanup.app.formatBytes
import com.thorcleanup.app.trash.isDirectDelete

data class Outcome(
    val movedToTrash: Int = 0,
    val directDeleted: Int = 0,
    val restored: Int = 0,
    val failed: List<Pair<Finding?, String>> = emptyList(),
    val skipped: List<Pair<Finding?, String>> = emptyList(),
    val cancelledByUser: Boolean = false,
    val exampleBlocked: Boolean = false,
)

// ---------------------------------------------------------------- Bevestiging

@Composable
fun ConfirmScreen(
    selected: List<Finding>,
    neverSkipped: Int,
    exampleMode: Boolean,
    dark: Boolean,
    revalidate: (List<Finding>) -> Pair<List<Finding>, List<Pair<Finding, String>>>,
    onCancel: () -> Unit,
    onConfirm: (valid: List<Finding>, skipped: List<Pair<Finding, String>>) -> Unit,
) {
    var reviewAck by remember { mutableStateOf(false) }
    var expandedSkipped by remember { mutableStateOf(false) }
    val (validPreview, skippedPreview) = remember(selected) { revalidate(selected) }
    val hasReview = selected.any { it.risk == Risk.REVIEW }
    val directItems = validPreview.filter { isDirectDelete(it) }
    val trashItems = validPreview.filter { it.trashableViaMediaStore }
    val reportOnlyItems = validPreview.filter { !isDirectDelete(it) && !it.trashableViaMediaStore }
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { cancelFocus.requestFocus() } }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Bevestigen", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (exampleMode) ExampleChip()
        Text("Controleer je selectie en bevestig. Android vraagt daarna nog een keer via zijn eigen prullenbakscherm; ThorCleanUp verplaatst niets zonder die systeembevestiging.")
        HonestText(HONEST_TRASH)

        // Samenvatting per risico.
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Samenvatting", fontWeight = FontWeight.Bold)
                listOf(Risk.SAFE, Risk.REVIEW).forEach { r ->
                    val items = validPreview.filter { it.risk == r }
                    if (items.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            RiskBadge(r, dark); Text("${items.size} items · ${formatBytes(items.sumOf { it.sizeBytes })}")
                        }
                        items.take(3).forEach { Text("• ${it.name}", style = MaterialTheme.typography.bodySmall) }
                        if (items.size > 3) Text("… en nog ${items.size - 3} meer", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (validPreview.isEmpty()) Text("Geen geldige items (zie overslaan hieronder).")
            }
        }

        // NOOIT-blok.
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🔒"); RiskBadge(Risk.NEVER, dark)
                }
                Text("$neverSkipped item(s) zijn overgeslagen volgens de denylist. Ze zijn nooit meegeteld als verplaatsbaar en worden nooit verwijderd.")
            }
        }

        if (skippedPreview.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Overgeslagen bij her-controle net vóór de actie: ${skippedPreview.size}", fontWeight = FontWeight.Bold)
                    Text("Bestaat niet meer, te nieuw geworden, of denylist.")
                    OutlinedButton(onClick = { expandedSkipped = !expandedSkipped }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (expandedSkipped) "Verberg details" else "Toon details")
                    }
                    if (expandedSkipped) {
                        skippedPreview.forEach { (f, why) -> Text("• ${f.name} — $why", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }

        if (directItems.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Direct verwijderen (geen prullenbak)", fontWeight = FontWeight.Bold)
                    Text("${directItems.size} item(s): eigen cache en/of thumbnails met Alle bestanden. Wordt direct verwijderd (opnieuw aan te maken); dit wordt niet als prullenbak getoond.")
                }
            }
        }

        if (reportOnlyItems.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Niet verplaatsbaar in deze versie: ${reportOnlyItems.size}", fontWeight = FontWeight.Bold)
                    Text("ThorCleanUp verwijdert die in deze versie niet. Dit zijn alleen-rapportage items (bijvoorbeeld uit zelfgekozen mappen). Ze worden niet meegenomen.")
                    reportOnlyItems.take(5).forEach { Text("• ${it.name}", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        if (hasReview) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = reviewAck, onCheckedChange = { reviewAck = it })
                    Text("Ik begrijp het: REVIEW-items kunnen je laatste kopie zijn.")
                }
            }
        }

        if (exampleMode) {
            Text("Voorbeeldweergavemodus: er gebeurt technisch niets. De knop hieronder vraagt geen systeemprullenbak aan en verwijdert geen bestanden.", color = MaterialTheme.colorScheme.error)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCancel, modifier = Modifier.weight(1f).focusRequester(cancelFocus)
            ) { Text("Annuleren") }
            Button(
                onClick = { onConfirm(validPreview, skippedPreview) },
                enabled = validPreview.any { it.trashableViaMediaStore || isDirectDelete(it) } && (!hasReview || reviewAck) && !exampleMode,
                modifier = Modifier.weight(1f),
            ) { Text("Verplaats naar prullenbak") }
        }
        Text("Eerste focus staat op Annuleren, bewust.", style = MaterialTheme.typography.bodySmall)
    }
}

// ---------------------------------------------------------------- Resultaat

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
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val (icon, title) = when {
            outcome.exampleBlocked -> "🧪" to "Voorbeeldweergavemodus"
            outcome.cancelledByUser -> "↩" to "Geannuleerd in het systeemscherm"
            outcome.failed.isNotEmpty() && moved == 0 -> "⚠" to "Niet gelukt"
            outcome.failed.isNotEmpty() || outcome.skipped.isNotEmpty() -> "◐" to "Gedeeltelijk klaar"
            else -> "✓" to "Klaar"
        }
        Text(icon, style = MaterialTheme.typography.displayLarge)
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "Geselecteerd: $selectedTotal · Verplaatst: ${outcome.movedToTrash} naar prullenbak · Direct verwijderd (eigen cache/thumbnails): ${outcome.directDeleted} · Hersteld: ${outcome.restored} · Mislukt: ${outcome.failed.size} · Overgeslagen: ${outcome.skipped.size}"
        )
        Text(
            if (accounted == selectedTotal || selectedTotal == 0) "Telling klopt: geselecteerd = verplaatst + mislukt + overgeslagen."
            else "Let op: de telling hierboven toont elke groep apart; controleer de details hieronder als iets ontbreekt."
        )
        if (outcome.cancelledByUser) {
            Text("Je annuleerde in het Android-systeemscherm. Er is niets via de prullenbak verplaatst.")
        }
        if (outcome.exampleBlocked) {
            Text(EXAMPLE_CHIP)
        }
        HonestText(HONEST_TRASH)
        if (outcome.failed.isNotEmpty() || outcome.skipped.isNotEmpty()) {
            OutlinedButton(onClick = { showFailed = !showFailed }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showFailed) "Verberg mislukte/overgeslagen items" else "Toon mislukte/overgeslagen items met reden")
            }
            if (showFailed) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        outcome.failed.forEach { (f, why) -> Text("Mislukt: ${f?.name ?: "?"} — $why", style = MaterialTheme.typography.bodySmall) }
                        outcome.skipped.forEach { (f, why) -> Text("Overgeslagen: ${f?.name ?: "?"} — $why", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
        Button(onClick = onRestoreLastBatch, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Prullenbak herstellen") }
        OutlinedButton(onClick = onViewTrash, modifier = Modifier.fillMaxWidth()) { Text("Bekijk prullenbak") }
        OutlinedButton(onClick = onBackToOverview, modifier = Modifier.fillMaxWidth()) { Text("Terug naar Overzicht") }
    }
}

// ---------------------------------------------------------------- Prullenbak

data class TrashUiEntry(val entry: com.thorcleanup.app.data.TrashLogEntry, val exists: Boolean)

@Composable
fun TrashScreen(
    entries: List<TrashUiEntry>,
    exampleMode: Boolean,
    onRestore: (TrashUiEntry) -> Unit,
    onRestoreLastBatch: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack) { Text("← Terug") }
            Text("Prullenbak", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        if (exampleMode) ExampleChip()
        HonestText(HONEST_TRASH_LOG)
        HonestText(HONEST_TRASH)
        Text("Er is bewust géén 'Prullenbak legen'-knop: leegmaken gebeurt automatisch door Android na ±30 dagen, of door jou in de app Bestanden.")
        if (entries.isEmpty()) {
            Text("Leeg. ThorCleanUp heeft nog niets naar de prullenbak verplaatst dat hier gelogd staat.", style = MaterialTheme.typography.bodyLarge)
        } else {
            OutlinedButton(onClick = onRestoreLastBatch, modifier = Modifier.fillMaxWidth()) { Text("Herstel laatste batch") }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(entries) { e ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(e.entry.name, fontWeight = FontWeight.SemiBold)
                            Text(e.entry.displayPath, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${formatBytes(e.entry.sizeBytes)} · verplaatst op ${com.thorcleanup.app.formatDateNl(e.entry.trashedAtMs)} · batch ${e.entry.batchId}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(shape = MaterialTheme.shapes.small, color = if (e.exists) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer) {
                                    Text(
                                        if (e.exists) "✓ Herstelbaar" else "⚠ Niet meer beschikbaar",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                                if (e.exists) {
                                    OutlinedButton(onClick = { onRestore(e) }, enabled = !exampleMode) { Text("Herstellen") }
                                }
                            }
                            if (!e.exists) {
                                Text("Dit item bestaat niet meer in de mediabibliotheek (mogelijk al hersteld of automatisch gewist). Geen crash; het log blijft staan ter controle.")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Instellingen

@Composable
fun SettingsScreen(
    themeLabel: String, onThemeChange: (String) -> Unit,
    confirmBeforeMove: Boolean, onConfirmBeforeMoveChange: (Boolean) -> Unit,
    notificationsOn: Boolean, onNotificationsChange: (Boolean) -> Unit,
    minAgeDays: Int, onMinAgeChange: (Int) -> Unit,
    minSizeMb: Int, onMinSizeChange: (Int) -> Unit,
    hasMediaPermission: Boolean, hasAllFiles: Boolean, hasUsageAccess: Boolean, notifGranted: Boolean,
    safTreeLabels: List<Pair<String, String>>, // uriString -> label
    onPickSaf: () -> Unit, onRevokeSaf: (String) -> Unit,
    onOpenMediaSettings: () -> Unit, onOpenAllFilesSettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit, onOpenNotificationSettings: () -> Unit,
    onBack: () -> Unit,
    onResetOnboarding: () -> Unit,
    excludedNamesText: String,
    onExcludedSave: (String) -> Unit,
    logText: String,
) {
    var excludedText by remember(excludedNamesText) { mutableStateOf(excludedNamesText) }
    var showLog by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack) { Text("← Terug") }
            Text("Instellingen", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }

        Text("Drempels", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Een instelling kan een regelminimum alleen verhogen (effectief = max(regel, instelling)). 0 = regelstandaard.")
        StepperRow("Minimumleeftijd extra (dagen)", minAgeDays, listOf(0, 7, 14, 30, 60, 90, 180, 365)) { onMinAgeChange(it) }
        StepperRow("Minimumgrootte voor 'groot' (MB)", minSizeMb, listOf(0, 256, 512, 1024, 2048, 4096)) { onMinSizeChange(it) }

        Text("Thema", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("SYSTEM" to "Systeem", "LIGHT" to "Licht", "DARK" to "Donker").forEach { (k, lbl) ->
                androidx.compose.material3.FilterChip(
                    selected = themeLabel == k, onClick = { onThemeChange(k) }, label = { Text(lbl) }
                )
            }
        }
        Text("Thema wisselt live; geen dynamische kleur in v1.")

        SwitchRow("Bevestig vóór verplaatsen", confirmBeforeMove, onConfirmBeforeMoveChange,
            "Standaard aan. Het Android-systeemscherm voor de prullenbak blijft altijd verschijnen, ook als dit uitstaat.")
        SwitchRow("Meldingen", notificationsOn, { v ->
            onNotificationsChange(v)
        }, "Alleen als je meldingen wilt; ThorCleanUp vraagt POST_NOTIFICATIONS (API 33+) pas bij aanzetten en gebruikt verder geen meldingen in v1.")

        Text("Permissies", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        PermissionRow("Mediatoegang", hasMediaPermission, onOpenMediaSettings)
        PermissionRow("Alle bestanden toegang", hasAllFiles, onOpenAllFilesSettings)
        PermissionRow("Toegang tot opslaggebruik (cachelijst)", hasUsageAccess, onOpenUsageAccessSettings)
        PermissionRow("Meldingen", notifGranted, onOpenNotificationSettings)

        Text("Zelfgekozen mappen (SAF)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (safTreeLabels.isEmpty()) Text("Nog geen mappen gekozen.")
        safTreeLabels.forEach { (uri, label) ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(label, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { onRevokeSaf(uri) }) { Text("Intrekken") }
                }
            }
        }
        OutlinedButton(onClick = onPickSaf, modifier = Modifier.fillMaxWidth()) { Text("Map kiezen…") }
        Text("SAF-items zijn in v1 alleen-rapportage: ThorCleanUp verwijdert daar niets.")

        Text("Uitgesloten namen", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Map- of bestandsnamen die nooit meedoen (één per regel, op MediaStore-displayname en padfragmenten).")
        OutlinedTextField(
            value = excludedText, onValueChange = { excludedText = it },
            label = { Text("Uitgesloten namen (één per regel)") },
            modifier = Modifier.fillMaxWidth().height(120.dp),
        )
        OutlinedButton(
            onClick = { onExcludedSave(excludedText) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Opslaan") }
        Text("Let op: pas toe na een nieuwe scan.", style = MaterialTheme.typography.bodySmall)

        Text("Over ThorCleanUp", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Versie 1.0.0 (versionCode 1). Dry-run blijft het uitgangspunt: niets wordt verplaatst zonder bevestiging, de denylist wint altijd, en het Android-systeemprullenbakscherm is verplicht voor MediaStore-items.")
        HonestText(HONEST_SCOPE)
        OutlinedButton(onClick = { showLog = !showLog }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showLog) "Verberg log" else "Log bekijken (eigen actielog)")
        }
        if (showLog) Text(logText, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = onResetOnboarding, modifier = Modifier.fillMaxWidth()) { Text("Onboarding opnieuw tonen") }
    }
}

@Composable
private fun StepperRow(label: String, value: Int, options: List<Int>, onChange: (Int) -> Unit) {
    val idx = options.indexOf(value).let { if (it < 0) 0 else it }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        OutlinedButton(onClick = { onChange(options[maxOf(0, idx - 1)]) }) { Text("−") }
        Text("$value", fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = { onChange(options[minOf(options.lastIndex, idx + 1)]) }) { Text("+") }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, hint: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Switch(checked = checked, onCheckedChange = onChange)
        }
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.SemiBold)
            Text(if (granted) "Verleend ✓" else "Niet verleend", style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(onClick = onOpen) { Text("Instellingen") }
    }
}
