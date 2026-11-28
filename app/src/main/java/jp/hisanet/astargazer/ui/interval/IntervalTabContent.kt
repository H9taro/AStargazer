package jp.hisanet.astargazer.ui.interval

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.hisanet.astargazer.ui.MainMenuTab
import jp.hisanet.astargazer.ui.camera.CameraPreview
import jp.hisanet.astargazer.ui.components.PortraitCropGuidesOverlay
import jp.hisanet.astargazer.ui.components.ScreenSwitchDropdown
import jp.hisanet.astargazer.util.AudioTriggerHelper
import jp.hisanet.astargazer.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * インターバル撮影タブコンテンツ
 */
@Composable
fun IntervalTabContent(
    isIntervalActive: Boolean,
    isCamera2BurstActive: Boolean,
    camera2BurstStatus: String,
    shotCount: Int,
    remainingShots: Int,
    elapsedSeconds: Int,
    selectedExposureSeconds: Double,
    latestIntervalBitmap: Bitmap?,
    onTriggerShutter: () -> Unit,
    isLandscape: Boolean = false,
    selectedTab: MainMenuTab = MainMenuTab.INTERVAL,
    onTabSelected: (MainMenuTab) -> Unit = {},
    isSetupCompleted: Boolean = false,
    isIntervalCompleted: Boolean = false,
    hasExistingIntervalFiles: Boolean = false,
    onCancelSetup: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isAudioTriggerWaiting by remember { mutableStateOf(false) }
    var audioTriggerCountdown by remember { mutableIntStateOf(5) }
    var audioTriggerHelper by remember { mutableStateOf<AudioTriggerHelper?>(null) }
    val audioSensitivityThreshold by rememberSaveable { mutableDoubleStateOf(1500.0) }
    var pressStartTime by remember { mutableStateOf(0L) }

    LaunchedEffect(isAudioTriggerWaiting) {
        if (isAudioTriggerWaiting) {
            while (audioTriggerCountdown > 0 && isAudioTriggerWaiting) {
                delay(1000.milliseconds)
                audioTriggerCountdown--
            }
            if (isAudioTriggerWaiting) {
                audioTriggerHelper?.stopListening()
                audioTriggerHelper = null
                isAudioTriggerWaiting = false
                onTriggerShutter()
            }
        }
    }

    LaunchedEffect(isIntervalActive) {
        if (isIntervalActive && isAudioTriggerWaiting) {
            audioTriggerHelper?.stopListening()
            audioTriggerHelper = null
            isAudioTriggerWaiting = false
        }
    }

    val displayIntervalBitmap = remember(latestIntervalBitmap, isLandscape) {
        if (latestIntervalBitmap != null) {
            val rotation = if (isLandscape) -90f else 0f
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(
                latestIntervalBitmap,
                0, 0,
                latestIntervalBitmap.width, latestIntervalBitmap.height,
                matrix,
                true
            )
        } else {
            null
        }
    }

    val previewContent: @Composable () -> Unit = {
        if (displayIntervalBitmap != null) {
            Image(
                bitmap = displayIntervalBitmap.asImageBitmap(),
                contentDescription = "直近のインターバル撮影画像",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        } else if (isCamera2BurstActive || isIntervalActive || isAudioTriggerWaiting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isAudioTriggerWaiting) "🎤 マイク音量検知待機中...\n(${audioTriggerCountdown}秒 または音量検知で開始)" else (if (isIntervalActive) "インターバル撮影中...\n(バックグラウンドで継続中)" else camera2BurstStatus),
                    color = Color.White,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            CameraPreview(
                modifier = Modifier.fillMaxSize()
            )
            PortraitCropGuidesOverlay(isLandscape = isLandscape)
        }
    }

    val headerContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "露出: ${FormatUtils.formatExposureSeconds(selectedExposureSeconds)}",
                    color = Color.White,
                    fontSize = 11.sp,
                    textAlign = TextAlign.End
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "撮影: ${shotCount}コマ (${elapsedSeconds}秒)",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "残り: 約${remainingShots}枚",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                )
            }
        }
    }

    val shutterButtonContent: @Composable () -> Unit = {
        Button(
            onClick = {
                if (!isAudioTriggerWaiting) {
                    onTriggerShutter()
                }
            },
            enabled = isIntervalActive || !isCamera2BurstActive,
            modifier = Modifier
                .size(72.dp)
                .pointerInput(isIntervalActive, isAudioTriggerWaiting) {
                    if (!isIntervalActive) {
                        detectTapGestures(
                            onPress = {
                                pressStartTime = System.currentTimeMillis()
                                val released = try {
                                    tryAwaitRelease()
                                } catch (_: Exception) {
                                    false
                                }
                                val holdDuration = System.currentTimeMillis() - pressStartTime
                                if (released) {
                                    if (holdDuration >= 800L) {
                                        val seconds = (holdDuration / 1000L).toInt().coerceIn(3, 15)
                                        audioTriggerCountdown = seconds
                                        isAudioTriggerWaiting = true
                                        audioTriggerHelper = AudioTriggerHelper(context, threshold = audioSensitivityThreshold) {
                                            coroutineScope.launch(Dispatchers.Main) {
                                                audioTriggerHelper?.stopListening()
                                                audioTriggerHelper = null
                                                isAudioTriggerWaiting = false
                                                onTriggerShutter()
                                            }
                                        }
                                        audioTriggerHelper?.startListening()
                                    } else {
                                        if (isAudioTriggerWaiting) {
                                            audioTriggerHelper?.stopListening()
                                            audioTriggerHelper = null
                                            isAudioTriggerWaiting = false
                                        } else {
                                            onTriggerShutter()
                                        }
                                    }
                                } else {
                                    if (isAudioTriggerWaiting) {
                                        audioTriggerHelper?.stopListening()
                                        audioTriggerHelper = null
                                        isAudioTriggerWaiting = false
                                    }
                                }
                            }
                        )
                    }
                },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isIntervalActive || isAudioTriggerWaiting) Color(0xFFD32F2F) else Color.Red
            ),
            contentPadding = PaddingValues(0.dp)
        ) {
            if (isIntervalActive || isAudioTriggerWaiting) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(Color.White, RoundedCornerShape(4.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .background(Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(Color.Red, CircleShape)
                    )
                }
            }
        }
    }

    if (isLandscape) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                previewContent()

                if (latestIntervalBitmap != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp)
                    ) {
                        Text(
                            text = "📷 撮影確認: ${shotCount}コマ目",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .width(280.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF121212))
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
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
                    headerContent()
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    shutterButtonContent()
                }
            }
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            previewContent()

            if (latestIntervalBitmap != null) {
                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 90.dp)
                ) {
                    Text(
                        text = "📷 撮影確認: ${shotCount}コマ目",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                headerContent()
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                shutterButtonContent()
            }
        }
    }
}
