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

data class ScanResult(
    val findings: List<Finding>,
    val neverSkipped: Int,
    val incomplete: Boolean,
    val scopeText: String,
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
        onProgress: (Float, String) -> Unit,
    ): ScanResult = withContext(Dispatchers.IO) {
        neverCount = 0; neverSamples.clear()
        val findings = mutableListOf<Finding>()
        val now = System.currentTimeMillis()
        val th = prefs.thresholds()
        val excluded = prefs.excludedNames
        var incomplete = false
        val scopes = mutableListOf<String>()

        // 1) Eigen cache (recursief, eigen sandbox).
        onProgress(0.05f, "Eigen cache controleren…"); ensureActiveFold()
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
                    reason = "Cache van ThorCleanUp zelf. Wordt direct verwijderd (opnieuw aan te maken); dit is geen prullenbakactie.",
                    trashableViaMediaStore = false, localPath = f.absolutePath,
                    sourceType = SourceType.OWN_CACHE,
                )
            }
        }
        scopes += "eigen cache"

        // 2) Thumbnails + all-files top-scan (alleen met Alle bestanden).
        val allFiles = Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()
        if (allFiles) {
            onProgress(0.20f, "Thumbnails controleren (alleen met Alle bestanden)…")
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
                            reason = "Miniatuurweergave ouder dan de drempel. Wordt direct verwijderd (opnieuw aan te maken) — niet via de prullenbak.",
                            trashableViaMediaStore = false, localPath = f.absolutePath,
                            sourceType = SourceType.HIERARCHY_FILE,
                        )
                    }
                }
            }
            // Cross-OS rommel: alleen bovenste niveau van DCIM/Pictures/Download (File API).
            onProgress(0.28f, "Bovenkanten van DCIM, Afbeeldingen en Downloads controleren…")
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
                            reason = "Rommel van een ander besturingssysteem ($name); veilig te verwijderen.",
                            trashableViaMediaStore = false, localPath = f.absolutePath,
                            sourceType = SourceType.HIERARCHY_FILE,
                        )
                    }
                }
            }
            scopes += "DCIM/Afbeeldingen/Downloads (bovenste niveau, met Alle bestanden)"
        } else {
            scopes += "mediabibliotheek" + if (hasMediaPermission) "" else " (beperkt: geen mediatoegang)"
        }

        // 3) MediaStore.
        val mediaItems = mutableListOf<Finding>() // ruwe items voor duplicaten-hash
        val dupRaw = mutableListOf<Triple<Finding, Uri, Long>>() // finding, uri, size
        if (hasMediaPermission) {
            onProgress(0.38f, "Mediabibliotheek doorzoeken…")
            val collections: List<Pair<Uri, String>> = buildList {
                add(Uri.parse("content://media/external/images/media") to "images")
                add(Uri.parse("content://media/external/video/media") to "video")
                add(Uri.parse("content://media/external/audio/media") to "audio")
            }
            collections.forEach { (base, kind) ->
                queryMediaStore(base, now, th, excluded, findings, dupRaw, "mediabibliotheek/$kind")
                ensureActiveFold()
            }
            // Downloads (RELATIVE_PATH Download/% via MediaStore.Downloads op API 29+).
            try {
                val downloadsUri = Uri.parse("content://media/external/downloads")
                queryMediaStore(downloadsUri, now, th, excluded, findings, dupRaw, "Downloads")
                scopes += "Downloads"
            } catch (e: Exception) {
                incomplete = true
            }
            onProgress(0.62f, "Dubbele inhoud controleren (SHA-256)…")
            // Duplicaten: alleen volledige hash, groeperen op grootte.
            runCatching {
                val bySize = dupRaw.filter { it.first.sizeBytes > 0 }.groupBy { it.first.sizeBytes }
                val dupItems = mutableListOf<DupItem>()
                val byId = mutableMapOf<String, Finding>()
                bySize.values.filter { it.size > 1 }.forEach { group ->
                    group.forEach { (f, uri, _) ->
                        ensureActiveFold()
                        val hash = sha256(uri)
                        if (hash != null) {
                            dupItems += DupItem(f.id, f.sizeBytes, hash, f.modifiedMs)
                            byId[f.id] = f
                        }
                    }
                }
                duplicateCandidates(dupItems).forEach { cand ->
                    val src = byId[cand.id] ?: return@forEach
                    findings += src.copy(
                        categoryId = Categories.DUPLICATES, risk = Risk.REVIEW,
                        reason = "Zelfde inhoud (SHA-256) als een ouder bestand. Het oudste exemplaar blijft behouden voorgesteld; dit exemplaar is de kandidaat.",
                    )
                }
            }
        } else {
            incomplete = true
        }
        mediaItems.hashCode() // (ongebruikt; houdt analyse schoon)

        // 4) SAF-bomen (zelfgekozen mappen): report-only in v1.
        val trees = prefs.safTreeUris
        if (trees.isNotEmpty()) {
            onProgress(0.80f, "Zelfgekozen mappen doorzoeken…")
            scopes += "${trees.size} zelfgekozen map(pen)"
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
                            reason = d.reason + " Alleen rapportage in deze versie: ThorCleanUp verwijdert dit in deze versie niet.",
                            trashableViaMediaStore = false, localPath = null,
                            sourceType = SourceType.SAF,
                        )
                        is Decision.Never -> noteNever(
                            Finding(
                                id = doc.uri.toString(), name = name, displayPath = friendlySafPath(doc),
                                sizeBytes = size, modifiedMs = modified,
                                categoryId = d.categoryIdForNever(name), risk = Risk.NEVER, reason = d.reason,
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

        onProgress(1f, "Klaar.")
        // NOOIT-voorbeelden toevoegen (niet selecteerbaar) + dubbele ids weg.
        val all = (findings + neverSamples).distinctBy { it.id }
        ScanResult(
            findings = all,
            neverSkipped = neverCount,
            incomplete = incomplete,
            scopeText = scopes.joinToString(", "),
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
            root == context.externalCacheDir -> "externe cache van ThorCleanUp"
            root == context.codeCacheDir -> "code-cache van ThorCleanUp"
            else -> "cache van ThorCleanUp"
        }
        val rel = root?.let { f.absolutePath.removePrefix(it.absolutePath).trimStart('/') } ?: f.name
        return "$label/$rel"
    }

    private fun friendlySafPath(doc: DocumentFile): String {
        // Nooit content:// tonen: alleen de naam + (indien bekend) de oudermapnaam.
        val parentName = runCatching { doc.parentFile?.name }.getOrNull()
        val name = doc.name ?: "bestand"
        return if (parentName.isNullOrBlank() || parentName == name) name else "$parentName/$name"
    }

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
                                reason = decision.reason,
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
                                reason = decision.reason, trashableViaMediaStore = false,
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
