package jp.hisanet.astargazer.model

import androidx.compose.ui.graphics.Color

enum class CropQuality(val label: String, val scale: Float, val color: Color) {
    UHD_4K("4K", 0.90f, Color(0xFF00E676)),
    FULL_HD("Full HD", 0.75f, Color(0xFFFFEB3B)),
    HD("HD (720p)", 0.60f, Color(0xFFFF5252));

    companion object {
        fun fromLabel(label: String): CropQuality {
            return entries.find { it.label.equals(label.trim(), ignoreCase = true) } ?: FULL_HD
        }
    }
}
