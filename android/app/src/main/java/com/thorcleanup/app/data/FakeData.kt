package com.thorcleanup.app.data

import androidx.annotation.StringRes
import com.thorcleanup.app.Categories
import com.thorcleanup.app.Finding
import com.thorcleanup.app.R
import com.thorcleanup.app.Risk
import com.thorcleanup.app.SourceType

/** Fake examples for example-preview mode. Nothing is touched. */
fun fakeFindings(nowMs: Long): List<Finding> {
    fun daysAgo(d: Long) = nowMs - d * 86_400_000L
    fun f(
        id: String, name: String, path: String, size: Long, modified: Long,
        cat: String, risk: Risk, @StringRes reasonRes: Int, reasonArgs: List<Any> = emptyList(),
        trashable: Boolean = true, source: SourceType = SourceType.MEDIASTORE, local: String? = null,
    ) = Finding("content://fake/$id", name, path, size, modified, cat, risk, reasonRes, reasonArgs, 0, trashable, local, source)

    return listOf(
        f("1", "cache-voorbeeld.tmp", "ThorCleanUp cache/example.tmp", 12_000, daysAgo(2), Categories.OWN_CACHE, Risk.SAFE, R.string.reason_own_cache, trashable = false, source = SourceType.OWN_CACHE, local = "/fake/cache"),
        f("2", "thumb_1234.jpg", "DCIM/.thumbnails/thumb_1234.jpg", 45_000, daysAgo(60), Categories.THUMBNAILS, Risk.SAFE, R.string.reason_thumbnail, trashable = false, source = SourceType.HIERARCHY_FILE, local = "/fake/thumb"),
        f("3", ".DS_Store", "Downloads/.DS_Store", 6_144, daysAgo(5), Categories.JUNK_CROSS_OS, Risk.SAFE, R.string.reason_cross_os, listOf(".DS_Store")),
        f("4", "Thumbs.db", "Pictures/Thumbs.db", 18_432, daysAgo(40), Categories.JUNK_CROSS_OS, Risk.SAFE, R.string.reason_cross_os, listOf("Thumbs.db")),
        f("5", "app.log.1", "Downloads/app.log.1", 2_100_000, daysAgo(45), Categories.ROTATED_LOGS, Risk.SAFE, R.string.reason_rotated_log_saf, listOf(30)),
        f("6", "notitie.txt~", "Downloads/notitie.txt~", 3_300, daysAgo(20), Categories.JUNK_EDITOR, Risk.REVIEW, R.string.reason_editor, listOf(7)),
        f("7", "script.bak", "Downloads/script.bak", 9_800, daysAgo(12), Categories.JUNK_EDITOR, Risk.REVIEW, R.string.reason_editor, listOf(7)),
        f("8", "desktop.ini", "DCIM/desktop.ini", 540, daysAgo(90), Categories.DESKTOP_INI, Risk.REVIEW, R.string.reason_desktop_ini),
        f("9", "video.mp4.crdownload", "Downloads/video.mp4.crdownload", 540_000_000, daysAgo(15), Categories.PARTIAL_DOWNLOADS, Risk.REVIEW, R.string.reason_partial, listOf(7)),
        f("10", "IMG_2041.jpg", "DCIM/Camera/IMG_2041.jpg", 4_200_000, daysAgo(200), Categories.DUPLICATES, Risk.REVIEW, R.string.reason_duplicate),
        f("11", "grote-video.mkv", "Downloads/grote-video.mkv", 1_500_000_000, daysAgo(180), Categories.LARGE_OLD, Risk.REVIEW, R.string.reason_large, listOf(1024, 90)),
        f("12", "oude-app.apk", "Downloads/oude-app.apk", 86_000_000, daysAgo(200), Categories.OLD_APKS, Risk.REVIEW, R.string.reason_apk, listOf(90)),
        f("13", "lege-map-voorbeeld", "Documents/lege-map-voorbeeld", 0, daysAgo(60), Categories.EMPTY_DIRS, Risk.REVIEW, R.string.reason_empty_dir, listOf(30), trashable = false, source = SourceType.SAF),
        f("14", "node_modules", "Projects/app/node_modules", 0, daysAgo(100), Categories.DEV_ARTIFACTS, Risk.REVIEW, R.string.reason_dev_dir, listOf("node_modules"), trashable = false, source = SourceType.SAF),
        f("19", "Screenshot_voorbeeld.png", "Pictures/Screenshots/Screenshot_voorbeeld.png", 2_800_000, daysAgo(60), Categories.SCREENSHOTS, Risk.REVIEW, R.string.reason_screenshot, listOf(28)),
        f("20", "vakantie-video.mp4", "DCIM/Camera/vakantie-video.mp4", 640_000_000, daysAgo(120), Categories.LARGE_VIDEOS, Risk.REVIEW, R.string.reason_large_video, listOf(500, 30)),
        f("21", "oud-bestand.pdf", "Download/oud-bestand.pdf", 4_500_000, daysAgo(200), Categories.OLD_DOWNLOADS, Risk.REVIEW, R.string.reason_old_download, listOf(90)),
        f("22", "IMG_2041-kopie.jpg", "DCIM/Camera/IMG_2041-kopie.jpg", 4_100_000, daysAgo(190), Categories.PERCEPTUAL_DUPLICATES, Risk.REVIEW, R.string.reason_perceptual),
        f("15", "notities.db", "Downloads/notities.db", 120_000, daysAgo(3), Categories.JUNK_EDITOR, Risk.NEVER, R.string.fake_never_db),
        f("16", "sleutel.pem", "Downloads/sleutel.pem", 1_700, daysAgo(30), Categories.JUNK_EDITOR, Risk.NEVER, R.string.fake_never_key),
        f("17", "foto.jpg", "DCIM/Camera/foto.jpg", 3_900_000, daysAgo(1), Categories.JUNK_EDITOR, Risk.NEVER, R.string.fake_never_young),
        f("18", "Cookies", "Downloads/Cookies", 50_000, daysAgo(50), Categories.JUNK_EDITOR, Risk.NEVER, R.string.fake_never_browser),
    )
}
