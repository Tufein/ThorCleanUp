package com.thorcleanup.app.scanner

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import com.thorcleanup.app.Categories
import com.thorcleanup.app.Finding
import com.thorcleanup.app.Risk
import com.thorcleanup.app.SourceType
import com.thorcleanup.app.data.Prefs
import com.thorcleanup.app.rules.Classifier
import com.thorcleanup.app.rules.Decision
import com.thorcleanup.app.rules.DupItem
import com.thorcleanup.app.rules.duplicateCandidates
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import android.graphics.BitmapFactory

data class MediaRaw(
    val id: String, val uri: Uri, val name: String, val displayPath: String,
    val sizeBytes: Long, val modifiedMs: Long, val kind: String,
)

data class ScanResult(
    val findings: List<Finding>,
    val neverSkipped: Int,
    val incomplete: Boolean,
    val scopes: List<com.thorcleanup.app.ScopeKind>,
    val safCount: Int,
)

class Scanner(private val context: Context, private val prefs: Prefs) {

    // Mutable scan-state (alleen binnen één scan gebruikt).
    private var neverCount = 0
    private val neverSamples = mutableListOf<Finding>()

    private fun noteNever(f: Finding) {
        neverCount++
        if (neverSamples.size < 60) neverSamples += f.copy(risk = Risk.NEVER, trashableViaMediaStore = false)
    }

