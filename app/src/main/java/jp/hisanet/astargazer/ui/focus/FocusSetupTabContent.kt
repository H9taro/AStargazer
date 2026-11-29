package jp.hisanet.astargazer.ui.focus

import android.content.Context
import android.graphics.BitmapFactory
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.hisanet.astargazer.ui.MainMenuTab
import jp.hisanet.astargazer.ui.camera.CameraPreview
import jp.hisanet.astargazer.ui.components.ScreenSwitchDropdown
import jp.hisanet.astargazer.util.Camera2BurstSession
import jp.hisanet.astargazer.util.FocusAnalyzer
import jp.hisanet.astargazer.util.FocusSettingsManager
import jp.hisanet.astargazer.util.StorageHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun FocusSetupTabContent(
    context: Context,
    coroutineScope: CoroutineScope,
    selectedTab: MainMenuTab = MainMenuTab.FOCUS_SETUP,
    onTabSelected: (MainMenuTab) -> Unit = {},
    isCamera2BurstActive: Boolean = false,
    isIntervalActive: Boolean = false,
    isSetupCompleted: Boolean = false,
    isIntervalCompleted: Boolean = false,
    hasExistingIntervalFiles: Boolean = false,
    onCancelSetup: () -> Unit = {},
    isLandscape: Boolean = false
) {
    var isAnalyzing by remember { mutableStateOf(false) }
    var currentProgressText by remember { mutableStateOf("明るい星を中央の照準枠へ配置してください。") }
    var sliderFocusDistance by remember { mutableFloatStateOf(FocusSettingsManager.load(context) ?: 0.0f) }
    var isZoomedIn by remember { mutableStateOf(false) }
    var rebindTrigger by remember { mutableIntStateOf(0) }
    var maxFocusDistance by remember { mutableFloatStateOf(5.0f) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            try {
                val cameraManager = context.getSystemService(CameraManager::class.java)
                val cameraId = cameraManager?.cameraIdList?.firstOrNull()
                if (cameraId != null) {
                    val characteristics = cameraManager.getCameraCharacteristics(cameraId)
                    val minDist = characteristics.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
                    if (minDist != null && minDist > 0.1f) {
                        maxFocusDistance = minDist.coerceAtMost(10.0f)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    // 🎯 自動ピント調整スイープ（二段階探索: 0.0f〜0.1f 範囲）
    fun runAutoFocusSweep() {
        if (isAnalyzing) return
        isAnalyzing = true
        currentProgressText = "自動ピント調整を開始します..."

        coroutineScope.launch(Dispatchers.IO) {
            val cameraManager = context.getSystemService(CameraManager::class.java)
            val cameraId = cameraManager?.cameraIdList?.firstOrNull() ?: return@launch

            // 天体撮影に特化し、探索上限を 0.100f (無限遠〜10m近傍) に限定ガード
            val maxDiopter = 0.100f
            val coarseStep = maxDiopter / 8.0f // 0.0125f
            val fineStep = coarseStep / 10.0f  // 0.00125f

            var bestCoarseDist = 0.0f
            var bestCoarseScore = 999.0

            // 【第一段階：粗探索】 (0.000f ～ 0.100f)
            for (i in 0..8) {
                val dist = (i * coarseStep).coerceAtMost(maxDiopter)
                withContext(Dispatchers.Main) {
                    currentProgressText = "解析中 (粗探索)... 位置 ${String.format(Locale.US, "%.3f", dist)}f"
                }

                val tempFile = StorageHelper.getDarkFrameCaptureTempFile(context)
                val session = Camera2BurstSession.open(
                    context = context,
                    exposureSeconds = 0.5,
                    iso = 3200,
                    focusDistanceOverride = dist
                )
                session.captureSingleFrame(tempFile)
                session.close()

                val bitmap = BitmapFactory.decodeFile(tempFile.absolutePath)
                val score = if (bitmap != null) FocusAnalyzer.evaluate(bitmap) else 999.0
                bitmap?.recycle()
                tempFile.delete()

                withContext(Dispatchers.Main) {
                    currentProgressText = "位置 ${String.format(Locale.US, "%.3f", dist)}f  星サイズ ${String.format(Locale.US, "%.1f", score)} px"
                }

                if (score < bestCoarseScore) {
                    bestCoarseScore = score
                    bestCoarseDist = dist
                }
            }

            // 【第二段階：精密探索】 (bestCoarseDist ± 3 * fineStep)
            var bestFineDist = bestCoarseDist
            var bestFineScore = bestCoarseScore

            withContext(Dispatchers.Main) {
                currentProgressText = "精密探索中..."
            }

            for (i in -3..3) {
                val dist = (bestCoarseDist + i * fineStep).coerceIn(0.0f, maxDiopter)
                val tempFile = StorageHelper.getDarkFrameCaptureTempFile(context)
                val session = Camera2BurstSession.open(
                    context = context,
                    exposureSeconds = 0.5,
                    iso = 3200,
                    focusDistanceOverride = dist
                )
                session.captureSingleFrame(tempFile)
                session.close()

                val bitmap = BitmapFactory.decodeFile(tempFile.absolutePath)
                val score = if (bitmap != null) FocusAnalyzer.evaluate(bitmap) else 999.0
                bitmap?.recycle()
                tempFile.delete()

                withContext(Dispatchers.Main) {
                    currentProgressText = "位置 ${String.format(Locale.US, "%.3f", dist)}f  星サイズ ${String.format(Locale.US, "%.1f", score)} px"
                }

                if (score < bestFineScore) {
                    bestFineScore = score
                    bestFineDist = dist
                }
            }

            // スイープ完了（ダイアログは表示せず、直接スライダーへ結果を反映しプレビューを再バインド）
            withContext(Dispatchers.Main) {
                isAnalyzing = false
                sliderFocusDistance = bestFineDist
                rebindTrigger++
                currentProgressText = "最適候補を検出しました (位置: ${String.format(Locale.US, "%.3f", bestFineDist)}f, 星サイズ: ${String.format(Locale.US, "%.1f", bestFineScore)}px)"
            }
        }
    }

    // プレビュー表示および長方形照準枠オーバーレイ（タップで中央3倍拡大）
    val previewBoxContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            isZoomedIn = !isZoomedIn
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = if (isZoomedIn) 10.0f else 1.0f,
                        scaleY = if (isZoomedIn) 10.0f else 1.0f
                    )
            ) {
                CameraPreview(
                    modifier = Modifier.fillMaxSize(),
                    focusDistance = sliderFocusDistance.coerceAtLeast(0.0f),
                    rebindTrigger = rebindTrigger
                )

                // 長方形ターゲット照準枠 (レティクル: 10倍拡大時の表示可能範囲である中央 10% 領域)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val rectW = size.width / 10f
                    val rectH = size.height / 10f
                    val left = cx - rectW / 2f
                    val top = cy - rectH / 2f

                    // 長方形レティクル枠 (破線)
                    drawRect(
                        color = Color(0xFF00E676),
                        topLeft = Offset(left, top),
                        size = Size(rectW, rectH),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                        )
                    )
                }
            }

            // 拡大表示インジケーター
            if (isZoomedIn) {
                Surface(
                    color = Color.Black.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "中央10倍拡大中 (タップで解除)",
                        color = Color(0xFF00E676),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    val controlsContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // ピント調整スライダー（左端: +0.1f, 中点: 0.0f (無限遠), 右端: -0.1f）
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ピント位置 (LENS_FOCUS)", color = Color.LightGray, fontSize = 11.sp)
                        Text(
                            text = "${String.format(Locale.US, "%.3f", sliderFocusDistance.coerceAtLeast(0.0f))}f",
                            color = Color(0xFF00E676),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 天体撮影に特化した高精度微調整レンジ (0.000f 〜 0.030f)
                    val astrophotographyMax = 0.030f

                    Slider(
                        value = sliderFocusDistance.coerceIn(0.000f, astrophotographyMax),
                        onValueChange = { newValue ->
                            sliderFocusDistance = newValue
                        },
                        valueRange = 0.000f..astrophotographyMax,
                        enabled = !isAnalyzing,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF00E676),
                            activeTrackColor = Color(0xFF00E676),
                            inactiveTrackColor = Color.DarkGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0.000f (無限遠)", color = Color.Gray, fontSize = 10.sp)
                        Text("0.015f", color = Color.Gray, fontSize = 10.sp)
                        Text("0.030f (微調整)", color = Color.Gray, fontSize = 10.sp)
                    }
                }
            }

            // ステータスカード
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = currentProgressText,
                        color = Color.White,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 操作ボタン群 (リセット, オート, 適用)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // リセットボタン (0.0f 無限遠)
                OutlinedButton(
                    onClick = {
                        sliderFocusDistance = 0.0f
                        currentProgressText = "ピント位置を無限遠 (0.000f) にリセットしました。"
                    },
                    enabled = !isAnalyzing,
                    modifier = Modifier.height(42.dp),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                ) {
                    Text("リセット", color = Color.White, fontSize = 13.sp)
                }

                // オートボタン
                Button(
                    onClick = { runAutoFocusSweep() },
                    enabled = !isAnalyzing && !isCamera2BurstActive,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAnalyzing) Color.DarkGray else Color(0xFF1E88E5)
                    ),
                    modifier = Modifier.height(42.dp),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = if (isAnalyzing) "解析中..." else "オート",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 適用（確定保存）ボタン
                Button(
                    onClick = {
                        FocusSettingsManager.save(context, sliderFocusDistance.coerceAtLeast(0.0f))
                        currentProgressText = "ピント位置 (${String.format(Locale.US, "%.3f", sliderFocusDistance.coerceAtLeast(0.0f))}f) を保存・適用しました。"
                    },
                    enabled = !isAnalyzing,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                    modifier = Modifier.height(42.dp),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                ) {
                    Text("適用", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    previewBoxContent()
                }

                Column(
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight()
                        .background(Color(0xFF121212), RoundedCornerShape(12.dp))
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ScreenSwitchDropdown(
                        selectedTab = selectedTab,
                        onTabSelected = onTabSelected,
                        isCamera2BurstActive = isCamera2BurstActive,
                        isIntervalActive = isIntervalActive,
                        isSetupCompleted = isSetupCompleted,
                        isIntervalCompleted = isIntervalCompleted,
                        hasExistingIntervalFiles = hasExistingIntervalFiles,
                        onCancelSetup = onCancelSetup
                    )
                    controlsContent()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScreenSwitchDropdown(
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                    isCamera2BurstActive = isCamera2BurstActive,
                    isIntervalActive = isIntervalActive,
                    isSetupCompleted = isSetupCompleted,
                    isIntervalCompleted = isIntervalCompleted,
                    hasExistingIntervalFiles = hasExistingIntervalFiles,
                    onCancelSetup = onCancelSetup
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                ) {
                    previewBoxContent()
                }

                controlsContent()
            }
        }
    }
}
