package com.example.game

import android.content.Context
import android.content.SharedPreferences

/**
 * Offline persistence repository using SharedPreferences for high score,
 * cumulative stats, settings, and active run auto-save/resume.
 */
class GamePreferencesRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var bestScore: Int
        get() = prefs.getInt(KEY_BEST_SCORE, 0)
        set(value) = prefs.edit().putInt(KEY_BEST_SCORE, value).apply()

    var totalLinesCleared: Int
        get() = prefs.getInt(KEY_TOTAL_LINES, 0)
        set(value) = prefs.edit().putInt(KEY_TOTAL_LINES, value).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND_ENABLED, value).apply()

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, value).apply()

    fun saveActiveGame(snapshot: SavedGameSnapshot) {
        val gridCsv = snapshot.gridFlat.joinToString(",")
        val trayShapesCsv = snapshot.trayShapeIds.joinToString(",") { it ?: "" }
        val trayPalettesCsv = snapshot.trayPaletteIds.joinToString(",") { it?.toString() ?: "" }
        prefs.edit()
            .putBoolean(KEY_HAS_SAVED_GAME, true)
            .putString(KEY_SAVED_GRID, gridCsv)
            .putString(KEY_SAVED_TRAY_SHAPES, trayShapesCsv)
            .putString(KEY_SAVED_TRAY_PALETTES, trayPalettesCsv)
            .putInt(KEY_SAVED_SCORE, snapshot.score)
            .putInt(KEY_SAVED_COMBO, snapshot.combo)
            .putInt(KEY_SAVED_LINES, snapshot.gameLinesCleared)
            .putInt(KEY_SAVED_BEST_COMBO, snapshot.gameBestCombo)
            .apply()
    }

    fun loadActiveGame(): SavedGameSnapshot? {
        if (!prefs.getBoolean(KEY_HAS_SAVED_GAME, false)) return null
        val gridCsv = prefs.getString(KEY_SAVED_GRID, null) ?: return null
        val shapesCsv = prefs.getString(KEY_SAVED_TRAY_SHAPES, null) ?: return null
        val palettesCsv = prefs.getString(KEY_SAVED_TRAY_PALETTES, null) ?: return null

        val gridFlat = gridCsv.split(",").mapNotNull { it.toIntOrNull() }
        if (gridFlat.size != BOARD_SIZE * BOARD_SIZE) return null

        val shapeTokens = shapesCsv.split(",")
        val paletteTokens = palettesCsv.split(",")
        if (shapeTokens.size != 3 || paletteTokens.size != 3) return null

        val trayShapes = shapeTokens.map { it.ifEmpty { null } }
        val trayPalettes = paletteTokens.map { it.toIntOrNull() }

        return SavedGameSnapshot(
            gridFlat = gridFlat,
            trayShapeIds = trayShapes,
            trayPaletteIds = trayPalettes,
            score = prefs.getInt(KEY_SAVED_SCORE, 0),
            combo = prefs.getInt(KEY_SAVED_COMBO, 0),
            gameLinesCleared = prefs.getInt(KEY_SAVED_LINES, 0),
            gameBestCombo = prefs.getInt(KEY_SAVED_BEST_COMBO, 0)
        )
    }

    fun hasSavedGame(): Boolean = prefs.getBoolean(KEY_HAS_SAVED_GAME, false)

    fun clearActiveGame() {
        prefs.edit()
            .putBoolean(KEY_HAS_SAVED_GAME, false)
            .remove(KEY_SAVED_GRID)
            .remove(KEY_SAVED_TRAY_SHAPES)
            .remove(KEY_SAVED_TRAY_PALETTES)
            .remove(KEY_SAVED_SCORE)
            .remove(KEY_SAVED_COMBO)
            .remove(KEY_SAVED_LINES)
            .remove(KEY_SAVED_BEST_COMBO)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "block_master_prefs"
        const val KEY_BEST_SCORE = "best_score"
        const val KEY_TOTAL_LINES = "total_lines"
        const val KEY_SOUND_ENABLED = "sound_enabled"
        const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        const val KEY_HAS_SAVED_GAME = "has_saved_game"
        const val KEY_SAVED_GRID = "saved_grid"
        const val KEY_SAVED_TRAY_SHAPES = "saved_tray_shapes"
        const val KEY_SAVED_TRAY_PALETTES = "saved_tray_palettes"
        const val KEY_SAVED_SCORE = "saved_score"
        const val KEY_SAVED_COMBO = "saved_combo"
        const val KEY_SAVED_LINES = "saved_lines"
        const val KEY_SAVED_BEST_COMBO = "saved_best_combo"
    }
}
