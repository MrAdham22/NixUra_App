package com.adhamelgendy.nixura.domain.reward

/**
 * The 18 painted constellations (art in `composeResources/drawable/constellation_<id>.webp`, 1200 × 675).
 * Each one holds only the stars and lines of its real constellation as painted in the picture, never the extra glints:
 * star positions are percentages of the picture (x, y), lines join star indexes. Star 0 is where lighting starts.
 * Orion has no painting yet; add it here (and to [ConstellationCatalog.quitSky]) when it arrives.
 */
enum class ConstellationId(val stars: List<Star>, lineSpec: String) {
    LITTLE_BEAR(s(32.4f, 49.3f, 19.8f, 28.6f, 20.2f, 42.4f, 24.9f, 47.3f, 41.8f, 48.0f, 49.2f, 56.3f, 60.1f, 45.5f, 64.0f, 21.8f), "1-2 2-3 3-0 0-4 4-5 5-6 6-7"),
    NORTHERN_CROWN(s(53.5f, 61.5f, 30.2f, 35.3f, 34.5f, 48.7f, 42.2f, 59.7f, 63.9f, 55.9f, 70.3f, 43.7f, 69.7f, 29.2f), "1-2 2-3 3-0 0-4 4-5 5-6"),
    EAGLE(s(48.2f, 48.4f, 27.6f, 24.1f, 25.7f, 37.5f, 39.8f, 32.3f, 36.8f, 46.2f, 57.8f, 51.3f, 49.4f, 63.0f, 40.1f, 74.7f, 69.3f, 45.6f, 79.1f, 38.1f, 65.4f, 59.0f), "1-2 1-3 3-4 3-0 4-0 0-5 0-6 6-7 5-6 5-8 8-9 8-10"),
    SWAN(s(46.1f, 48.4f, 26.2f, 25.5f, 31.8f, 44.0f, 39.1f, 35.4f, 49.1f, 70.2f, 60.3f, 61.9f, 67.1f, 56.0f), "1-2 1-3 2-3 3-0 0-4 0-5 4-5 5-6"),
    ANDROMEDA(s(50.0f, 55.0f, 74.9f, 19.0f, 68.7f, 25.6f, 62.2f, 33.9f, 50.5f, 37.2f, 26.8f, 40.0f, 37.4f, 49.3f, 39.2f, 67.4f, 31.9f, 74.8f, 28.8f, 81.6f), "1-2 2-3 3-4 4-0 3-0 5-6 6-0 0-7 7-8 8-9"),
    PERSEUS(s(46.8f, 47.4f, 33.2f, 13.8f, 35.2f, 26.4f, 43.6f, 33.6f, 52.0f, 36.3f, 59.4f, 34.1f, 43.8f, 64.7f, 60.7f, 57.6f, 38.2f, 73.6f), "1-2 2-3 3-4 4-5 3-0 0-6 6-8 0-7"),
    HEALER(s(57.4f, 55.6f, 50.9f, 36.6f, 45.4f, 49.2f, 59.1f, 47.0f, 39.5f, 61.0f, 53.2f, 71.0f, 44.6f, 80.3f, 59.9f, 75.0f, 49.9f, 90.5f), "1-2 1-3 2-0 3-0 2-4 0-5 0-7 5-6 6-8"),
    HERCULES(s(51.9f, 45.3f, 41.4f, 33.0f, 49.3f, 37.8f, 56.8f, 28.9f, 62.2f, 43.0f, 68.3f, 50.5f, 38.8f, 45.8f, 34.9f, 50.1f, 48.8f, 67.3f, 41.8f, 74.2f, 63.8f, 76.0f, 65.2f, 60.9f), "1-2 2-0 2-3 1-6 6-7 3-4 4-5 0-8 8-9 8-10 10-11 0-11"),
    PHOENIX(s(48.9f, 42.0f, 34.7f, 21.8f, 28.0f, 29.5f, 38.2f, 34.9f, 50.7f, 53.9f, 40.2f, 62.2f, 44.4f, 70.9f, 67.6f, 21.5f, 72.1f, 28.7f, 62.7f, 34.9f), "2-1 1-3 3-0 0-9 9-7 7-8 8-9 0-4 4-5 5-6 4-6"),
    LYRE(s(57.8f, 60.1f, 62.2f, 33.5f, 61.9f, 53.2f, 65.7f, 56.1f, 58.1f, 68.7f), "1-2 2-3 3-4 4-0 0-2"),
    ARROW(s(51.1f, 47.4f, 24.6f, 70.8f, 32.8f, 64.0f, 41.3f, 55.4f, 69.0f, 30.7f, 90.1f, 11.0f), "1-2 2-3 3-0 0-4 4-5"),
    DOVE(s(50.8f, 47.7f, 26.0f, 25.2f, 34.1f, 44.7f, 68.4f, 48.1f, 53.6f, 59.4f, 43.7f, 70.2f, 33.3f, 83.4f), "1-2 2-0 1-0 0-3 0-4 4-5 5-6"),
    PLEIADES(s(55.2f, 41.9f, 60.2f, 25.0f, 42.7f, 34.4f, 69.5f, 34.2f, 36.3f, 58.1f, 47.7f, 72.9f, 60.6f, 60.6f), "1-0 1-3 2-0 0-3 2-4 4-5 5-6 3-6"),
    LION(s(62.7f, 47.9f, 71.9f, 16.3f, 65.2f, 31.3f, 37.5f, 40.3f, 31.8f, 59.3f, 23.9f, 68.1f), "1-2 2-0 0-3 3-4 4-5"),
    PEGASUS(s(44.0f, 39.6f, 32.9f, 21.6f, 43.8f, 27.6f, 66.0f, 43.9f, 68.2f, 22.1f, 45.6f, 59.7f), "1-2 1-0 2-0 0-3 0-5 3-4 3-5"),
    DOLPHIN(s(45.0f, 20.1f, 68.8f, 20.0f, 56.1f, 32.3f, 34.7f, 42.1f, 26.2f, 66.7f), "0-1 0-3 1-2 2-3 3-4"),
    BOOTES(s(49.4f, 41.5f, 44.8f, 23.1f, 57.1f, 22.1f, 54.6f, 37.5f, 53.9f, 54.7f, 45.1f, 68.9f, 63.4f, 61.3f), "1-2 1-0 2-3 3-0 0-4 3-4 4-5 4-6"),
    ARCHER(s(44.6f, 57.9f, 51.4f, 41.5f, 43.6f, 45.2f, 47.6f, 56.9f, 50.2f, 56.7f, 42.5f, 69.5f, 55.2f, 69.8f, 38.7f, 80.4f, 61.4f, 79.7f), "2-0 1-4 0-3 3-4 0-5 4-6 5-7 6-8"),
    ;

    val lines: List<Pair<Int, Int>> = lineSpec.split(' ').map { it.substringBefore('-').toInt() to it.substringAfter('-').toInt() }

    /** Lighting order: outward from star 0 along the painted lines, so every new star joins one already lit. */
    val lightingOrder: List<Int> = buildList {
        add(0)
        var i = 0
        while (i < size) {
            val from = this[i++]
            lines.forEach { (a, b) ->
                val next = if (a == from) b else if (b == from) a else return@forEach
                if (next !in this) add(next)
            }
        }
    }

    val size: Int get() = stars.size

    /** The art's resource name, e.g. `constellation_little_bear`. */
    val artKey: String get() = "constellation_" + name.lowercase()
}

/** A painted star, as a share of the picture's width and height (0..100). */
data class Star(val x: Float, val y: Float)

/** Star positions as x, y pairs. */
private fun s(vararg xy: Float): List<Star> = xy.toList().chunked(2) { Star(it[0], it[1]) }
