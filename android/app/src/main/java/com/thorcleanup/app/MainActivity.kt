package com.thorcleanup.app

import android.Manifest
import android.os.SystemClock
import android.view.KeyEvent as AndroidKeyEvent
import android.view.MotionEvent
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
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
import android.app.LocaleManager
import android.content.res.Configuration
import android.os.LocaleList
import android.os.storage.StorageManager
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.thorcleanup.app.data.AppLanguage
import com.thorcleanup.app.data.Prefs
import com.thorcleanup.app.data.ThemeMode
import com.thorcleanup.app.data.TrashLogEntry
import com.thorcleanup.app.data.fakeFindings
import com.thorcleanup.app.data.safDisplayName
import com.thorcleanup.app.scanner.Scanner
import com.thorcleanup.app.trash.TrashActions
import com.thorcleanup.app.trash.isDirectDelete
import com.thorcleanup.app.ui.DetailPane
import com.thorcleanup.app.ui.gamepadActie
import com.thorcleanup.app.ui.GamepadActie
import com.thorcleanup.app.ui.SchermContext
import com.thorcleanup.app.ui.tweePanelen
import com.thorcleanup.app.ui.touchExplorationEnabled
import com.thorcleanup.app.ui.thorFocusRing
import com.thorcleanup.app.ui.rememberReduceMotion
import com.thorcleanup.app.ui.KEY_BUTTON_X
import com.thorcleanup.app.ui.KEY_BUTTON_Y
import com.thorcleanup.app.ui.KEY_BUTTON_A
import com.thorcleanup.app.ui.KEY_BUTTON_B
import com.thorcleanup.app.ui.KEY_BUTTON_L1
import com.thorcleanup.app.ui.KEY_BUTTON_R1
import androidx.compose.foundation.layout.safeDrawingPadding
import com.thorcleanup.app.ui.ThorSpacing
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
import com.thorcleanup.app.ui.MoreScreen
import com.thorcleanup.app.ui.StorageAnalysisScreen
import com.thorcleanup.app.schedule.ScheduledCleanup
import com.thorcleanup.app.ui.TrashUiEntry
import com.thorcleanup.app.update.UpdateService
import com.thorcleanup.app.update.UpdateStatus
import com.thorcleanup.app.update.isNewerVersion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { ONBOARDING, DASHBOARD, RESULTS, DETAIL, CONFIRM, RESULT, TRASH, SETTINGS }
enum class Tab { OVERZICHT, RESULTATEN, OPSLAG, MEER }

