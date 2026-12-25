package com.thorcleanup.app.rules

import com.thorcleanup.app.scanner.PerceptualHash
import com.thorcleanup.app.scanner.PerceptualItem
import com.thorcleanup.app.scanner.perceptualDuplicateCandidates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PerceptualHashTest {
    private fun pattern(f: (x: Int, y: Int) -> Int): List<Int> =
        (0 until 8).flatMap { y -> (0 until 9).map { x -> f(x, y) } }

    @Test fun increasingGivesZero() {
        // Elke rij stijgend: pixel[x] > pixel[x+1] nooit waar -> hash 0.
        val h = PerceptualHash.dHashFromGray(pattern { x, _ -> x * 10 })
        assertEquals(0L, h)
    }

    @Test fun decreasingGivesAllOnes() {
        val h = PerceptualHash.dHashFromGray(pattern { x, _ -> 100 - x * 10 })
        assertEquals(-1L, h)
    }

    @Test fun alternatingPattern() {
        // x even=255, oneven=0: bit=1 voor x even (0,2,4,6), 0 voor x oneven -> per rij 10101010-bin = 0xAA...
        val h = PerceptualHash.dHashFromGray(pattern { x, _ -> if (x % 2 == 0) 255 else 0 })
        assertEquals(java.lang.Long.parseUnsignedLong("AAAAAAAAAAAAAAAA", 16), h)
    }

    @Test fun hammingDistances() {
        assertEquals(0, PerceptualHash.hamming(0L, 0L))
        assertEquals(1, PerceptualHash.hamming(0L, 1L))
        assertEquals(64, PerceptualHash.hamming(0L, -1L))
        assertEquals(4, PerceptualHash.hamming(0b1010L, 0b0101L))
    }

    @Test fun similarGroupedDissimilarNot() {
        val base = PerceptualHash.dHashFromGray(pattern { x, _ -> if (x % 2 == 0) 255 else 0 })
        val near = base xor 0b111L // afstand 3
        val far = PerceptualHash.dHashFromGray(pattern { x, _ -> 100 - x * 10 })
        val groups = PerceptualHash.groups(listOf("a" to base, "b" to near, "c" to far))
        assertEquals(1, groups.size)
        assertEquals(setOf("a", "b"), groups[0].toSet())
    }

    @Test fun oldestKeptRestCandidates() {
        val base = PerceptualHash.dHashFromGray(pattern { x, _ -> if (x % 2 == 0) 255 else 0 })
        val items = listOf(
            PerceptualItem("new", base, 3000),
            PerceptualItem("oldest", base, 1000),
            PerceptualItem("mid", base xor 1L, 2000),
            PerceptualItem("unique", 12345L, 500),
        )
        val cand = perceptualDuplicateCandidates(items).map { it.id }.toSet()
        assertEquals(setOf("new", "mid"), cand)
    }

    @Test fun groupCappedAtTen() {
        val base = PerceptualHash.dHashFromGray(pattern { x, _ -> x })
        val items = (0 until 15).map { PerceptualItem("i$it", base, it.toLong() * 1000) }
        val groups = PerceptualHash.groups(items.map { it.id to it.hash })
        assertTrue(groups.all { it.size <= 10 })
        val cand = perceptualDuplicateCandidates(items)
        assertTrue(cand.size <= 9)
    }

    @Test(expected = IllegalArgumentException::class)
    fun wrongSizeRejected() {
        PerceptualHash.dHashFromGray(listOf(1, 2, 3))
    }
}
