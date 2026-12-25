package com.thorcleanup.app

import android.Manifest
import android.app.Activity
import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.thorcleanup.app.data.Prefs
import com.thorcleanup.app.data.ThemeMode
import com.thorcleanup.app.data.TrashLogEntry
import com.thorcleanup.app.data.fakeFindings
import com.thorcleanup.app.data.safDisplayName
import com.thorcleanup.app.scanner.Scanner
import com.thorcleanup.app.trash.TrashActions
import com.thorcleanup.app.trash.isDirectDelete
import com.thorcleanup.app.ui.CategorySummary
import com.thorcleanup.app.ui.ConfirmScreen
import com.thorcleanup.app.ui.DashboardScreen
import com.thorcleanup.app.ui.DetailScreen
import com.thorcleanup.app.ui.OnboardingScreen
import com.thorcleanup.app.ui.Outcome
import com.thorcleanup.app.ui.ResultsScreen
import com.thorcleanup.app.ui.ResultScreen
import com.thorcleanup.app.ui.SettingsScreen
import com.thorcleanup.app.ui.SortMode
import com.thorcleanup.app.ui.ThorTheme
import com.thorcleanup.app.ui.TrashScreen
import com.thorcleanup.app.ui.TrashUiEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { ONBOARDING, DASHBOARD, RESULTS, DETAIL, CONFIRM, RESULT, TRASH, SETTINGS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ThorApp(activity = this)
        }
    }
}

fun hasMediaPermission(ctx: Context): Boolean {
    val needed = if (Build.VERSION.SDK_INT >= 33) {
        listOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO,
        )
    } else {
        listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    return needed.any { ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED }
}

fun hasAllFiles(): Boolean = Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()

fun hasUsageAccess(ctx: Context): Boolean {
    val appOps = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = appOps.checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), ctx.packageName
    )
    return mode == AppOpsManager.MODE_ALLOWED
}

