package com.thorcleanup.app.rules

import com.thorcleanup.app.analyzer.AnalyzerAgg
import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyzerAggTest {
    @Test fun firstTwoComponents() {
        assertEquals("DCIM/Camera", AnalyzerAgg.firstTwoComponents("DCIM/Camera/2024/x.jpg"))
        assertEquals("Pictures", AnalyzerAgg.firstTwoComponents("Pictures/"))
        assertEquals("(root)", AnalyzerAgg.firstTwoComponents(""))
        assertEquals("Download", AnalyzerAgg.firstTwoComponents("Download/"))
    }

    @Test fun topFoldersSumsAndSorts() {
        val rows = listOf(
            "DCIM/Camera/" to 100L,
            "DCIM/Camera/" to 50L,
            "Pictures/Screenshots/" to 40L,
            "Download/" to 200L,
            "DCIM/Screenshots/" to 10L,
        )
        val top = AnalyzerAgg.topFolders(rows, 10)
        assertEquals(
            listOf("Download" to 200L, "DCIM/Camera" to 150L, "Pictures/Screenshots" to 40L, "DCIM/Screenshots" to 10L),
            top,
        )
    }

    @Test fun topNTruncates() {
        val rows = listOf("a" to 1L, "b" to 5L, "c" to 3L)
        assertEquals(listOf("b" to 5L, "c" to 3L), AnalyzerAgg.topN(rows, 2))
    }
}
