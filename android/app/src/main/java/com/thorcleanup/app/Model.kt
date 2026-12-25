package com.thorcleanup.app

import android.content.Context
import androidx.annotation.StringRes
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

enum class Risk { SAFE, REVIEW, NEVER }
enum class SourceType { MEDIASTORE, SAF, OWN_CACHE, HIERARCHY_FILE }

/** Localized instead of a baked-in sentence: res id + positional args. */
data class LocalizedReason(@StringRes val res: Int, val args: List<Any> = emptyList())

data class Finding(
    val id: String,
    val name: String,
    val displayPath: String,
    val sizeBytes: Long,
    val modifiedMs: Long,
    val categoryId: String,
    val risk: Risk,
    @StringRes val reasonRes: Int,
    val reasonArgs: List<Any> = emptyList(),
    @StringRes val reasonSuffixRes: Int = 0,
    val trashableViaMediaStore: Boolean,
    val localPath: String? = null,
    val sourceType: SourceType,
) {
    fun reason(): LocalizedReason = LocalizedReason(reasonRes, reasonArgs)
}

enum class ScopeKind { MEDIA_LIBRARY, OWN_CACHE, TOP_LEVEL_ALL_FILES, SAF_FOLDERS, EXAMPLE_PREVIEW, MEDIA_LIMITED }

data class CategoryInfo(val id: String, @StringRes val labelRes: Int)

object Categories {
    const val OWN_CACHE = "own_cache"
    const val THUMBNAILS = "thumbnails"
    const val JUNK_CROSS_OS = "junk_cross_os"
    const val ROTATED_LOGS = "rotated_logs"
    const val JUNK_EDITOR = "junk_editor"
    const val DESKTOP_INI = "desktop_ini"
    const val PARTIAL_DOWNLOADS = "partial_downloads"
    const val DUPLICATES = "duplicates"
    const val LARGE_OLD = "large_old"
    const val OLD_APKS = "old_apks"
    const val EMPTY_DIRS = "empty_dirs"
    const val DEV_ARTIFACTS = "dev_artifacts"
    const val SCREENSHOTS = "screenshots"
    const val LARGE_VIDEOS = "large_videos"
    const val OLD_DOWNLOADS = "old_downloads"
    const val PERCEPTUAL_DUPLICATES = "perceptual_duplicates"

    val ALL: List<CategoryInfo> = listOf(
        CategoryInfo(OWN_CACHE, R.string.cat_own_cache),
        CategoryInfo(THUMBNAILS, R.string.cat_thumbnails),
        CategoryInfo(JUNK_CROSS_OS, R.string.cat_junk_cross_os),
        CategoryInfo(ROTATED_LOGS, R.string.cat_rotated_logs),
        CategoryInfo(JUNK_EDITOR, R.string.cat_junk_editor),
        CategoryInfo(DESKTOP_INI, R.string.cat_desktop_ini),
        CategoryInfo(PARTIAL_DOWNLOADS, R.string.cat_partial_downloads),
        CategoryInfo(DUPLICATES, R.string.cat_duplicates),
        CategoryInfo(LARGE_OLD, R.string.cat_large_old),
        CategoryInfo(OLD_APKS, R.string.cat_old_apks),
        CategoryInfo(EMPTY_DIRS, R.string.cat_empty_dirs),
        CategoryInfo(DEV_ARTIFACTS, R.string.cat_dev_artifacts),
        CategoryInfo(SCREENSHOTS, R.string.cat_screenshots),
        CategoryInfo(LARGE_VIDEOS, R.string.cat_large_videos),
        CategoryInfo(OLD_DOWNLOADS, R.string.cat_old_downloads),
        CategoryInfo(PERCEPTUAL_DUPLICATES, R.string.cat_perceptual_duplicates),
    )

    @StringRes fun labelRes(id: String): Int = ALL.firstOrNull { it.id == id }?.labelRes ?: R.string.app_name
}

fun formatBytes(bytes: Long, locale: Locale = Locale.getDefault()): String {
    if (bytes < 1024) {
        return NumberFormat.getIntegerInstance(locale).format(bytes) + " B"
    }
    val units = arrayOf("KB", "MB", "GB", "TB")
    var v = bytes.toDouble() / 1024.0
    var u = 0
    while (v >= 1024 && u < units.lastIndex) { v /= 1024; u++ }
    val nf = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 1; maximumFractionDigits = 1
    }
    return nf.format(v) + " " + units[u]
}

fun formatGbDecimal(bytes: Long, locale: Locale = Locale.getDefault()): String {
    val nf = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 1; maximumFractionDigits = 1
    }
    return nf.format(bytes / 1_000_000_000.0) + " GB"
}

fun ageDays(modifiedMs: Long, nowMs: Long): Long =
    if (modifiedMs <= 0L) Long.MAX_VALUE / 4 else maxOf(0L, (nowMs - modifiedMs) / 86_400_000L)

fun formatDate(ms: Long, locale: Locale = Locale.getDefault()): String {
    if (ms <= 0L) return "—"
    val f = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).withZone(ZoneId.systemDefault())
    return f.format(Instant.ofEpochMilli(ms))
}

fun formatDateTime(ms: Long, locale: Locale = Locale.getDefault()): String {
    if (ms <= 0L) return "—"
    val f = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale).withZone(ZoneId.systemDefault())
    return f.format(Instant.ofEpochMilli(ms))
}

enum class AgeUnit { TODAY, DAYS, MONTHS, YEARS }
data class AgeParts(val unit: AgeUnit, val amount: Long)

fun ageParts(modifiedMs: Long, nowMs: Long): AgeParts {
    val d = ageDays(modifiedMs, nowMs)
    return when {
        d == 0L -> AgeParts(AgeUnit.TODAY, 0)
        d == 1L -> AgeParts(AgeUnit.DAYS, 1)
        d < 30 -> AgeParts(AgeUnit.DAYS, d)
        d < 365 -> AgeParts(AgeUnit.MONTHS, d / 30)
        else -> AgeParts(AgeUnit.YEARS, d / 365)
    }
}

fun formatAge(context: Context, modifiedMs: Long, nowMs: Long): String {
    val p = ageParts(modifiedMs, nowMs)
    val res = context.resources
    return when (p.unit) {
        AgeUnit.TODAY -> context.getString(R.string.age_today)
        AgeUnit.DAYS -> res.getQuantityString(R.plurals.age_days, p.amount.toInt(), p.amount)
        AgeUnit.MONTHS -> res.getQuantityString(R.plurals.age_months, p.amount.toInt(), p.amount)
        AgeUnit.YEARS -> res.getQuantityString(R.plurals.age_years, p.amount.toInt(), p.amount)
    }
}

fun resolveReason(context: Context, reason: LocalizedReason): String =
    context.getString(reason.res, *reason.args.toTypedArray())

fun resolveReason(context: Context, res: Int, args: List<Any>): String =
    if (args.isEmpty()) context.getString(res) else context.getString(res, *args.toTypedArray())
