package jp.hisanet.astargazer.util

import android.graphics.Bitmap
import androidx.core.graphics.get
import kotlin.math.sqrt

object FocusAnalyzer {

    /**
     * ビットマップの中央領域(ROI)から最も明るい点光源（星）を検索し、HFD (Half-Flux Diameter: 星のピクセルサイズ) を算出
     * @param bitmap 解析対象の画像
     * @return 星のピクセルサイズ (HFD px)。数値が小さいほどジャストピント。星が見つからない場合は 999.0
     */
    fun evaluate(bitmap: Bitmap): Double {
        return evaluate(bitmap.width, bitmap.height) { x, y -> bitmap[x, y] }
    }

    fun evaluate(width: Int, height: Int, getPixel: (Int, Int) -> Int): Double {
        if (width <= 0 || height <= 0) return 999.0

        // 1. 中央 10% の領域を ROI (Region of Interest: レティクル10倍拡大枠と一致) として指定
        val roiWidth = width / 10
        val roiHeight = height / 10
        val roiLeft = (width - roiWidth) / 2
        val roiTop = (height - roiHeight) / 2

        var maxLuminance = 0.0
        var peakX = roiLeft + roiWidth / 2
        var peakY = roiTop + roiHeight / 2

        // 2. ROI 内の最輝点（星の中心）を検出
        for (y in roiTop until (roiTop + roiHeight) step 2) {
            for (x in roiLeft until (roiLeft + roiWidth) step 2) {
                val pixel = getPixel(x, y)
                val lum = 0.299 * getRed(pixel) + 0.587 * getGreen(pixel) + 0.114 * getBlue(pixel)
                if (lum > maxLuminance) {
                    maxLuminance = lum
                    peakX = x
                    peakY = y
                }
            }
        }

        // 明るい点光源が検出できない場合
        if (maxLuminance < 35.0) return 999.0

        // 3. ピーク周辺の星像拡散度 (HFD) を計算
        var totalFlux = 0.0
        var weightedRadiusSum = 0.0
        val maxRadius = 35

        for (dy in -maxRadius..maxRadius) {
            for (dx in -maxRadius..maxRadius) {
                val px = peakX + dx
                val py = peakY + dy
                if (px in 0 until width && py in 0 until height) {
                    val pixel = getPixel(px, py)
                    val lum = 0.299 * getRed(pixel) + 0.587 * getGreen(pixel) + 0.114 * getBlue(pixel)
                    if (lum > 12.0) {
                        val dist = sqrt((dx * dx + dy * dy).toDouble())
                        totalFlux += lum
                        weightedRadiusSum += dist * lum
                    }
                }
            }
        }

        if (totalFlux <= 0.0) return 999.0

        // Half-Flux Diameter (HFD) 相当値 (直径 px)
        return (weightedRadiusSum / totalFlux) * 2.0
    }

    private fun getRed(color: Int): Int = (color ushr 16) and 0xFF
    private fun getGreen(color: Int): Int = (color ushr 8) and 0xFF
    private fun getBlue(color: Int): Int = color and 0xFF
}
