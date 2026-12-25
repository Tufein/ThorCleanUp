package com.thorcleanup.app.scanner

/**
 * Pure dHash-logica (geen Android-framework): unit-testbaar met synthetische
 * 9x8-grijswaardenpatronen. REVIEW-only: kandidaten worden nooit automatisch
 * verplaatst en de oudste in elke groep is het behoud-voorstel.
 */
object PerceptualHash {
    /** pixels9x8: 72 grijswaarden, rij-major (9 breed, 8 hoog). Bit = pixel[x] > pixel[x+1]. */
    fun dHashFromGray(pixels9x8: List<Int>): Long {
        require(pixels9x8.size == 72) { "dHash needs exactly 72 pixels (9x8), got ${pixels9x8.size}" }
        var hash = 0L
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                hash = hash shl 1
                if (pixels9x8[y * 9 + x] > pixels9x8[y * 9 + x + 1]) hash = hash or 1L
            }
        }
        return hash
    }

    fun hamming(a: Long, b: Long): Int = java.lang.Long.bitCount(a xor b)

    /** Union-find groepering: verbind hashes met afstand <= maxDistance; groepen blijven <= maxGroupSize. */
    fun groups(items: List<Pair<String, Long>>, maxDistance: Int = 10, maxGroupSize: Int = 10): List<List<String>> {
        if (items.size < 2) return emptyList()
        val parent = IntArray(items.size) { it }
        fun find(i: Int): Int {
            var r = i
            while (parent[r] != r) r = parent[r]
            var c = i
            while (parent[c] != r) { val n = parent[c]; parent[c] = r; c = n }
            return r
        }
        for (i in items.indices) for (j in i + 1 until items.size) {
            if (hamming(items[i].second, items[j].second) <= maxDistance) {
                val a = find(i); val b = find(j)
                if (a != b) parent[a] = b
            }
        }
        return items.indices.groupBy { find(it) }.values
            .map { group -> group.map { items[it].first } }
            .filter { it.size >= 2 }
            .map { it.take(maxGroupSize) }
    }
}

data class PerceptualItem(val id: String, val hash: Long, val modifiedMs: Long)

/** Oudste per groep behouden (voorstel); rest zijn REVIEW-kandidaten. Groep maximaal 10. */
fun perceptualDuplicateCandidates(items: List<PerceptualItem>, maxDistance: Int = 10): List<PerceptualItem> {
    val byId = items.associateBy { it.id }
    val out = mutableListOf<PerceptualItem>()
    for (group in PerceptualHash.groups(items.map { it.id to it.hash }, maxDistance)) {
        val sorted = group.mapNotNull { byId[it] }.sortedWith(compareBy({ it.modifiedMs }, { it.id }))
        out += sorted.drop(1)
    }
    return out
}
