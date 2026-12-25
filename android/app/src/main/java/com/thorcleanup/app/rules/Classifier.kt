package com.thorcleanup.app.rules

import com.thorcleanup.app.Categories
import com.thorcleanup.app.Risk
import com.thorcleanup.app.ageDays

/**
 * Pure regels: geen Android-framework. Zo is alle kernlogica unit-testbaar.
 *
 * Principe: denylist wint altijd. NOOIT-items komen nooit als selecteerbare
 * finding terug; ze worden als [Decision.Never] gerapporteerd zodat de
 * scanner ze kan tellen (en hooguit als niet-selecteerbare voorbeeldrij).
 */
data class Thresholds(
    val minAgeRotatedDays: Int = 30,
    val minAgeEditorDays: Int = 7,
    val minAgePartialDays: Int = 7,
    val minAgeEmptyDays: Int = 30,
    val minAgeApkDays: Int = 90,
    val minAgeLargeDays: Int = 90,
    val minSizeLargeBytes: Long = 1024L * 1024 * 1024, // 1 GiB
    val minAgeDaysSetting: Int = 0, // 0 = regelstandaard
    val minSizeMbSetting: Int = 0, // 0 = regelstandaard
) {
    /** Een instelling mag een regelminimum alleen verhogen: effectief = max(regel, instelling). */
    fun effectiveAgeDays(ruleDays: Int): Int = maxOf(ruleDays, minAgeDaysSetting)
    fun effectiveLargeSizeBytes(): Long =
        maxOf(minSizeLargeBytes, minSizeMbSetting.toLong() * 1024 * 1024)
}

sealed interface Decision {
    /** Selecteerbare finding-categorie. */
    data class Candidate(val categoryId: String, val risk: Risk, val reason: String) : Decision
    /** NOOIT: nooit selecteerbaar. [reason] is de uitleg voor de teller/sheet. */
    data class Never(val reason: String) : Decision
    /** Geen finding (past bij geen regel, of uitgesloten door gebruiker). */
    data object None : Decision
}

object Classifier {

    private val BROWSER_PRIVATE_NAMES = setOf("History", "Cookies", "Login Data", "Web Data")
    private val DB_SUFFIXES = listOf(".db", ".sqlite", ".sqlite3", "-wal", "-shm")
    private val KEY_NAMES = listOf("id_rsa", "id_ed25519", "credentials")
    private val DEV_DIR_NAMES = setOf("node_modules", ".venv", "__pycache__", "dist", "target", ".next")

    fun isNeverPath(pathFragment: String): Boolean {
        val p = pathFragment.replace('\\', '/')
        return p.contains("Android/data/") || p.contains("Android/obb/") ||
            p.startsWith("Android/data") || p.startsWith("Android/obb")
    }

    fun isNeverName(name: String): Boolean {
        val n = name.lowercase()
        if (BROWSER_PRIVATE_NAMES.any { it.equals(name, ignoreCase = true) }) return true
        if (DB_SUFFIXES.any { n.endsWith(it) }) return true
        if (n.endsWith(".pem") || n.endsWith(".key")) return true
        if (KEY_NAMES.any { n.startsWith(it) }) return true
        return false
    }

    fun isDevArtifactDir(name: String): Boolean = name in DEV_DIR_NAMES

    private fun rotatedLog(name: String): Boolean {
        val n = name.lowercase()
        return Regex("""\.log\.\d+$""").containsMatchIn(n) || n.endsWith(".log.gz") ||
            Regex("""\.log\.\d{4}.*$""").containsMatchIn(n)
    }

    private fun editorJunk(name: String): Boolean {
        val n = name.lowercase()
        return n.endsWith(".tmp") || n.endsWith(".bak") || n.endsWith("~") ||
            n.endsWith(".swp") || n.endsWith(".swo") || n.endsWith(".orig") || n.endsWith(".rej")
    }

    private fun crossOsJunk(name: String): Boolean =
        name == ".DS_Store" || name.equals("Thumbs.db", ignoreCase = true) || name.startsWith("._")

    private fun partialDownload(name: String): Boolean {
        val n = name.lowercase()
        return n.endsWith(".crdownload") || n.endsWith(".part") || n.endsWith(".download")
    }

