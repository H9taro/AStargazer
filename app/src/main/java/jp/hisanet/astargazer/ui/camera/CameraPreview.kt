package jp.hisanet.astargazer.ui.camera

import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner

@OptIn(ExperimentalCamera2Interop::class)
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    focusDistance: Float? = null,
    rebindTrigger: Int = 0
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var activeCamera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(focusDistance, activeCamera) {
        val cam = activeCamera
        if (cam != null && focusDistance != null) {
            CameraControlManager.updatePreviewFocusDistance(cam, focusDistance, context)
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, rebindTrigger) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var isDisposed = false

        val bindCamera = Runnable {
            if (!isDisposed) {
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    cameraProvider.unbindAll()

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                    Log.i("Camera2Perf", "Preview bind start")
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview
                    )
                    activeCamera = camera
                    val usedMaxIso = applyStarVisibilitySettings(camera, context)
                    Log.i("CameraPreview", "CameraPreview applied fixed star visibility settings: Max ISO=$usedMaxIso, Exposure=0.25s, Focus=0.0f")
                    Log.i("Camera2Perf", "Preview bind complete")
                } catch (e: Exception) {
                    Log.e("CameraPreview", "Camera binding failed, retrying in 500ms...", e)
                    Handler(Looper.getMainLooper()).postDelayed({
                        if (!isDisposed) {
                            try {
                                val cameraProvider = cameraProviderFuture.get()
                                cameraProvider.unbindAll()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val camera = cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview
                                )
                                val usedMaxIso = applyStarVisibilitySettings(camera, context)
                                Log.i("CameraPreview", "CameraPreview retry applied fixed star visibility settings: Max ISO=$usedMaxIso, Exposure=0.25s, Focus=0.0f")
                                Log.i("Camera2Perf", "Preview bind retry complete")
                            } catch (retryEx: Exception) {
                                Log.e("CameraPreview", "Camera binding retry failed", retryEx)
                            }
                        }
                    }, 500)
                }
            } else {
                Log.i("CameraPreview", "Skipping bindCamera because CameraPreview is already disposed")
            }
        }

        cameraProviderFuture.addListener(bindCamera, executor)

        onDispose {
            isDisposed = true
            try {
                val cameraProvider = cameraProviderFuture.get()
                cameraProvider.unbindAll()
            } catch (e: Exception) {
                Log.e("CameraPreview", "Camera unbind failed", e)
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    ) { _ -> }
}

@OptIn(ExperimentalCamera2Interop::class)
private fun applyStarVisibilitySettings(camera: Camera, context: android.content.Context): Int {
    return CameraControlManager.setPreviewStarVisibilityParams(camera, context)
}
