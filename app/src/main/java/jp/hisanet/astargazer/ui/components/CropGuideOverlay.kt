package jp.hisanet.astargazer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import jp.hisanet.astargazer.model.CropQuality

@Composable
fun PortraitCropGuidesOverlay(
    modifier: Modifier = Modifier,
    isLandscape: Boolean = false
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()

        if (width <= 0f || height <= 0f) return@BoxWithConstraints

        Canvas(modifier = Modifier.fillMaxSize()) {
            CropQuality.entries.forEach { quality ->
                if (isLandscape) {
                    val cameraAspect = 4f / 3f
                    val boxAspect = width / height
                    val (displayedImgWidth, displayedImgHeight) = if (boxAspect > cameraAspect) {
                        (height * cameraAspect) to height
                    } else {
                        width to (width / cameraAspect)
                    }
                    val imgLeft = (width - displayedImgWidth) / 2f
                    val imgTop = (height - displayedImgHeight) / 2f

                    val guideWidth = displayedImgWidth * quality.scale
                    val guideHeight = (guideWidth * 9f) / 16f
                    val left = imgLeft + (displayedImgWidth - guideWidth) / 2f
                    val top = imgTop + (displayedImgHeight - guideHeight) / 2f

                    drawRect(
                        color = quality.color,
                        topLeft = Offset(left, top),
                        size = Size(guideWidth, guideHeight),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        )
                    )
                } else {
                    val cameraAspect = 3f / 4f
                    val boxAspect = width / height
                    val (displayedImgWidth, displayedImgHeight) = if (boxAspect > cameraAspect) {
                        (height * cameraAspect) to height
                    } else {
                        width to (width / cameraAspect)
                    }
                    val imgLeft = (width - displayedImgWidth) / 2f
                    val imgTop = (height - displayedImgHeight) / 2f

                    val guideHeight = displayedImgHeight * quality.scale
                    val guideWidth = (guideHeight * 9f) / 16f
                    val left = imgLeft + (displayedImgWidth - guideWidth) / 2f
                    val top = imgTop + (displayedImgHeight - guideHeight) / 2f

                    drawRect(
                        color = quality.color,
                        topLeft = Offset(left, top),
                        size = Size(guideWidth, guideHeight),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        )
                    )
                }
            }
        }
    }
}
