package com.pixelbytes.riftcoach

import android.graphics.Color
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import com.pixelbytes.riftcoach.overlay.BubbleService
import com.pixelbytes.riftcoach.ui.main.App
import com.pixelbytes.riftcoach.ui.main.MainViewModel
import com.pixelbytes.riftcoach.ui.theme.RiftTheme
import com.pixelbytes.riftcoach.ui.theme.isDark

/** Hosts the Compose UI and the system flows it needs: overlay permission, screen capture, photo picker. */
class MainActivity : AppCompatActivity() {
    private val vm: MainViewModel by viewModels()

    private val pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) vm.scanImage(uri)
    }

    // Screen capture is optional: if it's declined the bubble still runs, just without its scan button.
    private val captureConsent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        BubbleService.start(this, r.data.takeIf { r.resultCode == RESULT_OK }?.let { r.resultCode to it })
        vm.bubbleOn = true
        moveTaskToBack(true)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = isDark(vm.theme)
            LaunchedEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(bars, bars)
            }
            RiftTheme(vm.theme) {
                App(vm, onToggleBubble = ::toggleBubble, onScanImage = {
                    pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.bubbleOn = BubbleService.running
    }

    private fun toggleBubble() {
        when {
            vm.bubbleOn -> {
                BubbleService.stop(this)
                vm.bubbleOn = false
            }
            !Settings.canDrawOverlays(this) ->
                startActivity(android.content.Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            else -> captureConsent.launch(captureIntent())
        }
    }

    /** Android asks once per bubble session; on 14+ this skips the "one app" choice and shares the entire screen. */
    private fun captureIntent() = getSystemService(MediaProjectionManager::class.java).let {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            it.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        } else {
            it.createScreenCaptureIntent()
        }
    }
}
