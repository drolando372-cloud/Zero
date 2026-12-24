package com.example.ui.components

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private object DownsampledImageCache {
    private val cache = ConcurrentHashMap<Long, ImageBitmap>()

    private fun cacheKey(resId: Int, maxDimPx: Int, hasAlpha: Boolean): Long =
        ((resId.toLong() shl 32) or (maxDimPx.toLong() and 0x7FFFFFFFL)) xor (if (hasAlpha) Long.MIN_VALUE else 0L)

    fun get(@DrawableRes resId: Int, maxDimPx: Int, hasAlpha: Boolean): ImageBitmap? =
        cache[cacheKey(resId, maxDimPx, hasAlpha)]

    fun decodeAndCache(
        res: Resources,
        @DrawableRes resId: Int,
        maxDimPx: Int,
        hasAlpha: Boolean
    ): ImageBitmap? {
        val key = cacheKey(resId, maxDimPx, hasAlpha)
        cache[key]?.let { return it }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(res, resId, bounds)
        val outW = bounds.outWidth
        val outH = bounds.outHeight
        if (outW <= 0 || outH <= 0) return null

        var sampleSize = 1
        while ((outW / sampleSize) > maxDimPx || (outH / sampleSize) > maxDimPx) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = if (hasAlpha) {
                android.graphics.Bitmap.Config.ARGB_8888
            } else {
                android.graphics.Bitmap.Config.RGB_565
            }
        }
        val bitmap = runCatching {
            BitmapFactory.decodeResource(res, resId, decodeOpts)?.asImageBitmap()
        }.getOrNull() ?: return null

        cache[key] = bitmap
        return bitmap
    }
}

/**
 * Decodifica drawables grandes fuera del hilo principal con downsampling (`inSampleSize`)
 * y caché en memoria para evitar bloqueos de frame / SurfaceSyncGroup timeouts.
 */
@Composable
fun AsyncDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f,
    maxDimPx: Int = 1024,
    hasAlpha: Boolean = false,
    placeholderColor: Color = Color(0xFF0A1222)
) {
    val context = LocalContext.current
    val cached = DownsampledImageCache.get(resId, maxDimPx, hasAlpha)
    val imageBitmap by produceState(initialValue = cached, key1 = resId, key2 = maxDimPx, key3 = hasAlpha) {
        value = cached
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                DownsampledImageCache.decodeAndCache(context.resources, resId, maxDimPx, hasAlpha)
            }
        }
    }

    val bmp = imageBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alpha = alpha,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(placeholderColor))
    }
}
