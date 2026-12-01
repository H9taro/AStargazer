package jp.hisanet.astargazer

import jp.hisanet.astargazer.model.CropQuality
import org.junit.Assert.assertEquals
import org.junit.Test

class CropConfigTest {

    @Test
    fun testCropQualityFromLabel() {
        assertEquals(CropQuality.UHD_4K, CropQuality.fromLabel("4K"))
        assertEquals(CropQuality.UHD_4K, CropQuality.fromLabel(" 4k "))
        assertEquals(CropQuality.FULL_HD, CropQuality.fromLabel("Full HD"))
        assertEquals(CropQuality.FULL_HD, CropQuality.fromLabel("full hd"))
        assertEquals(CropQuality.HD, CropQuality.fromLabel("HD (720p)"))

        // Fallback branch
        assertEquals(CropQuality.FULL_HD, CropQuality.fromLabel("UNKNOWN_LABEL"))
        assertEquals(CropQuality.FULL_HD, CropQuality.fromLabel(""))
    }

    @Test
    fun testCropQualityProperties() {
        assertEquals("4K", CropQuality.UHD_4K.label)
        assertEquals(0.90f, CropQuality.UHD_4K.scale, 0.001f)

        assertEquals("Full HD", CropQuality.FULL_HD.label)
        assertEquals(0.75f, CropQuality.FULL_HD.scale, 0.001f)

        assertEquals("HD (720p)", CropQuality.HD.label)
        assertEquals(0.60f, CropQuality.HD.scale, 0.001f)
    }

    @Test
    fun testCropQualityEnumEntries() {
        val entries = CropQuality.entries
        assertEquals(3, entries.size)
        assertEquals(CropQuality.UHD_4K, CropQuality.valueOf("UHD_4K"))
        assertEquals(CropQuality.FULL_HD, CropQuality.valueOf("FULL_HD"))
        assertEquals(CropQuality.HD, CropQuality.valueOf("HD"))
    }
}
