package com.duelscan.app.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

class ImageStorageManager(private val context: Context) {
    private val dir get() = File(context.filesDir, "thumbnails").apply { mkdirs() }

    /** Decodes a gallery or shared image downsampled and rotated upright. */
    suspend fun decodeUpright(uri: Uri, maxSide: Int = 2400): Bitmap = withContext(Dispatchers.IO) {
        fun open() = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open image")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
        val bitmap = open().use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: throw IOException("Unsupported image")
        val exif = open().use { ExifInterface(it) }
        val m = Matrix()
        if (exif.isFlipped) m.postScale(-1f, 1f)
        m.postRotate(exif.rotationDegrees.toFloat())
        if (m.isIdentity) bitmap
        else Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
    }

    suspend fun saveThumbnail(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val scale = minOf(1f, 720f / maxOf(bitmap.width, bitmap.height))
        val small = Bitmap.createScaledBitmap(
            bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1), true
        )
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        file.outputStream().use { small.compress(Bitmap.CompressFormat.JPEG, 82, it) }
        file.absolutePath
    }

    /** Removes thumbnails no history row points to (run at startup, so Undo keeps working). */
    suspend fun deleteOrphans(used: Set<String>) = withContext(Dispatchers.IO) {
        dir.listFiles()?.filter { it.absolutePath !in used }?.forEach { it.delete() }
        Unit
    }

    suspend fun deleteAll() = deleteOrphans(emptySet())
}
