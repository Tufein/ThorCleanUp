package com.thorcleanup.app.trash

import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.provider.MediaStore
import com.thorcleanup.app.Finding
import com.thorcleanup.app.R
import com.thorcleanup.app.LocalizedReason
import com.thorcleanup.app.SourceType
import com.thorcleanup.app.data.Prefs
import com.thorcleanup.app.data.TrashLogEntry
import com.thorcleanup.app.rules.Classifier
import java.io.File

/** Direct-delete domein: eigen cache + thumbnails met Alle bestanden. */
fun isDirectDelete(f: Finding): Boolean =
    f.sourceType == SourceType.OWN_CACHE ||
        (f.categoryId == "thumbnails" && f.sourceType == SourceType.HIERARCHY_FILE && f.localPath != null)

class TrashActions(private val context: Context, private val prefs: Prefs) {

    fun directDelete(f: Finding): Boolean {
        val path = f.localPath ?: return false
        if (f.sourceType == SourceType.OWN_CACHE) {
            // Alleen binnen de eigen sandbox-paden.
            val allowed = listOfNotNull(
                context.cacheDir, context.codeCacheDir, context.externalCacheDir
            ).any { path.startsWith(it.absolutePath) }
            if (!allowed) return false
        }
        return runCatching { File(path).delete() }.getOrDefault(false)
    }

    /** Maak een MediaStore-trash PendingIntent (systeemconfirm verplicht). */
    fun createTrashSender(uris: List<Uri>, trash: Boolean): IntentSender? = runCatching {
        MediaStore.createTrashRequest(context.contentResolver, uris, trash).intentSender
    }.getOrNull()

    fun logBatch(findings: List<Finding>, batchId: String, nowMs: Long) {
        val entries = findings.filter { it.trashableViaMediaStore }.map { f ->
            TrashLogEntry(
                uri = f.id, name = f.name, displayPath = f.displayPath,
                sizeBytes = f.sizeBytes, modifiedMs = f.modifiedMs,
                trashedAtMs = nowMs, batchId = batchId,
            )
        }
        prefs.appendTrashLog(entries)
    }

    fun uriExists(uriString: String): Boolean {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        return runCatching {
            context.contentResolver.query(uri, arrayOf("_id"), null, null, null)?.use { it.count > 0 } ?: false
        }.getOrDefault(false)
    }

    /**
     * Her-validatie net vóór actie: bestaat nog? leeftijd conform regel?
     * denylist? Retourneert (geldig, lijst overslagen-redenen).
     */
    fun revalidate(selected: List<Finding>, nowMs: Long): Pair<List<Finding>, List<Pair<Finding, LocalizedReason>>> {
        val valid = mutableListOf<Finding>()
        val skipped = mutableListOf<Pair<Finding, LocalizedReason>>()
        val th = prefs.thresholds()
        for (f in selected) {
            // Actielaag-check: NOOIT nooit — ook opnieuw hier.
            if (f.risk.name == "NEVER") { skipped += f to LocalizedReason(R.string.skip_never_denylist); continue }
            if (Classifier.isNeverName(f.name) || Classifier.isNeverPath(f.displayPath)) {
                skipped += f to LocalizedReason(R.string.skip_denylist_wins); continue
            }
            val exists = when (f.sourceType) {
                SourceType.MEDIASTORE -> uriExists(f.id)
                SourceType.SAF -> runCatching {
                    context.contentResolver.query(Uri.parse(f.id), null, null, null, null)?.use { true } ?: false
                }.getOrDefault(false)
                else -> f.localPath?.let { File(it).exists() } ?: false
            }
            if (!exists) { skipped += f to LocalizedReason(R.string.skip_no_longer_exists); continue }
            val age = com.thorcleanup.app.ageDays(f.modifiedMs, nowMs)
            val minAge = when (f.categoryId) {
                "rotated_logs" -> th.effectiveAgeDays(th.minAgeRotatedDays)
                "junk_editor", "partial_downloads", "desktop_ini" -> th.effectiveAgeDays(7)
                "empty_dirs" -> th.effectiveAgeDays(th.minAgeEmptyDays)
                "old_apks" -> th.effectiveAgeDays(th.minAgeApkDays)
                "large_old" -> th.effectiveAgeDays(th.minAgeLargeDays)
                "thumbnails" -> th.effectiveAgeDays(30)
                "screenshots" -> th.effectiveAgeDays(th.minAgeScreenshotDays)
                "large_videos" -> th.effectiveAgeDays(th.minAgeLargeVideoDays)
                "old_downloads" -> th.effectiveAgeDays(th.minAgeOldDownloadDays)
                else -> 0
            }
            if (age < minAge) { skipped += f to LocalizedReason(R.string.skip_too_new, listOf(minAge)); continue }
            valid += f
        }
        return valid to skipped
    }
}
