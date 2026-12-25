package com.thorcleanup.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thorcleanup.app.Categories
import com.thorcleanup.app.Finding
import com.thorcleanup.app.Risk
import com.thorcleanup.app.ageDays
import com.thorcleanup.app.formatAgeNl
import com.thorcleanup.app.formatBytes
import com.thorcleanup.app.formatDateNl

const val HONEST_SCOPE = "ThorCleanUp ziet alleen de mediabibliotheek en de mappen die jij kiest. De caches en privébestanden van andere apps kan geen enkele gewone app lezen of wissen — Android blokkeert dat bewust."
const val HONEST_CACHE_SUGGESTION = "Deze cache kan ThorCleanUp niet zelf legen. Wis hem via Instellingen → Apps → [app] → Opslag → Cache wissen."
const val HONEST_ALL_FILES = "Ook met 'Alle bestanden' blijven de privébestanden en caches van andere apps onzichtbaar. ThorCleanUp scant ze nooit."
const val HONEST_TRASH = "Verplaatst naar de prullenbak is niet gewist. Items blijven ±30 dagen herstelbaar; daarna wist Android ze automatisch."
const val HONEST_TRASH_LOG = "Alleen items die ThorCleanUp zelf verplaatste, zie je hier. Items in de prullenbak van de app Bestanden herstel je daar."
const val HONEST_INCOMPLETE = "Niet alles kon worden gelezen. Resultaten kunnen onvolledig zijn."
const val EXAMPLE_CHIP = "Voorbeeldweergavemodus — dit zijn nepvoorbeelden. Er wordt niets op je telefoon aangeraakt."

