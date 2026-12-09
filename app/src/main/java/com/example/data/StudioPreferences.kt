package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore by preferencesDataStore(name = "pixeldf_prefs")

data class StudioSettings(
    val darkChrome: Boolean = false,
    val showGrid: Boolean = false,
    val snapToGrid: Boolean = true,
    val gridSize: Float = 40f,
    val gridDivisions: Int = 4,
    val recentFontIds: List<String> = emptyList()
)

class StudioPreferences(private val context: Context) {
    private object Keys {
        val DARK_CHROME = booleanPreferencesKey("dark_chrome")
        val SHOW_GRID = booleanPreferencesKey("show_grid")
        val SNAP_TO_GRID = booleanPreferencesKey("snap_to_grid")
        val GRID_SIZE = floatPreferencesKey("grid_size")
        val GRID_DIVISIONS = intPreferencesKey("grid_divisions")
        val RECENT_FONT_IDS = stringPreferencesKey("recent_font_ids")
    }

    val settingsFlow: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        val rawRecent = prefs[Keys.RECENT_FONT_IDS].orEmpty()
        StudioSettings(
            darkChrome = prefs[Keys.DARK_CHROME] ?: false,
            showGrid = prefs[Keys.SHOW_GRID] ?: false,
            snapToGrid = prefs[Keys.SNAP_TO_GRID] ?: true,
            gridSize = prefs[Keys.GRID_SIZE] ?: 40f,
            gridDivisions = prefs[Keys.GRID_DIVISIONS] ?: 4,
            recentFontIds = rawRecent.split('|').filter { it.isNotBlank() }
        )
    }

    suspend fun setDarkChrome(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.DARK_CHROME] = enabled }
    }

    suspend fun setShowGrid(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.SHOW_GRID] = enabled }
    }

    suspend fun setSnapToGrid(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.SNAP_TO_GRID] = enabled }
    }

    suspend fun setGridSize(size: Float) {
        context.studioDataStore.edit { it[Keys.GRID_SIZE] = size }
    }

    suspend fun setGridDivisions(divisions: Int) {
        context.studioDataStore.edit { it[Keys.GRID_DIVISIONS] = divisions.coerceIn(2, 16) }
    }

    suspend fun recordRecentFont(fontKey: String) {
        if (fontKey.isBlank()) return
        context.studioDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_FONT_IDS]
                .orEmpty()
                .split('|')
                .filter { it.isNotBlank() && it != fontKey }
            val updated = (listOf(fontKey) + current).take(30)
            prefs[Keys.RECENT_FONT_IDS] = updated.joinToString("|")
        }
    }
}
