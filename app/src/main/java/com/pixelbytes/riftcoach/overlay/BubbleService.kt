package com.pixelbytes.riftcoach.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.ColorStateList
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.projection.MediaProjectionManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.riftApp
import com.pixelbytes.riftcoach.ui.coach.CounterState
import com.pixelbytes.riftcoach.ui.coach.ScanStatus
import com.pixelbytes.riftcoach.ui.theme.overlayColors
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Floating RIFT mark over the game. Tapping it opens [BubblePanel] on the left (the enemy team is on the
 * right in champion select). If the user allowed screen capture, the panel can read names off the screen.
 */
class BubbleService : LifecycleService(), SavedStateRegistryOwner {
    private val savedState = SavedStateRegistryController.create(this)
    override val savedStateRegistry get() = savedState.savedStateRegistry

    private val windows by lazy { getSystemService(WindowManager::class.java) }
    private val settings by lazy { riftApp.settings }
    private val repository by lazy { riftApp.repository }
    private val counter by lazy { CounterState(repository, settings, lifecycleScope) }
    private var bubble: View? = null
    private var panel: View? = null
    private var capture: ScreenCapture? = null
    private var scanning = false

    override fun onCreate() {
        savedState.performRestore(null)
        super.onCreate()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val consent = intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        val type = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
            if (consent != null) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION else 0
        // The media-projection type must be active before getMediaProjection is called.
        startForeground(NOTIFICATION_ID, notification(), type)
        if (bubble == null) showBubble()
        if (consent != null && capture == null) {
            getSystemService(MediaProjectionManager::class.java).getMediaProjection(intent.getIntExtra(EXTRA_CODE, 0), consent)
                ?.let { capture = ScreenCapture(this, it) { capture = null } }
        }
        running = true
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        running = false
        bubble?.let(windows::removeView)
        panel?.let(windows::removeView)
        capture?.release()
        capture = null
        super.onDestroy()
    }

    /** Hide the overlay for the shortest time that lets a fresh frame arrive, then read the names on it. */
    private fun scanScreen() {
        if (scanning) return
        val cap = capture ?: run {
            counter.scan = ScanStatus.CaptureOff
            return
        }
        scanning = true
        val bubbleBefore = bubble?.visibility
        val panelBefore = panel?.visibility
        lifecycleScope.launch {
            val frame = try {
                val hideAt = System.nanoTime()
                setOverlayVisible(false)
                // Frames captured in the next few frames may still show the overlay leaving; ignore them.
                cap.beginCapture(hideAt + OVERLAY_GRACE_MS * NANOS_PER_MS)
                cap.awaitFrame()
            } finally {
                cap.endCapture()
                restoreOverlay(bubbleBefore, panelBefore)
                scanning = false
            }
            if (frame == null) counter.scan = ScanStatus.NoFrame else counter.scan(frame, repository.cached().champions)
        }
    }

    private fun restoreOverlay(bubbleBefore: Int?, panelBefore: Int?) {
        bubble?.visibility = bubbleBefore ?: View.VISIBLE
        // A panel closed while the scan ran stays closed.
        panel?.let { if (it.visibility != View.GONE) it.visibility = panelBefore ?: View.VISIBLE }
    }

