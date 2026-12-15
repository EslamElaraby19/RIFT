package com.pixelbytes.riftcoach.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.WindowManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Mirrors the screen into an ImageReader so the bubble can grab single frames on demand.
 * Wild Rift is always landscape, so frames are captured at the display's native landscape size:
 * small champion names stay sharp enough for OCR.
 */
class ScreenCapture(context: Context, private val projection: MediaProjection, onStopped: () -> Unit) {
    private val worker = HandlerThread("rift-capture").apply { start() }
    private val reader: ImageReader
    private val display: VirtualDisplay?
    private val width: Int
    private val height: Int
    private val lock = Any()
    private val released = AtomicBoolean(false)

    private var capturing = false
    private var acceptAfterNanos = 0L
    private var pending: CompletableDeferred<Shot>? = null
    private var delivered: Shot? = null

    /** A delivered image that is closed exactly once, whether consumed, timed out or cancelled. */
    private class Shot(val image: Image) {
        private val closed = AtomicBoolean(false)

        fun close() {
            if (closed.compareAndSet(false, true)) image.close()
        }
    }

    init {
        val bounds = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        val longSide = maxOf(bounds.width(), bounds.height())
        val shortSide = minOf(bounds.width(), bounds.height())
        // Keep the native resolution whenever it is reasonable; only very large displays are scaled down.
        val scale = min(1f, sqrt(MAX_PIXELS.toFloat() / (longSide.toFloat() * shortSide.toFloat())))
        width = (longSide * scale).toInt().coerceAtLeast(2)
        height = (shortSide * scale).toInt().coerceAtLeast(2)
        val densityDpi = (context.resources.displayMetrics.densityDpi * scale).toInt().coerceAtLeast(1)
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        reader.setOnImageAvailableListener({ r -> onImage(r) }, Handler(worker.looper))
        // Android 14+ requires the callback before the virtual display is created.
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                dispose(stopProjection = false)
                onStopped()
            }
        }, Handler(Looper.getMainLooper()))
        display = projection.createVirtualDisplay(
            "rift", width, height, densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.surface, null, null,
        )
    }

    /**
     * Starts looking for a fresh frame: only images captured at or after [acceptAfterNanos] (a
     * [System.nanoTime] value) are kept, so a stale frame from before the overlay was hidden, or one that
     * still shows it, is never used. Call [endCapture] when done.
     */
    fun beginCapture(acceptAfterNanos: Long) {
        val (oldDeferred, oldShot) = synchronized(lock) {
            capturing = true
            this.acceptAfterNanos = acceptAfterNanos
            val previousDeferred = pending
            val previousShot = delivered
            delivered = null
            pending = CompletableDeferred()
            previousDeferred to previousShot
        }
        oldDeferred?.cancel()
        oldShot?.close()
    }

    /** Stops capture and releases a frame that arrived but was never consumed. */
    fun endCapture() {
        val (leftover, unconsumed) = synchronized(lock) {
            capturing = false
            val d = pending
            val s = delivered
            pending = null
            delivered = null
            d to s
        }
        leftover?.cancel()
        unconsumed?.close()
    }

    /**
     * The first fresh frame, or null if none arrives within [timeoutMs]. The image is converted off the
     * main thread and closed afterwards.
     */
    suspend fun awaitFrame(timeoutMs: Long = FRAME_TIMEOUT_MS): Bitmap? {
        val deferred = synchronized(lock) { pending } ?: return null
        val shot = withTimeoutOrNull(timeoutMs) { deferred.await() } ?: return null
        return try {
            withContext(Dispatchers.Default) { shot.image.toBitmap() }
        } finally {
            shot.close()
            synchronized(lock) { if (delivered === shot) delivered = null }
        }
    }

    fun release() {
        dispose(stopProjection = true)
    }

    private fun onImage(r: ImageReader) {
        val image = r.acquireLatestImage() ?: return
        var accepted: Shot? = null
        synchronized(lock) {
            val d = pending
            // Frames normally carry System.nanoTime() stamps. If a device uses another clock base, fall
            // back to "the newest frame after beginCapture" rather than throwing every frame away.
            val ts = image.timestamp
            val sameClock = ts != 0L && kotlin.math.abs(System.nanoTime() - ts) < CLOCK_SKEW_NANOS
            val fresh = acceptAfterNanos == 0L || !sameClock || ts >= acceptAfterNanos
            if (capturing && d != null && !d.isCompleted && fresh) {
                val shot = Shot(image)
                if (d.complete(shot)) {
                    delivered = shot
                    accepted = shot
                }
            }
        }
        if (accepted == null) image.close()
    }

    private fun dispose(stopProjection: Boolean) {
        if (!released.compareAndSet(false, true)) return
        endCapture()
        display?.release()
        reader.close()
        if (stopProjection) runCatching { projection.stop() }
        worker.quitSafely()
    }

    private fun Image.toBitmap(): Bitmap {
        val plane = planes[0]
        val paddedWidth = plane.rowStride / plane.pixelStride
        val padded = Bitmap.createBitmap(paddedWidth, height, Bitmap.Config.ARGB_8888)
        plane.buffer.rewind()
        padded.copyPixelsFromBuffer(plane.buffer)
        if (paddedWidth == width) return padded
        val cropped = Bitmap.createBitmap(padded, 0, 0, width, height)
        padded.recycle()
        return cropped
    }

    companion object {
        const val FRAME_TIMEOUT_MS = 2_500L
        private const val CLOCK_SKEW_NANOS = 2_000_000_000L
        /** Shortcut: a single frame buffer at a time; a video stream would need a persistent queue. */
        private const val MAX_PIXELS = 8_000_000
    }
}
