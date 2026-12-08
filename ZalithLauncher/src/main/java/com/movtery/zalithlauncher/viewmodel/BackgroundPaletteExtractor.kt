package com.movtery.zalithlauncher.viewmodel

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import androidx.compose.ui.graphics.Color
import java.io.File
import kotlin.math.max
import kotlin.math.min

private const val SAMPLE_TARGET_SIZE = 64
private const val ALPHA_THRESHOLD = 128
private const val BUCKET_COUNT = 32 * 32 * 32

/**
 * Pure JVM-testable seed color extractor from ARGB pixel arrays.
 * Favors saturated, mid-luminance regions so Material You dynamic surfaces and accents
 * stay cohesive with custom wallpaper images without collapsing into muddy grays.
 */
internal fun extractSeedColorFromArgb(pixels: IntArray): Int? {
    if (pixels.isEmpty()) return null

    val counts = IntArray(BUCKET_COUNT)
    val sumR = LongArray(BUCKET_COUNT)
    val sumG = LongArray(BUCKET_COUNT)
    val sumB = LongArray(BUCKET_COUNT)
    var validCount = 0

    for (argb in pixels) {
        val a = (argb ushr 24) and 0xFF
        if (a < ALPHA_THRESHOLD) continue
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        val key = ((r ushr 3) shl 10) or ((g ushr 3) shl 5) or (b ushr 3)
        counts[key]++
        sumR[key] += r.toLong()
        sumG[key] += g.toLong()
        sumB[key] += b.toLong()
        validCount++
    }

    if (validCount == 0) return null

    var bestScore = -1f
    var bestColor = 0
    var fallbackCount = -1
    var fallbackColor = 0

    for (key in 0 until BUCKET_COUNT) {
        val count = counts[key]
        if (count == 0) continue

        val r = (sumR[key] / count).toInt().coerceIn(0, 255)
        val g = (sumG[key] / count).toInt().coerceIn(0, 255)
        val b = (sumB[key] / count).toInt().coerceIn(0, 255)
        val argb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

        if (count > fallbackCount) {
            fallbackCount = count
            fallbackColor = argb
        }

        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val maxC = max(rf, max(gf, bf))
        val minC = min(rf, min(gf, bf))
        val saturation = if (maxC > 0f) (maxC - minC) / maxC else 0f
        val luminance = 0.2126f * rf + 0.7152f * gf + 0.0722f * bf

        val lumWeight = when {
            luminance < 0.08f || luminance > 0.92f -> 0.12f
            luminance in 0.18f..0.78f -> 1.15f
            else -> 0.7f
        }
        val score = count.toFloat() * (0.25f + saturation * 2.5f) * lumWeight
        if (score > bestScore) {
            bestScore = score
            bestColor = argb
        }
    }

    return if (bestScore > 0f) bestColor else fallbackColor
}

internal fun extractSeedColorFromFile(
    file: File,
    isImage: Boolean,
    isVideo: Boolean,
): Color? {
    if (!file.exists()) return null
    val bitmap = runCatching {
        when {
            isImage -> {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val maxDim = max(bounds.outWidth, bounds.outHeight)
                val sampleSize = if (maxDim > SAMPLE_TARGET_SIZE) {
                    (maxDim / SAMPLE_TARGET_SIZE).coerceAtLeast(1)
                } else {
                    1
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                }
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            }
            isVideo -> {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    retriever.getFrameAtTime(0L)
                } finally {
                    retriever.release()
                }
            }
            else -> null
        }
    }.getOrNull() ?: return null

    return runCatching {
        val width = bitmap.width.coerceAtLeast(1)
        val height = bitmap.height.coerceAtLeast(1)
        val step = max(1, max(width, height) / SAMPLE_TARGET_SIZE)
        val sampledW = max(1, width / step)
        val sampledH = max(1, height / step)
        val scaled = if (step > 1) {
            android.graphics.Bitmap.createScaledBitmap(bitmap, sampledW, sampledH, true)
        } else {
            bitmap
        }
        try {
            val pixels = IntArray(scaled.width * scaled.height)
            scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
            extractSeedColorFromArgb(pixels)?.let(::Color)
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    }.getOrNull().also {
        bitmap.recycle()
    }
}