    private fun setOverlayVisible(visible: Boolean) {
        val v = if (visible) View.VISIBLE else View.INVISIBLE
        bubble?.visibility = v
        panel?.visibility = v
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showBubble() {
        val (accent, background) = overlayColors(this, settings.palette, settings.amoled)
        val lp = overlayParams(dp(BUBBLE_DP), dp(BUBBLE_DP), focusable = false).apply {
            x = dp(8)
            y = dp(120)
        }
        val view = ImageView(this).apply {
            setImageResource(R.drawable.ic_rift)
            imageTintList = ColorStateList.valueOf(accent)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            this.background = GradientDrawable().apply {
                setColor(background)
                cornerRadius = dp(BUBBLE_DP / 2).toFloat()
                setStroke(dp(1), (accent and 0x00FFFFFF) or 0x66000000)
            }
            contentDescription = getString(R.string.bubble_description)
        }
        var startX = 0f
        var startY = 0f
        var originX = 0
        var originY = 0
        var moved = false
        view.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = e.rawX; startY = e.rawY; originX = lp.x; originY = lp.y; moved = false
                    view.alpha = 0.7f
                }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(e.rawX - startX) + abs(e.rawY - startY) > dp(6)) moved = true
                    lp.x = originX + (e.rawX - startX).toInt()
                    lp.y = originY + (e.rawY - startY).toInt()
                    windows.updateViewLayout(view, lp)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    view.alpha = 1f
                    if (!moved && e.action == MotionEvent.ACTION_UP) togglePanel()
                }
            }
            true
        }
        windows.addView(view, lp)
        bubble = view
    }

    private fun togglePanel() {
        panel?.let {
            it.visibility = if (it.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            return
        }
        val bounds = windows.maximumWindowMetrics.bounds
        val long = maxOf(bounds.width(), bounds.height())
        val short = minOf(bounds.width(), bounds.height())
        val height = (short * PANEL_HEIGHT).toInt()
        // Focusable so its search field can raise the keyboard; NOT_TOUCH_MODAL still lets taps outside reach the game.
        val lp = overlayParams((long * PANEL_WIDTH).toInt(), height, focusable = true).apply {
            x = dp(12)
            y = (short - height) / 2
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        val view = ComposeView(this)
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
        lifecycleScope.launch {
            val data = repository.cached()
            view.setContent {
                BubblePanel(
                    counter = counter,
                    champions = data.champions,
                    tiers = data.tiers,
                    palette = settings.palette,
                    amoled = settings.amoled,
                    onScan = ::scanScreen,
                    onDrag = { dx, dy ->
                        lp.x += dx.toInt()
                        lp.y += dy.toInt()
                        windows.updateViewLayout(view, lp)
                    },
                    onClose = { view.visibility = View.GONE },
                )
            }
        }
        windows.addView(view, lp)
        panel = view
    }

    private fun overlayParams(width: Int, height: Int, focusable: Boolean) = WindowManager.LayoutParams(
        width,
        height,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            if (focusable) WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT,
    ).apply { gravity = Gravity.TOP or Gravity.START }

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.bubble_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val stop = PendingIntent.getService(this, 0, Intent(this, BubbleService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_rift)
            .setContentTitle(getString(R.string.bubble_notification_title))
            .setContentText(getString(R.string.bubble_notification_text))
            .addAction(Notification.Action.Builder(null, getString(R.string.stop), stop).build())
            .build()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    companion object {
        /** True while the service runs; read by the app to show the bubble switch state. */
        @Volatile
        var running = false
            private set

        /** Starts the bubble; [consent] is the screen-capture result (code, data), or null to run without scanning. */
        fun start(context: Context, consent: Pair<Int, Intent>?) {
            val intent = Intent(context, BubbleService::class.java)
            consent?.let { (code, data) -> intent.putExtra(EXTRA_CODE, code).putExtra(EXTRA_DATA, data) }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, BubbleService::class.java).setAction(ACTION_STOP))
        }

        private const val ACTION_STOP = "com.pixelbytes.riftcoach.STOP_BUBBLE"
        private const val EXTRA_CODE = "code"
        private const val EXTRA_DATA = "data"
        private const val CHANNEL_ID = "bubble"
        private const val NOTIFICATION_ID = 1
        private const val BUBBLE_DP = 52
        /** Grace period after hiding the overlay: about 3–4 display frames, enough for it to leave the screen. */
        private const val OVERLAY_GRACE_MS = 60L
        private const val NANOS_PER_MS = 1_000_000L
        private const val PANEL_WIDTH = 0.42f
        private const val PANEL_HEIGHT = 0.9f
    }
}
