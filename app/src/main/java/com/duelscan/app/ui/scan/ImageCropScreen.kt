package com.duelscan.app.ui.scan

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

private const val MIN = 0.1f

/** Crop rectangle is stored as fractions (0..1) of the image. */
@Composable
fun ImageCropScreen(bitmap: Bitmap, onRotated: (Bitmap) -> Unit, onConfirm: (Bitmap) -> Unit, onCancel: () -> Unit) {
    var crop by remember(bitmap) { mutableStateOf(Rect(0.05f, 0.05f, 0.95f, 0.95f)) }

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(16.dp)) {
        Text("Drag the frame around one card", style = MaterialTheme.typography.titleMedium)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp)) {
            // Size the box to the image's aspect ratio so touch and image coordinates match.
            val aspect = bitmap.width.toFloat() / bitmap.height
            val width = minOf(maxWidth, maxHeight * aspect)
            Box(Modifier.size(width, width / aspect).align(androidx.compose.ui.Alignment.Center)) {
                Image(bitmap.asImageBitmap(), "Photo to crop", Modifier.fillMaxSize())
                Canvas(
                    Modifier.fillMaxSize().pointerInput(bitmap) {
                        var corner = -1 // 0..3 corners, 4 move, -1 none
                        detectDragGestures(
                            onDragStart = { p ->
                                val points = listOf(crop.topLeft, crop.topRight, crop.bottomLeft, crop.bottomRight)
                                    .map { Offset(it.x * size.width, it.y * size.height) }
                                val near = points.indices.minBy { (points[it] - p).getDistance() }
                                corner = when {
                                    (points[near] - p).getDistance() < 40.dp.toPx() -> near
                                    crop.contains(Offset(p.x / size.width, p.y / size.height)) -> 4
                                    else -> -1
                                }
                            },
                            onDrag = { change, drag ->
                                change.consume()
                                val dx = drag.x / size.width
                                val dy = drag.y / size.height
                                var (l, t, r, b) = listOf(crop.left, crop.top, crop.right, crop.bottom)
                                if (corner == 4) {
                                    val mx = dx.coerceIn(-l, 1f - r)
                                    val my = dy.coerceIn(-t, 1f - b)
                                    l += mx; r += mx; t += my; b += my
                                } else if (corner >= 0) {
                                    if (corner % 2 == 0) l = (l + dx).coerceIn(0f, r - MIN) else r = (r + dx).coerceIn(l + MIN, 1f)
                                    if (corner < 2) t = (t + dy).coerceIn(0f, b - MIN) else b = (b + dy).coerceIn(t + MIN, 1f)
                                }
                                crop = Rect(l, t, r, b)
                            }
                        )
                    }
                ) {
                    val r = Rect(crop.left * size.width, crop.top * size.height, crop.right * size.width, crop.bottom * size.height)
                    val dim = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(Offset.Zero, Size(size.width, size.height)))
                        addRect(r)
                    }
                    drawPath(dim, Color.Black.copy(alpha = 0.55f))
                    drawRect(Color.White, r.topLeft, r.size, style = Stroke(2.dp.toPx()))
                    listOf(r.topLeft, r.topRight, r.bottomLeft, r.bottomRight).forEach { drawCircle(Color.White, 10.dp.toPx(), it) }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            TextButton(onCancel) { Text("Cancel") }
            OutlinedButton({
                val m = Matrix().apply { postRotate(90f) }
                onRotated(Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true))
            }) {
                Icon(Icons.Default.RotateRight, null)
                Text("Rotate")
            }
            Button({
                val x = (crop.left * bitmap.width).toInt()
                val y = (crop.top * bitmap.height).toInt()
                val w = (crop.width * bitmap.width).toInt().coerceIn(1, bitmap.width - x)
                val h = (crop.height * bitmap.height).toInt().coerceIn(1, bitmap.height - y)
                onConfirm(Bitmap.createBitmap(bitmap, x, y, w, h))
            }) { Text("Scan card") }
        }
    }
}
