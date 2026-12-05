package com.adhamelgendy.nixura.presentation.journey

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.getDrawableResourceBytes

/** The decoder itself skips pixels ([BitmapFactory.Options.inSampleSize]), so the full-size picture is never made. */
internal actual fun decodeRewardArt(resource: DrawableResource, environment: ResourceEnvironment, sampleSize: Int): ImageBitmap {
    val bytes = runBlocking { getDrawableResourceBytes(environment, resource) }
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options).asImageBitmap()
}
