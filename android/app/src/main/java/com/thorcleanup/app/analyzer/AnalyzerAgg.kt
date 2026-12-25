package com.thorcleanup.app.analyzer

/** Pure aggregaties voor de opslag-analyzer (unit-testbaar zonder cursor/Android). */
object AnalyzerAgg {
    /** Eerste twee path-componenten, bijv. "DCIM/Camera/2024/x.jpg" -> "DCIM/Camera". */
    fun firstTwoComponents(path: String): String {
        val parts = path.replace('\\', '/').trim('/').split('/').filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "(root)"
            parts.size == 1 -> parts[0]
            else -> parts[0] + "/" + parts[1]
        }
    }

    /** Som per eerste-2-componenten uit ruwe (pad, bytes)-rijen, aflopend, top [n]. */
    fun topFolders(rows: List<Pair<String, Long>>, n: Int = 10): List<Pair<String, Long>> =
        topN(rows.map { firstTwoComponents(it.first) to it.second }, n)

    /** Som per sleutel, aflopend gesorteerd, top [n]. */
    fun topN(rows: List<Pair<String, Long>>, n: Int = 10): List<Pair<String, Long>> =
        rows.groupBy({ it.first }, { it.second })
            .map { (k, v) -> k to v.sum() }
            .sortedByDescending { it.second }
            .take(n)
}
