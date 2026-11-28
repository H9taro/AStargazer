package jp.hisanet.astargazer.ui.setup

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.hisanet.astargazer.ui.MainMenuTab
import jp.hisanet.astargazer.ui.WorkflowStep
import jp.hisanet.astargazer.ui.camera.CameraPreview
import jp.hisanet.astargazer.ui.components.PortraitCropGuidesOverlay
import jp.hisanet.astargazer.ui.components.ScreenSwitchDropdown
import jp.hisanet.astargazer.util.FormatUtils

/**
 * 撮影前設定タブコンテンツ（北極星合わせ・マルチISO試写・試写結果選択・ダークフレーム撮影）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupTabContent(
    isCamera2BurstActive: Boolean,
    isIntervalActive: Boolean = false,
    currentStep: WorkflowStep,
    capturedTestBitmap: Bitmap?,
    selectedExposureSeconds: Double,
    isDropdownExpanded: Boolean,
    isProcessing: Boolean,
    statusMessage: String,
    multiTestResults: List<Pair<Int, Bitmap>>,
    selectedTestIso: Int,
    onIsoSelect: (Int, Bitmap) -> Unit,
    onExposureChange: (Double) -> Unit,
    onDropdownToggle: (Boolean) -> Unit,
    onShutterClick: () -> Unit,
    isLandscape: Boolean = false,
    selectedTab: MainMenuTab = MainMenuTab.SETUP,
    onTabSelected: (MainMenuTab) -> Unit = {},
    isSetupCompleted: Boolean = false,
    isIntervalCompleted: Boolean = false,
    hasExistingIntervalFiles: Boolean = false,
    onCancelSetup: () -> Unit = {}
) {
    val latestSelectedTestIso = rememberUpdatedState(selectedTestIso)

    val displayCapturedBitmap = androidx.compose.runtime.remember(capturedTestBitmap, isLandscape) {
        if (capturedTestBitmap != null) {
            val rotation = if (isLandscape) -90f else 0f
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(
                capturedTestBitmap,
                0, 0,
                capturedTestBitmap.width, capturedTestBitmap.height,
                matrix,
                true
            )
        } else {
            null
        }
    }

    val previewContent: @Composable () -> Unit = {
        if (currentStep == WorkflowStep.TEST_RESULT_DISPLAY && displayCapturedBitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(multiTestResults) {
                        var totalDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDrag = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                totalDrag += dragAmount
                                change.consume()
                            },
                            onDragEnd = {
                                if (multiTestResults.size > 1 &&
                                    (totalDrag > 60f || totalDrag < -60f)
                                ) {
                                    val currentIndex = multiTestResults
                                        .indexOfFirst { it.first == latestSelectedTestIso.value }
                                        .coerceAtLeast(0)
                                    val nextIndex = if (totalDrag > 0f) {
                                        (currentIndex - 1 + multiTestResults.size) % multiTestResults.size
                                    } else {
                                        (currentIndex + 1) % multiTestResults.size
                                    }
                                    val (iso, bmp) = multiTestResults[nextIndex]
                                    onIsoSelect(iso, bmp)
                                }
                            },
                            onDragCancel = { totalDrag = 0f }
                        )
                    }
            ) {
                Image(
                    bitmap = displayCapturedBitmap.asImageBitmap(),
                    contentDescription = "試写結果",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )

                if (multiTestResults.size > 1) {
                    val currentIndex = multiTestResults.indexOfFirst { it.first == selectedTestIso }
                        .let { if (it < 0) 0 else it }
                    Surface(
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp)
                    ) {
                        Text(
                            text = "ISO: $selectedTestIso (${currentIndex + 1}/${multiTestResults.size})",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        } else if (isCamera2BurstActive || isIntervalActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isIntervalActive) "インターバル撮影中...\n(バックグラウンドで継続中)" else statusMessage,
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

    val shutterButtonContent: @Composable () -> Unit = {
        Button(
            onClick = onShutterClick,
            enabled = !isCamera2BurstActive || currentStep == WorkflowStep.POLARIS_TEST_SHOOTING_ADJUST || currentStep == WorkflowStep.TEST_RESULT_DISPLAY || currentStep == WorkflowStep.DARK_FRAME_SHOOTING,
            modifier = Modifier.size(72.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isProcessing) Color(0xFFD32F2F) else Color.Red
            ),
            contentPadding = PaddingValues(0.dp)
        ) {
            if (isProcessing) {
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

    val headerContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            val isChangeable =
                currentStep == WorkflowStep.DARK_FRAME_NOTICE || currentStep == WorkflowStep.POLARIS_ALIGNMENT_NOTICE

            ExposedDropdownMenuBox(
                expanded = isDropdownExpanded && isChangeable,
                onExpandedChange = {
                    if (isChangeable) onDropdownToggle(!isDropdownExpanded)
                }
            ) {
                OutlinedTextField(
                    value = FormatUtils.formatExposureSeconds(selectedExposureSeconds),
                    onValueChange = {},
                    readOnly = true,
                    enabled = isChangeable,
                    label = { Text("露出", color = Color.LightGray, fontSize = 9.sp) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = isDropdownExpanded && isChangeable)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        disabledTextColor = Color.LightGray,
                        focusedBorderColor = Color(0xFF1E88E5),
                        unfocusedBorderColor = Color.Gray,
                        disabledBorderColor = Color.DarkGray,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = isDropdownExpanded && isChangeable,
                    onDismissRequest = { onDropdownToggle(false) }
                ) {
                    FormatUtils.EXPOSURE_TIMES_SECONDS.forEach { seconds ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    FormatUtils.formatExposureSeconds(seconds),
                                    color = Color.White
                                )
                            },
                            onClick = {
                                onExposureChange(seconds)
                                onDropdownToggle(false)
                            }
                        )
                    }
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
            }

            Column(
                modifier = Modifier
                    .width(280.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF121212))
                    .padding(16.dp),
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
                        isIntervalActive = false,
                        isSetupCompleted = isSetupCompleted,
                        isIntervalCompleted = isIntervalCompleted,
                        hasExistingIntervalFiles = hasExistingIntervalFiles,
                        onCancelSetup = onCancelSetup
                    )
                    headerContent()

                    if (currentStep != WorkflowStep.POLARIS_ALIGNMENT_NOTICE && statusMessage.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.75f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = statusMessage,
                                color = Color.White,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }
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
            PortraitCropGuidesOverlay(isLandscape = false)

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
                    isIntervalActive = false,
                    isSetupCompleted = isSetupCompleted,
                    isIntervalCompleted = isIntervalCompleted,
                    hasExistingIntervalFiles = hasExistingIntervalFiles,
                    onCancelSetup = onCancelSetup
                )
                headerContent()
            }

            if (currentStep != WorkflowStep.POLARIS_ALIGNMENT_NOTICE && statusMessage.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 120.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = statusMessage,
                        color = Color.White,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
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
