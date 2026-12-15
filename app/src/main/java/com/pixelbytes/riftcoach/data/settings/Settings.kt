package com.pixelbytes.riftcoach.data.settings

import android.content.Context
import androidx.core.content.edit
import com.pixelbytes.riftcoach.data.model.Lane

/** How light/dark is chosen. Stored by ordinal: only ever append new entries. */
enum class ThemeMode { System, Light, Dark }

/**
 * User preferences in SharedPreferences "coach".
 * Keys are permanent: renaming one resets that setting for every user.
 */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("coach", Context.MODE_PRIVATE)

    var lane: Lane
        get() = Lane.entries.firstOrNull { it.name == prefs.getString("role", null) } ?: Lane.Mid
        set(v) = prefs.edit { putString("role", v.name) }

    var themeMode: ThemeMode
        get() = ThemeMode.entries.getOrElse(prefs.getInt("themeMode", ThemeMode.Dark.ordinal)) { ThemeMode.Dark }
        set(v) = prefs.edit { putInt("themeMode", v.ordinal) }

    /** Index into the UI's palette list; the last index means "follow the wallpaper". */
    var palette: Int
        get() = prefs.getInt("palette", 0)
        set(v) = prefs.edit { putInt("palette", v) }

    var amoled: Boolean
        get() = prefs.getBoolean("amoled", false)
        set(v) = prefs.edit { putBoolean("amoled", v) }

    var gridColumns: Int
        get() = prefs.getInt("gridCols", 3).coerceIn(3, 5)
        set(v) = prefs.edit { putInt("gridCols", v) }

    var syncedAt: Long
        get() = prefs.getLong("wrfSyncedAt", 0)
        set(v) = prefs.edit { putLong("wrfSyncedAt", v) }
}
