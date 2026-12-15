package com.pixelbytes.riftcoach.data.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.pixelbytes.riftcoach.domain.SeenText
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** On-device OCR (ML Kit through Google Play services): no key, nothing leaves the phone. */
object ScreenTextReader {
    // One recognizer for the process: creating it per scan reloads the model and adds latency.
    private val recognizer: TextRecognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private val mutex = Mutex()

    /** Every text line in [bitmap] with its bounding box as 0–1 fractions of the bitmap size. */
    suspend fun read(bitmap: Bitmap): List<SeenText> {
        val text = mutex.withLock { recognizer.process(InputImage.fromBitmap(bitmap, 0)).await() }
        val width = bitmap.width.toFloat()
        val height = bitmap.height.toFloat()
        return text.textBlocks.flatMap { it.lines }.mapNotNull { line ->
            val box = line.boundingBox ?: return@mapNotNull null
            SeenText(
                text = line.text,
                left = (box.left / width).coerceIn(0f, 1f),
                top = (box.top / height).coerceIn(0f, 1f),
                right = (box.right / width).coerceIn(0f, 1f),
                bottom = (box.bottom / height).coerceIn(0f, 1f),
            )
        }
    }
}
