package com.adhamelgendy.nixura.presentation.journey

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.rememberResourceEnvironment

/**
 * Reward pictures, decoded only as large as they are drawn.
 *
 * The pictures are 1024 px, so one decoded at full size takes 4 MB, and Compose's own resource loader keeps every
 * picture it ever decoded for the life of the app: the corner pop-up and a habit's nine coins alone held tens of MB.
 * Here a picture is decoded at the largest power-of-two step down that is still at least as big as it is drawn
 * (a 60 dp coin needs 256 px, the 168 dp earned moment 512 or 1024 px), so it looks the same, and only the last
 * [CACHE_LIMIT] pictures are kept. Read during composition only (the main thread), like the loader it replaces.
 */
internal object RewardArtBitmaps {
    private const val CACHE_LIMIT = 24
    private val cache = LinkedHashMap<String, ImageBitmap>()

    fun get(key: String, minSidePx: Int, load: () -> ImageBitmap): ImageBitmap {
        val cacheKey = "$key@${bucketOf(minSidePx)}"
        cache.remove(cacheKey)?.let { cache[cacheKey] = it; return it } // most recently used last
        val bitmap = load()
        cache[cacheKey] = bitmap
        while (cache.size > CACHE_LIMIT) cache.remove(cache.keys.first())
        return bitmap
    }

    /** Sizes that decode to the same step share a cache entry (the pictures are 1024 px). */
    private fun bucketOf(minSidePx: Int): Int = sampleSizeFor(REWARD_ART_SIDE_PX, minSidePx)
}

/** Side of every reward picture in `composeResources/drawable`. */
internal const val REWARD_ART_SIDE_PX = 1024

/**
 * The largest power of two to divide a [sourceSidePx] picture by so it stays at least [minSidePx]
 * (Android's `inSampleSize`). 1 when the picture is drawn at full size or larger.
 */
internal fun sampleSizeFor(sourceSidePx: Int, minSidePx: Int): Int {
    if (minSidePx <= 0) return 1
    var sample = 1
    while (sourceSidePx / (sample * 2) >= minSidePx) sample *= 2
    return sample
}

/** Reads and decodes [resource] at [sampleSize] (1 = full size). Blocking, as Compose's own image loader is. */
internal expect fun decodeRewardArt(resource: DrawableResource, environment: ResourceEnvironment, sampleSize: Int): ImageBitmap

/** [resource] decoded for drawing at [sidePx] pixels. */
@Composable
internal fun rememberRewardArt(key: String, resource: DrawableResource, sidePx: Int): ImageBitmap {
    val environment = rememberResourceEnvironment()
    return remember(key, sidePx, environment) {
        RewardArtBitmaps.get(key, sidePx) { decodeRewardArt(resource, environment, sampleSizeFor(REWARD_ART_SIDE_PX, sidePx)) }
    }
}