    /**
     * Classificeer een MediaStore-item (Downloads/Files e.d.).
     * Volgorde is bewust: NOOIT-checks eerst, dan expliciete junk-regels
     * (zonder leeftijdseis), daarna de rest met leeftijdseis.
     */
    fun classifyMediaStore(
        name: String,
        relativePath: String,
        sizeBytes: Long,
        modifiedMs: Long,
        mimeType: String?,
        isPending: Boolean,
        nowMs: Long,
        thresholds: Thresholds = Thresholds(),
        excludedNames: Set<String> = emptySet(),
    ): Decision {
        if (isPending) return Decision.Never("Download nog bezig (IS_PENDING) — nooit aanraken.")
        if (isNeverPath(relativePath)) return Decision.Never("Staat in Android/data of Android/obb — appsgegevens, nooit aanraken.")
        if (isNeverName(name)) return Decision.Never("Bestandstype uit de denylist (database, sleutel of browserprivé) — nooit aanraken.")
        if (excludedNames.any { it.equals(name, ignoreCase = true) || relativePath.split('/').any { s -> s.equals(it, ignoreCase = true) } }) {
            return Decision.None // door gebruiker uitgesloten
        }

        val age = ageDays(modifiedMs, nowMs)

        // Expliciete junk-regels: geen leeftijdseis (zoals thumbnails in de spec).
        if (crossOsJunk(name)) {
            return Decision.Candidate(Categories.JUNK_CROSS_OS, Risk.SAFE, "Rommel van een ander besturingssysteem (${name}); veilig te verwijderen.")
        }

        // rotated logs: alleen gearchiveerde logs, nooit een lopend .log-bestand.
        if (rotatedLog(name)) {
            val need = thresholds.effectiveAgeDays(thresholds.minAgeRotatedDays)
            return if (age >= need) Decision.Candidate(
                Categories.ROTATED_LOGS, Risk.SAFE,
                "Geroteerd logbestand ouder dan $need dagen; het originele log blijft intact."
            ) else Decision.Never("Geroteerd log jonger dan $need dagen — te nieuw om mee te nemen.")
        }

        if (partialDownload(name)) {
            val need = thresholds.effectiveAgeDays(thresholds.minAgePartialDays)
            return if (age >= need) Decision.Candidate(
                Categories.PARTIAL_DOWNLOADS, Risk.REVIEW,
                "Onvolledige download van meer dan $need dagen oud. Controleer eerst of je het bestand nog nodig hebt."
            ) else Decision.Never("Onvolledige download jonger dan $need dagen — mogelijk nog in gebruik.")
        }

        if (editorJunk(name)) {
            val need = thresholds.effectiveAgeDays(thresholds.minAgeEditorDays)
            return if (age >= need) Decision.Candidate(
                Categories.JUNK_EDITOR, Risk.REVIEW,
                "Editor-rommel ouder dan $need dagen. Dit kan je laatste goede kopie zijn — controleer het eerst."
            ) else Decision.Never("Editor-bestand jonger dan $need dagen — te nieuw.")
        }

        val nameLower = name.lowercase()
        if (nameLower == "desktop.ini") {
            return if (age >= 7) Decision.Candidate(
                Categories.DESKTOP_INI, Risk.REVIEW,
                "Windows-desktop.ini; hoort niet op een telefoon thuis, maar controleer de map eerst."
            ) else Decision.Never("Jonger dan 7 dagen — te nieuw om mee te nemen.")
        }

        val isApk = mimeType == "application/vnd.android.package-archive" || nameLower.endsWith(".apk")
        if (isApk && (relativePath.contains("Download", ignoreCase = true) || relativePath.isBlank())) {
            val need = thresholds.effectiveAgeDays(thresholds.minAgeApkDays)
            return if (age >= need) Decision.Candidate(
                Categories.OLD_APKS, Risk.REVIEW,
                "APK-installer ouder dan $need dagen in Downloads. Bewaar alleen wat je echt nog wilt installeren."
            ) else Decision.Never("APK jonger dan $need dagen — te nieuw om mee te nemen.")
        }

        if (sizeBytes >= thresholds.effectiveLargeSizeBytes()) {
            val need = thresholds.effectiveAgeDays(thresholds.minAgeLargeDays)
            return if (age >= need) Decision.Candidate(
                Categories.LARGE_OLD, Risk.REVIEW,
                "Groter dan ${thresholds.effectiveLargeSizeBytes() / (1024 * 1024)} MB én ouder dan $need dagen."
            ) else Decision.Never("Groot maar jonger dan $need dagen — te nieuw om mee te nemen.")
        }

        // Algemene NEVER-regel: jonger dan 7 dagen nooit (behalve junk hierboven).
        if (age < 7) return Decision.Never("Jonger dan 7 dagen — ThorCleanUp neemt het niet mee.")
        return Decision.None
    }

