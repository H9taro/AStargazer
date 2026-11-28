package jp.hisanet.astargazer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import jp.hisanet.astargazer.model.CropQuality

@Composable
fun SaveCropGuideOverlay(
    resolutionLabel: String,
    cropOffsetX: Float,
    cropOffsetY: Float,
    bitmapWidth: Int,
    bitmapHeight: Int
) {
    if (resolutionLabel == "最高画質" || resolutionLabel == "比較明合成") return

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()

        if (width <= 0f || height <= 0f || bitmapWidth <= 0 || bitmapHeight <= 0) return@BoxWithConstraints

        val rotWidth = bitmapHeight.toFloat()
        val rotHeight = bitmapWidth.toFloat()

        val imgAspect = rotWidth / rotHeight
        val boxAspect = width / height

        val (displayedImgWidth, displayedImgHeight) = if (boxAspect > imgAspect) {
            (height * imgAspect) to height
        } else {
            width to (width / imgAspect)
        }

        val imgLeft = (width - displayedImgWidth) / 2f
        val imgTop = (height - displayedImgHeight) / 2f

        val quality = CropQuality.entries.find { it.label.equals(resolutionLabel.trim(), ignoreCase = true) } ?: CropQuality.FULL_HD

        Canvas(modifier = Modifier.fillMaxSize()) {
            val guideWidth = displayedImgWidth * quality.scale
            val guideHeight = guideWidth * 9f / 16f

            val movableWidth = (displayedImgWidth - guideWidth).coerceAtLeast(0f)
            val movableHeight = (displayedImgHeight - guideHeight).coerceAtLeast(0f)

            val guideLeft = imgLeft + movableWidth * cropOffsetY.coerceIn(0f, 1f)
            val guideTop = imgTop + movableHeight * (1f - cropOffsetX.coerceIn(0f, 1f))

            val maskColor = Color.Black.copy(alpha = 0.5f)

            // Upper mask
            if (guideTop > imgTop) {
                drawRect(
                    color = maskColor,
                    topLeft = Offset(imgLeft, imgTop),
                    size = Size(displayedImgWidth, guideTop - imgTop)
                )
            }
            // Lower mask
            val guideBottom = guideTop + guideHeight
            val imgBottom = imgTop + displayedImgHeight
            if (imgBottom > guideBottom) {
                drawRect(
                    color = maskColor,
                    topLeft = Offset(imgLeft, guideBottom),
                    size = Size(displayedImgWidth, imgBottom - guideBottom)
                )
            }
            // Left mask
            if (guideLeft > imgLeft) {
                drawRect(
                    color = maskColor,
                    topLeft = Offset(imgLeft, guideTop),
                    size = Size(guideLeft - imgLeft, guideHeight)
                )
            }
            // Right mask
            val guideRight = guideLeft + guideWidth
            val imgRight = imgLeft + displayedImgWidth
            if (imgRight > guideRight) {
                drawRect(
                    color = maskColor,
                    topLeft = Offset(guideRight, guideTop),
                    size = Size(imgRight - guideRight, guideHeight)
                )
            }
        }
    }
}
