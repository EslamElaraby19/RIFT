package com.pixelbytes.riftcoach.ui.coach

import android.graphics.Bitmap
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pixelbytes.riftcoach.data.RiftRepository
import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.Guide
import com.pixelbytes.riftcoach.data.model.Lane
import com.pixelbytes.riftcoach.data.ocr.ScreenTextReader
import com.pixelbytes.riftcoach.data.settings.Settings
import com.pixelbytes.riftcoach.domain.NameMatcher
import com.pixelbytes.riftcoach.domain.ScanResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Progress of a screenshot scan, shown under the search field. */
sealed interface ScanStatus {
    data object Idle : ScanStatus
    data object Reading : ScanStatus
    data class Done(val result: ScanResult) : ScanStatus
    data class Failed(val reason: String) : ScanStatus
    /** The screen didn't change, so screen capture delivered no frame. */
    data object NoFrame : ScanStatus
    /** The user declined screen capture when starting the bubble. */
    data object CaptureOff : ScanStatus
}

/**
 * State of the enemy picker and its counter picks. One instance lives in the app's ViewModel and
 * another in the bubble service; both share the lane through [Settings].
 */
@Stable
class CounterState(private val repository: RiftRepository, private val settings: Settings, private val scope: CoroutineScope) {
    var lane by mutableStateOf(settings.lane)
        private set
    var enemies by mutableStateOf(emptyList<String>())
        private set
    var query by mutableStateOf("")
    var scan by mutableStateOf<ScanStatus>(ScanStatus.Idle)

    /** Loaded guides and load errors, keyed by champion slug. */
    val guides = mutableStateMapOf<String, Guide>()
    val errors = mutableStateMapOf<String, String>()

    val isFull get() = enemies.size >= MAX_ENEMIES

    fun selectLane(l: Lane) {
        lane = l
        settings.lane = l
    }

    fun add(slug: String) {
        query = ""
        if (slug in enemies || isFull) return
        enemies = enemies + slug
        load(slug)
    }

    fun remove(slug: String) {
        enemies = enemies - slug
    }

    /** OCR the bitmap, match names and add the enemies found. */
    fun scan(bitmap: Bitmap, champions: List<Champion>) {
        scan = ScanStatus.Reading
        scope.launch {
            var finished = false
            scan = try {
                val result = NameMatcher.match(ScreenTextReader.read(bitmap), champions)
                result.enemies.forEach(::add)
                finished = true
                ScanStatus.Done(result)
            } catch (e: CancellationException) {
                throw e // OCR may still be using the bitmap; let it leak to GC instead of recycling under it
            } catch (e: Exception) {
                finished = true
                ScanStatus.Failed(e.message.orEmpty())
            } finally {
                if (finished) bitmap.recycle()
            }
        }
    }

    private fun load(slug: String) {
        if (slug in guides) return
        errors.remove(slug)
        scope.launch {
            runCatching { repository.guide(slug) }
                .onSuccess { guides[slug] = it }
                .onFailure { errors[slug] = it.message.orEmpty() }
        }
    }

    private companion object {
        const val MAX_ENEMIES = 5
    }
}
