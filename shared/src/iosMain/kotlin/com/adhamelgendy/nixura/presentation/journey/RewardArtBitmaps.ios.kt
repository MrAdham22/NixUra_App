package com.adhamelgendy.nixura.presentation.journey

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.getDrawableResourceBytes

/** Decodes at full size, then keeps only a smaller, smoothly scaled copy (the full one is dropped right away). */
internal actual fun decodeRewardArt(resource: DrawableResource, environment: ResourceEnvironment, sampleSize: Int): ImageBitmap {
    val full = runBlocking { getDrawableResourceBytes(environment, resource) }.decodeToImageBitmap()
    if (sampleSize <= 1) return full
    val size = IntSize((full.width / sampleSize).coerceAtLeast(1), (full.height / sampleSize).coerceAtLeast(1))
    val scaled = ImageBitmap(size.width, size.height)
    Canvas(scaled).drawImageRect(
        image = full,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(full.width, full.height),
        dstOffset = IntOffset.Zero,
        dstSize = size,
        paint = Paint().apply { filterQuality = FilterQuality.High },
    )
    return scaled
}