class MainActivity : ComponentActivity() {
    var pendingNav by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        val langTag = newBase.getSharedPreferences("thorcleanup", Context.MODE_PRIVATE).getString("app_language", "") ?: ""
        val wrapped = if (langTag.isNotBlank() && Build.VERSION.SDK_INT < 33) {
            val locale = java.util.Locale.forLanguageTag(langTag)
            val config = Configuration(newBase.resources.configuration)
            config.setLocale(locale)
            newBase.createConfigurationContext(config)
        } else newBase
        super.attachBaseContext(wrapped)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingNav = intentNav(intent)
        setContent {
            ThorApp(activity = this, pendingNav = pendingNav, onConsumeNav = { pendingNav = null })
        }
    }

    // Stick -> D-pad-esque KeyEvents (alleen als TalkBack/touch-exploration UIT staat).
    private var lastStickMs = 0L
    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.source and android.view.InputDevice.SOURCE_JOYSTICK != android.view.InputDevice.SOURCE_JOYSTICK &&
            event.source and android.view.InputDevice.SOURCE_GAMEPAD != android.view.InputDevice.SOURCE_GAMEPAD) {
            return super.onGenericMotionEvent(event)
        }
        val am = getSystemService(android.content.Context.ACCESSIBILITY_SERVICE) as? android.view.accessibility.AccessibilityManager
        if (am?.isTouchExplorationEnabled == true) return super.onGenericMotionEvent(event)
        val now = System.currentTimeMillis()
        if (now - lastStickMs < 180L) return super.onGenericMotionEvent(event)
        val lx = event.getAxisValue(MotionEvent.AXIS_X); val ly = event.getAxisValue(MotionEvent.AXIS_Y)
        val dirL = com.thorcleanup.app.ui.stickRichting(lx, ly)
        val rz = event.getAxisValue(MotionEvent.AXIS_RZ)
        val dirR = if (kotlin.math.abs(rz) >= 0.55f) (if (rz > 0) com.thorcleanup.app.ui.Richting.DOWN else com.thorcleanup.app.ui.Richting.UP) else null
        val dir = dirL ?: dirR ?: return super.onGenericMotionEvent(event)
        lastStickMs = now
        val code = when (dir) {
            com.thorcleanup.app.ui.Richting.UP -> AndroidKeyEvent.KEYCODE_DPAD_UP
            com.thorcleanup.app.ui.Richting.DOWN -> AndroidKeyEvent.KEYCODE_DPAD_DOWN
            com.thorcleanup.app.ui.Richting.LEFT -> AndroidKeyEvent.KEYCODE_DPAD_LEFT
            com.thorcleanup.app.ui.Richting.RIGHT -> AndroidKeyEvent.KEYCODE_DPAD_RIGHT
        }
        val t0 = SystemClock.uptimeMillis()
        // Dispatch als KeyEvents naar de gefocuste view (decor kiest gefocust kind door).
        window.decorView.dispatchKeyEvent(AndroidKeyEvent(t0, t0, AndroidKeyEvent.ACTION_DOWN, code, 0))
        window.decorView.dispatchKeyEvent(AndroidKeyEvent(t0, t0, AndroidKeyEvent.ACTION_UP, code, 0))
        return true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingNav = intentNav(intent)
    }

    private fun intentNav(i: Intent?): String? {
        if (i == null) return null
        return when (i.getStringExtra("shortcut")) {
            "scan" -> "scan"
            "trash" -> "trash"
            "analyzer" -> "analyzer"
            else -> if (i.getBooleanExtra("open_results", false)) "results" else null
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

/** Robust chain: app-specific page -> global page -> app details. Never crashes. */
fun openAllFilesSettings(activity: Activity) {
    val pkg = activity.packageName
    val attempts = listOf(
        Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$pkg")),
        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")),
    )
    for (intent in attempts) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { activity.startActivity(intent); return } catch (e: Exception) { /* next fallback */ }
    }
}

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
fun ThorApp(activity: ComponentActivity, pendingNav: String? = null, onConsumeNav: () -> Unit = {}) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val trashActions = remember { TrashActions(ctx, prefs) }
    val scanner = remember { Scanner(ctx, prefs) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    var themeMode by remember { mutableStateOf(prefs.themeMode) }
    var exampleMode by remember { mutableStateOf(prefs.exampleMode) }
    var onboarding by remember { mutableStateOf(!prefs.onboardingDone) }
    // Display-wissel: tab/sub/selectie overleven config-wissel binnen proces (rememberSaveable).
    var tab by rememberSaveable { mutableStateOf(Tab.OVERZICHT) }
    var sub by rememberSaveable { mutableStateOf<Screen?>(null) }
    var findings by remember { mutableStateOf<List<Finding>>(emptyList()) }
    var selectedIds by rememberSaveable(
        stateSaver = listSaver<Set<String>, String>(save = { it.toList() }, restore = { it.toSet() })
    ) { mutableStateOf<Set<String>>(emptySet()) }
    var neverSkipped by remember { mutableStateOf(prefs.lastScanNeverSkipped) }
    var incomplete by remember { mutableStateOf(false) }
    var lastScanMs by remember { mutableStateOf(prefs.lastScanMs) }
    var lastScanScopes by remember { mutableStateOf(prefs.lastScanScopeKinds) }
    var lastScanSafCount by remember { mutableStateOf(prefs.lastScanSafCount) }
    var appLanguage by remember { mutableStateOf(prefs.appLanguage) }
    var scanning by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableStateOf(0f) }
    var scanLabelRes by remember { mutableStateOf(0) }
    var scanLabelArg by remember { mutableStateOf<String?>(null) }
    var scanJob by remember { mutableStateOf<Job?>(null) }

    var mediaGranted by remember { mutableStateOf(hasMediaPermission(ctx)) }
    var allFilesGranted by remember { mutableStateOf(hasAllFiles()) }
    var usageGranted by remember { mutableStateOf(hasUsageAccess(ctx)) }
    var notifIsGranted by remember { mutableStateOf(notifGranted(ctx)) }
    var safTrees by remember { mutableStateOf(prefs.safTreeUris) }

    var resultsFilter by rememberSaveable { mutableStateOf("ALLES") }
    var resultsSearch by rememberSaveable { mutableStateOf("") }
    var resultsSort by rememberSaveable { mutableStateOf("DEFAULT") }
    var previewCategory by rememberSaveable { mutableStateOf("") }
    var detailCategory by rememberSaveable { mutableStateOf("") }
    var textFieldFocused by remember { mutableStateOf(false) }
    var detailPaneFocused by remember { mutableStateOf(false) }
    var analyzerPrimary by remember { mutableStateOf<() -> Unit>({}) }
    var analyzerSecondary by remember { mutableStateOf<() -> Unit>({}) }
    val categoryFocusers = remember { mutableMapOf<String, FocusRequester>() }
    val detailFirstFocus = remember { FocusRequester() }
    var outcome by remember { mutableStateOf(Outcome()) }
    var lastSelectedTotal by remember { mutableStateOf(0) }
    var trashVersion by remember { mutableStateOf(0) }
    var perceptualPref by remember { mutableStateOf(prefs.perceptualEnabled) }
    var scheduledPref by remember { mutableStateOf(prefs.scheduledEnabled) }
    var scheduledWeekdayPref by remember { mutableStateOf(prefs.scheduledWeekday) }
    var confirmPref by remember { mutableStateOf(prefs.confirmBeforeMove) }
    var notifPref by remember { mutableStateOf(prefs.notificationsEnabled) }
    var minAgePref by remember { mutableStateOf(prefs.minAgeDaysSetting) }
    var minSizePref by remember { mutableStateOf(prefs.minSizeMbSetting) }
    var excludedPref by remember { mutableStateOf(prefs.excludedNames.joinToString("\n")) }

    // Pending trash/restore actie (via systeem-PendingIntent).
    var pendingTrashFindings by remember { mutableStateOf<List<Finding>>(emptyList()) }
    var pendingDirectResults by remember { mutableStateOf<Pair<Int, List<Pair<Finding?, LocalizedReason>>>>(0 to emptyList()) }
    var pendingSkipped by remember { mutableStateOf<List<Pair<Finding, LocalizedReason>>>(emptyList()) }
    var pendingRestoreEntries by remember { mutableStateOf<List<TrashLogEntry>>(emptyList()) }
    var pendingDirectBytes by remember { mutableStateOf(0L) }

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
                Outcome(restored = entries.size, movedBytes = entries.sumOf { it.sizeBytes })
            } else {
                Outcome(cancelledByUser = true, skipped = entries.map { e -> Finding(e.uri, e.name, e.displayPath, e.sizeBytes, e.modifiedMs, "duplicates", Risk.REVIEW, R.string.reason_duplicate, emptyList(), 0, false, null, SourceType.SAF) to LocalizedReason(R.string.outcome_restore_cancelled_system) })
            }
            lastSelectedTotal = entries.size
            sub = Screen.RESULT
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
                movedBytes = batch.sumOf { it.sizeBytes } + pendingDirectBytes,
            )
        } else {
            Outcome(
                movedToTrash = 0, directDeleted = directOk,
                failed = directFailed,
                skipped = skipped + batch.map { f -> f to LocalizedReason(R.string.outcome_not_moved_system) },
                cancelledByUser = !ok,
            )
        }
        sub = Screen.RESULT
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
            scanning = true; scanProgress = 0f; scanLabelRes = R.string.scan_example_start; scanLabelArg = null
            scanJob = scope.launch {
                val steps = listOf(0.15f to R.string.scan_example_media, 0.45f to R.string.scan_example_duplicates, 0.75f to R.string.scan_example_saf, 1f to R.string.scan_done)
                for ((p, labelRes) in steps) {
                    delay(300); scanProgress = p; scanLabelRes = labelRes; scanLabelArg = null
                }
                val now = System.currentTimeMillis()
                findings = fakeFindings(now)
                neverSkipped = findings.count { it.risk == Risk.NEVER }
                incomplete = false
                lastScanMs = now
                lastScanScopes = listOf(ScopeKind.EXAMPLE_PREVIEW); lastScanSafCount = 0
                // Verse scan selecteert alleen VEILIG-categorieën vooraf.
                selectedIds = findings.filter { it.risk == Risk.SAFE }.map { it.id }.toSet()
                scanning = false
                // Haptiek-moment 1/3: scan klaar (Confirm; LongPress-fallback indien Confirm niet compileert).
                runCatching { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress) }
            }
            return
        }
        scanJob?.cancel()
        scanning = true; scanProgress = 0f; scanLabelRes = R.string.scan_starting; scanLabelArg = null
        val granted = hasMediaPermission(ctx)
        scanJob = scope.launch {
            try {
                val res = scanner.scan(granted) { p, labelRes ->
                    scanProgress = p; scanLabelRes = labelRes; scanLabelArg = null
                }
                findings = res.findings
                neverSkipped = res.neverSkipped
                incomplete = res.incomplete
                lastScanMs = System.currentTimeMillis()
                lastScanScopes = res.scopes; lastScanSafCount = res.safCount
                prefs.lastScanMs = lastScanMs
                prefs.lastScanScopeKinds = res.scopes
                prefs.lastScanSafCount = res.safCount
                prefs.lastScanNeverSkipped = neverSkipped
                selectedIds = findings.filter { it.risk == Risk.SAFE }.map { it.id }.toSet()
                runCatching { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                scanLabelRes = R.string.scan_stopped; scanLabelArg = null
            } catch (e: Exception) {
                scanLabelRes = R.string.scan_error; scanLabelArg = e.message ?: ""
                incomplete = true
            } finally {
                scanning = false
            }
        }
    }

    fun executeConfirm(valid: List<Finding>, skipped: List<Pair<Finding, LocalizedReason>>) {
        if (exampleMode) {
            lastSelectedTotal = valid.size + skipped.size
            outcome = Outcome(exampleBlocked = true)
            sub = Screen.RESULT
            return
        }
        // Actielaag: NOOIT nooit — dubbele check in TrashActions.revalidate zat al in ConfirmScreen,
        // hier nogmaals bewaken.
        // Haptiek-moment: verplaats-knop (Confirm vóór systeemscherm; in UI-laag ook via LocalHapticFeedback elders).
        val safeValid = valid.filter { it.risk != Risk.NEVER }
        val extraSkipped = valid.filter { it.risk == Risk.NEVER }.map { it to LocalizedReason(R.string.skip_never_denylist) }
        val allSkipped = skipped + extraSkipped
        lastSelectedTotal = safeValid.size + allSkipped.size

        val direct = safeValid.filter { isDirectDelete(it) }
        val trashable = safeValid.filter { it.trashableViaMediaStore }
        val reportOnly = safeValid.filter { !isDirectDelete(it) && !it.trashableViaMediaStore }

        var directOk = 0
        val directFailed = mutableListOf<Pair<Finding?, LocalizedReason>>()
        direct.forEach { f ->
            if (trashActions.directDelete(f)) directOk++ else directFailed += f to LocalizedReason(R.string.outcome_direct_failed)
        }
        val directIds = direct.map { it.id }.toSet()
        val allSkippedOut: List<Pair<Finding?, LocalizedReason>> =
            allSkipped.map { it.first to it.second } +
                reportOnly.map { it to LocalizedReason(R.string.outcome_report_only) }

        if (trashable.isEmpty()) {
            val movedIds = directIds
            findings = findings.filter { it.id !in movedIds }
            selectedIds = selectedIds - movedIds
            outcome = Outcome(directDeleted = directOk, failed = directFailed, skipped = allSkippedOut, movedBytes = direct.sumOf { it.sizeBytes })
            sub = Screen.RESULT
            return
        }
        val uris = trashable.mapNotNull { runCatching { Uri.parse(it.id) }.getOrNull() }
        val sender = trashActions.createTrashSender(uris, trash = true)
        if (sender == null) {
            outcome = Outcome(
                directDeleted = directOk, failed = directFailed,
                skipped = allSkippedOut + trashable.map { it to LocalizedReason(R.string.outcome_trash_unavailable) },
                movedBytes = direct.sumOf { it.sizeBytes },
            )
            sub = Screen.RESULT
            return
        }
        pendingDirectBytes = direct.sumOf { it.sizeBytes }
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
                Finding(e.uri, e.name, e.displayPath, e.sizeBytes, e.modifiedMs, "duplicates", Risk.REVIEW, R.string.reason_duplicate, emptyList(), 0, false, null, SourceType.SAF) to LocalizedReason(R.string.outcome_restore_not_done)
            })
            sub = Screen.RESULT
            return
        }
        val uris = entries.mapNotNull { runCatching { Uri.parse(it.uri) }.getOrNull() }
        val sender = trashActions.createTrashSender(uris, trash = false)
        if (sender == null) {
            lastSelectedTotal = entries.size
            outcome = Outcome(skipped = entries.map { e ->
                Finding(e.uri, e.name, e.displayPath, e.sizeBytes, e.modifiedMs, "duplicates", Risk.REVIEW, R.string.reason_duplicate, emptyList(), 0, false, null, SourceType.SAF) to LocalizedReason(R.string.outcome_restore_unavailable)
            })
            sub = Screen.RESULT
            return
        }
        pendingRestoreEntries = entries
        launchTrashSender(sender)
    }

    fun restoreLastBatch(): Boolean {
        val log = prefs.trashLog()
        val lastBatch = log.maxByOrNull { it.trashedAtMs }?.let { last ->
            log.filter { it.batchId == last.batchId && trashActions.uriExists(it.uri) }
        } ?: emptyList()
        if (lastBatch.isEmpty()) return false
        restoreEntries(lastBatch)
        return true
    }

    /** Eén back-logica voor BackHandler én gamepad-B (geen duplicatie). */
    fun doBack() {
        when {
            sub == Screen.DETAIL || sub == Screen.CONFIRM -> { sub = null; tab = Tab.RESULTATEN }
            sub == Screen.RESULT -> { sub = null; tab = Tab.OVERZICHT }
            sub == Screen.TRASH || sub == Screen.SETTINGS -> { sub = null; tab = Tab.MEER }
            sub != null -> sub = null
            else -> tab = Tab.OVERZICHT
        }
    }

    fun currentContext(): SchermContext = when {
        onboarding -> SchermContext.ONBOARDING
        sub == Screen.DETAIL -> SchermContext.DETAIL
        sub == Screen.CONFIRM -> SchermContext.CONFIRM
        sub == Screen.RESULT -> SchermContext.RESULT
        sub == Screen.TRASH -> SchermContext.TRASH
        sub == Screen.SETTINGS -> SchermContext.SETTINGS
        tab == Tab.OVERZICHT -> SchermContext.DASHBOARD
        tab == Tab.RESULTATEN -> SchermContext.RESULTS
        tab == Tab.OPSLAG -> SchermContext.ANALYZER
        else -> SchermContext.MORE
    }

    fun contextX(): Boolean = when (currentContext()) {
        SchermContext.DASHBOARD -> { tab = Tab.OPSLAG; true }
        SchermContext.RESULTS -> {
            val cat = previewCategory.ifBlank { detailCategory }
            val safe = findings.filter { it.categoryId == cat && it.risk == Risk.SAFE }.map { it.id }
            if (safe.isEmpty()) false else { selectedIds = selectedIds + safe; true }
        }
        SchermContext.DETAIL -> {
            val safe = findings.filter { it.categoryId == detailCategory && it.risk == Risk.SAFE }.map { it.id }
            if (safe.isEmpty()) false else { selectedIds = selectedIds + safe; true }
        }
        SchermContext.ANALYZER -> { analyzerPrimary(); true }
        SchermContext.TRASH -> {
            val first = prefs.trashLog().reversed().firstOrNull { !exampleMode && trashActions.uriExists(it.uri) }
            if (first == null) false else { restoreEntries(listOf(first)); true }
        }
        else -> false
    }

    fun contextY(): Boolean = when (currentContext()) {
        SchermContext.DASHBOARD -> if (findings.isEmpty()) false else { tab = Tab.RESULTATEN; true }
        SchermContext.RESULTS -> {
            resultsSort = when (resultsSort) { "DEFAULT" -> "SIZE"; "SIZE" -> "NAME"; else -> "DEFAULT" }; true
        }
        SchermContext.DETAIL -> {
            val ids = findings.filter { it.categoryId == detailCategory }.map { it.id }.toSet()
            selectedIds = selectedIds - ids; true
        }
        SchermContext.ANALYZER -> { analyzerSecondary(); true }
        SchermContext.TRASH -> restoreLastBatch()
        else -> false
    }

    // ---- OTA updates + language ----
    var updateStatus by remember { mutableStateOf<UpdateStatus>(UpdateStatus.Idle) }
    var lastUpdateCheckMs by remember { mutableStateOf(prefs.lastUpdateCheckMs) }
    var updateBannerDismissed by remember { mutableStateOf(false) }
    val currentVersion = remember { UpdateService.currentVersionName(ctx) }
    fun checkForUpdates(manual: Boolean) {
        val now = System.currentTimeMillis()
        if (!manual && now - lastUpdateCheckMs < 24 * 60 * 60 * 1000L && lastUpdateCheckMs > 0) return
        if (updateStatus is UpdateStatus.Checking || updateStatus is UpdateStatus.Downloading) return
        updateStatus = UpdateStatus.Checking
        scope.launch {
            try {
                val rel = UpdateService.fetchLatest()
                lastUpdateCheckMs = System.currentTimeMillis(); prefs.lastUpdateCheckMs = lastUpdateCheckMs
                updateStatus = if (isNewerVersion(rel.tag, currentVersion)) {
                    UpdateStatus.Available(rel.tag.removePrefix("v"), rel.body, rel.apkUrl, rel.digest, rel.sizeBytes)
                } else UpdateStatus.UpToDate
            } catch (e: Exception) {
                updateStatus = UpdateStatus.Error(ctx.getString(R.string.update_error_generic))
            }
        }
    }
    fun downloadUpdate() {
        val avail = (updateStatus as? UpdateStatus.Available) ?: return
        updateStatus = UpdateStatus.Downloading(0, avail)
        scope.launch {
            try {
                val file = UpdateService.download(ctx, avail) { pct -> updateStatus = UpdateStatus.Downloading(pct, avail) }
                val err = UpdateService.verifyDownload(ctx, file, avail.digest)
                updateStatus = if (err == null) UpdateStatus.Downloaded(file, avail)
                else UpdateStatus.Error(ctx.getString(R.string.update_error_verify), avail)
            } catch (e: Exception) {
                updateStatus = UpdateStatus.Error(ctx.getString(R.string.update_error_generic), avail)
            }
        }
    }
    fun installUpdate() {
        val dl = updateStatus as? UpdateStatus.Downloaded ?: return
        updateStatus = UpdateStatus.Installing
        val ok = UpdateService.install(ctx, dl.file)
        updateStatus = if (ok) UpdateStatus.Installing else UpdateStatus.Error(ctx.getString(R.string.update_error_install), dl.available)
    }
    fun applyLanguage(lang: AppLanguage) {
        prefs.appLanguage = lang; appLanguage = lang
        if (Build.VERSION.SDK_INT >= 33) {
            val lm = ctx.getSystemService(LocaleManager::class.java)
            if (lm != null) {
                lm.applicationLocales = if (lang == AppLanguage.SYSTEM) LocaleList.getEmptyLocaleList()
                else LocaleList.forLanguageTags(lang.tag)
            }
        } else {
            activity.recreate()
        }
    }
    LaunchedEffect(Unit) { checkForUpdates(manual = false) }

    // Storage (StatFs)
    val (freeBytes, totalBytes) = remember {
        runCatching {
            val stat = StatFs(Environment.getDataDirectory().absolutePath)
            stat.availableBytes to stat.totalBytes
        }.getOrDefault(0L to 0L)
    }

    val dark = com.thorcleanup.app.ui.isDark(themeMode)
    val winW = LocalConfiguration.current.screenWidthDp
    val winH = LocalConfiguration.current.screenHeightDp
    val fontScaleNow = LocalDensity.current.fontScale
    val isWide = winW >= 600
    val isTwoPaneResults = isWide && tab == Tab.RESULTATEN && sub == null && tweePanelen(winW, fontScaleNow)
    val touchExpl = touchExplorationEnabled()
    val focusManager = LocalFocusManager.current
    val reduceMotionNav = rememberReduceMotion()
    val gamepadThrottle = remember { mutableMapOf<Int, Long>() }

    fun handleGamepadBack() {
        if (onboarding) return // B = no-op in onboarding (ook via gamepad)
        // Tekstveld gefocust: eerste B verlaat alleen het veld (focus clearen), tweede B gaat terug.
        // (Compose-TextField vangt pijltjes zelf; dit voorkomt per ongeluk navigeren tijdens typen.)
        if (textFieldFocused) { focusManager.clearFocus(); textFieldFocused = false; return }
        if (isTwoPaneResults && detailPaneFocused) {
            runCatching { categoryFocusers[previewCategory]?.requestFocus() }
            detailPaneFocused = false
            return
        }
        doBack()
    }

    // Shortcut / notificatie-navigatie
    LaunchedEffect(pendingNav) {
        val nav = pendingNav ?: return@LaunchedEffect
        when (nav) {
            "scan" -> {
                if (!onboarding) { tab = Tab.OVERZICHT; sub = null; doScan() }
            }
            "trash" -> if (!onboarding) { tab = Tab.MEER; sub = Screen.TRASH }
            "analyzer" -> if (!onboarding) { tab = Tab.OPSLAG; sub = null }
            "results" -> if (!onboarding) { tab = Tab.RESULTATEN; sub = null }
        }
        onConsumeNav()
    }

    ThorTheme(themeMode) {
        Surface(
            Modifier.fillMaxSize().safeDrawingPadding().focusGroup().onPreviewKeyEvent { ev ->
                if (touchExpl || ev.type != KeyEventType.KeyDown) false else {
                    val code = ev.key.nativeKeyCode
                    val act = gamepadActie(code, currentContext())
                    // Repeat-onderdrukking voor A/B/X/Y/L/R: zelfde toets binnen 300ms negeren (consumeren).
                    val nowMs = System.currentTimeMillis()
                    val throttled = act != GamepadActie.ACTIVATE && act != GamepadActie.NONE &&
                        nowMs - (gamepadThrottle[code] ?: 0L) < 300L
                    if (act != GamepadActie.ACTIVATE && act != GamepadActie.NONE) gamepadThrottle[code] = nowMs
                    if (throttled) true
                    else when (act) {
                        GamepadActie.BACK -> { handleGamepadBack(); true }
                        GamepadActie.TAB_PREV, GamepadActie.TAB_NEXT -> {
                            val entries = Tab.entries
                            val idx = entries.indexOf(tab)
                            val next = if (act == GamepadActie.TAB_NEXT) entries[(idx + 1) % entries.size]
                            else entries[(idx - 1 + entries.size) % entries.size]
                            tab = next; sub = null
                            runCatching { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove) }
                            true
                        }
                        GamepadActie.CONTEXT_X -> contextX()
                        GamepadActie.CONTEXT_Y -> contextY()
                        // ACTIVATE: native Button/Checkbox/etc. en thorGamepadActivate-wrappers verwerken zelf; hier niet consumeren (geen dubbele activering).
                        else -> false
                    }
                }
            },
            color = androidx.compose.material3.MaterialTheme.colorScheme.background,
        ) {
            if (onboarding) {
                OnboardingScreen(
                    appLanguage = appLanguage, onLanguageChange = { applyLanguage(it) },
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
                    onOpenAllFilesSettings = { openAllFilesSettings(activity) },
                    onExampleMode = {
                        exampleMode = true; prefs.exampleMode = true
                        findings = fakeFindings(System.currentTimeMillis())
                        neverSkipped = findings.count { it.risk == Risk.NEVER }
                        selectedIds = findings.filter { it.risk == Risk.SAFE }.map { it.id }.toSet()
                        if (lastScanMs == 0L) lastScanMs = System.currentTimeMillis()
                        lastScanScopes = listOf(ScopeKind.EXAMPLE_PREVIEW); lastScanSafCount = 0
                        incomplete = false
                        onboarding = false
                    },
                    onDone = {
                        prefs.onboardingDone = true
                        exampleMode = false; prefs.exampleMode = false
                        onboarding = false
                    },
                )
            } else {
                BackHandler(enabled = sub != null || tab != Tab.OVERZICHT) { doBack() }
                val reclaimableBytes = findings.filter { it.risk == Risk.SAFE || it.risk == Risk.REVIEW }.sumOf { it.sizeBytes }
                Scaffold(
                    bottomBar = {
                        Column(Modifier.fillMaxWidth()) {
                            if (scanning && !isWide) {
                                val label = if (scanLabelRes != 0) {
                                    if (scanLabelArg != null) ctx.getString(scanLabelRes, scanLabelArg) else ctx.getString(scanLabelRes)
                                } else ""
                                Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant, shadowElevation = 4.dp) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                                        Column(Modifier.weight(1f)) {
                                            Text(label, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, maxLines = 1)
                                            Box(Modifier.fillMaxWidth().heightIn(min = 6.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp)).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f))) {
                                                Box(Modifier.fillMaxWidth(scanProgress.coerceIn(0f, 1f)).heightIn(min = 6.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFFFD83D), Color(0xFFFFB300)))))
                                            }
                                        }
                                        IconButton(onClick = { scanJob?.cancel(); scanning = false; scanLabelRes = R.string.scan_stopped; scanLabelArg = null }) {
                                            Text(ctx.getString(R.string.common_stop), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            if (sub == null && !isWide) {
                                NavigationBar {
                                    NavigationBarItem(
                                        selected = tab == Tab.OVERZICHT,
                                        onClick = { tab = Tab.OVERZICHT },
                                        icon = { Icon(Icons.Filled.Home, contentDescription = ctx.getString(R.string.dashboard_title)) },
                                        label = { Text(ctx.getString(R.string.dashboard_title)) },
                                    )
                                    NavigationBarItem(
                                        selected = tab == Tab.RESULTATEN,
                                        onClick = { tab = Tab.RESULTATEN },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (selectedIds.isNotEmpty()) {
                                                        Badge { Text("${selectedIds.size}") }
                                                    }
                                                },
                                            ) { Icon(Icons.AutoMirrored.Filled.List, contentDescription = ctx.getString(R.string.results_title)) }
                                        },
                                        label = { Text(ctx.getString(R.string.results_title)) },
                                    )
                                    NavigationBarItem(
                                        selected = tab == Tab.OPSLAG,
                                        onClick = { tab = Tab.OPSLAG },
                                        icon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = ctx.getString(R.string.nav_storage)) },
                                        label = { Text(ctx.getString(R.string.nav_storage)) },
                                    )
                                    NavigationBarItem(
                                        selected = tab == Tab.MEER,
                                        onClick = { tab = Tab.MEER },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (updateStatus is UpdateStatus.Available) Badge { Text("•") }
                                                },
                                            ) { Icon(Icons.Filled.MoreHoriz, contentDescription = ctx.getString(R.string.nav_more)) }
                                        },
                                        label = { Text(ctx.getString(R.string.nav_more)) },
                                    )
                                }
                            }
                        }
                    },
                ) { padding ->
                    Row(Modifier.fillMaxSize().padding(padding)) {
                        if (isWide) {
                            NavigationRail(Modifier.width(80.dp).fillMaxHeight()) {
                                val railOn = sub != Screen.CONFIRM
                                NavigationRailItem(
                                    selected = tab == Tab.OVERZICHT, enabled = railOn,
                                    onClick = { tab = Tab.OVERZICHT; sub = null },
                                    icon = { Icon(Icons.Filled.Home, contentDescription = ctx.getString(R.string.dashboard_title)) },
                                    label = { Text(ctx.getString(R.string.dashboard_title)) },
                                    modifier = Modifier.heightIn(min = 64.dp).thorFocusRing(),
                                )
                                NavigationRailItem(
                                    selected = tab == Tab.RESULTATEN, enabled = railOn,
                                    onClick = { tab = Tab.RESULTATEN; sub = null },
                                    icon = {
                                        BadgedBox(badge = { if (selectedIds.isNotEmpty()) Badge { Text("${selectedIds.size}") } }) {
                                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = ctx.getString(R.string.results_title))
                                        }
                                    },
                                    label = { Text(ctx.getString(R.string.results_title)) },
                                    modifier = Modifier.heightIn(min = 64.dp).thorFocusRing(),
                                )
                                NavigationRailItem(
                                    selected = tab == Tab.OPSLAG, enabled = railOn,
                                    onClick = { tab = Tab.OPSLAG; sub = null },
                                    icon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = ctx.getString(R.string.nav_storage)) },
                                    label = { Text(ctx.getString(R.string.nav_storage)) },
                                    modifier = Modifier.heightIn(min = 64.dp).thorFocusRing(),
                                )
                                NavigationRailItem(
                                    selected = tab == Tab.MEER, enabled = railOn,
                                    onClick = { tab = Tab.MEER; sub = null },
                                    icon = {
                                        BadgedBox(badge = { if (updateStatus is UpdateStatus.Available) Badge { Text("•") } }) {
                                            Icon(Icons.Filled.MoreHoriz, contentDescription = ctx.getString(R.string.nav_more))
                                        }
                                    },
                                    label = { Text(ctx.getString(R.string.nav_more)) },
                                    modifier = Modifier.heightIn(min = 64.dp).thorFocusRing(),
                                )
                            }
                        }
                        Column(Modifier.weight(1f).fillMaxSize()) {
                            if (isWide && scanning) {
                                val scanLabel = if (scanLabelRes != 0) {
                                    // Alleen scan_error is een format-string (%s); andere labels zonder argumenten.
                                    if (scanLabelArg != null && scanLabelRes == R.string.scan_error) ctx.getString(R.string.scan_error, scanLabelArg) else ctx.getString(scanLabelRes)
                                } else ""
                                Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant, shadowElevation = 2.dp) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                                        Column(Modifier.weight(1f)) {
                                            Text(scanLabel, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, maxLines = 1)
                                            Box(Modifier.fillMaxWidth().heightIn(min = 6.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp)).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f))) {
                                                Box(Modifier.fillMaxWidth(scanProgress.coerceIn(0f, 1f)).heightIn(min = 6.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFFFD83D), Color(0xFFFFB300)))))
                                            }
                                        }
                                        TextButton(onClick = { scanJob?.cancel(); scanning = false; scanLabelRes = R.string.scan_stopped; scanLabelArg = null }) { Text(ctx.getString(R.string.common_stop)) }
                                    }
                                }
                            }
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                        AnimatedContent(
                            targetState = sub?.name ?: tab.name,
                            transitionSpec = {
                                val reduce = reduceMotionNav
                                if (reduce) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else if (sub != null) {
                                    (slideInHorizontally { it / 3 } + fadeIn(tween(300))) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut(tween(300)))
                                } else {
                                    fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                                }
                            },
                            label = "nav",
                        ) { state ->
                            val effSub = runCatching { Screen.valueOf(state) }.getOrNull()?.takeIf { it == Screen.DETAIL || it == Screen.CONFIRM || it == Screen.RESULT || it == Screen.TRASH || it == Screen.SETTINGS }
                            when (effSub) {
                                Screen.DETAIL -> {
                                    val itemsAll = findings.filter { it.categoryId == detailCategory }
                                    val q = resultsSearch.trim()
                                    val items = if (q.isBlank()) itemsAll else itemsAll.filter {
                                        it.name.contains(q, true) || it.displayPath.contains(q, true)
                                    }
                                    val risk = itemsAll.firstOrNull()?.risk ?: Risk.REVIEW
                                    DetailScreen(
                                        categoryLabel = stringResourceCompat(detailCategory),
                                        categoryId = detailCategory,
                                        items = items,
                                        totalInCategory = itemsAll.size,
                                        selectedIds = selectedIds,
                                        onToggle = { f, checked ->
                                            if (f.risk != Risk.NEVER) {
                                                selectedIds = if (checked) selectedIds + f.id else selectedIds - f.id
                                            }
                                        },
                                        onSelectSafe = {
                                            val safeHere = itemsAll.filter { it.risk == Risk.SAFE }.map { it.id }
                                            selectedIds = selectedIds + safeHere
                                        },
                                        onBack = { sub = null },
                                        exampleMode = exampleMode,
                                        nowMs = System.currentTimeMillis(),
                                        risk = risk,
                                        dark = dark,
                                        onClearSelection = {
                                            selectedIds = selectedIds - itemsAll.map { it.id }.toSet()
                                        },
                                    )
                                }
                                Screen.CONFIRM -> {
                                    val selected = findings.filter { it.id in selectedIds && it.risk != Risk.NEVER }
                                    ConfirmScreen(
                                        selected = selected,
                                        neverSkipped = neverSkipped,
                                        exampleMode = exampleMode, dark = dark,
                                        revalidate = { list -> trashActions.revalidate(list, System.currentTimeMillis()) },
                                        onCancel = { sub = null; tab = Tab.RESULTATEN },
                                        onConfirm = { valid, skipped -> executeConfirm(valid, skipped) },
                                    )
                                }
                                Screen.RESULT -> ResultScreen(
                                    selectedTotal = lastSelectedTotal,
                                    outcome = outcome,
                                    onViewTrash = { tab = Tab.MEER; sub = Screen.TRASH },
                                    onRestoreLastBatch = {
                                        if (!restoreLastBatch()) {
                                            lastSelectedTotal = 0
                                            outcome = Outcome(skipped = listOf(null to LocalizedReason(R.string.outcome_no_restorable)))
                                        }
                                    },
                                    onBackToOverview = { sub = null; tab = Tab.OVERZICHT },
                                )
                                Screen.TRASH -> {
                                    val entries = remember(trashVersion, sub) {
                                        prefs.trashLog().map { e ->
                                            TrashUiEntry(e, exists = if (exampleMode) false else trashActions.uriExists(e.uri))
                                        }.reversed()
                                    }
                                    TrashScreen(
                                        entries = entries,
                                        exampleMode = exampleMode,
                                        onRestore = { restoreEntries(listOf(it.entry)) },
                                        onRestoreLastBatch = { restoreLastBatch() },
                                        onBack = { sub = null; tab = Tab.MEER },
                                    )
                                }
                                Screen.SETTINGS -> SettingsScreen(
                                    appLanguage = appLanguage, onLanguageChange = { applyLanguage(it) },
                                    currentVersion = currentVersion, updateStatus = updateStatus, lastCheckedMs = lastUpdateCheckMs,
                                    onCheckUpdate = { checkForUpdates(manual = true) },
                                    onDownloadUpdate = { downloadUpdate() },
                                    onInstallUpdate = { installUpdate() },
                                    canRequestInstalls = UpdateService.canRequestInstalls(ctx),
                                    onAllowInstallSettings = {
                                        activity.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)))
                                    },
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
                                    onOpenAllFilesSettings = { openAllFilesSettings(activity) },
                                    onOpenUsageAccessSettings = {
                                        activity.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                    },
                                    onOpenNotificationSettings = {
                                        activity.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                                    },
                                    onBack = { sub = null; tab = Tab.MEER },
                                    onResetOnboarding = {
                                        prefs.onboardingDone = false
                                        onboarding = true
                                    },
                                    excludedNamesText = excludedPref,
                                    onExcludedSave = { text ->
                                        val set = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                                        prefs.excludedNames = set
                                        excludedPref = text
                                    },
                                    logText = prefs.logText(ctx),
                                    perceptualOn = perceptualPref,
                                    onPerceptualChange = { v -> prefs.perceptualEnabled = v; perceptualPref = v },
                                    scheduledOn = scheduledPref,
                                    onScheduledChange = { v ->
                                        prefs.scheduledEnabled = v; scheduledPref = v
                                        if (v) ScheduledCleanup.schedule(ctx) else ScheduledCleanup.cancel(ctx)
                                    },
                                    scheduledWeekday = scheduledWeekdayPref,
                                    onScheduledWeekdayChange = { v ->
                                        prefs.scheduledWeekday = v; scheduledWeekdayPref = v
                                        if (scheduledPref) ScheduledCleanup.schedule(ctx)
                                    },
                                    lastScheduledRunMs = prefs.lastScheduledRunMs,
                                    lastScheduledFreedBytes = prefs.lastScheduledFreedBytes,
                                )
                                else -> when (runCatching { Tab.valueOf(state) }.getOrNull() ?: Tab.OVERZICHT) {
                                    Tab.OVERZICHT -> DashboardScreen(
                                        freeBytes = freeBytes, totalBytes = totalBytes,
                                        lastScanMs = lastScanMs, scopes = lastScanScopes, safCount = lastScanSafCount,
                                        countSafe = findings.count { it.risk == Risk.SAFE },
                                        countReview = findings.count { it.risk == Risk.REVIEW },
                                        neverSkipped = neverSkipped,
                                        scanning = scanning, progress = scanProgress, progressLabelRes = scanLabelRes, progressLabelArg = scanLabelArg,
                                        limitedAccess = !mediaGranted,
                                        incompleteBanner = incomplete,
                                        exampleMode = exampleMode, dark = dark,
                                        updateBannerVersion = if (!updateBannerDismissed && updateStatus is UpdateStatus.Available) (updateStatus as UpdateStatus.Available).version else null,
                                        onViewUpdate = { tab = Tab.MEER; sub = Screen.SETTINGS },
                                        onDismissUpdateBanner = { updateBannerDismissed = true },
                                        onScan = { doScan() },
                                        onStop = { scanJob?.cancel(); scanning = false; scanLabelRes = R.string.scan_stopped; scanLabelArg = null },
                                        onResults = { tab = Tab.RESULTATEN },
                                        onTrash = { tab = Tab.MEER; sub = Screen.TRASH },
                                        onSettings = { tab = Tab.MEER; sub = Screen.SETTINGS },
                                        onUpdates = { tab = Tab.MEER; sub = Screen.SETTINGS },
                                        reclaimableBytes = reclaimableBytes,
                                        trashCount = prefs.trashLog().size,
                                        currentVersion = currentVersion,
                                        topCategories = buildSummaries(findings, neverSkipped)
                                            .filter { it.count > 0 && it.risk != Risk.NEVER }
                                            .sortedByDescending { it.totalBytes }.take(3)
                                            .map { Triple(it.categoryId, ctx.getString(it.labelRes), it.totalBytes) },
                                        onOpenCategory = { catId ->
                                            previewCategory = catId; detailCategory = catId; tab = Tab.RESULTATEN
                                            if (!isTwoPaneResults) sub = Screen.DETAIL
                                        },
                                    )
                                    Tab.RESULTATEN -> {
                                        val summaries = buildSummaries(findings, neverSkipped)
                                        val neverSample = findings.firstOrNull { it.risk == Risk.NEVER }
                                        val effectivePreview = previewCategory.ifBlank {
                                            summaries.firstOrNull { it.count > 0 && it.risk != Risk.NEVER }?.categoryId ?: ""
                                        }
                                        if (isTwoPaneResults) {
                                            Row(Modifier.fillMaxSize().focusGroup()) {
                                                val listMod = if (winW >= 840) Modifier.width(400.dp) else Modifier.weight(0.45f)
                                                Box(listMod.fillMaxHeight()) {
                                                    ResultsScreen(
                                                        summaries = summaries,
                                                        neverCount = neverSkipped,
                                                        neverSample = neverSample,
                                                        filter = resultsFilter, onFilterChange = { resultsFilter = it },
                                                        search = resultsSearch, onSearchChange = { resultsSearch = it },
                                                        onCategory = { previewCategory = it; detailCategory = it },
                                                        selectedCount = selectedIds.size,
                                                        onViewSelection = { sub = Screen.CONFIRM },
                                                        incomplete = incomplete,
                                                        showThumbnailsHint = !allFilesGranted,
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
                                                        onBack = { tab = Tab.OVERZICHT },
                                                        twoPane = true,
                                                        previewCategory = effectivePreview,
                                                        onPreviewCategory = { previewCategory = it; detailCategory = it },
                                                        categoryFocusRequesterFor = { id -> categoryFocusers.getOrPut(id) { FocusRequester() } },
                                                        detailFocusRequester = detailFirstFocus,
                                                        resultsSort = resultsSort,
                                                        onResultsSortChange = { resultsSort = it },
                                                        onSearchFocusChange = { textFieldFocused = it },
                                                    )
                                                }
                                                VerticalDivider()
                                                Box(Modifier.weight(0.55f).fillMaxHeight()) {
                                                    if (effectivePreview.isBlank() || effectivePreview == "__never__") {
                                                        Text(ctx.getString(R.string.detail_pane_title), style = androidx.compose.material3.MaterialTheme.typography.titleLarge, modifier = Modifier.padding(ThorSpacing.lg))
                                                    } else {
                                                        val itemsAllP = findings.filter { it.categoryId == effectivePreview }
                                                        val qP = resultsSearch.trim()
                                                        val itemsP = if (qP.isBlank()) itemsAllP else itemsAllP.filter {
                                                            it.name.contains(qP, true) || it.displayPath.contains(qP, true)
                                                        }
                                                        val riskP = itemsAllP.firstOrNull()?.risk ?: Risk.REVIEW
                                                        DetailPane(
                                                            categoryLabel = stringResourceCompat(effectivePreview),
                                                            categoryId = effectivePreview,
                                                            items = itemsP,
                                                            totalInCategory = itemsAllP.size,
                                                            selectedIds = selectedIds,
                                                            onToggle = { f, checked ->
                                                                if (f.risk != Risk.NEVER) selectedIds = if (checked) selectedIds + f.id else selectedIds - f.id
                                                            },
                                                            onSelectSafe = {
                                                                selectedIds = selectedIds + itemsAllP.filter { it.risk == Risk.SAFE }.map { it.id }
                                                            },
                                                            onClearSelection = {
                                                                selectedIds = selectedIds - itemsAllP.map { it.id }.toSet()
                                                            },
                                                            exampleMode = exampleMode,
                                                            nowMs = System.currentTimeMillis(),
                                                            risk = riskP, dark = dark,
                                                            modifier = Modifier.fillMaxSize(),
                                                            firstFocusRequester = detailFirstFocus,
                                                            onFocusWithinChange = { detailPaneFocused = it },
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                        ResultsScreen(
                                            summaries = summaries,
                                            neverCount = neverSkipped,
                                            neverSample = neverSample,
                                            filter = resultsFilter, onFilterChange = { resultsFilter = it },
                                            search = resultsSearch, onSearchChange = { resultsSearch = it },
                                            onCategory = { detailCategory = it; sub = Screen.DETAIL },
                                            selectedCount = selectedIds.size,
                                            onViewSelection = { sub = Screen.CONFIRM },
                                            incomplete = incomplete,
                                            showThumbnailsHint = !allFilesGranted,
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
                                            onBack = { tab = Tab.OVERZICHT },
                                            resultsSort = resultsSort,
                                            onResultsSortChange = { resultsSort = it },
                                            onSearchFocusChange = { textFieldFocused = it },
                                        )
                                        }
                                    }
                                    Tab.OPSLAG -> StorageAnalysisScreen(
                                        hasMediaPermission = mediaGranted,
                                        hasUsageAccess = usageGranted,
                                        onOpenUsageAccessSettings = {
                                            activity.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                        },
                                        onOpenAppDetails = { pkg ->
                                            activity.startActivity(
                                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
                                            )
                                        },
                                        onOpenInResults = { frag ->
                                            resultsSearch = frag
                                            tab = Tab.RESULTATEN
                                        },
                                        onRegisterActions = { primary, secondary ->
                                            analyzerPrimary = primary; analyzerSecondary = secondary
                                        },
                                    )
                                    Tab.MEER -> MoreScreen(
                                        currentVersion = currentVersion,
                                        updateAvailableVersion = if (updateStatus is UpdateStatus.Available) (updateStatus as UpdateStatus.Available).version else null,
                                        trashCount = prefs.trashLog().size,
                                        onTrash = { sub = Screen.TRASH },
                                        onSettings = { sub = Screen.SETTINGS },
                                        onStorage = { tab = Tab.OPSLAG },
                                    )
                                }
                            }
                            }
                            }
                            if (isWide && winH >= 380 && !touchExpl) {
                                Text(
                                    text = ctx.getString(R.string.gamepad_hint),
                                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 28.dp).padding(horizontal = 16.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun stringResourceCompat(categoryId: String): String =
    androidx.compose.ui.res.stringResource(Categories.labelRes(categoryId))

private fun buildSummaries(findings: List<Finding>, neverCount: Int): List<CategorySummary> {
    val out = mutableListOf<CategorySummary>()
    for (info in Categories.ALL) {
        val id = info.id
        val items = findings.filter { it.categoryId == id && it.risk != Risk.NEVER }
        val risk = items.firstOrNull()?.risk ?: defaultRisk(id)
        out += CategorySummary(
            categoryId = id, labelRes = info.labelRes,
            count = items.size,
            totalBytes = items.sumOf { it.sizeBytes },
            oldestMs = items.minOfOrNull { it.modifiedMs } ?: 0L,
            risk = risk,
        )
    }
    // NOOIT is een eigen pseudo-categorie op basis van de denylist-teller.
    val neverItems = findings.filter { it.risk == Risk.NEVER }
    out += CategorySummary(
        categoryId = "__never__", labelRes = R.string.category_never,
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
