package com.pixelbytes.riftcoach

import android.app.Application
import android.content.Context
import com.pixelbytes.riftcoach.data.RiftRepository
import com.pixelbytes.riftcoach.data.local.DiskCache
import com.pixelbytes.riftcoach.data.settings.Settings

/** App entry point and the manual dependency container: one Settings and one repository per process. */
class RiftApp : Application() {
    val settings by lazy { Settings(this) }
    val repository by lazy { RiftRepository(DiskCache(filesDir), settings) }
}

/** The process-wide [RiftApp], from any Context (activity, service). */
val Context.riftApp: RiftApp get() = applicationContext as RiftApp
