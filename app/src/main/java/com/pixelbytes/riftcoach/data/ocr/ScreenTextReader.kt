package com.pixelbytes.riftcoach.data.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.pixelbytes.riftcoach.domain.SeenText
import kotlinx.coroutines.tasks.await

/** On-device OCR (ML Kit through Google Play services): no key, nothing leaves the phone. */
object ScreenTextReader {
    /** Every text line in [bitmap] with its horizontal position as a 0–1 fraction of the width. */
    suspend fun read(bitmap: Bitmap): List<SeenText> {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val text = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
            val width = bitmap.width.toFloat()
            return text.textBlocks.flatMap { it.lines }.map { line -> SeenText(line.text, (line.boundingBox?.centerX() ?: 0) / width) }
        } finally {
            recognizer.close()
        }
    }
}
