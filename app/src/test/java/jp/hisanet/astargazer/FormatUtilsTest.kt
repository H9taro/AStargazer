package jp.hisanet.astargazer

import jp.hisanet.astargazer.model.EXPOSURE_TIMES_SECONDS
import jp.hisanet.astargazer.model.formatExposureSeconds
import jp.hisanet.astargazer.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatUtilsTest {

    @Test
    fun testFormatExposureSecondsInteger() {
        assertEquals("1秒", FormatUtils.formatExposureSeconds(1.0))
        assertEquals("4秒", FormatUtils.formatExposureSeconds(4.0))
        assertEquals("8秒", FormatUtils.formatExposureSeconds(8.0))
        assertEquals("15秒", FormatUtils.formatExposureSeconds(15.0))
        assertEquals("30秒", FormatUtils.formatExposureSeconds(30.0))
        assertEquals("0秒", FormatUtils.formatExposureSeconds(0.0))
    }

    @Test
    fun testFormatExposureSecondsDecimal() {
        assertEquals("0.25秒", FormatUtils.formatExposureSeconds(0.25))
        assertEquals("0.50秒", FormatUtils.formatExposureSeconds(0.5))
        assertEquals("0.33秒", FormatUtils.formatExposureSeconds(0.3333))
    }

    @Test
    fun testExposureTimesList() {
        assertEquals(8, EXPOSURE_TIMES_SECONDS.size)
        assertTrue(EXPOSURE_TIMES_SECONDS.contains(0.25))
        assertTrue(EXPOSURE_TIMES_SECONDS.contains(0.5))
        assertTrue(EXPOSURE_TIMES_SECONDS.contains(1.0))
        assertTrue(EXPOSURE_TIMES_SECONDS.contains(2.0))
        assertTrue(EXPOSURE_TIMES_SECONDS.contains(4.0))
        assertTrue(EXPOSURE_TIMES_SECONDS.contains(8.0))
        assertTrue(EXPOSURE_TIMES_SECONDS.contains(15.0))
        assertTrue(EXPOSURE_TIMES_SECONDS.contains(30.0))
    }

    @Test
    fun testModelFormatExposureSecondsDelegation() {
        assertEquals("4秒", formatExposureSeconds(4.0))
        assertEquals("0.25秒", formatExposureSeconds(0.25))
    }
}
