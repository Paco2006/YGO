package com.duelscan.app.data.local

import android.graphics.Bitmap
import com.duelscan.app.domain.util.OcrCardParser
import com.duelscan.app.domain.util.OcrLine
import com.duelscan.app.domain.util.ParsedCard
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

/** Offline ML Kit OCR. The bitmap must already be upright. */
class CardTextRecognizer {
    private val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun read(card: Bitmap): ParsedCard {
        val parsed = OcrCardParser.parse(lines(upscale(card, 1200)))
        if (parsed.setCode.isNotEmpty()) return parsed
        // Second pass on the enlarged set code strip below the artwork.
        val strip = Bitmap.createBitmap(
            card, (card.width * 0.45f).toInt(), (card.height * 0.66f).toInt(),
            (card.width * 0.55f).toInt().coerceAtLeast(1), (card.height * 0.13f).toInt().coerceAtLeast(1)
        )
        return parsed.copy(setCode = OcrCardParser.findSetCode(lines(upscale(strip, 1200))))
    }

    private suspend fun lines(bitmap: Bitmap): List<OcrLine> =
        client.process(InputImage.fromBitmap(bitmap, 0)).await().textBlocks.flatMap { it.lines }.mapNotNull { line ->
            line.boundingBox?.let { OcrLine(line.text, it.top, it.left, it.width(), it.height()) }
        }

    private fun upscale(b: Bitmap, minWidth: Int): Bitmap =
        if (b.width >= minWidth) b
        else Bitmap.createScaledBitmap(b, minWidth, (b.height.toLong() * minWidth / b.width).toInt().coerceAtLeast(32), true)
}
