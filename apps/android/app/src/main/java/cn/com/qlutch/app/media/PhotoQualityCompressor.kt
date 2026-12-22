package cn.com.qlutch.app.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Local photo gate for AI chat entry: blur check on the original only,
 * then quality-preserving compress to at most 307_200 bytes (300 KB).
 */
internal object PhotoQualityCompressor {
    const val MAX_BYTES = 307_200
    const val MAX_SHOTS = 5
    /** Tunable Laplacian-variance threshold for "photo itself is blurry". */
    var blurVarianceThreshold: Double = 40.0

    data class Result(
        val ok: Boolean,
        val bytes: ByteArray = ByteArray(0),
        val reason: Reason? = null,
    )

    enum class Reason { BLURRY, EMPTY, DECODE_FAILED, COMPRESS_FAILED }

    fun compressOrReject(original: ByteArray): Result {
        if (original.isEmpty()) return Result(false, reason = Reason.EMPTY)
        val bitmap = decode(original) ?: return Result(false, reason = Reason.DECODE_FAILED)
        try {
            val variance = laplacianVariance(bitmap)
            if (variance < blurVarianceThreshold) {
                return Result(false, reason = Reason.BLURRY)
            }
            val compressed = compressPreserving(bitmap, original)
                ?: return Result(false, reason = Reason.COMPRESS_FAILED)
            // If compression hurt clarity badly, retry with higher quality / larger side.
            val retry = retryIfUnclear(bitmap, compressed)
            return Result(true, bytes = retry)
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    fun canAddShot(currentCount: Int): Boolean = currentCount < MAX_SHOTS

    internal fun laplacianVariance(bitmap: Bitmap): Double {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 3 || h < 3) return 0.0
        val stepX = max(1, w / 128)
        val stepY = max(1, h / 128)
        var sum = 0.0
        var sumSq = 0.0
        var n = 0
        var y = 1
        while (y < h - 1) {
            var x = 1
            while (x < w - 1) {
                val c = luma(bitmap.getPixel(x, y))
                val up = luma(bitmap.getPixel(x, y - 1))
                val down = luma(bitmap.getPixel(x, y + 1))
                val left = luma(bitmap.getPixel(x - 1, y))
                val right = luma(bitmap.getPixel(x + 1, y))
                val lap = (up + down + left + right - 4 * c).toDouble()
                sum += lap
                sumSq += lap * lap
                n++
                x += stepX
            }
            y += stepY
        }
        if (n == 0) return 0.0
        val mean = sum / n
        return (sumSq / n) - mean * mean
    }

    private fun luma(color: Int): Int {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        return (0.299 * r + 0.587 * g + 0.114 * b).toInt()
    }

    private fun decode(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        val maxSide = max(bounds.outWidth, bounds.outHeight)
        while (maxSide / sample > 2048) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun compressPreserving(src: Bitmap, original: ByteArray): ByteArray? {
        if (original.size <= MAX_BYTES) {
            // Still re-encode if huge dimensions; else keep original bytes when already small.
            val maxSide = max(src.width, src.height)
            if (maxSide <= 1600) return original.copyOf()
        }
        var quality = 92
        var longSide = min(1600, max(src.width, src.height))
        repeat(8) {
            val scaled = scaleToLongSide(src, longSide)
            val out = ByteArrayOutputStream()
            val ok = scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (scaled !== src && !scaled.isRecycled) scaled.recycle()
            if (!ok) return null
            val bytes = out.toByteArray()
            if (bytes.size <= MAX_BYTES) return bytes
            if (quality > 55) quality -= 10 else longSide = (longSide * 0.85).toInt().coerceAtLeast(640)
        }
        // Last resort: shrink until it fits under the cap.
        var side = 640
        while (side >= 320) {
            val scaled = scaleToLongSide(src, side)
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 45, out)
            if (scaled !== src && !scaled.isRecycled) scaled.recycle()
            val bytes = out.toByteArray()
            if (bytes.isNotEmpty() && bytes.size <= MAX_BYTES) return bytes
            side = (side * 0.85).toInt()
        }
        return null
    }

    private fun retryIfUnclear(original: Bitmap, compressed: ByteArray): ByteArray {
        val compacted = decode(compressed) ?: return compressed
        try {
            val before = laplacianVariance(original)
            val after = laplacianVariance(compacted)
            if (before <= 0.0) return compressed
            if (after >= before * 0.45) return compressed
            // Compression hurt clarity: retry higher quality / larger side once more.
            var quality = 95
            var longSide = min(1920, max(original.width, original.height))
            repeat(6) {
                val scaled = scaleToLongSide(original, longSide)
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                if (scaled !== original && !scaled.isRecycled) scaled.recycle()
                val bytes = out.toByteArray()
                if (bytes.size <= MAX_BYTES) {
                    val probe = decode(bytes) ?: return bytes
                    try {
                        val v = laplacianVariance(probe)
                        if (v >= before * 0.45 || bytes.size <= MAX_BYTES) return bytes
                    } finally {
                        if (!probe.isRecycled) probe.recycle()
                    }
                }
                if (quality > 60) quality -= 5 else longSide = (longSide * 0.9).toInt().coerceAtLeast(720)
            }
            return compressed
        } finally {
            if (!compacted.isRecycled) compacted.recycle()
        }
    }

    private fun scaleToLongSide(src: Bitmap, longSide: Int): Bitmap {
        val current = max(src.width, src.height)
        if (current <= longSide) return src
        val scale = longSide.toFloat() / current.toFloat()
        val w = max(1, (src.width * scale).toInt())
        val h = max(1, (src.height * scale).toInt())
        return Bitmap.createScaledBitmap(src, w, h, true)
    }
}
