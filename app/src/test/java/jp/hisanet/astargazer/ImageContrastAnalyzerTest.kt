package jp.hisanet.astargazer

import android.graphics.Color
import jp.hisanet.astargazer.util.ImageContrastAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageContrastAnalyzerTest {

    @Test
    fun testUniformColorBitmap() {
        val score = ImageContrastAnalyzer.calculateContrastScore(50, 50, sampleStep = 2) { _, _ -> Color.GRAY }
        assertEquals(0.0, score, 0.001)
    }

    @Test
    fun testHighContrastBitmap() {
        val width = 50
        val height = 50

        val score = ImageContrastAnalyzer.calculateContrastScore(width, height, sampleStep = 1) { x, _ ->
            if (x < width / 2) Color.BLACK else Color.WHITE
        }
        assertTrue("High contrast bitmap score should be > 100, got $score", score > 100.0)
    }
}