fun notifGranted(ctx: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/** Top caches van andere apps via StorageStatsManager (alleen met verleende toegang). */
fun otherAppCaches(ctx: Context): List<Pair<String, Long>> {
    if (!hasUsageAccess(ctx)) return emptyList()
    return runCatching {
        val stats = ctx.getSystemService(StorageStatsManager::class.java) ?: return emptyList()
        val volume = StorageManager.UUID_DEFAULT
        val pm = ctx.packageManager
        pm.getInstalledApplications(0)
            .filter { it.packageName != ctx.packageName }
            .mapNotNull { ai ->
                runCatching {
                    val st2 = stats.queryStatsForPackage(volume, ai.packageName, android.os.UserHandle.getUserHandleForUid(ai.uid))
                    ai.packageName to st2.cacheBytes
                }.getOrNull()
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(8)
    }.getOrDefault(emptyList())
}

@Composable
fun ThorApp(activity: ComponentActivity) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val trashActions = remember { TrashActions(ctx, prefs) }
    val scanner = remember { Scanner(ctx, prefs) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var themeMode by remember { mutableStateOf(prefs.themeMode) }
    var exampleMode by remember { mutableStateOf(prefs.exampleMode) }
    var screen by remember {
        mutableStateOf(if (prefs.onboardingDone) Screen.DASHBOARD else Screen.ONBOARDING)
    }
    var findings by remember { mutableStateOf<List<Finding>>(emptyList()) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var neverSkipped by remember { mutableStateOf(prefs.lastScanNeverSkipped) }
    var incomplete by remember { mutableStateOf(false) }
    var lastScanMs by remember { mutableStateOf(prefs.lastScanMs) }
    var lastScanScope by remember { mutableStateOf(prefs.lastScanScope) }
    var scanning by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableStateOf(0f) }
    var scanLabel by remember { mutableStateOf("") }
    var scanJob by remember { mutableStateOf<Job?>(null) }

    var mediaGranted by remember { mutableStateOf(hasMediaPermission(ctx)) }
    var allFilesGranted by remember { mutableStateOf(hasAllFiles()) }
    var usageGranted by remember { mutableStateOf(hasUsageAccess(ctx)) }
    var notifIsGranted by remember { mutableStateOf(notifGranted(ctx)) }
    var safTrees by remember { mutableStateOf(prefs.safTreeUris) }

    var resultsFilter by remember { mutableStateOf("ALLES") }
    var resultsSearch by remember { mutableStateOf("") }
    var detailCategory by remember { mutableStateOf("") }
    var outcome by remember { mutableStateOf(Outcome()) }
    var lastSelectedTotal by remember { mutableStateOf(0) }
    var trashVersion by remember { mutableStateOf(0) }
    var confirmPref by remember { mutableStateOf(prefs.confirmBeforeMove) }
    var notifPref by remember { mutableStateOf(prefs.notificationsEnabled) }
    var minAgePref by remember { mutableStateOf(prefs.minAgeDaysSetting) }
    var minSizePref by remember { mutableStateOf(prefs.minSizeMbSetting) }
    var excludedPref by remember { mutableStateOf(prefs.excludedNames.joinToString("\n")) }

    // Pending trash/restore actie (via systeem-PendingIntent).
    var pendingTrashFindings by remember { mutableStateOf<List<Finding>>(emptyList()) }
    var pendingDirectResults by remember { mutableStateOf<Pair<Int, List<Pair<Finding?, String>>>>(0 to emptyList()) }
    var pendingSkipped by remember { mutableStateOf<List<Pair<Finding, String>>>(emptyList()) }
    var pendingRestoreEntries by remember { mutableStateOf<List<TrashLogEntry>>(emptyList()) }

    // Vernieuw permissiestatus bij onResume (ook in Instellingen).
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mediaGranted = hasMediaPermission(ctx)
                allFilesGranted = hasAllFiles()
                usageGranted = hasUsageAccess(ctx)
                notifIsGranted = notifGranted(ctx)
                safTrees = prefs.safTreeUris
                trashVersion++
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val mediaPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { mediaGranted = hasMediaPermission(ctx) }

    val safLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                runCatching {
                    ctx.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
                val updated = prefs.safTreeUris + uri.toString()
                prefs.safTreeUris = updated
                safTrees = updated
            }
        }
    }

    fun pickSaf() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        safLauncher.launch(intent)
    }

    // Trash/restore via systeemconfirm. RESULT_OK = echt verplaatst/hersteld.
    val trashLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val ok = result.resultCode == Activity.RESULT_OK
        if (pendingRestoreEntries.isNotEmpty()) {
            val entries = pendingRestoreEntries
            pendingRestoreEntries = emptyList()
            outcome = if (ok) {
                prefs.removeTrashLog(entries.map { it.uri }.toSet())
                trashVersion++
                Outcome(restored = entries.size)
            } else {
                Outcome(cancelledByUser = true, skipped = entries.map { e -> Finding(e.uri, e.name, e.displayPath, e.sizeBytes, e.modifiedMs, "duplicates", Risk.REVIEW, "", false, null, SourceType.SAF) to "Herstellen geannuleerd in het systeemscherm." })
            }
            lastSelectedTotal = entries.size
            screen = Screen.RESULT
            return@rememberLauncherForActivityResult
        }
        val batch = pendingTrashFindings
        val (directOk, directFailed) = pendingDirectResults
        val skipped = pendingSkipped
        pendingTrashFindings = emptyList()
        pendingDirectResults = 0 to emptyList()
        pendingSkipped = emptyList()
        outcome = if (ok && batch.isNotEmpty()) {
            val batchId = "batch-" + System.currentTimeMillis().toString()
            trashActions.logBatch(batch, batchId, System.currentTimeMillis())
            trashVersion++
            // Verplaatsde items uit de resultaten halen.
            val movedIds = batch.map { it.id }.toSet()
            findings = findings.filter { it.id !in movedIds }
            selectedIds = selectedIds - movedIds
            Outcome(
                movedToTrash = batch.size, directDeleted = directOk,
                failed = directFailed, skipped = skipped,
            )
        } else {
            Outcome(
                movedToTrash = 0, directDeleted = directOk,
                failed = directFailed,
                skipped = skipped + batch.map { f -> f to "Niet verplaatst: systeemscherm geannuleerd of niet bevestigd." },
                cancelledByUser = !ok,
            )
        }
        screen = Screen.RESULT
    }

    fun launchTrashSender(sender: IntentSender) {
        runCatching {
            trashLauncher.launch(IntentSenderRequestCompat(sender))
        }
    }

    fun doScan() {
        if (exampleMode) {
            // Gesimuleerde scan met nepdata; nooit echte acties.
            scanJob?.cancel()
            scanning = true; scanProgress = 0f; scanLabel = "Voorbeeldscan…"
            scanJob = scope.launch {
                val steps = listOf(0.15f to "Voorbeeld: mediabibliotheek doorzoeken…", 0.45f to "Voorbeeld: duplicaten tellen (nep)…", 0.75f to "Voorbeeld: zelfgekozen mappen (nep)…", 1f to "Klaar.")
                for ((p, label) in steps) {
                    delay(300); scanProgress = p; scanLabel = label
                }
                val now = System.currentTimeMillis()
                findings = fakeFindings(now)
                neverSkipped = findings.count { it.risk == Risk.NEVER }
                incomplete = false
                lastScanMs = now
                lastScanScope = "Voorbeeldweergave (nepgegevens)"
                // Verse scan selecteert alleen VEILIG-categorieën vooraf.
                selectedIds = findings.filter { it.risk == Risk.SAFE }.map { it.id }.toSet()
                scanning = false
            }
            return
        }
        scanJob?.cancel()
        scanning = true; scanProgress = 0f; scanLabel = "Starten…"
        val granted = hasMediaPermission(ctx)
        scanJob = scope.launch {
            try {
                val res = scanner.scan(granted) { p, label ->
                    scanProgress = p; scanLabel = label
                }
                findings = res.findings
                neverSkipped = res.neverSkipped
                incomplete = res.incomplete
                lastScanMs = System.currentTimeMillis()
                lastScanScope = res.scopeText
                prefs.lastScanMs = lastScanMs
                prefs.lastScanScope = lastScanScope
                prefs.lastScanNeverSkipped = neverSkipped
                selectedIds = findings.filter { it.risk == Risk.SAFE }.map { it.id }.toSet()
            } catch (e: kotlinx.coroutines.CancellationException) {
                scanLabel = "Scan gestopt."
            } catch (e: Exception) {
                scanLabel = "Scanfout: ${e.message}"
                incomplete = true
            } finally {
                scanning = false
            }
        }
    }

    fun executeConfirm(valid: List<Finding>, skipped: List<Pair<Finding, String>>) {
        if (exampleMode) {
            lastSelectedTotal = valid.size + skipped.size
            outcome = Outcome(exampleBlocked = true)
            screen = Screen.RESULT
            return
        }
        // Actielaag: NOOIT nooit — dubbele check in TrashActions.revalidate zat al in ConfirmScreen,
        // hier nogmaals bewaken.
        val safeValid = valid.filter { it.risk != Risk.NEVER }
        val extraSkipped = valid.filter { it.risk == Risk.NEVER }.map { it to "NOOIT-item (denylist) — nooit selecteerbaar." }
        val allSkipped = skipped + extraSkipped
        lastSelectedTotal = safeValid.size + allSkipped.size

        val direct = safeValid.filter { isDirectDelete(it) }
        val trashable = safeValid.filter { it.trashableViaMediaStore }
        val reportOnly = safeValid.filter { !isDirectDelete(it) && !it.trashableViaMediaStore }

        var directOk = 0
        val directFailed = mutableListOf<Pair<Finding?, String>>()
        direct.forEach { f ->
            if (trashActions.directDelete(f)) directOk++ else directFailed += f to "Direct verwijderen mislukt (bestand niet bereikbaar of al weg)."
        }
        val directIds = direct.map { it.id }.toSet()
        val allSkippedOut: List<Pair<Finding?, String>> =
            allSkipped.map { it.first to it.second } +
                reportOnly.map { it to "ThorCleanUp verwijdert die in deze versie niet (alleen rapportage)." }

        if (trashable.isEmpty()) {
            val movedIds = directIds
            findings = findings.filter { it.id !in movedIds }
            selectedIds = selectedIds - movedIds
            outcome = Outcome(directDeleted = directOk, failed = directFailed, skipped = allSkippedOut)
            screen = Screen.RESULT
            return
        }
        val uris = trashable.mapNotNull { runCatching { Uri.parse(it.id) }.getOrNull() }
        val sender = trashActions.createTrashSender(uris, trash = true)
        if (sender == null) {
            outcome = Outcome(
                directDeleted = directOk, failed = directFailed,
                skipped = allSkippedOut + trashable.map { it to "MediaStore-prullenbak niet beschikbaar." },
            )
            screen = Screen.RESULT
            return
        }
        pendingTrashFindings = trashable
        pendingDirectResults = directOk to directFailed
        pendingSkipped = allSkippedOut.map { (f, why) -> (f ?: return@map null) to why }.filterNotNull()
        // Direct-verwijderde items nu al uit de lijst halen (eigen domein).
        findings = findings.filter { it.id !in directIds }
        selectedIds = selectedIds - directIds
        launchTrashSender(sender)
    }

    fun restoreEntries(entries: List<TrashLogEntry>) {
        if (exampleMode || entries.isEmpty()) {
            lastSelectedTotal = entries.size
            outcome = Outcome(exampleBlocked = exampleMode, skipped = entries.map { e ->
                Finding(e.uri, e.name, e.displayPath, e.sizeBytes, e.modifiedMs, "duplicates", Risk.REVIEW, "", false, null, SourceType.SAF) to "Herstellen niet uitgevoerd (voorbeeldmodus of lege selectie)."
            })
            screen = Screen.RESULT
            return
        }
        val uris = entries.mapNotNull { runCatching { Uri.parse(it.uri) }.getOrNull() }
        val sender = trashActions.createTrashSender(uris, trash = false)
        if (sender == null) {
            lastSelectedTotal = entries.size
            outcome = Outcome(skipped = entries.map { e ->
                Finding(e.uri, e.name, e.displayPath, e.sizeBytes, e.modifiedMs, "duplicates", Risk.REVIEW, "", false, null, SourceType.SAF) to "Herstellen via systeemprullenbak niet beschikbaar."
            })
            screen = Screen.RESULT
            return
        }
        pendingRestoreEntries = entries
        launchTrashSender(sender)
    }

    // Storage (StatFs)
    val (freeBytes, totalBytes) = remember {
        runCatching {
            val stat = StatFs(Environment.getDataDirectory().absolutePath)
            stat.availableBytes to stat.totalBytes
        }.getOrDefault(0L to 0L)
    }

    val dark = com.thorcleanup.app.ui.isDark(themeMode)

    ThorTheme(themeMode) {
        Surface(Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
            when (screen) {
                Screen.ONBOARDING -> OnboardingScreen(
                    hasMediaPermission = mediaGranted,
                    safTreeCount = safTrees.size,
                    hasAllFiles = allFilesGranted,
                    onRequestMedia = {
                        val perms = if (Build.VERSION.SDK_INT >= 33) {
                            arrayOf(
                                Manifest.permission.READ_MEDIA_IMAGES,
                                Manifest.permission.READ_MEDIA_VIDEO,
                                Manifest.permission.READ_MEDIA_AUDIO,
                            )
                        } else {
                            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                        mediaPermLauncher.launch(perms)
                    },
                    onPickSaf = { pickSaf() },
                    onOpenAllFilesSettings = {
                        activity.startActivity(
                            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + ctx.packageName))
                        )
                    },
                    onExampleMode = {
                        exampleMode = true; prefs.exampleMode = true
                        findings = fakeFindings(System.currentTimeMillis())
                        neverSkipped = findings.count { it.risk == Risk.NEVER }
                        selectedIds = findings.filter { it.risk == Risk.SAFE }.map { it.id }.toSet()
                        if (lastScanMs == 0L) lastScanMs = System.currentTimeMillis()
                        lastScanScope = "Voorbeeldweergave (nepgegevens)"
                        incomplete = false
                        screen = Screen.DASHBOARD
                    },
                    onDone = {
                        prefs.onboardingDone = true
                        exampleMode = false; prefs.exampleMode = false
                        screen = Screen.DASHBOARD
                    },
                )

                Screen.DASHBOARD -> DashboardScreen(
                    freeBytes = freeBytes, totalBytes = totalBytes,
                    lastScanMs = lastScanMs, lastScanScope = lastScanScope,
                    countSafe = findings.count { it.risk == Risk.SAFE },
                    countReview = findings.count { it.risk == Risk.REVIEW },
                    neverSkipped = neverSkipped,
                    scanning = scanning, progress = scanProgress, progressLabel = scanLabel,
                    limitedAccess = !mediaGranted,
                    incompleteBanner = incomplete,
                    exampleMode = exampleMode, dark = dark,
                    onScan = { doScan() },
                    onStop = { scanJob?.cancel(); scanning = false; scanLabel = "Gestopt." },
                    onResults = { screen = Screen.RESULTS },
                    onTrash = { screen = Screen.TRASH },
                    onSettings = { screen = Screen.SETTINGS },
                )

                Screen.RESULTS -> {
                    val summaries = buildSummaries(findings, neverSkipped)
                    val neverSample = findings.firstOrNull { it.risk == Risk.NEVER }
                    ResultsScreen(
                        summaries = summaries,
                        neverCount = neverSkipped,
                        neverSample = neverSample,
                        filter = resultsFilter, onFilterChange = { resultsFilter = it },
                        search = resultsSearch, onSearchChange = { resultsSearch = it },
                        onCategory = { detailCategory = it; screen = Screen.DETAIL },
                        selectedCount = selectedIds.size,
                        onViewSelection = { screen = Screen.CONFIRM },
                        incomplete = incomplete,
                        thumbnailsHint = if (!allFilesGranted) "Thumbnails: alleen met Alle bestanden-toegang zie je DCIM/.thumbnails en Pictures/.thumbnails. Zonder die toegang toont die categorie 0." else null,
                        exampleMode = exampleMode, dark = dark,
                        hasUsageAccess = usageGranted,
                        otherAppCaches = remember(usageGranted, trashVersion) { otherAppCaches(ctx) },
                        onOpenUsageAccessSettings = {
                            activity.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        },
                        onOpenAppDetails = { pkg ->
                            activity.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
                            )
                        },
                        onBack = { screen = Screen.DASHBOARD },
                    )
                }

                Screen.DETAIL -> {
                    val itemsAll = findings.filter { it.categoryId == detailCategory }
                    val q = resultsSearch.trim()
                    val items = if (q.isBlank()) itemsAll else itemsAll.filter {
                        it.name.contains(q, true) || it.displayPath.contains(q, true)
                    }
                    val risk = itemsAll.firstOrNull()?.risk ?: Risk.REVIEW
                    DetailScreen(
                        categoryLabel = Categories.label(detailCategory),
                        items = items,
                        totalInCategory = itemsAll.size,
                        selectedIds = selectedIds,
                        onToggle = { f, checked ->
                            // NOOIT nooit selecteerbaar — ook niet via deze laag.
                            if (f.risk != Risk.NEVER) {
                                selectedIds = if (checked) selectedIds + f.id else selectedIds - f.id
                            }
                        },
                        onSelectSafe = {
                            // Alleen VEILIG uit deze categorie; NOOIT nooit.
                            val safeHere = itemsAll.filter { it.risk == Risk.SAFE }.map { it.id }
                            selectedIds = selectedIds + safeHere
                        },
                        onBack = { screen = Screen.RESULTS },
                        exampleMode = exampleMode,
                        nowMs = System.currentTimeMillis(),
                        risk = risk,
                        dark = dark,
                    )
                }

                Screen.CONFIRM -> {
                    val selected = findings.filter { it.id in selectedIds && it.risk != Risk.NEVER }
                    ConfirmScreen(
                        selected = selected,
                        neverSkipped = neverSkipped,
                        exampleMode = exampleMode, dark = dark,
                        revalidate = { list -> trashActions.revalidate(list, System.currentTimeMillis()) },
                        onCancel = { screen = Screen.RESULTS },
                        onConfirm = { valid, skipped -> executeConfirm(valid, skipped) },
                    )
                }

                Screen.RESULT -> ResultScreen(
                    selectedTotal = lastSelectedTotal,
                    outcome = outcome,
                    onViewTrash = { screen = Screen.TRASH },
                    onRestoreLastBatch = {
                        val log = prefs.trashLog()
                        val lastBatch = log.maxByOrNull { it.trashedAtMs }?.let { last ->
                            log.filter { it.batchId == last.batchId && trashActions.uriExists(it.uri) }
                        } ?: emptyList()
                        if (lastBatch.isEmpty()) {
                            lastSelectedTotal = 0
                            outcome = Outcome(skipped = listOf(null to "Geen herstelbare items in de laatste batch gevonden."))
                        } else {
                            restoreEntries(lastBatch)
                        }
                    },
                    onBackToOverview = { screen = Screen.DASHBOARD },
                )

                Screen.TRASH -> {
                    val entries = remember(trashVersion, screen) {
                        prefs.trashLog().map { e ->
                            TrashUiEntry(e, exists = if (exampleMode) false else trashActions.uriExists(e.uri))
                        }.reversed()
                    }
                    TrashScreen(
                        entries = entries,
                        exampleMode = exampleMode,
                        onRestore = { restoreEntries(listOf(it.entry)) },
                        onRestoreLastBatch = {
                            val log = prefs.trashLog()
                            val lastBatch = log.maxByOrNull { it.trashedAtMs }?.let { last ->
                                log.filter { it.batchId == last.batchId && trashActions.uriExists(it.uri) }
                            } ?: emptyList()
                            if (lastBatch.isNotEmpty()) restoreEntries(lastBatch)
                        },
                        onBack = { screen = Screen.DASHBOARD },
                    )
                }

                Screen.SETTINGS -> SettingsScreen(
                    themeLabel = themeMode.name,
                    onThemeChange = { label ->
                        runCatching { ThemeMode.valueOf(label) }.getOrNull()?.let {
                            themeMode = it; prefs.themeMode = it
                        }
                    },
                    confirmBeforeMove = confirmPref,
                    onConfirmBeforeMoveChange = { prefs.confirmBeforeMove = it; confirmPref = it },
                    notificationsOn = notifPref,
                    onNotificationsChange = { v ->
                        prefs.notificationsEnabled = v; notifPref = v
                        if (v && Build.VERSION.SDK_INT >= 33 && !notifGranted(ctx)) {
                            mediaPermLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                        }
                        trashVersion++
                    },
                    minAgeDays = minAgePref,
                    onMinAgeChange = { prefs.minAgeDaysSetting = it; minAgePref = it },
                    minSizeMb = minSizePref,
                    onMinSizeChange = { prefs.minSizeMbSetting = it; minSizePref = it },
                    hasMediaPermission = mediaGranted, hasAllFiles = allFilesGranted,
                    hasUsageAccess = usageGranted, notifGranted = notifIsGranted,
                    safTreeLabels = safTrees.map { it to safDisplayName(it) },
                    onPickSaf = { pickSaf() },
                    onRevokeSaf = { uriStr ->
                        runCatching {
                            ctx.contentResolver.releasePersistableUriPermission(
                                Uri.parse(uriStr),
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                        }
                        val updated = prefs.safTreeUris - uriStr
                        prefs.safTreeUris = updated
                        safTrees = updated
                    },
                    onOpenMediaSettings = {
                        activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))
                    },
                    onOpenAllFilesSettings = {
                        activity.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + ctx.packageName)))
                    },
                    onOpenUsageAccessSettings = {
                        activity.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    },
                    onOpenNotificationSettings = {
                        activity.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                    },
                    onBack = { screen = Screen.DASHBOARD },
                    onResetOnboarding = {
                        prefs.onboardingDone = false
                        screen = Screen.ONBOARDING
                    },
                    excludedNamesText = excludedPref,
                    onExcludedSave = { text ->
                        val set = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                        prefs.excludedNames = set
                        excludedPref = text
                    },
                    logText = prefs.logText(),
                )
            }
        }
    }
}

