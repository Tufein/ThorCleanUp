package com.thorcleanup.app.update

/** Pure version comparison: strip leading 'v', numeric dot-parts, missing parts = 0, malformed -> false. */
fun isNewerVersion(latestTag: String, currentVersionName: String): Boolean {
    val a = parseVersion(latestTag) ?: return false
    val b = parseVersion(currentVersionName) ?: return false
    val n = maxOf(a.size, b.size)
    for (i in 0 until n) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

/** Returns true if [a] parses and is newer than [b] (alias used by tests/UI naming). */
fun vergelijkVersies(latestTag: String, currentVersionName: String): Boolean =
    isNewerVersion(latestTag, currentVersionName)

private fun parseVersion(raw: String): List<Int>? {
    val cleaned = raw.trim().removePrefix("v").removePrefix("V")
    if (cleaned.isEmpty()) return null
    val parts = cleaned.split(".")
    val out = mutableListOf<Int>()
    for (part in parts) {
        if (part.isEmpty()) return null
        val digits = part.takeWhile { it.isDigit() }
        if (digits.isEmpty() || digits.length != part.length) return null
        out += digits.toIntOrNull() ?: return null
    }
    return out
}

fun compareVersions(latestTag: String, currentVersionName: String): Int {
    val a = parseVersion(latestTag) ?: return -1
    val b = parseVersion(currentVersionName) ?: return -1
    val n = maxOf(a.size, b.size)
    for (i in 0 until n) {
        val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
        if (x != y) return x.compareTo(y)
    }
    return 0
}
