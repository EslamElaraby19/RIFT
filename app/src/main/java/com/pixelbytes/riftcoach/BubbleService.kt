package com.pixelbytes.riftcoach

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * Floating RIFT mark over the game; tap it for the enemy picker and counter picks in a side panel.
 * If the user allowed screen capture when starting it, the panel can also read enemy names off the screen.
 */
class BubbleService : LifecycleService(), SavedStateRegistryOwner {
    companion object {
        const val ACTION_STOP = "stop"
        const val EXTRA_CODE = "code"
        const val EXTRA_DATA = "data"
        var running = false
    }

    private val saved = SavedStateRegistryController.create(this)
    override val savedStateRegistry get() = saved.savedStateRegistry

    private lateinit var wm: WindowManager
    private lateinit var store: Store
    private val main = Handler(Looper.getMainLooper())
    private var bubble: View? = null
    private var panel: View? = null
    private val enemies = mutableStateOf(listOf<String>())
    private val scanStatus = mutableStateOf("")

    // Screen capture (only when the user allowed it)
    private val worker = HandlerThread("capture").apply { start() }
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    @Volatile private var wantFrame: ((Bitmap) -> Unit)? = null

    override fun onCreate() {
        saved.performRestore(null)
        super.onCreate()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        val data = intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        startForeground(
            1, notification(),
            if (data != null) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            else ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
        if (bubble == null) {
            store = Store(this)
            wm = getSystemService(WindowManager::class.java)
            showBubble()
        }
        if (data != null && projection == null) runCatching {
            val mp = getSystemService(MediaProjectionManager::class.java).getMediaProjection(intent.getIntExtra(EXTRA_CODE, 0), data)!!
            mp.registerCallback(object : MediaProjection.Callback() { override fun onStop() { projection = null } }, main)
            projection = mp
            startCapture(mp)
        }
        running = true
        return START_NOT_STICKY
    }

    private fun startCapture(mp: MediaProjection) {
        val b = wm.maximumWindowMetrics.bounds
        // Wild Rift is always landscape, so capture landscape at half size; text stays readable for OCR.
        val w = maxOf(b.width(), b.height()) / 2
        val h = minOf(b.width(), b.height()) / 2
        val r = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        r.setOnImageAvailableListener({ ir ->
            val img = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
            img.use {
                val cb = wantFrame ?: return@use
                wantFrame = null
                val p = it.planes[0]
                val padded = Bitmap.createBitmap(p.rowStride / p.pixelStride, h, Bitmap.Config.ARGB_8888)
                padded.copyPixelsFromBuffer(p.buffer)
                val shot = Bitmap.createBitmap(padded, 0, 0, w, h)
                main.post { cb(shot) }
            }
        }, Handler(worker.looper))
        reader = r
        display = mp.createVirtualDisplay("rift", w, h, resources.displayMetrics.densityDpi / 2,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, r.surface, null, null)
    }

    /** Hide the overlay, take the next frame, read names, add them as enemies, show the panel again. */
    private fun scanScreen() {
        if (projection == null) { scanStatus.value = "Screen capture is off. Stop and start the bubble again and allow it."; return }
        bubble?.visibility = View.INVISIBLE
        panel?.visibility = View.INVISIBLE
        scanStatus.value = "Reading names…"
        main.postDelayed({
            wantFrame = { shot ->
                bubble?.visibility = View.VISIBLE
                panel?.visibility = View.VISIBLE
                val champs = store.champions
                thread {
                    val r = runCatching { Scan.read(shot, champs) }
                    main.post {
                        r.onSuccess { s ->
                            enemies.value = (enemies.value + s.enemies).distinct().take(5)
                            scanStatus.value = scanSummary(s, champs)
                        }.onFailure { scanStatus.value = "Couldn't read the screen: ${it.message}" }
                    }
                }
            }
        }, 250)
        // A frozen screen sends no new frame.
        main.postDelayed({
            if (wantFrame != null) {
                wantFrame = null; bubble?.visibility = View.VISIBLE; panel?.visibility = View.VISIBLE
                scanStatus.value = "The screen didn't change, so no frame came through. Try again."
            }
        }, 2500)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    @SuppressLint("ClickableViewAccessibility")
    private fun showBubble() {
        val (accent, surface) = overlayColors(this, store)
        val lp = WindowManager.LayoutParams(
            dp(52), dp(52), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(8); y = dp(120) }
        val v = ImageView(this).apply {
            setImageResource(R.drawable.ic_rift)
            imageTintList = ColorStateList.valueOf(accent)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable().apply { setColor(surface); cornerRadius = dp(26).toFloat(); setStroke(dp(1), (accent and 0x00FFFFFF) or 0x66000000) }
            contentDescription = "RIFT: counter picks"
        }
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = lp.x; oy = lp.y; moved = false; v.alpha = 0.7f }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(e.rawX - sx) + abs(e.rawY - sy) > dp(6)) moved = true
                    lp.x = ox + (e.rawX - sx).toInt(); lp.y = oy + (e.rawY - sy).toInt(); wm.updateViewLayout(v, lp)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { v.alpha = 1f; if (!moved && e.action == MotionEvent.ACTION_UP) togglePanel() }
            }
            true
        }
        wm.addView(v, lp)
        bubble = v
    }

    private fun togglePanel() {
        panel?.let { it.visibility = if (it.visibility == View.VISIBLE) View.GONE else View.VISIBLE; return }
        val champs = store.champions
        val tiers = store.tiers
        val b = wm.maximumWindowMetrics.bounds
        val w = (maxOf(b.width(), b.height()) * 0.42f).toInt()
        val h = (minOf(b.width(), b.height()) * 0.9f).toInt()
        // Opens on the LEFT (the enemy team is on the right in champion select). Focusable so the search field can
        // raise the keyboard; NOT_TOUCH_MODAL lets taps outside reach the game.
        val lp = WindowManager.LayoutParams(
            w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.START or Gravity.TOP; x = dp(12); y = (minOf(b.width(), b.height()) - h) / 2
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        val view = ComposeView(this)
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
        view.setContent {
            // Whole panel drawn at 78% scale: same window size, more fits on screen. Always dark over the game.
            val d = LocalDensity.current
            var tab by remember { mutableIntStateOf(0) }
            CompositionLocalProvider(LocalDensity provides Density(d.density * 0.78f, d.fontScale)) {
                RiftTheme(ThemeState(mode = 2, palette = store.palette, amoled = store.amoled)) {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
                        Column(Modifier.fillMaxSize().padding(start = 14.dp, end = 6.dp, bottom = 8.dp)) {
                            // Header doubles as the drag handle.
                            Row(
                                Modifier.pointerInput(Unit) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        lp.x += drag.x.toInt(); lp.y += drag.y.toInt()
                                        wm.updateViewLayout(view, lp)
                                    }
                                },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(painterResource(R.drawable.ic_rift), null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("RIFT", style = Wordmark.merge(TextStyle(fontSize = 13.sp, letterSpacing = 4.sp)))
                                Icon(Icons.Outlined.DragIndicator, "Drag to move", Modifier.padding(start = 8.dp).size(18.dp).weight(1f), tint = MaterialTheme.colorScheme.outline)
                                IconButton({ panel?.visibility = View.GONE }) { Icon(Icons.Outlined.Close, "Close panel") }
                            }
                            Box(Modifier.weight(1f).padding(end = 8.dp)) {
                                if (tab == 0) Column(Modifier.verticalScroll(rememberScrollState())) {
                                    CounterPanel(store, champs, enemies, compact = true, onScan = ::scanScreen, scanStatus = scanStatus.value, onOpen = null)
                                } else {
                                    // Extra-small so the whole tier list fits at a glance.
                                    val d2 = LocalDensity.current
                                    CompositionLocalProvider(LocalDensity provides Density(d2.density * 0.8f, d2.fontScale)) {
                                        TiersTab(tiers, champs, compact = true, onOpen = null)
                                    }
                                }
                            }
                            Row(Modifier.padding(top = 6.dp, end = 8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Counters" to Icons.Outlined.Bolt, "Tier list" to Icons.Outlined.Leaderboard).forEachIndexed { i, (label, icon) ->
                                    val on = tab == i
                                    Row(
                                        Modifier.weight(1f).clip(CircleShape)
                                            .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .clickable { tab = i }.heightIn(min = 44.dp),
                                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val fg = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        Icon(icon, null, Modifier.size(18.dp), tint = fg)
                                        Spacer(Modifier.width(6.dp))
                                        Text(label, color = fg, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        wm.addView(view, lp)
        panel = view
    }


    private fun notification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("bubble", "RIFT bubble", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 0, Intent(this, BubbleService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "bubble")
            .setSmallIcon(R.drawable.ic_rift)
            .setContentTitle("RIFT is ready")
            .setContentText("Tap the floating RIFT mark in champion select")
            .addAction(Notification.Action.Builder(null, "Stop", stop).build())
            .build()
    }

    override fun onDestroy() {
        running = false
        if (::wm.isInitialized) { bubble?.let { wm.removeView(it) }; panel?.let { wm.removeView(it) } }
        display?.release()
        reader?.close()
        projection?.stop()
        worker.quitSafely()
        super.onDestroy()
    }
}

fun Context.startBubble(code: Int? = null, data: Intent? = null) = startForegroundService(
    Intent(this, BubbleService::class.java).apply { if (code != null && data != null) putExtra(BubbleService.EXTRA_CODE, code).putExtra(BubbleService.EXTRA_DATA, data) }
)
