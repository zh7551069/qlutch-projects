package cn.com.qlutch.app.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoQualityCompressorTest {
    @Test
    fun maxShotsGate() {
        assertTrue(PhotoQualityCompressor.canAddShot(0))
        assertTrue(PhotoQualityCompressor.canAddShot(4))
        assertFalse(PhotoQualityCompressor.canAddShot(5))
        assertEquals(5, PhotoQualityCompressor.MAX_SHOTS)
        assertEquals(1_048_576, PhotoQualityCompressor.MAX_BYTES)
    }

    @Test
    fun blurThresholdIsTunable() {
        val previous = PhotoQualityCompressor.blurVarianceThreshold
        try {
            PhotoQualityCompressor.blurVarianceThreshold = 12.5
            assertEquals(12.5, PhotoQualityCompressor.blurVarianceThreshold, 0.0)
        } finally {
            PhotoQualityCompressor.blurVarianceThreshold = previous
        }
    }

    @Test
    fun emptyBytesRejectedWithoutAndroidDecodePathNeededForGate() {
        val result = PhotoQualityCompressor.compressOrReject(ByteArray(0))
        assertFalse(result.ok)
        assertEquals(PhotoQualityCompressor.Reason.EMPTY, result.reason)
    }
}
