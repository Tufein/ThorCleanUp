package com.thorcleanup.app.data

import com.thorcleanup.app.Categories
import com.thorcleanup.app.Finding
import com.thorcleanup.app.Risk
import com.thorcleanup.app.SourceType

/** Nepvoorbeelden voor de voorbeeldweergavemodus. Er wordt niets aangeraakt. */
fun fakeFindings(nowMs: Long): List<Finding> {
    fun daysAgo(d: Long) = nowMs - d * 86_400_000L
    fun f(
        id: String, name: String, path: String, size: Long, modified: Long,
        cat: String, risk: Risk, reason: String, trashable: Boolean = true,
        source: SourceType = SourceType.MEDIASTORE, local: String? = null,
    ) = Finding("content://fake/$id", name, path, size, modified, cat, risk, reason, trashable, local, source)

    return listOf(
        f("1", "cache-voorbeeld.tmp", "cache van ThorCleanUp/voorbeeld.tmp", 12_000, daysAgo(2), Categories.OWN_CACHE, Risk.SAFE, "Cache van ThorCleanUp zelf (voorbeeld). Wordt direct verwijderd (opnieuw aan te maken).", trashable = false, source = SourceType.OWN_CACHE, local = "/fake/cache"),
        f("2", "thumb_1234.jpg", "DCIM/.thumbnails/thumb_1234.jpg", 45_000, daysAgo(60), Categories.THUMBNAILS, Risk.SAFE, "Miniatuurweergave ouder dan 30 dagen (voorbeeld). Wordt direct verwijderd (opnieuw aan te maken).", trashable = false, source = SourceType.HIERARCHY_FILE, local = "/fake/thumb"),
        f("3", ".DS_Store", "Downloads/.DS_Store", 6_144, daysAgo(5), Categories.JUNK_CROSS_OS, Risk.SAFE, "Rommel van een ander besturingssysteem (.DS_Store); veilig te verwijderen."),
        f("4", "Thumbs.db", "Pictures/Thumbs.db", 18_432, daysAgo(40), Categories.JUNK_CROSS_OS, Risk.SAFE, "Rommel van een ander besturingssysteem (Thumbs.db); veilig te verwijderen."),
        f("5", "app.log.1", "Downloads/app.log.1", 2_100_000, daysAgo(45), Categories.ROTATED_LOGS, Risk.SAFE, "Geroteerd logbestand ouder dan 30 dagen (voorbeeld); een lopend .log-bestand wordt nooit meegenomen."),
        f("6", "notitie.txt~", "Downloads/notitie.txt~", 3_300, daysAgo(20), Categories.JUNK_EDITOR, Risk.REVIEW, "Editor-rommel ouder dan 7 dagen. Dit kan je laatste goede kopie zijn — controleer het eerst."),
        f("7", "script.bak", "Downloads/script.bak", 9_800, daysAgo(12), Categories.JUNK_EDITOR, Risk.REVIEW, "Editor-rommel ouder dan 7 dagen. Dit kan je laatste goede kopie zijn — controleer het eerst."),
        f("8", "desktop.ini", "DCIM/desktop.ini", 540, daysAgo(90), Categories.DESKTOP_INI, Risk.REVIEW, "Windows-desktop.ini; hoort niet op een telefoon thuis, maar controleer de map eerst."),
        f("9", "video.mp4.crdownload", "Downloads/video.mp4.crdownload", 540_000_000, daysAgo(15), Categories.PARTIAL_DOWNLOADS, Risk.REVIEW, "Onvolledige download van meer dan 7 dagen oud (voorbeeld)."),
        f("10", "IMG_2041.jpg", "DCIM/Camera/IMG_2041.jpg", 4_200_000, daysAgo(200), Categories.DUPLICATES, Risk.REVIEW, "Zelfde inhoud (SHA-256) als een ouder bestand (voorbeeld). Het oudste exemplaar blijft behouden voorgesteld."),
        f("11", "grote-video.mkv", "Downloads/grote-video.mkv", 1_500_000_000, daysAgo(180), Categories.LARGE_OLD, Risk.REVIEW, "Groter dan 1024 MB én ouder dan 90 dagen (voorbeeld)."),
        f("12", "oude-app.apk", "Downloads/oude-app.apk", 86_000_000, daysAgo(200), Categories.OLD_APKS, Risk.REVIEW, "APK-installer ouder dan 90 dagen in Downloads (voorbeeld)."),
        f("13", "lege-map-voorbeeld", "MijnDocumenten/lege-map-voorbeeld", 0, daysAgo(60), Categories.EMPTY_DIRS, Risk.REVIEW, "Lege map ouder dan 30 dagen in een zelfgekozen map (voorbeeld). Alleen rapportage in deze versie.", trashable = false, source = SourceType.SAF),
        f("14", "node_modules", "Projecten/app/node_modules", 0, daysAgo(100), Categories.DEV_ARTIFACTS, Risk.REVIEW, "Ontwikkelmap (node_modules) in een zelfgekozen map (voorbeeld). ThorCleanUp telt alleen; verwijderen gebeurt hier niet.", trashable = false, source = SourceType.SAF),
        f("15", "notities.db", "Downloads/notities.db", 120_000, daysAgo(3), Categories.JUNK_EDITOR, Risk.NEVER, "Database (*.db) — denylist. NOOIT selecteerbaar."),
        f("16", "sleutel.pem", "Downloads/sleutel.pem", 1_700, daysAgo(30), Categories.JUNK_EDITOR, Risk.NEVER, "Sleutelbestand (*.pem) — denylist. NOOIT selecteerbaar."),
        f("17", "foto.jpg", "DCIM/Camera/foto.jpg", 3_900_000, daysAgo(1), Categories.JUNK_EDITOR, Risk.NEVER, "Jonger dan 7 dagen — ThorCleanUp neemt het niet mee. NOOIT selecteerbaar."),
        f("18", "Cookies", "Downloads/Cookies", 50_000, daysAgo(50), Categories.JUNK_EDITOR, Risk.NEVER, "Browserprivénaam (Cookies) — denylist. NOOIT selecteerbaar."),
    )
}