    /** Classificeer een SAF-item (zelfgekozen map). Altijd report-only in v1. */
    fun classifySaf(
        name: String,
        isDirectory: Boolean,
        isEmptyDir: Boolean,
        sizeBytes: Long,
        modifiedMs: Long,
        nowMs: Long,
        isTreeRoot: Boolean = false,
        thresholds: Thresholds = Thresholds(),
        excludedNames: Set<String> = emptySet(),
    ): Decision {
        if (isNeverName(name)) return Decision.Never("Bestandstype uit de denylist (database, sleutel of browserprivé) — nooit aanraken.")
        if (excludedNames.any { it.equals(name, ignoreCase = true) }) return Decision.None
        val age = ageDays(modifiedMs, nowMs)

        if (isDirectory) {
            if (isDevArtifactDir(name)) {
                return Decision.Candidate(
                    Categories.DEV_ARTIFACTS, Risk.REVIEW,
                    "Ontwikkelmap ($name). ThorCleanUp telt en rapporteert alleen; verwijderen gebeurt hier niet."
                )
            }
            if (isEmptyDir && !isTreeRoot) {
                val need = thresholds.effectiveAgeDays(thresholds.minAgeEmptyDays)
                return if (age >= need) Decision.Candidate(
                    Categories.EMPTY_DIRS, Risk.REVIEW,
                    "Lege map ouder dan $need dagen (de gekozen map zelf wordt nooit meegenomen)."
                ) else Decision.Never("Lege map jonger dan $need dagen — te nieuw.")
            }
            return Decision.None
        }

        if (crossOsJunk(name)) {
            return Decision.Candidate(Categories.JUNK_CROSS_OS, Risk.SAFE, "Rommel van een ander besturingssysteem (${name}); veilig te verwijderen.")
        }
        if (rotatedLog(name)) {
            val need = thresholds.effectiveAgeDays(thresholds.minAgeRotatedDays)
            return if (age >= need) Decision.Candidate(
                Categories.ROTATED_LOGS, Risk.SAFE,
                "Geroteerd logbestand ouder dan $need dagen; een lopend .log-bestand wordt nooit meegenomen."
            ) else Decision.Never("Geroteerd log jonger dan $need dagen — te nieuw om mee te nemen.")
        }
        if (editorJunk(name)) {
            val need = thresholds.effectiveAgeDays(thresholds.minAgeEditorDays)
            return if (age >= need) Decision.Candidate(
                Categories.JUNK_EDITOR, Risk.REVIEW,
                "Editor-rommel ouder dan $need dagen. Dit kan je laatste goede kopie zijn — controleer het eerst."
            ) else Decision.Never("Editor-bestand jonger dan $need dagen — te nieuw.")
        }
        if (name.equals("desktop.ini", ignoreCase = true)) {
            return if (age >= 7) Decision.Candidate(
                Categories.DESKTOP_INI, Risk.REVIEW,
                "Windows-desktop.ini; hoort niet op een telefoon thuis, maar controleer de map eerst."
            ) else Decision.Never("Jonger dan 7 dagen — te nieuw om mee te nemen.")
        }
        return Decision.None
    }

    /** Thumbnail-regel (all-files): SAFE boven de drempel. */
    fun isThumbnailCandidate(ageDaysValue: Long, thresholds: Thresholds = Thresholds()): Boolean =
        ageDaysValue >= thresholds.effectiveAgeDays(thresholds.minAgeThumbnailDaysForThumbs())

    private fun Thresholds.minAgeThumbnailDaysForThumbs(): Int = 30
}

data class DupItem(val id: String, val sizeBytes: Long, val hash: String?, val modifiedMs: Long)

/**
 * Pure duplicatenlogica: groepeer op (size, hash), oudste (modified asc,
 * eerste) in elke groep is het behoud-voorstel en wordt NIET kandidaat.
 * Retourneert alleen de REVIEW-kandidaten.
 */
fun duplicateCandidates(items: List<DupItem>): List<DupItem> {
    return items
        .filter { it.sizeBytes > 0 && !it.hash.isNullOrBlank() }
        .groupBy { it.sizeBytes to it.hash }
        .values
        .filter { it.size >= 2 }
        .flatMap { group ->
            group.sortedWith(compareBy({ it.modifiedMs }, { it.id })).drop(1)
        }
}
