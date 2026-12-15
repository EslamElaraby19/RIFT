package com.pixelbytes.riftcoach.ui.main

import android.app.Application
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pixelbytes.riftcoach.data.RiftRepository
import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.Guide
import com.pixelbytes.riftcoach.riftApp
import com.pixelbytes.riftcoach.ui.coach.CounterState
import com.pixelbytes.riftcoach.ui.coach.ScanStatus
import com.pixelbytes.riftcoach.ui.theme.ThemeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The open champion sheet: the guide arrives after the sheet opens. */
data class ChampionDetailState(val champion: Champion, val guide: Guide? = null, val error: String? = null)

/** Single state holder for the main screen. Screens read its state and call its functions; they never touch data/ directly. */
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = app.riftApp.settings
    private val repository = app.riftApp.repository

    var data by mutableStateOf(RiftRepository.Snapshot.EMPTY)
        private set
    var syncing by mutableStateOf(false)
        private set
    /** Message of the last failed sync, or null. */
    var syncError by mutableStateOf<String?>(null)
        private set
    var theme by mutableStateOf(ThemeState(settings.themeMode, settings.palette, settings.amoled))
        private set
    var gridColumns by mutableStateOf(settings.gridColumns)
        private set
    var detail by mutableStateOf<ChampionDetailState?>(null)
        private set
    /** Mirrors whether the bubble service runs; the activity updates it. */
    var bubbleOn by mutableStateOf(false)

    val counter = CounterState(repository, settings, viewModelScope)

    init {
        viewModelScope.launch {
            data = repository.cached()
            if (repository.needsSync(data)) sync()
        }
    }

    fun sync() {
        if (syncing) return
        syncing = true
        syncError = null
        viewModelScope.launch {
            try {
                data = repository.sync()
            } catch (e: Exception) {
                syncError = e.message.orEmpty()
            } finally {
                syncing = false
            }
        }
    }

    fun updateTheme(t: ThemeState) {
        theme = t
        settings.themeMode = t.mode
        settings.palette = t.palette
        settings.amoled = t.amoled
    }

    /** Champion grid: 3 → 4 → 5 → 3 per row. */
    fun cycleGridColumns() {
        gridColumns = if (gridColumns >= 5) 3 else gridColumns + 1
        settings.gridColumns = gridColumns
    }

    fun openChampion(c: Champion) {
        detail = ChampionDetailState(c)
        viewModelScope.launch {
            val next = runCatching { repository.guide(c.slug) }
                .fold({ ChampionDetailState(c, guide = it) }, { ChampionDetailState(c, error = it.message.orEmpty()) })
            if (detail?.champion == c) detail = next
        }
    }

    fun closeChampion() {
        detail = null
    }

    /** Reads enemy names from a picked screenshot. */
    fun scanImage(uri: Uri) {
        counter.scan = ScanStatus.Reading
        viewModelScope.launch {
            val bitmap = runCatching {
                withContext(Dispatchers.IO) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(getApplication<Application>().contentResolver, uri)) { d, _, _ ->
                        d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE // OCR needs a readable (non-hardware) bitmap
                    }
                }
            }
            bitmap.onSuccess { counter.scan(it, data.champions) }
                .onFailure { counter.scan = ScanStatus.Failed(it.message.orEmpty()) }
        }
    }
}
