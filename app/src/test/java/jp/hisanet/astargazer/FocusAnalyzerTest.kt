package jp.hisanet.astargazer

import android.graphics.Color
import jp.hisanet.astargazer.util.FocusAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusAnalyzerTest {

    @Test
    fun testInvalidOrZeroDimensions() {
        assertEquals(999.0, FocusAnalyzer.evaluate(0, 0) { _, _ -> Color.BLACK }, 0.001)
    }

    @Test
    fun testDarkBitmapNoStar() {
        assertEquals(999.0, FocusAnalyzer.evaluate(100, 100) { _, _ -> Color.BLACK }, 0.001)
    }

    @Test
    fun testSharpStarDetected() {
        val width = 100
        val height = 100
        val cx = width / 2
        val cy = height / 2

        val score = FocusAnalyzer.evaluate(width, height) { x, y ->
            if (x in (cx - 1)..(cx + 1) && y in (cy - 1)..(cy + 1)) {
                Color.WHITE
            } else {
                Color.BLACK
            }
        }
        assertTrue("Sharp star score should be small, got $score", score < 10.0)
    }
}
