package com.thorcleanup.app.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data object UpToDate : UpdateStatus
    data class Available(val version: String, val notes: String, val apkUrl: String, val digest: String?, val sizeBytes: Long?) : UpdateStatus
    data class Downloading(val percent: Int, val available: Available) : UpdateStatus
    data class Downloaded(val file: File, val available: Available) : UpdateStatus
    data object Installing : UpdateStatus
    data class Error(val message: String, val available: Available? = null) : UpdateStatus
}

data class LatestRelease(val tag: String, val name: String, val body: String, val apkUrl: String, val digest: String?, val sizeBytes: Long?)

object UpdateService {
    const val REPO_URL = "https://api.github.com/repos/Tufein/ThorCleanUp/releases/latest"
    const val ASSET_NAME = "ThorCleanUp.apk"

    fun currentVersionName(context: Context): String = runCatching {
        val pi: PackageInfo = if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION") context.packageManager.getPackageInfo(context.packageName, 0)
        }
        pi.versionName ?: "0.0.0"
    }.getOrDefault("0.0.0")

    suspend fun fetchLatest(): LatestRelease = withContext(Dispatchers.IO) {
        val conn = (URL(REPO_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("User-Agent", "ThorCleanUp-Android")
            setRequestProperty("Accept", "application/vnd.github+json")
            connectTimeout = 15_000; readTimeout = 30_000
            instanceFollowRedirects = true
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            parseLatest(JSONObject(text))
        } finally { conn.disconnect() }
    }

    fun parseLatest(json: JSONObject): LatestRelease {
        val tag = json.optString("tag_name")
        val name = json.optString("name")
        val body = json.optString("body")
        val assets = json.optJSONArray("assets")
        var found: LatestRelease? = null
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                if (a.optString("name") == ASSET_NAME) {
                    val digestRaw = a.optString("digest").ifBlank { null }
                    val digest = digestRaw?.removePrefix("sha256:")
                    found = LatestRelease(
                        tag = tag, name = name, body = body,
                        apkUrl = a.optString("browser_download_url"),
                        digest = digest,
                        sizeBytes = if (a.has("size")) a.optLong("size") else null,
                    )
                    break
                }
            }
        }
        return found ?: error("asset $ASSET_NAME not found")
    }

    suspend fun download(context: Context, avail: UpdateStatus.Available, onPercent: (Int) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val version = avail.version.trim().removePrefix("v")
        val out = File(dir, "ThorCleanUp-$version.apk")
        val conn = (URL(avail.apkUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("User-Agent", "ThorCleanUp-Android")
            connectTimeout = 15_000; readTimeout = 60_000
            instanceFollowRedirects = true
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            val total = conn.contentLengthLong
            var done = 0L
            conn.inputStream.use { input ->
                out.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n); done += n
                        if (total > 0) onPercent(((done * 100) / total).toInt().coerceIn(0, 100))
                    }
                }
            }
            onPercent(100)
            out
        } finally { conn.disconnect() }
    }

    /** Verify package id + newer version + optional sha256 digest. Returns error string or null. */
    fun verifyDownload(context: Context, file: File, expectedDigestHex: String?): String? {
        val pm = context.packageManager
        val info = runCatching { pm.getPackageArchiveInfo(file.absolutePath, 0) }.getOrNull()
            ?: return "unreadable APK"
        if (info.packageName != context.packageName) return "package mismatch"
        val pkgVersion = info.versionName ?: return "no version"
        if (!isNewerVersion(pkgVersion, currentVersionName(context))) return "not newer"
        if (!expectedDigestHex.isNullOrBlank()) {
            val actual = sha256Hex(file)
            if (!actual.equals(expectedDigestHex, ignoreCase = true)) return "digest mismatch"
        }
        return null
    }

    fun sha256Hex(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) { val n = input.read(buf); if (n <= 0) break; md.update(buf, 0, n) }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun canRequestInstalls(context: Context): Boolean =
        Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()

    /** Install: try PackageInstaller session commit; if that path fails, fall back to ACTION_VIEW via FileProvider. */
    fun install(context: Context, file: File): Boolean {
        val ok = runCatching {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
            }
            val sessionId = installer.createSession(params)
            val session = installer.openSession(sessionId)
            session.openWrite("update.apk", 0, file.length()).use { out ->
                file.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val intent = Intent(context, InstallResultReceiver::class.java).apply {
                action = "com.thorcleanup.app.INSTALL_RESULT"
            }
            val pending = PendingIntent.getBroadcast(context, sessionId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            session.commit(pending.intentSender)
            session.close()
            true
        }.getOrDefault(false)
        if (ok) return true
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}

class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
        @Suppress("UNUSED_VARIABLE") val ignored = status // system install UI is shown by PackageInstaller itself
    }
}
