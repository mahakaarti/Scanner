package com.paperback.scanner

import android.Manifest
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.paperback.scanner.ui.theme.ScannerTheme
import androidx.camera.core.Preview
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.google.accompanist.permissions.*
import java.util.concurrent.Executors


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScannerTheme {
                CameraPreviewScreen()
            }
        }
    }

}
    @OptIn(ExperimentalPermissionsApi::class)
    @Composable
    fun CameraPermission(
        onGranted: @Composable () -> Unit
    ) {
        val cameraPermissionState = rememberPermissionState(android.Manifest.permission.CAMERA)

        if (cameraPermissionState.status.isGranted) {
            onGranted()
        } else {
            LaunchedEffect(Unit) {
                cameraPermissionState.launchPermissionRequest()
            }
            Text("Camera permission required")
        }
    }

    @Composable
    fun CameraPreviewScreen() {
        CameraPermission {
            CameraPreview()
        }
    }

    @Composable
    fun CameraPreview() {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val previewView = remember { PreviewView(context) }

        Box(Modifier.fillMaxSize()) {

            // Camera preview
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Scanner overlay with transparent center
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Draw full semi-transparent overlay
                drawRect(
                    color = Color.Black.copy(alpha = 0.6f)
                )

                // Transparent center rectangle
                val overlayWidth = size.width * 0.8f
                val overlayHeight = size.height * 0.6f
                val left = (size.width - overlayWidth) / 2
                val top = (size.height - overlayHeight) / 2

                drawRect(
                    color = Color.Transparent,
                    topLeft = androidx.compose.ui.geometry.Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(overlayWidth, overlayHeight),
                    blendMode = androidx.compose.ui.graphics.BlendMode.Clear
                )
            }
        }

        LaunchedEffect(Unit) {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(
                        Executors.newSingleThreadExecutor(),
                        BarcodeAnalyzer { result ->
                            (context as? ComponentActivity)?.runOnUiThread {
                                Toast.makeText(context, "Scanned: $result", Toast.LENGTH_SHORT)
                                    .show()
                            }
                        }
                    )
                }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageAnalysis
            )
        }
    }


@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun MyComposablePreview() {
    ScannerTheme {
        CameraPreview()
    }
}
