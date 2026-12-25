package com.thorcleanup.app.data

import android.content.Context
import android.net.Uri
import com.thorcleanup.app.rules.Thresholds
import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }
enum class AppLanguage(val tag: String) {
    SYSTEM(""), NL("nl"), EN("en"), DE("de");
    companion object { fun fromTag(tag: String?): AppLanguage = entries.firstOrNull { it.tag == tag } ?: SYSTEM }
}

data class TrashLogEntry(
    val uri: String,
    val name: String,
    val displayPath: String,
    val sizeBytes: Long,
    val modifiedMs: Long,
    val trashedAtMs: Long,
    val batchId: String,
)

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("thorcleanup", Context.MODE_PRIVATE)

    var onboardingDone: Boolean
        get() = sp.getBoolean("onboarding_done", false)
        set(v) = sp.edit().putBoolean("onboarding_done", v).apply()

    var exampleMode: Boolean
        get() = sp.getBoolean("example_mode", false)
        set(v) = sp.edit().putBoolean("example_mode", v).apply()

    var themeMode: ThemeMode
        get() = runCatching { ThemeMode.valueOf(sp.getString("theme", ThemeMode.SYSTEM.name)!!) }
            .getOrDefault(ThemeMode.SYSTEM)
        set(v) = sp.edit().putString("theme", v.name).apply()

    var confirmBeforeMove: Boolean
        get() = sp.getBoolean("confirm_before_move", true)
        set(v) = sp.edit().putBoolean("confirm_before_move", v).apply()

    var notificationsEnabled: Boolean
        get() = sp.getBoolean("notifications_enabled", false)
        set(v) = sp.edit().putBoolean("notifications_enabled", v).apply()

    var minAgeDaysSetting: Int
        get() = sp.getInt("min_age_days", 0)
        set(v) = sp.edit().putInt("min_age_days", v).apply()

    var minSizeMbSetting: Int
        get() = sp.getInt("min_size_mb", 0)
        set(v) = sp.edit().putInt("min_size_mb", v).apply()

    var excludedNames: Set<String>
        get() = sp.getStringSet("excluded_names", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("excluded_names", v).apply()

    var safTreeUris: Set<String>
        get() = sp.getStringSet("saf_trees", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("saf_trees", v).apply()

    var lastScanMs: Long
        get() = sp.getLong("last_scan_ms", 0L)
        set(v) = sp.edit().putLong("last_scan_ms", v).apply()

    var appLanguage: AppLanguage
        get() = AppLanguage.fromTag(sp.getString("app_language", ""))
        set(v) = sp.edit().putString("app_language", v.tag).apply()

    var lastScanScopeKinds: List<com.thorcleanup.app.ScopeKind>
        get() = (sp.getString("last_scan_scope_kinds", "") ?: "").split(",").mapNotNull { runCatching { com.thorcleanup.app.ScopeKind.valueOf(it) }.getOrNull() }
        set(v) = sp.edit().putString("last_scan_scope_kinds", v.joinToString(",") { it.name }).apply()

    var lastScanSafCount: Int
        get() = sp.getInt("last_scan_saf_count", 0)
        set(v) = sp.edit().putInt("last_scan_saf_count", v).apply()

    var lastUpdateCheckMs: Long
        get() = sp.getLong("last_update_check_ms", 0L)
        set(v) = sp.edit().putLong("last_update_check_ms", v).apply()

    var lastScanNeverSkipped: Int
        get() = sp.getInt("last_scan_never", 0)
        set(v) = sp.edit().putInt("last_scan_never", v).apply()

    var perceptualEnabled: Boolean
        get() = sp.getBoolean("perceptual_enabled", true)
        set(v) = sp.edit().putBoolean("perceptual_enabled", v).apply()

    var scheduledEnabled: Boolean
        get() = sp.getBoolean("scheduled_enabled", false)
        set(v) = sp.edit().putBoolean("scheduled_enabled", v).apply()

    /** 1 = Monday .. 7 = Sunday (java.time.DayOfWeek.value). */
    var scheduledWeekday: Int
        get() = sp.getInt("scheduled_weekday", 1).coerceIn(1, 7)
        set(v) = sp.edit().putInt("scheduled_weekday", v.coerceIn(1, 7)).apply()

    var lastScheduledRunMs: Long
        get() = sp.getLong("last_scheduled_run_ms", 0L)
        set(v) = sp.edit().putLong("last_scheduled_run_ms", v).apply()

    var lastScheduledFreedBytes: Long
        get() = sp.getLong("last_scheduled_freed_bytes", 0L)
        set(v) = sp.edit().putLong("last_scheduled_freed_bytes", v).apply()

    fun thresholds(): Thresholds = Thresholds(
        minAgeDaysSetting = minAgeDaysSetting,
        minSizeMbSetting = minSizeMbSetting,
    )

    // ---- Actielog / prullenbak (alleen eigen verplaatsingen) ----
    fun trashLog(): List<TrashLogEntry> {
        val raw = sp.getString("trash_log_v1", null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<TrashLogEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out += TrashLogEntry(
                uri = o.optString("uri"),
                name = o.optString("name"),
                displayPath = o.optString("path"),
                sizeBytes = o.optLong("size"),
                modifiedMs = o.optLong("modifiedMs"),
                trashedAtMs = o.optLong("trashedAtMs"),
                batchId = o.optString("batchId"),
            )
        }
        return out
    }

    fun appendTrashLog(entries: List<TrashLogEntry>) {
        if (entries.isEmpty()) return
        val existing = trashLog().toMutableList()
        existing += entries
        val arr = JSONArray()
        existing.forEach { e ->
            arr.put(
                JSONObject()
                    .put("uri", e.uri).put("name", e.name).put("path", e.displayPath)
                    .put("size", e.sizeBytes).put("modifiedMs", e.modifiedMs)
                    .put("trashedAtMs", e.trashedAtMs).put("batchId", e.batchId)
            )
        }
        sp.edit().putString("trash_log_v1", arr.toString()).apply()
    }

    fun removeTrashLog(uris: Set<String>) {
        val kept = trashLog().filter { it.uri !in uris }
        val arr = JSONArray()
        kept.forEach { e ->
            arr.put(
                JSONObject()
                    .put("uri", e.uri).put("name", e.name).put("path", e.displayPath)
                    .put("size", e.sizeBytes).put("modifiedMs", e.modifiedMs)
                    .put("trashedAtMs", e.trashedAtMs).put("batchId", e.batchId)
            )
        }
        sp.edit().putString("trash_log_v1", arr.toString()).apply()
    }

    fun logText(context: Context): String {
        val entries = trashLog()
        if (entries.isEmpty()) return context.getString(com.thorcleanup.app.R.string.log_empty)
        val locale = context.resources.configuration.locales.get(0) ?: java.util.Locale.getDefault()
        return entries.joinToString("\n") {
            context.getString(
                com.thorcleanup.app.R.string.log_line,
                com.thorcleanup.app.formatDateTime(it.trashedAtMs, locale), it.name, it.displayPath, it.batchId
            )
        }
    }
}

fun safDisplayName(uriString: String): String {
    val uri = Uri.parse(uriString)
    return uri.lastPathSegment?.substringAfterLast(':') ?: uri.toString()
}
