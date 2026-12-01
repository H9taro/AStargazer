package jp.hisanet.astargazer.util

import android.graphics.Bitmap
import kotlin.math.pow
import kotlin.math.sqrt
import androidx.core.graphics.get

object ImageContrastAnalyzer {

    /**
     * ビットマップのコントラスト（輝度の標準偏差）を計算
     * @param bitmap 解析対象のビットマップ
     * @param sampleStep サンプリング間隔 (処理を高速化するため間引いて計算)
     * @return 輝度の標準偏差 (コントラストスコア)
     */
    fun calculateContrastScore(bitmap: Bitmap, sampleStep: Int = 4): Double {
        return calculateContrastScore(bitmap.width, bitmap.height, sampleStep) { x, y -> bitmap[x, y] }
    }

    fun calculateContrastScore(width: Int, height: Int, sampleStep: Int = 4, getPixel: (Int, Int) -> Int): Double {
        var totalLuminance = 0.0
        var pixelCount = 0

        // 1. 全体(間引き)の平均輝度を算出
        for (y in 0 until height step sampleStep) {
            for (x in 0 until width step sampleStep) {
                val pixel = getPixel(x, y)
                val r = getRed(pixel)
                val g = getGreen(pixel)
                val b = getBlue(pixel)

                // ITU-R BT.601 輝度変換
                val luminance = 0.299 * r + 0.587 * g + 0.114 * b
                totalLuminance += luminance
                pixelCount++
            }
        }

        if (pixelCount == 0) return 0.0
        val meanLuminance = totalLuminance / pixelCount

        // 2. 輝度の分散を算出
        var varianceSum = 0.0
        for (y in 0 until height step sampleStep) {
            for (x in 0 until width step sampleStep) {
                val pixel = getPixel(x, y)
                val r = getRed(pixel)
                val g = getGreen(pixel)
                val b = getBlue(pixel)

                val luminance = 0.299 * r + 0.587 * g + 0.114 * b
                varianceSum += (luminance - meanLuminance).pow(2)
            }
        }

        val variance = varianceSum / pixelCount
        return sqrt(variance) // 標準偏差をコントラストスコアとして返す
    }

    private fun getRed(color: Int): Int = (color ushr 16) and 0xFF
    private fun getGreen(color: Int): Int = (color ushr 8) and 0xFF
    private fun getBlue(color: Int): Int = color and 0xFF
}