@Composable
fun RiskBadge(risk: Risk, dark: Boolean) {
    val (icon, label) = when (risk) {
        Risk.SAFE -> "✓" to "VEILIG"
        Risk.REVIEW -> "⚠" to "REVIEW"
        Risk.NEVER -> "⛔" to "NOOIT"
    }
    Surface(
        color = BadgeColors.container(risk.name, dark),
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            "$icon $label",
            color = BadgeColors.text(risk.name, dark),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun ExampleChip() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            "🧪 $EXAMPLE_CHIP",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
fun HonestText(text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
    }
}

fun typeIcon(f: Finding): String = when {
    f.categoryId == Categories.OWN_CACHE -> "🗑"
    f.categoryId == Categories.THUMBNAILS -> "🖼"
    f.categoryId == Categories.DUPLICATES -> "⧉"
    f.categoryId == Categories.LARGE_OLD -> "🎬"
    f.categoryId == Categories.OLD_APKS -> "📦"
    f.categoryId == Categories.EMPTY_DIRS || f.categoryId == Categories.DEV_ARTIFACTS -> "📁"
    f.name.lowercase().endsWith(".log.1") || f.name.lowercase().endsWith(".log.gz") ||
        f.name.lowercase().contains(".log.") -> "📜"
    f.name.lowercase().let { it.endsWith(".jpg") || it.endsWith(".png") || it.endsWith(".webp") } -> "🖼"
    f.name.lowercase().let { it.endsWith(".mp4") || it.endsWith(".mkv") || it.endsWith(".3gp") } -> "🎬"
    f.name.lowercase().let { it.endsWith(".mp3") || it.endsWith(".m4a") || it.endsWith(".aac") } -> "🎵"
    else -> "📄"
}

// ---------------------------------------------------------------- Onboarding

@Composable
fun OnboardingScreen(
    hasMediaPermission: Boolean,
    safTreeCount: Int,
    hasAllFiles: Boolean,
    onRequestMedia: () -> Unit,
    onPickSaf: () -> Unit,
    onOpenAllFilesSettings: () -> Unit,
    onExampleMode: () -> Unit,
    onDone: () -> Unit,
) {
    var step by remember { mutableStateOf(0) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("ThorCleanUp", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("Stap ${step + 1} van 3", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        when (step) {
            0 -> {
                Text("Welkom bij ThorCleanUp", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "ThorCleanUp zoekt veilige rommel op je telefoon en verplaatst alleen wat jij bevestigt naar de Android-prullenbak. Niets wordt stilletjes gewist."
                )
                Text("Zo zijn de meldingen opgebouwd:", fontWeight = FontWeight.Bold)
                RiskBadgeRow("VEILIG", Risk.SAFE)
                Text("Veilig: rommel van een ander systeem, geroteerde logs en je eigen cache. Toch pas na jouw bevestiging.")
                RiskBadgeRow("REVIEW — eerst zelf kijken", Risk.REVIEW)
                Text("Review: kan je laatste goede kopie zijn (editor-rommel, duplicaten, grote oude bestanden). Nooit automatisch aangevinkt.")
                RiskBadgeRow("NOOIT — denylist", Risk.NEVER)
                Text("Nooit: databases, sleutels, browserprivé en appgegevens. Worden geteld maar nooit selecteerbaar.")
                HonestText(HONEST_TRASH)
                Button(onClick = onExampleMode, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Alleen voorbeeldweergavemodus")
                }
                Text("De voorbeeldmodus gebruikt nepgegevens. Er wordt niets op je telefoon aangeraakt en er is geen permissie nodig.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { step = 1 }, modifier = Modifier.fillMaxWidth()) { Text("Verder") }
            }
            1 -> {
                Text("Toegang, stap voor stap", style = MaterialTheme.typography.headlineSmall)
                Text("Elke toegang is apart en optioneel. Je kunt later in Instellingen alles aanpassen.")

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Mediatoegang", fontWeight = FontWeight.Bold)
                        Text("ThorCleanUp leest de mediabibliotheek (foto's, video, audio en Downloads) om veilig rommel te vinden — alleen metadata en, voor duplicaten, de inhoud om een SHA-256-hash te berekenen.")
                        Text("Wat het níét kan: app-caches of privébestanden van andere apps lezen of wissen. Android blokkeert dat bewust.")
                        Text(if (hasMediaPermission) "Status: verleend ✓" else "Status: niet verleend", style = MaterialTheme.typography.bodyMedium)
                        if (!hasMediaPermission) {
                            Button(onClick = onRequestMedia, modifier = Modifier.fillMaxWidth()) { Text("Mediatoegang vragen") }
                        }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Zelfgekozen mappen (SAF)", fontWeight = FontWeight.Bold)
                        Text("Kies zelf mappen, bijvoorbeeld Downloads op een SD-kaart. ThorCleanUp vraagt met het systeempickerveld om precies die map en rapporteert daar alleen (v1 verwijdert daar niets).")
                        Text("Gekozen mappen: $safTreeCount")
                        OutlinedButton(onClick = onPickSaf, modifier = Modifier.fillMaxWidth()) { Text("Map kiezen…") }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Geavanceerd: Alle bestanden (standaard UIT)", fontWeight = FontWeight.Bold)
                        Text("Hiermee kan ThorCleanUp alleen .thumbnails in DCIM en Afbeeldingen en de bovenkant van DCIM/Afbeeldingen/Downloads via gewone bestanden bekijken. Standaard uit; beide miniatuurmappen tonen anders 0 met uitleg.")
                        Text(HONEST_ALL_FILES)
                        Text(if (hasAllFiles) "Status: verleend ✓" else "Status: niet verleend", style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = onOpenAllFilesSettings, modifier = Modifier.fillMaxWidth()) {
                            Text("Naar systeeminstelling Alle bestanden")
                        }
                    }
                }
                HonestText(HONEST_SCOPE)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(onClick = { step = 0 }) { Text("Terug") }
                    Button(onClick = { step = 2 }) { Text("Verder") }
                }
            }
            else -> {
                Text("Klaar om te starten", style = MaterialTheme.typography.headlineSmall)
                Text("Je kunt direct scannen in beperkte modus. Zonder mediatoegang ziet ThorCleanUp alleen je eigen cache (en eventueel thumbnails met Alle bestanden); resultaten zijn dan beperkt en dat meldt de app eerlijk op het Overzicht.")
                HonestText(HONEST_SCOPE)
                HonestText(HONEST_TRASH)
                Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Naar het Overzicht")
                }
                OutlinedButton(onClick = onExampleMode, modifier = Modifier.fillMaxWidth()) {
                    Text("Alleen voorbeeldweergavemodus")
                }
            }
        }
    }
}

