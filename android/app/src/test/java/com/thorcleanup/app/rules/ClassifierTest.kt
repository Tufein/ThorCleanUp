package com.thorcleanup.app.rules

import com.thorcleanup.app.Categories
import com.thorcleanup.app.Risk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassifierTest {
    private val now = 1_700_000_000_000L
    private fun daysAgo(d: Long) = now - d * 86_400_000L

    @Test fun dsStoreIsSafe() {
        val d = Classifier.classifyMediaStore(".DS_Store", "Download/", 100, daysAgo(1), null, false, now)
        assertTrue(d is Decision.Candidate && d.risk == Risk.SAFE && d.categoryId == Categories.JUNK_CROSS_OS)
    }

    @Test fun dbIsNever() {
        val d = Classifier.classifyMediaStore("notities.db", "Download/", 100, daysAgo(30), null, false, now)
        assertTrue(d is Decision.Never)
    }

    @Test fun pendingIsNever() {
        val d = Classifier.classifyMediaStore("video.mp4.crdownload", "Download/", 100, daysAgo(30), null, true, now)
        assertTrue(d is Decision.Never)
    }

    @Test fun tooYoungIsNever() {
        val d = Classifier.classifyMediaStore("script.bak", "Download/", 100, daysAgo(2), null, false, now)
        assertTrue(d is Decision.Never)
    }

    @Test fun rotatedLogOnlyArchived() {
        val live = Classifier.classifyMediaStore("app.log", "Download/", 100, daysAgo(90), null, false, now)
        assertTrue(!(live is Decision.Candidate && live.categoryId == Categories.ROTATED_LOGS))
        val archived = Classifier.classifyMediaStore("app.log.1", "Download/", 100, daysAgo(90), null, false, now)
        assertTrue(archived is Decision.Candidate && archived.risk == Risk.SAFE)
        val tooNew = Classifier.classifyMediaStore("app.log.1", "Download/", 100, daysAgo(3), null, false, now)
        assertTrue(tooNew is Decision.Never)
    }

    @Test fun androidDataIsNever() {
        val d = Classifier.classifyMediaStore("x.tmp", "Android/data/com.example/", 100, daysAgo(30), null, false, now)
        assertTrue(d is Decision.Never)
    }

    @Test fun keyIsNever() {
        val d = Classifier.classifyMediaStore("id_rsa", "Download/", 100, daysAgo(30), null, false, now)
        assertTrue(d is Decision.Never)
    }

    @Test fun editorJunkIsReview() {
        val d = Classifier.classifyMediaStore("a.tmp", "Download/", 100, daysAgo(20), null, false, now)
        assertTrue(d is Decision.Candidate && d.risk == Risk.REVIEW)
    }

    @Test fun duplicatesOldestKept() {
        val items = listOf(
            DupItem("new", 100, "hash1", daysAgo(10)),
            DupItem("oldest", 100, "hash1", daysAgo(100)),
            DupItem("mid", 100, "hash1", daysAgo(50)),
            DupItem("unique", 200, "hash2", daysAgo(5)),
            DupItem("zero", 0, "hash1", daysAgo(1)),
            DupItem("nohash", 300, null, daysAgo(1)),
        )
        val cand = duplicateCandidates(items).map { it.id }.toSet()
        assertEquals(setOf("new", "mid"), cand)
    }

    @Test fun safEmptyDirRootNeverCandidate() {
        val d = Classifier.classifySaf("leeg", true, true, 0, daysAgo(60), now, isTreeRoot = true)
        assertTrue(d is Decision.None)
        val d2 = Classifier.classifySaf("leeg", true, true, 0, daysAgo(60), now, isTreeRoot = false)
        assertTrue(d2 is Decision.Candidate && d2.categoryId == Categories.EMPTY_DIRS)
    }
}

class SettingsThresholdTest {
    private val now = 1_700_000_000_000L
    private fun daysAgo(d: Long) = now - d * 86_400_000L

    @Test fun effectiveIsMax() {
        val th = Thresholds(minAgeDaysSetting = 45)
        assertEquals(45, th.effectiveAgeDays(30))
        assertEquals(45, th.effectiveAgeDays(7))
        val th0 = Thresholds(minAgeDaysSetting = 0)
        assertEquals(30, th0.effectiveAgeDays(30))
        assertTrue(th.effectiveLargeSizeBytes() >= 1024L * 1024 * 1024)
        val thSize = Thresholds(minSizeMbSetting = 2048)
        assertEquals(2048L * 1024 * 1024, thSize.effectiveLargeSizeBytes())
    }

    @Test fun settingRaisesRotatedLogThreshold() {
        // Regel: 30 dagen; instelling 45 -> 40 dagen oud log is nu te nieuw (NOOIT).
        val th = Thresholds(minAgeDaysSetting = 45)
        val d = Classifier.classifyMediaStore("app.log.1", "Download/", 100, daysAgo(40), null, false, now, th)
        assertTrue(d is Decision.Never)
        val d2 = Classifier.classifyMediaStore("app.log.1", "Download/", 100, daysAgo(50), null, false, now, th)
        assertTrue(d2 is Decision.Candidate)
    }
}