    suspend fun scan(
        hasMediaPermission: Boolean,
        onProgress: (Float, Int) -> Unit,
    ): ScanResult = withContext(Dispatchers.IO) {
        neverCount = 0; neverSamples.clear()
        val findings = mutableListOf<Finding>()
        val now = System.currentTimeMillis()
        val th = prefs.thresholds()
        val excluded = prefs.excludedNames
        var incomplete = false
        val scopes = mutableListOf<com.thorcleanup.app.ScopeKind>()

        // 1) Eigen cache (recursief, eigen sandbox).
        onProgress(0.05f, com.thorcleanup.app.R.string.scan_own_cache); ensureActiveFold()
        val ownRoots = listOfNotNull(
            context.cacheDir, context.codeCacheDir,
            context.externalCacheDir
        ).distinctBy { it.absolutePath }
        var ownCount = 0
        ownRoots.forEach { root ->
            root.walkTopDown().filter { it.isFile }.forEach { f ->
                ensureActiveFold()
                ownCount++
                findings += Finding(
                    id = "file://" + f.absolutePath, name = f.name,
                    displayPath = displayPathForOwnCache(f, ownRoots),
                    sizeBytes = f.length(), modifiedMs = f.lastModified(),
                    categoryId = Categories.OWN_CACHE, risk = Risk.SAFE,
                    reasonRes = com.thorcleanup.app.R.string.reason_own_cache,
                    trashableViaMediaStore = false, localPath = f.absolutePath,
                    sourceType = SourceType.OWN_CACHE,
                )
            }
        }
        scopes += com.thorcleanup.app.ScopeKind.OWN_CACHE

        // 2) Thumbnails + all-files top-scan (alleen met Alle bestanden).
        val allFiles = Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()
        if (allFiles) {
            onProgress(0.20f, com.thorcleanup.app.R.string.scan_thumbnails)
            val thumbRoots = listOf(
                File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), ".thumbnails"),
                File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), ".thumbnails"),
            )
            thumbRoots.forEach { dir ->
                if (dir.isDirectory) dir.listFiles()?.forEach { f ->
                    if (!f.isFile) return@forEach
                    ensureActiveFold()
                    val age = com.thorcleanup.app.ageDays(f.lastModified(), now)
                    if (Classifier.isThumbnailCandidate(age, th)) {
                        findings += Finding(
                            id = "file://" + f.absolutePath, name = f.name,
                            displayPath = "DCIM/.thumbnails/${f.name}".takeIf { dir.absolutePath.contains("DCIM") }
                                ?: "Pictures/.thumbnails/${f.name}",
                            sizeBytes = f.length(), modifiedMs = f.lastModified(),
                            categoryId = Categories.THUMBNAILS, risk = Risk.SAFE,
                            reasonRes = com.thorcleanup.app.R.string.reason_thumbnail,
                            trashableViaMediaStore = false, localPath = f.absolutePath,
                            sourceType = SourceType.HIERARCHY_FILE,
                        )
                    }
                }
            }
            // Cross-OS rommel: alleen bovenste niveau van DCIM/Pictures/Download (File API).
            onProgress(0.28f, com.thorcleanup.app.R.string.scan_top_level)
            listOf(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            ).forEach { dir ->
                dir.listFiles()?.forEach { f ->
                    if (!f.isFile) return@forEach
                    ensureActiveFold()
                    val name = f.name
                    if (name == ".DS_Store" || name.equals("Thumbs.db", true) || name.startsWith("._")) {
                        // Voorkom dubbel met MediaStore: herkenbaar via localPath-id.
                        findings += Finding(
                            id = "file://" + f.absolutePath, name = name,
                            displayPath = f.absolutePath.removePrefix("/storage/emulated/0/").let { if (it.startsWith("/")) it.drop(1) else it },
                            sizeBytes = f.length(), modifiedMs = f.lastModified(),
                            categoryId = Categories.JUNK_CROSS_OS, risk = Risk.SAFE,
                            reasonRes = com.thorcleanup.app.R.string.reason_cross_os, reasonArgs = listOf(name),
                            trashableViaMediaStore = false, localPath = f.absolutePath,
                            sourceType = SourceType.HIERARCHY_FILE,
                        )
                    }
                }
            }
            scopes += com.thorcleanup.app.ScopeKind.TOP_LEVEL_ALL_FILES
        } else {
            scopes += if (hasMediaPermission) com.thorcleanup.app.ScopeKind.MEDIA_LIBRARY else com.thorcleanup.app.ScopeKind.MEDIA_LIMITED
        }

        // 3) MediaStore.
        val mediaItems = mutableListOf<Finding>() // ruwe items voor duplicaten-hash
        val dupRaw = mutableListOf<Triple<Finding, Uri, Long>>() // finding, uri, size
        val allMedia = mutableListOf<MediaRaw>() // ONAFHANKELIJK van Classifier-candidates (exacte duplicaten-fix)
        var hashCapExceeded = false
        if (hasMediaPermission) {
            onProgress(0.38f, com.thorcleanup.app.R.string.scan_media_library)
            val collections: List<Pair<Uri, String>> = buildList {
                add(Uri.parse("content://media/external/images/media") to "images")
                add(Uri.parse("content://media/external/video/media") to "video")
                add(Uri.parse("content://media/external/audio/media") to "audio")
            }
            collections.forEach { (base, kind) ->
                queryMediaStore(base, now, th, excluded, findings, dupRaw, "mediabibliotheek/$kind", allMedia, kind)
                ensureActiveFold()
            }
            // Downloads (RELATIVE_PATH Download/% via MediaStore.Downloads op API 29+).
            try {
                val downloadsUri = Uri.parse("content://media/external/downloads")
                queryMediaStore(downloadsUri, now, th, excluded, findings, dupRaw, "Downloads", allMedia, "downloads")
                scopes += com.thorcleanup.app.ScopeKind.MEDIA_LIBRARY
            } catch (e: Exception) {
                incomplete = true
            }
            onProgress(0.62f, com.thorcleanup.app.R.string.scan_duplicates)
            // Exacte duplicaten: hash-kandidaten ONAFHANKELIJK van Classifier-candidates.
            // Alle MediaStore-items met size>0 (redelijke limiet) groeperen op SHA-256.
            runCatching {
                val cap = 10000
                if (allMedia.size > cap) { hashCapExceeded = true; incomplete = true }
                val pool = allMedia.filter { it.sizeBytes > 0 }.take(cap)
                onProgress(0.64f, com.thorcleanup.app.R.string.scan_hashing)
                val bySize = pool.groupBy { it.sizeBytes }
                val dupItems = mutableListOf<DupItem>()
                val byId = mutableMapOf<String, MediaRaw>()
                bySize.values.filter { it.size > 1 }.forEach { group ->
                    group.forEach { raw ->
                        ensureActiveFold()
                        val hash = sha256(raw.uri)
                        if (hash != null) {
                            dupItems += DupItem(raw.id, raw.sizeBytes, hash, raw.modifiedMs)
                            byId[raw.id] = raw
                        }
                    }
                }
                duplicateCandidates(dupItems).forEach { cand ->
                    val raw = byId[cand.id] ?: return@forEach
                    // Bestaande finding met zelfde id vervangen (anders wint distinctBy de eerste).
                    findings.removeAll { it.id == raw.id }
                    findings += Finding(
                        id = raw.id, name = raw.name, displayPath = raw.displayPath,
                        sizeBytes = raw.sizeBytes, modifiedMs = raw.modifiedMs,
                        categoryId = Categories.DUPLICATES, risk = Risk.REVIEW,
                        reasonRes = com.thorcleanup.app.R.string.reason_duplicate,
                        trashableViaMediaStore = true, localPath = null,
                        sourceType = SourceType.MEDIASTORE,
                    )
                }
            }
            // Perceptuele duplicaten (dHash, REVIEW-only) — alleen Images, cap 2000 nieuwste.
            if (prefs.perceptualEnabled) {
                runCatching {
                    onProgress(0.70f, com.thorcleanup.app.R.string.scan_perceptual)
                    val images = allMedia.filter { it.kind == "images" && it.sizeBytes > 0 }
                        .sortedByDescending { it.modifiedMs }.take(2000)
                    val pItems = mutableListOf<PerceptualItem>()
                    val rawById = mutableMapOf<String, MediaRaw>()
                    for (raw in images) {
                        ensureActiveFold()
                        val hash = dHashOfImage(raw.uri) ?: continue
                        pItems += PerceptualItem(raw.id, hash, raw.modifiedMs)
                        rawById[raw.id] = raw
                    }
                    perceptualDuplicateCandidates(pItems).forEach { cand ->
                        val raw = rawById[cand.id] ?: return@forEach
                        findings.removeAll { it.id == raw.id }
                        findings += Finding(
                            id = raw.id, name = raw.name, displayPath = raw.displayPath,
                            sizeBytes = raw.sizeBytes, modifiedMs = raw.modifiedMs,
                            categoryId = Categories.PERCEPTUAL_DUPLICATES, risk = Risk.REVIEW,
                            reasonRes = com.thorcleanup.app.R.string.reason_perceptual,
                            trashableViaMediaStore = true, localPath = null,
                            sourceType = SourceType.MEDIASTORE,
                        )
                    }
                }
            }
        } else {
            incomplete = true
        }
        mediaItems.hashCode() // (ongebruikt; houdt analyse schoon)

        if (hashCapExceeded) incomplete = true
        // 4) SAF-bomen (zelfgekozen mappen): report-only in v1.
        val trees = prefs.safTreeUris
        if (trees.isNotEmpty()) {
            onProgress(0.80f, com.thorcleanup.app.R.string.scan_saf)
            scopes += com.thorcleanup.app.ScopeKind.SAF_FOLDERS
            var visited = 0
            val maxItems = 20000
            suspend fun walk(doc: DocumentFile, depth: Int, isRoot: Boolean) {
                ensureActiveFold()
                if (visited > maxItems) { incomplete = true; return }
                if (depth > 12) { incomplete = true; return }
                val isDir = doc.isDirectory
                val name = doc.name ?: ""
                val size = if (isDir) 0L else doc.length()
                val modified = doc.lastModified()
                if (!isRoot && name.isNotBlank()) {
                    visited++
                    val empty = isDir && (doc.listFiles()?.isEmpty() == true)
                    when (val d = Classifier.classifySaf(name, isDir, empty, size, modified, now, isTreeRoot = isRoot, thresholds = th, excludedNames = excluded)) {
                        is Decision.Candidate -> findings += Finding(
                            id = doc.uri.toString(), name = name,
                            displayPath = friendlySafPath(doc),
                            sizeBytes = size, modifiedMs = modified,
                            categoryId = d.categoryId, risk = d.risk,
                            reasonRes = d.reasonRes, reasonArgs = d.reasonArgs, reasonSuffixRes = com.thorcleanup.app.R.string.reason_saf_suffix,
                            trashableViaMediaStore = false, localPath = null,
                            sourceType = SourceType.SAF,
                        )
                        is Decision.Never -> noteNever(
                            Finding(
                                id = doc.uri.toString(), name = name, displayPath = friendlySafPath(doc),
                                sizeBytes = size, modifiedMs = modified,
                                categoryId = d.categoryIdForNever(name), risk = Risk.NEVER, reasonRes = d.reasonRes, reasonArgs = d.reasonArgs,
                                trashableViaMediaStore = false, sourceType = SourceType.SAF,
                            )
                        )
                        else -> Unit
                    }
                }
                if (isDir) {
                    doc.listFiles()?.forEach { child -> walk(child, depth + 1, false) }
                }
            }
            trees.forEach { treeUriStr ->
                runCatching {
                    val root = DocumentFile.fromTreeUri(context, Uri.parse(treeUriStr))
                    if (root != null) walk(root, 0, true)
                }.onFailure { incomplete = true }
            }
        }

        onProgress(1f, com.thorcleanup.app.R.string.scan_done)
        // NOOIT-voorbeelden toevoegen (niet selecteerbaar) + dubbele ids weg.
        val all = (findings + neverSamples).distinctBy { it.id }
        ScanResult(
            findings = all,
            neverSkipped = neverCount,
            incomplete = incomplete,
            scopes = scopes.distinct(), safCount = trees.size,
        )
    }

    private fun Decision.Never.categoryIdForNever(name: String): String = when {
        name.lowercase().endsWith(".db") || name.lowercase().endsWith(".sqlite") -> Categories.OWN_CACHE
        else -> Categories.JUNK_EDITOR
    }

    private suspend fun ensureActiveFold() {
        // Wordt in coroutine-context aangeroepen; gooit CancellationException bij Stoppen.
        try { kotlinx.coroutines.currentCoroutineContext().ensureActive() } catch (ce: CancellationException) { throw ce } catch (ex: Exception) { }
    }

    private fun displayPathForOwnCache(f: File, roots: List<File>): String {
        val root = roots.firstOrNull { f.absolutePath.startsWith(it.absolutePath) }
        val label = when {
            root == context.externalCacheDir -> "ThorCleanUp external cache"
            root == context.codeCacheDir -> "ThorCleanUp code-cache"
            else -> "ThorCleanUp cache"
        }
        val rel = root?.let { f.absolutePath.removePrefix(it.absolutePath).trimStart('/') } ?: f.name
        return "$label/$rel"
    }

    private fun friendlySafPath(doc: DocumentFile): String {
        // Nooit content:// tonen: alleen de naam + (indien bekend) de oudermapnaam.
        val parentName = runCatching { doc.parentFile?.name }.getOrNull()
        val name = doc.name ?: "file"
        return if (parentName.isNullOrBlank() || parentName == name) name else "$parentName/$name"
    }

    /** Decode JPEG/PNG gesampled, schaal naar 9x8 grijswaarden, pure dHash. Geen miniaturen (Coil niet gebruikt). */
    private fun dHashOfImage(uri: Uri): Long? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 72 && bounds.outHeight / (sample * 2) >= 72) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val scaled = android.graphics.Bitmap.createScaledBitmap(bmp, 9, 8, true)
        val pixels = IntArray(72)
        scaled.getPixels(pixels, 0, 9, 0, 0, 9, 8)
        val gray = pixels.map { px ->
            val r = android.graphics.Color.red(px); val g = android.graphics.Color.green(px); val b = android.graphics.Color.blue(px)
            (r * 299 + g * 587 + b * 114) / 1000
        }
        if (scaled !== bmp) scaled.recycle()
        bmp.recycle()
        PerceptualHash.dHashFromGray(gray)
    }.getOrNull()

    private fun sha256(uri: Uri): String? = runCatching {
        val md = MessageDigest.getInstance("SHA-256")
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        } ?: return null
        md.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    private fun queryMediaStore(
        base: Uri,
        now: Long,
        th: com.thorcleanup.app.rules.Thresholds,
        excluded: Set<String>,
        out: MutableList<Finding>,
        dupRaw: MutableList<Triple<Finding, Uri, Long>>,
        label: String,
        allMedia: MutableList<MediaRaw>? = null,
        kind: String = "media",
    ) {
        val projection = arrayOf(
            "_id", "display_name", "size", "date_modified", "mime_type",
            "relative_path", "is_pending",
        )
        val isDownloads = base.toString().contains("downloads")
        val selection = if (isDownloads) "relative_path LIKE ? AND is_trashed=0" else "is_trashed=0"
        val args = if (isDownloads) arrayOf("Download/%") else null
        runCatching {
            context.contentResolver.query(base, projection, selection, args, null)?.use { c ->
                val idIdx = c.getColumnIndexOrThrow("_id")
                val nameIdx = c.getColumnIndexOrThrow("display_name")
                val sizeIdx = c.getColumnIndexOrThrow("size")
                val dateIdx = c.getColumnIndexOrThrow("date_modified")
                val mimeIdx = c.getColumnIndexOrThrow("mime_type")
                val relIdx = c.getColumnIndexOrThrow("relative_path")
                val pendIdx = c.getColumnIndexOrThrow("is_pending")
                while (c.moveToNext()) {
                    val id = c.getLong(idIdx)
                    val uri = ContentUris.withAppendedId(base, id)
                    val name = c.getString(nameIdx) ?: continue
                    val size = c.getLong(sizeIdx)
                    val modifiedSec = c.getLong(dateIdx)
                    val modifiedMs = if (modifiedSec > 0) modifiedSec * 1000 else 0L
                    val mime = c.getString(mimeIdx)
                    val rel = c.getString(relIdx) ?: ""
                    val pending = c.getInt(pendIdx) == 1
                    val displayPath = (rel.ifBlank { "$label/" }) + name
                    if (allMedia != null && size > 0) {
                        allMedia += MediaRaw(uri.toString(), uri, name, displayPath, size, modifiedMs, kind)
                    }
                    val decision = Classifier.classifyMediaStore(
                        name = name, relativePath = rel, sizeBytes = size,
                        modifiedMs = modifiedMs, mimeType = mime, isPending = pending,
                        nowMs = now, thresholds = th, excludedNames = excluded,
                    )
                    when (decision) {
                        is Decision.Candidate -> {
                            val f = Finding(
                                id = uri.toString(), name = name, displayPath = displayPath,
                                sizeBytes = size, modifiedMs = modifiedMs,
                                categoryId = decision.categoryId, risk = decision.risk,
                                reasonRes = decision.reasonRes, reasonArgs = decision.reasonArgs,
                                trashableViaMediaStore = true, localPath = null,
                                sourceType = SourceType.MEDIASTORE,
                            )
                            out += f; dupRaw += Triple(f, uri, size)
                        }
                        is Decision.Never -> noteNever(
                            Finding(
                                id = uri.toString(), name = name, displayPath = displayPath,
                                sizeBytes = size, modifiedMs = modifiedMs,
                                categoryId = Categories.JUNK_EDITOR, risk = Risk.NEVER,
                                reasonRes = decision.reasonRes, reasonArgs = decision.reasonArgs, trashableViaMediaStore = false,
                                sourceType = SourceType.MEDIASTORE,
                            )
                        )
                        else -> Unit
                    }
                }
            }
        }.onFailure { /* MediaStore-deel onleesbaar: incomplete-banner via ontbrekende data */ }
    }
}