@Composable
private fun RiskBadgeRow(label: String, risk: Risk) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RiskBadge(risk, dark = !androidx.compose.foundation.isSystemInDarkTheme())
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------- Dashboard

@Composable
fun DashboardScreen(
    freeBytes: Long, totalBytes: Long,
    lastScanMs: Long, lastScanScope: String,
    countSafe: Int, countReview: Int, neverSkipped: Int,
    scanning: Boolean, progress: Float, progressLabel: String,
    limitedAccess: Boolean, incompleteBanner: Boolean,
    exampleMode: Boolean, dark: Boolean,
    onScan: () -> Unit, onStop: () -> Unit,
    onResults: () -> Unit, onTrash: () -> Unit, onSettings: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Overzicht", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (exampleMode) ExampleChip()
        if (limitedAccess && !exampleMode) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                // errorContainer bestaat in M3; tekstuele waarschuwing over beperkte toegang.
                Text(
                    "Beperkte toegang: ThorCleanUp kan nu geen of niet alle media lezen. Resultaten kunnen onvolledig zijn. Geef toegang via Instellingen om volledig te scannen.",
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
        if (incompleteBanner) HonestText(HONEST_INCOMPLETE)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Opslag", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("Vrij: ${com.thorcleanup.app.formatGbDecimal(freeBytes)} van ${com.thorcleanup.app.formatGbDecimal(totalBytes)}")
                if (totalBytes > 0) {
                    val used = ((totalBytes - freeBytes).toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(progress = { used }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Laatste scan", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                if (lastScanMs > 0) {
                    val df = java.text.SimpleDateFormat("d MMM yyyy HH:mm", java.util.Locale("nl", "NL"))
                    Text("Tijd: ${df.format(java.util.Date(lastScanMs))}")
                    Text("Scope: ${lastScanScope.ifBlank { "mediabibliotheek en eigen cache" }}")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RiskBadge(Risk.SAFE, dark); Text("$countSafe")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RiskBadge(Risk.REVIEW, dark); Text("$countReview")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RiskBadge(Risk.NEVER, dark); Text("$neverSkipped overgeslagen")
                    }
                } else {
                    Text("Nog geen scan gedaan in deze versie van de app.")
                }
            }
        }

        if (scanning) {
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Text(progressLabel, style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onStop, modifier = Modifier.fillMaxWidth()) { Text("Stoppen") }
        } else {
            Button(onClick = onScan, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text(if (exampleMode) "Simuleer scan (nepdata)" else "Scannen", style = MaterialTheme.typography.titleLarge)
            }
        }

        if (lastScanMs > 0 || exampleMode) {
            OutlinedButton(onClick = onResults, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Bekijk resultaten") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onTrash, modifier = Modifier.weight(1f)) { Text("Prullenbak") }
            OutlinedButton(onClick = onSettings, modifier = Modifier.weight(1f)) { Text("Instellingen") }
        }
        HonestText(HONEST_TRASH)
    }
}

// ---------------------------------------------------------------- Resultaten (overzicht)

data class CategorySummary(
    val categoryId: String,
    val label: String,
    val count: Int,
    val totalBytes: Long,
    val oldestMs: Long,
    val risk: Risk,
)

