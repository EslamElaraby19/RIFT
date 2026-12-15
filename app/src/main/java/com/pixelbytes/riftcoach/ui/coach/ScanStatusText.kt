package com.pixelbytes.riftcoach.ui.coach

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.data.model.Champion

/** The line shown under the search field for a scan, or null when there's nothing to say. */
@Composable
fun scanStatusText(status: ScanStatus, bySlug: Map<String, Champion>): String? {
    fun names(slugs: List<String>) = slugs.joinToString(", ") { bySlug[it]?.name ?: it }
    return when (status) {
        ScanStatus.Idle -> null
        ScanStatus.Reading -> stringResource(R.string.scan_reading)
        ScanStatus.NoFrame -> stringResource(R.string.scan_no_frame)
        ScanStatus.CaptureOff -> stringResource(R.string.scan_capture_off)
        is ScanStatus.Failed -> stringResource(R.string.scan_failed, status.reason)
        is ScanStatus.Done -> with(status.result) {
            when {
                enemies.isNotEmpty() && allies.isNotEmpty() -> stringResource(R.string.scan_found_both, names(enemies), names(allies))
                enemies.isNotEmpty() -> stringResource(R.string.scan_found_enemies, names(enemies))
                allies.isNotEmpty() -> stringResource(R.string.scan_only_allies, names(allies))
                else -> stringResource(R.string.scan_nothing)
            }
        }
    }
}
