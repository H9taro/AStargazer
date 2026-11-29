package jp.hisanet.astargazer.ui

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import jp.hisanet.astargazer.model.*
import jp.hisanet.astargazer.ui.camera.CameraControlManager
import jp.hisanet.astargazer.ui.interval.IntervalTabContent
import jp.hisanet.astargazer.ui.setup.SetupTabContent
import jp.hisanet.astargazer.util.Camera2BurstSession
import jp.hisanet.astargazer.util.ExifHelper
import jp.hisanet.astargazer.util.FileViewerHelper
import jp.hisanet.astargazer.util.FormatUtils
import jp.hisanet.astargazer.util.ImageContrastAnalyzer
import jp.hisanet.astargazer.util.IntervalShootingManager
import jp.hisanet.astargazer.util.LocationHelper
import jp.hisanet.astargazer.util.StorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

/**
 * 露出時間の選択肢
 */
val EXPOSURE_TIMES_SECONDS = FormatUtils.EXPOSURE_TIMES_SECONDS

/**
 * 露出時間のフォーマット
 */
val formatExposureSeconds: (Double) -> String = { seconds -> FormatUtils.formatExposureSeconds(seconds) }

/**
 * メニュータブ（「保存」を「仕上げ」に変更）
 */
enum class MainMenuTab(val label: String) {
    SETUP("撮影前設定"),
    INTERVAL("インターバル撮影"),
    FOCUS_SETUP("ピント設定"),
    SAVE("仕上げ")
}

/**
 * 撮影前設定ワークフロー
 */
enum class WorkflowStep {
    DARK_FRAME_NOTICE,              // 1a. ダークフレーム撮影案内（レンズを覆う）
    DARK_FRAME_SHOOTING,            // 1b. ダークフレーム撮影実行
    POLARIS_ALIGNMENT_NOTICE,       // 2. 北極星合わせ案内
    POLARIS_TEST_SHOOTING_ADJUST,   // 3. 試写と自動調整（ノイズ減算適用）
    TEST_RESULT_DISPLAY,            // 4. 試写結果表示
    SETUP_COMPLETED                 // 5. 撮影前設定完了
}

@Composable
fun MainScreen() {
    val context = LocalContext.current

    // パーミッション状態 (カメラ & 位置情報 & メディア読み込み)
    var hasPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED)
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraGranted = permissions[Manifest.permission.CAMERA] ?: false
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val audioGranted = permissions[Manifest.permission.RECORD_AUDIO] ?: false
        val mediaGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || permissions[Manifest.permission.READ_MEDIA_IMAGES] ?: false
        hasPermissions = cameraGranted && locationGranted && audioGranted && mediaGranted
    }

    LaunchedEffect(Unit) {
        if (!hasPermissions) {
            val perms = mutableListOf(
                Manifest.permission.CAMERA,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.RECORD_AUDIO
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.READ_MEDIA_IMAGES)
            } else {
                perms.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            permissionLauncher.launch(perms.toTypedArray())
        }
    }

    if (!hasPermissions) {
        PermissionRequestContent {
            val perms = mutableListOf(
                Manifest.permission.CAMERA,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.RECORD_AUDIO
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.READ_MEDIA_IMAGES)
            } else {
                perms.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            permissionLauncher.launch(perms.toTypedArray())
        }
    } else {
        MainAppContent()
    }
}

@Composable
private fun PermissionRequestContent(onRequestPermission: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "カメラおよび位置情報の権限が必要です",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "星空の試写、インターバル撮影、および写真へのGPS位置情報付与を行うため、権限が必要です。",
                color = Color.LightGray,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5))
            ) {
                Text(text = "権限を許可する", color = Color.White)
            }
        }
    }
}

@androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
@Composable
private fun MainAppContent() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableStateOf(MainMenuTab.SETUP) }

    val intervalState by IntervalShootingManager.state.collectAsState()
    val isIntervalActive = intervalState !is IntervalShootingState.Idle && intervalState !is IntervalShootingState.Error

    var isSetupCompleted by rememberSaveable { mutableStateOf(false) }
    var isIntervalCompleted by rememberSaveable { mutableStateOf(false) }

    // 前回の撮影画像ファイルまたはインターバル撮影セッションディレクトリがストレージに残っているかどうか
    val hasExistingIntervalFiles = true

    var capturedTestBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var latestIntervalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    var isCamera2BurstActive by remember { mutableStateOf(false) }
    var camera2BurstStatus by remember { mutableStateOf("") }
    var shotCount by remember { mutableIntStateOf(0) }
    var remainingShots by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    var currentStep by rememberSaveable { mutableStateOf(WorkflowStep.POLARIS_ALIGNMENT_NOTICE) }

    var selectedExposureSeconds by rememberSaveable { mutableDoubleStateOf(4.0) }
    var isDropdownExpanded by remember { mutableStateOf(false) }

    var isTestShootingInterrupted by remember { mutableStateOf(false) }
    var activeTestSession by remember { mutableStateOf<Camera2BurstSession?>(null) }
    var returnTabAfterDarkFrame by rememberSaveable { mutableStateOf<MainMenuTab?>(null) }
    var multiTestResults by remember { mutableStateOf<List<Pair<Int, Bitmap>>>(emptyList()) }
    var selectedTestIso by rememberSaveable { mutableIntStateOf(400) }

    var statusMessage by remember {
        mutableStateOf("")
    }

    // 通知権限ランチャー (Android 13+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val optimalIso = selectedTestIso
            val baseLocation = LocationHelper.getLastKnownLocation(context)
            IntervalShootingManager.startService(
                context = context,
                exposureSeconds = selectedExposureSeconds,
                iso = optimalIso,
                location = baseLocation
            )
        } else {
            statusMessage = "通知権限が拒否されたため、インターバル撮影を開始できません。"
        }
    }

    var previousIntervalState by remember { mutableStateOf<IntervalShootingState>(IntervalShootingState.Idle) }

    // サービスからの StateFlow 変化を UI に同期
    LaunchedEffect(intervalState) {
        val prevState = previousIntervalState
        previousIntervalState = intervalState

        when (val state = intervalState) {
            is IntervalShootingState.Shooting -> {
                shotCount = state.shotCount
                remainingShots = state.remainingShots
                elapsedSeconds = state.elapsedSeconds
                isIntervalCompleted = true
                if (state.latestImagePath != null) {
                    withContext(Dispatchers.IO) {
                        val bmp = BitmapFactory.decodeFile(state.latestImagePath)
                        withContext(Dispatchers.Main) {
                            if (bmp != null) {
                                latestIntervalBitmap?.recycle()
                                latestIntervalBitmap = bmp
                            }
                        }
                    }
                }
            }
            is IntervalShootingState.Idle -> {
                if (prevState is IntervalShootingState.Shooting || prevState is IntervalShootingState.Stopping) {
                    if (shotCount > 0 || isIntervalCompleted) {
                        isIntervalCompleted = true
                        selectedTab = MainMenuTab.SAVE
                    }
                }
            }
            is IntervalShootingState.Error -> {
                statusMessage = "インターバル撮影エラー: ${state.message}"
            }
            else -> {}
        }
    }

    // 設定キャンセル・リセット
    fun cancelSetup() {
        if (isIntervalActive) {
            IntervalShootingManager.stopService(context)
        }
        isProcessing = false
        isSetupCompleted = false
        isIntervalCompleted = false
        elapsedSeconds = 0
        currentStep = WorkflowStep.POLARIS_ALIGNMENT_NOTICE
        capturedTestBitmap = null
        latestIntervalBitmap?.recycle()
        latestIntervalBitmap = null

        statusMessage = ""
        selectedTab = MainMenuTab.SETUP
    }

    // インターバル撮影開始リクエスト (権限チェック込み)
    fun requestStartIntervalShooting() {
        latestIntervalBitmap?.recycle()
        latestIntervalBitmap = null
        shotCount = 0
        elapsedSeconds = 0

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionCheck = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (permissionCheck != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }

        val optimalIso = selectedTestIso
        val baseLocation = LocationHelper.getLastKnownLocation(context)
        IntervalShootingManager.startService(
            context = context,
            exposureSeconds = selectedExposureSeconds,
            iso = optimalIso,
            location = baseLocation
        )
    }

    fun finalizeSetup(targetIso: Int) {
        isProcessing = true
        statusMessage = "設定を保存中..."
        coroutineScope.launch {
            try {
                val bitmap = capturedTestBitmap ?: error("試写画像がありません")
                val finalBitmap = bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, true)

                val score = withContext(Dispatchers.Default) {
                    ImageContrastAnalyzer.calculateContrastScore(finalBitmap)
                }
                val scoreFormatted = String.format(Locale.JAPAN, "%.1f", score)
                capturedTestBitmap = finalBitmap

                delay(600.milliseconds)

                statusMessage = "試写完了 (スコア: $scoreFormatted, ISO: $targetIso)。設定完了！"
                currentStep = WorkflowStep.SETUP_COMPLETED
                isSetupCompleted = true
                isCamera2BurstActive = false
                selectedTab = MainMenuTab.INTERVAL
            } catch (exception: Exception) {
                Log.e("MainScreen", "Setup completion failed", exception)
                statusMessage = "設定完了エラー: ${exception.message}"
            } finally {
                isProcessing = false
            }
        }
    }

    // ダークフレーム撮影実行（GPS情報付与）
    fun runDarkFrameShooting() {
        val targetIso = selectedTestIso
        val exposureSeconds = selectedExposureSeconds
        val exposureTimeNs = (exposureSeconds * 1_000_000_000.0).toLong()
        val currentLocation = LocationHelper.getLastKnownLocation(context)
        val darkFrameFile = StorageHelper.getDarkFrameFile(exposureSeconds, targetIso)
        val tempJpegFile = StorageHelper.getDarkFrameCaptureTempFile(context)
        isProcessing = true
        isCamera2BurstActive = true
        statusMessage =
            "レンズを覆ってください。ダークフレーム撮影中 (${formatExposureSeconds(exposureSeconds)}, ISO: $targetIso)..."

        coroutineScope.launch {
            var session: Camera2BurstSession? = null
            try {
                delay(500.milliseconds)
                session = Camera2BurstSession.open(
                    context = context,
                    exposureSeconds = exposureSeconds,
                    iso = targetIso,
                    location = currentLocation
                )
                activeTestSession = session
                val frame = session.captureSingleFrame(tempJpegFile)
                session.close()
                session = null
                activeTestSession = null

                withContext(Dispatchers.IO) {
                    val bitmap = BitmapFactory.decodeFile(tempJpegFile.absolutePath)
                        ?: error("ダークフレームJPEGを読み込めませんでした")
                    try {
                        FileOutputStream(darkFrameFile).use { output ->
                            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                                "ダークフレームPNGを保存できませんでした"
                            }
                        }
                    } finally {
                        bitmap.recycle()
                    }

                    ExifHelper.saveExifAttributes(
                        file = darkFrameFile,
                        iso = frame.iso ?: targetIso,
                        exposureSeconds =
                            (frame.exposureTimeNs ?: exposureTimeNs) / 1_000_000_000.0
                    )
                }
                tempJpegFile.delete()
                FileViewerHelper.scanFile(context, darkFrameFile)

                statusMessage = "ダークフレーム撮影完了。レンズカバーを外してください。"
                delay(500.milliseconds)
                isProcessing = false
                isCamera2BurstActive = false
                if (returnTabAfterDarkFrame == MainMenuTab.SAVE) {
                    returnTabAfterDarkFrame = null
                    selectedTab = MainMenuTab.SAVE
                    statusMessage = "ダークフレーム撮影完了。仕上げを再開できます。"
                } else {
                    finalizeSetup(targetIso)
                }
            } catch (exception: Exception) {
                Log.e("MainScreen", "Dark frame capture failed", exception)
                statusMessage = "ダークフレーム撮影エラー: ${exception.message}"
                isProcessing = false
                isCamera2BurstActive = false
            } finally {
                session?.close()
                activeTestSession = null
            }
        }
    }

    val onTriggerShutter: () -> Unit = {
        if (isProcessing) {
            when (currentStep) {
                WorkflowStep.POLARIS_TEST_SHOOTING_ADJUST,
                WorkflowStep.TEST_RESULT_DISPLAY -> {
                    isTestShootingInterrupted = true
                    activeTestSession?.close()
                    activeTestSession = null
                    isProcessing = false
                    isCamera2BurstActive = false
                    statusMessage = "試写を中断しました。撮影できた画像を確認してください。"
                }
                WorkflowStep.DARK_FRAME_SHOOTING -> {
                    activeTestSession?.close()
                    activeTestSession = null
                    isProcessing = false
                    isCamera2BurstActive = false
                    currentStep = WorkflowStep.POLARIS_ALIGNMENT_NOTICE
                    statusMessage = "ダークフレーム撮影をキャンセルしました。再度試写を行ってください。"
                }
                else -> {
                    cancelSetup()
                }
            }
        } else {
            when (selectedTab) {
                MainMenuTab.SETUP -> {
                    when (currentStep) {
                        WorkflowStep.DARK_FRAME_NOTICE -> {
                            currentStep = WorkflowStep.DARK_FRAME_SHOOTING
                        }

                        WorkflowStep.DARK_FRAME_SHOOTING -> {
                            activeTestSession?.close()
                            activeTestSession = null
                            isProcessing = false
                            isCamera2BurstActive = false
                            currentStep = WorkflowStep.POLARIS_ALIGNMENT_NOTICE
                            statusMessage =
                                "ダークフレーム撮影をキャンセルしました。再度試写を行ってください。"
                        }

                        WorkflowStep.POLARIS_ALIGNMENT_NOTICE -> currentStep =
                            WorkflowStep.POLARIS_TEST_SHOOTING_ADJUST

                        WorkflowStep.POLARIS_TEST_SHOOTING_ADJUST,
                        WorkflowStep.TEST_RESULT_DISPLAY -> {
                            val targetIso = selectedTestIso
                            if (StorageHelper.hasValidDarkFrame(
                                    selectedExposureSeconds,
                                    targetIso
                                )
                            ) {
                                finalizeSetup(targetIso)
                            } else {
                                currentStep = WorkflowStep.DARK_FRAME_NOTICE
                                statusMessage =
                                    "この露出・ISO($targetIso)のダークフレームがありません。\nカメラのレンズを覆ってから、シャッターを押してください。"
                            }
                        }

                        WorkflowStep.SETUP_COMPLETED -> currentStep =
                            WorkflowStep.POLARIS_ALIGNMENT_NOTICE
                    }
                }

                MainMenuTab.INTERVAL -> {
                    if (isIntervalActive) {
                        IntervalShootingManager.stopService(context)
                        statusMessage =
                            "停止要求を受け付けました。撮影中のコマを保存して停止します。"
                        if (shotCount > 0) {
                            isIntervalCompleted = true
                            selectedTab = MainMenuTab.SAVE
                        }
                    } else {
                        requestStartIntervalShooting()
                    }
                }

                MainMenuTab.SAVE -> {}
                MainMenuTab.FOCUS_SETUP -> {}
            }
        }
    }

    // 試写と自動調整（マルチISO試写、最低ISOから最高ISOまで1段ずつ、途中中断対応）
    fun runTestShootingAndAutoAdjust() {
        val baseIso =
            CameraControlManager.calculateOptimalIsoForExposure(selectedExposureSeconds)
        isProcessing = true
        isCamera2BurstActive = true
        isTestShootingInterrupted = false
        statusMessage = "マルチISO試写を実行中...（シャッター押下で中断可能）"

        val currentLocation = LocationHelper.getLastKnownLocation(context)

        coroutineScope.launch {
            try {
                val cameraManager =
                    context.getSystemService(android.hardware.camera2.CameraManager::class.java)
                val cameraId = cameraManager?.cameraIdList?.firstOrNull { id ->
                    cameraManager.getCameraCharacteristics(id)[android.hardware.camera2.CameraCharacteristics.LENS_FACING] ==
                            android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK
                } ?: cameraManager?.cameraIdList?.firstOrNull()
                val characteristics = cameraId?.let { cameraManager?.getCameraCharacteristics(it) }
                val sensitivityRange =
                    characteristics?.get(android.hardware.camera2.CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
                val minIso = sensitivityRange?.lower ?: 100
                val maxIso = sensitivityRange?.upper ?: 6400

                val minTestIso = maxOf(baseIso, minIso)
                val list = mutableListOf<Int>()
                var currentIso = minTestIso
                while (currentIso <= maxIso) {
                    list.add(currentIso)
                    if (currentIso >= maxIso) break
                    val nextIso = currentIso * 2
                    if (nextIso > maxIso) {
                        list.add(maxIso)
                        break
                    }
                    currentIso = nextIso
                }
                val isos = list.distinct()

                val results = mutableListOf<Pair<Int, Bitmap>>()
                for (iso in isos) {
                    if (isTestShootingInterrupted) {
                        Log.i("MainScreen", "Test shooting interrupted by user at ISO $iso")
                        break
                    }
                    var session: Camera2BurstSession? = null
                    try {
                        session = Camera2BurstSession.open(
                            context = context,
                            exposureSeconds = selectedExposureSeconds,
                            iso = iso,
                            location = currentLocation
                        )
                        activeTestSession = session
                        if (isTestShootingInterrupted) {
                            session.close()
                            activeTestSession = null
                            break
                        }
                        val testFile = StorageHelper.getTestShootingFile(iso)
                        session.captureBatch(1) { testFile }.single()
                        val bmp = withContext(Dispatchers.IO) {
                            BitmapFactory.decodeFile(testFile.absolutePath)
                        } ?: continue
                        results.add(iso to bmp)

                        // 試写を1枚撮影するごとに撮影結果の画像を表示する
                        multiTestResults = results.toList()
                        selectedTestIso = iso
                        capturedTestBitmap = bmp
                        currentStep = WorkflowStep.TEST_RESULT_DISPLAY
                        statusMessage = "試写撮影中（${results.size}/${isos.size}枚）: ISO $iso 撮影完了。スワイプで切り替え、シャッターで確定または中断"

                        FileViewerHelper.scanFile(context, testFile)
                    } catch (e: Exception) {
                        if (isTestShootingInterrupted) {
                            Log.i("MainScreen", "Test shooting capture aborted by user")
                            break
                        } else {
                            throw e
                        }
                    } finally {
                        session?.close()
                        activeTestSession = null
                    }
                }

                if (results.isEmpty()) {
                    if (isTestShootingInterrupted) {
                        statusMessage = "試写を中断しました。撮影前設定に戻ります。"
                        currentStep = WorkflowStep.POLARIS_ALIGNMENT_NOTICE
                        return@launch
                    }
                    error("試写画像を取得できませんでした")
                }

                multiTestResults = results
                val initialResult = results.first()
                selectedTestIso = initialResult.first
                capturedTestBitmap = initialResult.second

                statusMessage =
                    "試写完了（${results.size}枚）。左右スワイプで画像を切り替え、シャッターで確定します。"
                currentStep = WorkflowStep.TEST_RESULT_DISPLAY
            } catch (exception: Exception) {
                Log.e("MainScreen", "Test capture failed", exception)
                statusMessage = "試写撮影エラー: ${exception.message}"
            } finally {
                isProcessing = false
                isCamera2BurstActive = false
                activeTestSession = null
            }
        }
    }

    // ワークフロー監視
    LaunchedEffect(currentStep) {
        when (currentStep) {
            WorkflowStep.DARK_FRAME_SHOOTING -> runDarkFrameShooting()
            WorkflowStep.POLARIS_TEST_SHOOTING_ADJUST -> runTestShootingAndAutoAdjust()
            else -> {}
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when (selectedTab) {
            MainMenuTab.SETUP -> {
                SetupTabContent(
                    isCamera2BurstActive = isCamera2BurstActive,
                    isIntervalActive = isIntervalActive,
                    currentStep = currentStep,
                    capturedTestBitmap = capturedTestBitmap,
                    selectedExposureSeconds = selectedExposureSeconds,
                    isDropdownExpanded = isDropdownExpanded,
                    isProcessing = isProcessing,
                    statusMessage = statusMessage,
                    multiTestResults = multiTestResults,
                    selectedTestIso = selectedTestIso,
                    onIsoSelect = { iso, bmp ->
                        selectedTestIso = iso
                        capturedTestBitmap = bmp
                    },
                    onExposureChange = { selectedExposureSeconds = it },
                    onDropdownToggle = { isDropdownExpanded = it },
                    onShutterClick = onTriggerShutter,
                    isLandscape = isLandscape,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    isSetupCompleted = isSetupCompleted,
                    isIntervalCompleted = isIntervalCompleted,
                    hasExistingIntervalFiles = hasExistingIntervalFiles,
                    onCancelSetup = { cancelSetup() }
                )
            }

            MainMenuTab.FOCUS_SETUP -> {
                jp.hisanet.astargazer.ui.focus.FocusSetupTabContent(
                    context = context,
                    coroutineScope = coroutineScope,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    isCamera2BurstActive = isCamera2BurstActive,
                    isIntervalActive = isIntervalActive,
                    isSetupCompleted = isSetupCompleted,
                    isIntervalCompleted = isIntervalCompleted,
                    hasExistingIntervalFiles = hasExistingIntervalFiles,
                    onCancelSetup = { cancelSetup() },
                    isLandscape = isLandscape
                )
            }

            MainMenuTab.INTERVAL -> {
                IntervalTabContent(
                    isIntervalActive = isIntervalActive,
                    isCamera2BurstActive = isCamera2BurstActive,
                    camera2BurstStatus = camera2BurstStatus,
                    shotCount = shotCount,
                    remainingShots = remainingShots,
                    elapsedSeconds = elapsedSeconds,
                    selectedExposureSeconds = selectedExposureSeconds,
                    latestIntervalBitmap = latestIntervalBitmap,
                    onTriggerShutter = onTriggerShutter,
                    isLandscape = isLandscape,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    isSetupCompleted = isSetupCompleted,
                    isIntervalCompleted = isIntervalCompleted,
                    hasExistingIntervalFiles = hasExistingIntervalFiles,
                    onCancelSetup = { cancelSetup() }
                )
            }

            MainMenuTab.FOCUS_SETUP -> {
                jp.hisanet.astargazer.ui.focus.FocusSetupTabContent(
                    context = context,
                    coroutineScope = coroutineScope,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    isCamera2BurstActive = isCamera2BurstActive,
                    isIntervalActive = isIntervalActive,
                    isSetupCompleted = isSetupCompleted,
                    isIntervalCompleted = isIntervalCompleted,
                    hasExistingIntervalFiles = hasExistingIntervalFiles,
                    onCancelSetup = { cancelSetup() },
                    isLandscape = isLandscape
                )
            }

            MainMenuTab.SAVE -> {
                SaveTabContent(
                    context = context,
                    coroutineScope = coroutineScope,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    onNavigateToDarkFrameShooting = { sessionExposure, sessionIso ->
                        selectedExposureSeconds = sessionExposure
                        selectedTestIso = sessionIso
                        returnTabAfterDarkFrame = MainMenuTab.SAVE
                        selectedTab = MainMenuTab.SETUP
                        currentStep = WorkflowStep.DARK_FRAME_NOTICE
                        statusMessage = "カメラのレンズを完全に覆ってください。\n準備ができたらシャッターボタンを押してダークフレームを撮影します。"
                    },
                    isSetupCompleted = isSetupCompleted,
                    isIntervalCompleted = isIntervalCompleted,
                    hasExistingIntervalFiles = hasExistingIntervalFiles,
                    onCancelSetup = { cancelSetup() }
                )
            }

            MainMenuTab.FOCUS_SETUP -> {
                jp.hisanet.astargazer.ui.focus.FocusSetupTabContent(
                    context = context,
                    coroutineScope = coroutineScope,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    isCamera2BurstActive = isCamera2BurstActive,
                    isIntervalActive = isIntervalActive,
                    isSetupCompleted = isSetupCompleted,
                    isIntervalCompleted = isIntervalCompleted,
                    hasExistingIntervalFiles = hasExistingIntervalFiles,
                    onCancelSetup = { cancelSetup() },
                    isLandscape = isLandscape
                )
            }
        }
    }
}
