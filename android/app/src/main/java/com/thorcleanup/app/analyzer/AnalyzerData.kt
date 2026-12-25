package com.thorcleanup.app.analyzer

import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.net.Uri
import android.os.storage.StorageManager
import com.thorcleanup.app.hasUsageAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class MediaTotals(val images: Long, val video: Long, val audio: Long, val downloads: Long) {
    val total: Long get() = images + video + audio + downloads
}

data class AppStorage(
    val pkg: String,
    val totalBytes: Long,
    val cacheBytes: Long,
    val lastUsedMs: Long, // 0 = onbekend
)

data class AnalyzerData(
    val media: MediaTotals,
    val folders: List<Pair<String, Long>>,
    val apps: List<AppStorage>,
    val hasUsageAccess: Boolean,
    val incomplete: Boolean,
)

object AnalyzerLoader {
    private fun sumSize(ctx: Context, base: Uri): Long {
        var total = 0L
        runCatching {
            ctx.contentResolver.query(base, arrayOf("size"), "is_trashed=0", null, null)?.use { c ->
                val idx = c.getColumnIndexOrThrow("size")
                while (c.moveToNext()) total += c.getLong(idx)
            }
        }
        return total
    }

    private fun folderRows(ctx: Context): List<Pair<String, Long>> {
        val rows = mutableListOf<Pair<String, Long>>()
        val bases = listOf(
            Uri.parse("content://media/external/images/media"),
            Uri.parse("content://media/external/video/media"),
            Uri.parse("content://media/external/audio/media"),
            Uri.parse("content://media/external/downloads"),
        )
        for (base in bases) {
            runCatching {
                ctx.contentResolver.query(base, arrayOf("relative_path", "size"), null, null, null)?.use { c ->
                    val relIdx = c.getColumnIndexOrThrow("relative_path")
                    val sizeIdx = c.getColumnIndexOrThrow("size")
                    while (c.moveToNext()) {
                        rows += (c.getString(relIdx) ?: "") to c.getLong(sizeIdx)
                    }
                }
            }
        }
        return rows
    }

    suspend fun load(ctx: Context, hasMediaPermission: Boolean): AnalyzerData = withContext(Dispatchers.IO) {
        var incomplete = !hasMediaPermission
        val media = if (hasMediaPermission) MediaTotals(
            images = sumSize(ctx, Uri.parse("content://media/external/images/media")),
            video = sumSize(ctx, Uri.parse("content://media/external/video/media")),
            audio = sumSize(ctx, Uri.parse("content://media/external/audio/media")),
            downloads = sumSize(ctx, Uri.parse("content://media/external/downloads")),
        ) else MediaTotals(0, 0, 0, 0)

        val folders = if (hasMediaPermission) AnalyzerAgg.topFolders(folderRows(ctx), 10) else emptyList()

        val usage = hasUsageAccess(ctx)
        val apps = mutableListOf<AppStorage>()
        if (usage) {
            runCatching {
                val stats = ctx.getSystemService(StorageStatsManager::class.java)
                val usm = ctx.getSystemService(UsageStatsManager::class.java)
                val now = System.currentTimeMillis()
                val lastUsed = mutableMapOf<String, Long>()
                runCatching {
                    usm?.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 30L * 86_400_000L, now)
                        ?.forEach { s -> if (s.lastTimeUsed > (lastUsed[s.packageName] ?: 0L)) lastUsed[s.packageName] = s.lastTimeUsed }
                }
                if (stats != null) {
                    val volume = StorageManager.UUID_DEFAULT
                    ctx.packageManager.getInstalledApplications(0)
                        .filter { it.packageName != ctx.packageName }
                        .forEach { ai ->
                            runCatching {
                                val st = stats.queryStatsForPackage(volume, ai.packageName, android.os.UserHandle.getUserHandleForUid(ai.uid))
                                apps += AppStorage(
                                    pkg = ai.packageName,
                                    totalBytes = st.appBytes + st.dataBytes + st.cacheBytes,
                                    cacheBytes = st.cacheBytes,
                                    lastUsedMs = lastUsed[ai.packageName] ?: 0L,
                                )
                            }
                        }
                }
            }.onFailure { incomplete = true }
            apps.sortByDescending { it.totalBytes }
        }
        AnalyzerData(media, folders, apps.take(10), usage, incomplete)
    }
}