class VersionCompareTest {
    @org.junit.Test fun equalNoUpdate() {
        org.junit.Assert.assertFalse(com.thorcleanup.app.update.vergelijkVersies("1.2.0", "1.2.0"))
        org.junit.Assert.assertFalse(com.thorcleanup.app.update.vergelijkVersies("v1.2", "1.2.0"))
    }
    @org.junit.Test fun newerPatch() {
        org.junit.Assert.assertTrue(com.thorcleanup.app.update.vergelijkVersies("v1.2.1", "1.2.0"))
    }
    @org.junit.Test fun newerMajor() {
        org.junit.Assert.assertTrue(com.thorcleanup.app.update.vergelijkVersies("v2.0.0", "1.9.9"))
    }
    @org.junit.Test fun garbageFalse() {
        org.junit.Assert.assertFalse(com.thorcleanup.app.update.vergelijkVersies("garbage", "1.2.0"))
        org.junit.Assert.assertFalse(com.thorcleanup.app.update.vergelijkVersies("v1.2.0", "garbage"))
    }
    @org.junit.Test fun olderFalse() {
        org.junit.Assert.assertFalse(com.thorcleanup.app.update.vergelijkVersies("v1.1.0", "1.2.0"))
    }
}

class LocaleFormatterTest {
    @org.junit.Test fun formatBytesLocaleSeparator() {
        val en = com.thorcleanup.app.formatBytes(1536, java.util.Locale.ENGLISH)
        val nl = com.thorcleanup.app.formatBytes(1536, java.util.Locale("nl", "NL"))
        val de = com.thorcleanup.app.formatBytes(1536, java.util.Locale.GERMAN)
        org.junit.Assert.assertTrue("EN should use dot: $en", en.contains("."))
        org.junit.Assert.assertTrue("NL should use comma: $nl", nl.contains(","))
        org.junit.Assert.assertTrue("DE should use comma: $de", de.contains(","))
    }
    @org.junit.Test fun languageTagMapping() {
        org.junit.Assert.assertEquals(com.thorcleanup.app.data.AppLanguage.NL, com.thorcleanup.app.data.AppLanguage.fromTag("nl"))
        org.junit.Assert.assertEquals(com.thorcleanup.app.data.AppLanguage.EN, com.thorcleanup.app.data.AppLanguage.fromTag("en"))
        org.junit.Assert.assertEquals(com.thorcleanup.app.data.AppLanguage.DE, com.thorcleanup.app.data.AppLanguage.fromTag("de"))
        org.junit.Assert.assertEquals(com.thorcleanup.app.data.AppLanguage.SYSTEM, com.thorcleanup.app.data.AppLanguage.fromTag(""))
        org.junit.Assert.assertEquals("nl", com.thorcleanup.app.data.AppLanguage.NL.tag)
    }
}

class NewCategoriesTest {
    private val now = 1_700_000_000_000L
    private fun daysAgo(d: Long) = now - d * 86_400_000L
    private val mib = 1024L * 1024

    @Test fun screenshotOldIsReview() {
        val d = Classifier.classifyMediaStore("Screenshot_1.png", "Pictures/Screenshots/", 1000, daysAgo(29), "image/png", false, now)
        assertTrue(d is Decision.Candidate && d.categoryId == Categories.SCREENSHOTS && d.risk == Risk.REVIEW)
    }

    @Test fun screenshotYoungIsNever() {
        val d = Classifier.classifyMediaStore("Screenshot_1.png", "Pictures/Screenshots/", 1000, daysAgo(28), "image/png", false, now)
        assertTrue(d is Decision.Never)
        val d2 = Classifier.classifyMediaStore("Screenshot_1.png", "Pictures/Screenshots/", 1000, daysAgo(3), "image/png", false, now)
        assertTrue(d2 is Decision.Never)
    }

    @Test fun largeVideo600mbOldIsReview() {
        val d = Classifier.classifyMediaStore("vid.mp4", "DCIM/Camera/", 600 * mib, daysAgo(31), "video/mp4", false, now)
        assertTrue(d is Decision.Candidate && d.categoryId == Categories.LARGE_VIDEOS && d.risk == Risk.REVIEW)
    }

    @Test fun largeVideoYoungIsNever() {
        val d = Classifier.classifyMediaStore("vid.mp4", "DCIM/Camera/", 600 * mib, daysAgo(30), "video/mp4", false, now)
        assertTrue(d is Decision.Never)
    }

    @Test fun hugeVideoOnlyLargeVideosNotLargeOld() {
        // >=1GiB video: alleen large_videos (volgorde expliciet vóór large_old).
        val d = Classifier.classifyMediaStore("vid.mkv", "Movies/", 1500 * mib, daysAgo(200), "video/x-matroska", false, now)
        assertTrue(d is Decision.Candidate && d.categoryId == Categories.LARGE_VIDEOS)
    }

    @Test fun oldDownloadIsReview() {
        val d = Classifier.classifyMediaStore("doc.pdf", "Download/", 1000, daysAgo(91), "application/pdf", false, now)
        assertTrue(d is Decision.Candidate && d.categoryId == Categories.OLD_DOWNLOADS && d.risk == Risk.REVIEW)
    }

    @Test fun youngDownloadNotCandidate() {
        val d = Classifier.classifyMediaStore("doc.pdf", "Download/", 1000, daysAgo(90), "application/pdf", false, now)
        assertTrue(d !is Decision.Candidate)
    }
}
