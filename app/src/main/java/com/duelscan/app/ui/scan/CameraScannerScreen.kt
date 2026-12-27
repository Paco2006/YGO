package com.duelscan.app.ui.scan

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner

/** Card-shaped (59:86) guide centred slightly above the middle. */
private fun frameRect(w: Float, h: Float): Rect {
    val width = minOf(w * 0.82f, h * 0.66f * 59f / 86f)
    val height = width * 86f / 59f
    val left = (w - width) / 2
    val top = (h - height) * 0.4f
    return Rect(left, top, left + width, top + height)
}

/** Applies the viewport crop and rotation, then cuts out the guide frame. */
private fun ImageProxy.toCardBitmap(view: IntSize): Bitmap {
    val raw = toBitmap()
    val r = cropRect
    val m = Matrix().apply { postRotate(imageInfo.rotationDegrees.toFloat()) }
    val upright = Bitmap.createBitmap(raw, r.left, r.top, r.width(), r.height(), m, true)
    val f = frameRect(view.width.toFloat(), view.height.toFloat())
    val pad = f.width * 0.03f
    val x = ((f.left - pad) / view.width * upright.width).toInt().coerceAtLeast(0)
    val y = ((f.top - pad) / view.height * upright.height).toInt().coerceAtLeast(0)
    val w = ((f.width + 2 * pad) / view.width * upright.width).toInt().coerceAtMost(upright.width - x)
    val h = ((f.height + 2 * pad) / view.height * upright.height).toInt().coerceAtMost(upright.height - y)
    return Bitmap.createBitmap(upright, x, y, w, h)
}

@Composable
fun CameraScannerScreen(
    onPhoto: (Bitmap) -> Unit,
    onGallery: (android.net.Uri) -> Unit,
    onManual: () -> Unit,
    onFail: (String) -> Unit,
) {
    val context = LocalContext.current
    fun granted() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var hasCamera by remember { mutableStateOf(granted()) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasCamera = it }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(onGallery) }
    LaunchedEffect(Unit) { if (!hasCamera) permission.launch(Manifest.permission.CAMERA) }

    val owner = LocalLifecycleOwner.current
    val controller = remember {
        LifecycleCameraController(context).apply { setEnabledUseCases(CameraController.IMAGE_CAPTURE) }
    }
    var torch by remember { mutableStateOf(false) }
    var capturing by remember { mutableStateOf(false) }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    DisposableEffect(owner, hasCamera) {
        if (hasCamera) controller.bindToLifecycle(owner)
        onDispose { controller.unbind() }
    }

    fun capture() {
        if (viewSize == IntSize.Zero) return
        capturing = true
        try {
            controller.takePicture(ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    try {
                        onPhoto(image.use { it.toCardBitmap(viewSize) })
                    } catch (e: Exception) {
                        onFail("Could not process the photo: ${e.message}")
                    }
                    capturing = false
                }
                override fun onError(exception: ImageCaptureException) {
                    capturing = false
                    onFail("Capture failed: ${exception.message}")
                }
            })
        } catch (e: IllegalStateException) {
            capturing = false
            onFail("Camera is not ready yet.")
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (hasCamera) {
            AndroidView(
                factory = { PreviewView(it).apply { this.controller = controller } },
                modifier = Modifier.fillMaxSize().onSizeChanged { viewSize = it }
            )
            val accent = MaterialTheme.colorScheme.secondary
            Canvas(Modifier.fillMaxSize()) {
                val f = frameRect(size.width, size.height)
                val dim = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(Offset.Zero, size))
                    addRect(f)
                }
                drawPath(dim, Color.Black.copy(alpha = 0.55f))
                drawRoundRect(Color.White, f.topLeft, f.size, CornerRadius(16f), style = Stroke(4f))
                drawRect(
                    accent,
                    Offset(f.left + f.width * 0.58f, f.top + f.height * 0.70f),
                    Size(f.width * 0.37f, f.height * 0.055f), style = Stroke(6f)
                )
            }
            Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                FilledTonalIconButton({ torch = !torch; controller.enableTorch(torch) }) {
                    Icon(if (torch) Icons.Default.FlashOn else Icons.Default.FlashOff, "Torch")
                }
                Text(
                    "Tip: Tilt card slightly or turn off flash if foil text glares.",
                    color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Camera access is off. You can still pick a photo from your gallery or search by text. " +
                        "If the button does nothing, enable the camera in Android's app settings.",
                    color = Color.White, textAlign = TextAlign.Center
                )
                Button({ permission.launch(Manifest.permission.CAMERA) }, Modifier.padding(top = 16.dp)) { Text("Allow camera") }
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(24.dp),
            Arrangement.SpaceEvenly, Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                Modifier.size(56.dp)
            ) { Icon(Icons.Default.PhotoLibrary, "Pick from Gallery") }
            FilledIconButton({ capture() }, Modifier.size(80.dp), enabled = hasCamera && !capturing) {
                Icon(Icons.Default.CameraAlt, "Capture", Modifier.size(36.dp))
            }
            FilledTonalIconButton(onManual, Modifier.size(56.dp)) { Icon(Icons.Default.Search, "Manual Text Search") }
        }
    }
}