private fun buildSummaries(findings: List<Finding>, neverCount: Int): List<CategorySummary> {
    val out = mutableListOf<CategorySummary>()
    for ((id, label) in Categories.ALL) {
        val items = findings.filter { it.categoryId == id && it.risk != Risk.NEVER }
        val risk = items.firstOrNull()?.risk ?: defaultRisk(id)
        out += CategorySummary(
            categoryId = id, label = label,
            count = items.size,
            totalBytes = items.sumOf { it.sizeBytes },
            oldestMs = items.minOfOrNull { it.modifiedMs } ?: 0L,
            risk = risk,
        )
    }
    // NOOIT is een eigen pseudo-categorie op basis van de denylist-teller.
    val neverItems = findings.filter { it.risk == Risk.NEVER }
    out += CategorySummary(
        categoryId = "__never__", label = "Nooit (denylist)",
        count = neverCount,
        totalBytes = neverItems.sumOf { it.sizeBytes },
        oldestMs = neverItems.minOfOrNull { it.modifiedMs } ?: 0L,
        risk = Risk.NEVER,
    )
    return out
}

private fun defaultRisk(categoryId: String): Risk = when (categoryId) {
    Categories.OWN_CACHE, Categories.THUMBNAILS, Categories.JUNK_CROSS_OS, Categories.ROTATED_LOGS -> Risk.SAFE
    else -> Risk.REVIEW
}

/** Kleine compat-wrapper: StartActivityForResult-contract neemt IntentSenderRequest. */
private fun IntentSenderRequestCompat(sender: IntentSender): androidx.activity.result.IntentSenderRequest =
    androidx.activity.result.IntentSenderRequest.Builder(sender).build()
