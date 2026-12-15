package com.pixelbytes.riftcoach.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.WindowManager
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Mirrors the screen into an ImageReader so the bubble can grab single frames on demand.
 * Wild Rift is always landscape, so frames are landscape at half resolution: small, and text stays readable for OCR.
 */
class ScreenCapture(context: Context, private val projection: MediaProjection, onStopped: () -> Unit) {
    private val worker = HandlerThread("rift-capture").apply { start() }
    private val reader: ImageReader
    private val display: VirtualDisplay?
    private val width: Int
    private val height: Int

    @Volatile
    private var waiting: ((Bitmap) -> Unit)? = null

    init {
        val bounds = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        width = maxOf(bounds.width(), bounds.height()) / 2
        height = minOf(bounds.width(), bounds.height()) / 2
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        reader.setOnImageAvailableListener({ r ->
            val image = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            image.use {
                val deliver = waiting ?: return@use
                waiting = null
                val plane = it.planes[0]
                // Rows may be padded: copy the padded width, then crop.
                val padded = Bitmap.createBitmap(plane.rowStride / plane.pixelStride, height, Bitmap.Config.ARGB_8888)
                padded.copyPixelsFromBuffer(plane.buffer)
                deliver(Bitmap.createBitmap(padded, 0, 0, width, height))
            }
        }, Handler(worker.looper))
        // Android 14+ requires the callback before the virtual display is created.
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() = onStopped()
        }, Handler(Looper.getMainLooper()))
        display = projection.createVirtualDisplay(
            "rift", width, height, context.resources.displayMetrics.densityDpi / 2,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.surface, null, null,
        )
    }

    /** The next frame, or null if the screen doesn't change within [timeoutMs] (a static screen sends no frames). */
    suspend fun nextFrame(timeoutMs: Long = 2_500): Bitmap? = withTimeoutOrNull(timeoutMs) {
        suspendCancellableCoroutine { cont ->
            waiting = { bitmap -> cont.resume(bitmap) }
            cont.invokeOnCancellation { waiting = null }
        }
    }

    fun release() {
        display?.release()
        reader.close()
        projection.stop()
        worker.quitSafely()
    }
}
