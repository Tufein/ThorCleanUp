package com.thorcleanup.app.schedule

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.thorcleanup.app.MainActivity
import com.thorcleanup.app.R
import com.thorcleanup.app.data.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Eerlijke planning: deze worker doet UITSLUITEND de eigen cacheDirs legen.
 * NOOIT MediaStore-deletes, NOOIT trash-requests, NOOIT andermans bestanden
 * verplaatsen/wissen. Reviewpunt: alleen File-deleteRecursively op eigen dirs.
 */
class CleanupWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = Prefs(applicationContext)
        val roots = listOfNotNull(applicationContext.cacheDir, applicationContext.codeCacheDir, applicationContext.externalCacheDir)
            .distinctBy { it.absolutePath }
        var freed = 0L
        for (root in roots) {
            freed += root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            runCatching { root.listFiles()?.forEach { it.deleteRecursively() } }
        }
        prefs.lastScheduledRunMs = System.currentTimeMillis()
        prefs.lastScheduledFreedBytes = freed
        notifyDone(freed)
        Result.success()
    }

    private fun notifyDone(freed: Long) {
        val ctx = applicationContext
        val granted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!granted) return // stil eigen cache legen, geen fake melding
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val channelId = "thorcleanup_auto"
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, ctx.getString(R.string.scheduled_title), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val intent = Intent(ctx, MainActivity::class.java).apply {
            putExtra("open_results", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            ctx, 42, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(ctx, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(ctx.getString(R.string.scheduled_title))
            .setContentText(ctx.getString(R.string.scheduled_last_run, com.thorcleanup.app.formatDate(System.currentTimeMillis()), com.thorcleanup.app.formatBytes(freed)))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(1001, notif) }
    }
}

object ScheduledCleanup {
    const val UNIQUE_WORK = "thorcleanup_weekly"

    fun schedule(context: Context) {
        val prefs = Prefs(context)
        val delayMs = ScheduleCalc.delayMsUntilWeekday(System.currentTimeMillis(), prefs.scheduledWeekday)
        val request = PeriodicWorkRequestBuilder<CleanupWorker>(7, TimeUnit.DAYS, 12, TimeUnit.HOURS)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(androidx.work.NetworkType.NOT_REQUIRED)
                    .setRequiresBatteryNotLow(true)
                    .setRequiresDeviceIdle(true)
                    .build()
            )
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(UNIQUE_WORK, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK)
    }
}
