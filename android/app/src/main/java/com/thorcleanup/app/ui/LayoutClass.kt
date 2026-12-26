package com.thorcleanup.app.ui

/** Breedteklassen puur op GEMETEN windowbreedte (dp) — nooit op toestelmodel. */
enum class BreedteKlasse { COMPACT, MEDIUM, EXPANDED }

fun breedteKlasse(widthDp: Int): BreedteKlasse = when {
    widthDp >= 840 -> BreedteKlasse.EXPANDED
    widthDp >= 600 -> BreedteKlasse.MEDIUM
    else -> BreedteKlasse.COMPACT
}

/** Railbreedte bij >=600dp; contentbreedte = windowbreedte min rail. */
fun contentBreedteDp(windowWidthDp: Int): Int =
    if (windowWidthDp >= 600) windowWidthDp - 80 else windowWidthDp

/** Twee panelen alleen als content na rail >=560dp en fontScale <1.5. */
fun tweePanelen(windowWidthDp: Int, fontScale: Float): Boolean =
    contentBreedteDp(windowWidthDp) >= 560 && fontScale < 1.5f
