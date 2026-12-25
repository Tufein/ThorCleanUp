package com.thorcleanup.app

enum class Risk { SAFE, REVIEW, NEVER }
enum class SourceType { MEDIASTORE, SAF, OWN_CACHE, HIERARCHY_FILE }

data class Finding(
    val id: String, // uriString (MediaStore/SAF) of filepath (eigen cache/all-files)
    val name: String,
    val displayPath: String, // nooit een content:// uri tonen in UI
    val sizeBytes: Long,
    val modifiedMs: Long,
    val categoryId: String,
    val risk: Risk,
    val reason: String,
    val trashableViaMediaStore: Boolean,
    val localPath: String? = null, // alleen eigen cache / all-files File-pad
    val sourceType: SourceType,
)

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

    val ALL: List<Pair<String, String>> = listOf(
        OWN_CACHE to "Eigen cache",
        THUMBNAILS to "Thumbnails (alleen met Alle bestanden)",
        JUNK_CROSS_OS to "Rommel van andere besturingssystemen",
        ROTATED_LOGS to "Geroteerde logbestanden",
        JUNK_EDITOR to "Editor-rommel",
        DESKTOP_INI to "desktop.ini-bestanden",
        PARTIAL_DOWNLOADS to "Onvolledige downloads",
        DUPLICATES to "Duplicaten (zelfde inhoud)",
        LARGE_OLD to "Grote oude bestanden",
        OLD_APKS to "Oude APK-installers",
        EMPTY_DIRS to "Lege mappen (zelfgekozen mappen)",
        DEV_ARTIFACTS to "Ontwikkelartefacten (zelfgekozen mappen)",
    )

    fun label(id: String): String = ALL.firstOrNull { it.first == id }?.second ?: id
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var v = bytes.toDouble() / 1024.0
    var u = 0
    while (v >= 1024 && u < units.lastIndex) { v /= 1024; u++ }
    // NL: decimale komma
    return String.format(java.util.Locale("nl", "NL"), "%.1f %s", v, units[u]).replace('.', ',')
}

fun formatGbDecimal(bytes: Long): String {
    val gb = bytes / 1_000_000_000.0
    return String.format(java.util.Locale("nl", "NL"), "%.1f GB", gb).replace('.', ',')
}

fun ageDays(modifiedMs: Long, nowMs: Long): Long =
    if (modifiedMs <= 0L) Long.MAX_VALUE / 4 else maxOf(0L, (nowMs - modifiedMs) / 86_400_000L)

fun formatDateNl(ms: Long): String {
    if (ms <= 0L) return "datum onbekend"
    val f = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale("nl", "NL"))
    return f.format(java.util.Date(ms))
}

fun formatAgeNl(modifiedMs: Long, nowMs: Long): String {
    val d = ageDays(modifiedMs, nowMs)
    return when {
        d == 0L -> "vandaag"
        d == 1L -> "1 dag oud"
        d < 30 -> "$d dagen oud"
        d < 365 -> "${d / 30} maanden oud"
        else -> "${d / 365} jaar oud"
    }
}