@Composable
fun ResultsScreen(
    summaries: List<CategorySummary>,
    neverCount: Int,
    neverSample: Finding?,
    filter: String, // ALLES / SAFE / REVIEW / NEVER
    onFilterChange: (String) -> Unit,
    search: String, onSearchChange: (String) -> Unit,
    onCategory: (String) -> Unit,
    selectedCount: Int,
    onViewSelection: () -> Unit,
    incomplete: Boolean,
    thumbnailsHint: String?,
    exampleMode: Boolean,
    dark: Boolean,
    hasUsageAccess: Boolean,
    otherAppCaches: List<Pair<String, Long>>, // app-label, cacheBytes (alleen eigen berekening in Main)
    onOpenUsageAccessSettings: () -> Unit,
    onOpenAppDetails: (String) -> Unit,
    onBack: () -> Unit,
) {
    var showNeverSheet by remember { mutableStateOf(false) }
    Scaffold(
        bottomBar = {
            if (selectedCount > 0) {
                Surface(shadowElevation = 8.dp) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("$selectedCount geselecteerd", style = MaterialTheme.typography.titleMedium)
                        Button(onClick = onViewSelection) { Text("Bekijk selectie") }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onBack) { Text("← Overzicht") }
                Text("Resultaten", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            if (exampleMode) ExampleChip()
            if (incomplete) HonestText(HONEST_INCOMPLETE)
            if (thumbnailsHint != null) HonestText(thumbnailsHint)

            OutlinedTextField(
                value = search, onValueChange = onSearchChange,
                label = { Text("Zoek op naam of pad") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALLES" to "Alles", "SAFE" to "Veilig", "REVIEW" to "Review", "NEVER" to "Nooit").forEach { (k, lbl) ->
                    FilterChip(
                        selected = filter == k, onClick = { onFilterChange(k) },
                        label = { Text(lbl) },
                    )
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(summaries.filter { s ->
                    (filter == "ALLES" || s.risk.name == filter) &&
                        (search.isBlank() || s.label.contains(search, true) || s.categoryId.contains(search, true))
                }) { s ->
                    val neverRow = s.risk == Risk.NEVER
                    Card(
                        modifier = Modifier.fillMaxWidth().then(
                            if (neverRow) Modifier.clickable { showNeverSheet = true } else Modifier.clickable { onCategory(s.categoryId) }
                        ),
                    ) {
                        Row(
                            Modifier.padding(12.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (neverRow) Text("🔒", style = MaterialTheme.typography.titleLarge)
                            Column(Modifier.weight(1f)) {
                                Text(s.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${s.count} items · ${formatBytes(s.totalBytes)}" +
                                        if (s.oldestMs > 0) " · oudste: ${formatDateNl(s.oldestMs)}" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            RiskBadge(s.risk, dark)
                        }
                    }
                }

                // Orphan/INFO suggesties onder REVIEW-kop (geen scan).
                item {
                    Text("Suggesties voor andere apps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Cache van andere apps", fontWeight = FontWeight.Bold)
                            Text(HONEST_CACHE_SUGGESTION)
                            if (!hasUsageAccess) {
                                Text("ThorCleanUp heeft geen toegang tot opslaggebruik. Geef die toegang om caches per app te zien (ThorCleanUp kan ze toch niet zelf wissen).")
                                OutlinedButton(onClick = onOpenUsageAccessSettings, modifier = Modifier.fillMaxWidth()) {
                                    Text("Toegang tot opslaggebruik instellen")
                                }
                            } else if (otherAppCaches.isEmpty()) {
                                Text("Geen cachegegevens gevonden, of alles is al klein.")
                            } else {
                                otherAppCaches.forEach { (pkg, bytes) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(pkg, style = MaterialTheme.typography.bodyLarge)
                                            Text(formatBytes(bytes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        OutlinedButton(onClick = { onOpenAppDetails(pkg) }) { Text("Open in Instellingen") }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Browsercache en wees-appgegevens", fontWeight = FontWeight.Bold)
                            Text("Deze cache kan ThorCleanUp niet zelf legen. Wis hem via Instellingen → Apps → [app] → Opslag → Cache wissen.")
                            Text("ThorCleanUp kan browsercaches en achtergelaten appgegevens niet zien of wissen; dit is een eerlijke uitlegkaart, geen nep-scan met nulresultaat.")
                        }
                    }
                }
                if (neverCount > 0) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("🔒"); RiskBadge(Risk.NEVER, dark)
                                }
                                Text("$neverCount item(s) overgeslagen volgens de denylist. Ze zijn nooit selecteerbaar, ook niet via 'Selecteer alles'.")
                                if (neverSample != null) {
                                    Text("Voorbeeld: ${neverSample.name} — ${neverSample.reason}", style = MaterialTheme.typography.bodySmall)
                                }
                                OutlinedButton(onClick = { showNeverSheet = true }) { Text("Uitleg over de denylist") }
                            }
                        }
                    }
                }
            }
            if (showNeverSheet) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Waarom zijn deze NOOIT?", fontWeight = FontWeight.Bold)
                        Text("De denylist wint altijd: databases (*.db/*.sqlite*), sleutels (*.pem, *.key, id_rsa*, id_ed25519*, credentials), browserprivénamen (History, Cookies, Login Data, Web Data), alles in Android/data en Android/obb, bestanden jonger dan 7 dagen (behalve de expliciete junk-/thumbnailregels), nog lopende downloads) en alles buiten de toegestane roots.")
                        Text("Daarom kun je ze niet aanvinken, ook niet via 'Selecteer veilige' of 'selecteer alles'. De actielaag controleert dit nog een keer direct vóór het verplaatsen.")
                        OutlinedButton(onClick = { showNeverSheet = false }, modifier = Modifier.fillMaxWidth()) { Text("Sluiten") }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Detail per categorie

enum class SortMode { SIZE, OLDEST, NAME }

@Composable
fun DetailScreen(
    categoryLabel: String,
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
) {
    var sortMode by remember { mutableStateOf(SortMode.SIZE) }
    val sorted = remember(items, sortMode) {
        when (sortMode) {
            SortMode.SIZE -> items.sortedByDescending { it.sizeBytes }
            SortMode.OLDEST -> items.sortedBy { it.modifiedMs }
            SortMode.NAME -> items.sortedBy { it.name.lowercase() }
        }
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack) { Text("← Resultaten") }
            Column(Modifier.weight(1f)) {
                Text(categoryLabel, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${items.size} zichtbaar van $totalInCategory totaal", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (exampleMode) ExampleChip()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(SortMode.SIZE to "Grootte", SortMode.OLDEST to "Oudste", SortMode.NAME to "Naam").forEach { (m, lbl) ->
                FilterChip(selected = sortMode == m, onClick = { sortMode = m }, label = { Text(lbl) })
            }
        }
        if (risk == Risk.SAFE) {
            OutlinedButton(onClick = onSelectSafe, modifier = Modifier.fillMaxWidth()) { Text("Selecteer veilige") }
        }
        if (risk == Risk.NEVER) {
            HonestText("🔒 Deze items staan op de denylist en zijn nooit selecteerbaar — ook niet via 'Selecteer alles'. De denylist wint altijd.")
        }
        if (items.isEmpty()) {
            Text("Geen items in deze categorie.", style = MaterialTheme.typography.bodyLarge)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(sorted, key = { it.id }) { f ->
                val isNever = f.risk == Risk.NEVER
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(8.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isNever) {
                            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { Text("🔒", style = MaterialTheme.typography.titleLarge) }
                        } else {
                            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                Checkbox(
                                    checked = f.id in selectedIds,
                                    onCheckedChange = { onToggle(f, it) },
                                )
                            }
                        }
                        Text(typeIcon(f), style = MaterialTheme.typography.titleLarge)
                        Column(Modifier.weight(1f)) {
                            Text(f.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 2)
                            Text(f.displayPath, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            Text(
                                "${formatBytes(f.sizeBytes)} · ${formatAgeNl(f.modifiedMs, nowMs)} · ${formatDateNl(f.modifiedMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(f.reason, style = MaterialTheme.typography.bodySmall)
                            if (!f.trashableViaMediaStore && f.sourceType.name == "SAF") {
                                Text("Alleen rapportage in deze versie; ThorCleanUp verwijdert dit in deze versie niet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        RiskBadge(f.risk, dark = dark)
                    }
                }
            }
        }
    }
}
