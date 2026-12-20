package com.example.game

const val BOARD_SIZE = 10

/**
 * High-level screen destination for Block Master.
 */
enum class ScreenMode {
    HOME,
    PLAYING
}

/**
 * Active overlay dialog state during gameplay.
 */
enum class GameOverlay {
    NONE,
    PAUSED,
    GAME_OVER
}

/**
 * A cell coordinate on the 10x10 board.
 */
data class GridCoord(val row: Int, val col: Int)

/**
 * Visual metadata for a cell currently flashing/exploding during a line clear.
 */
data class ClearingCell(
    val row: Int,
    val col: Int,
    val paletteId: Int,
    val isRowClear: Boolean,
    val isColClear: Boolean
)

/**
 * Floating celebration banner or point popup over the game board.
 */
data class ScorePopup(
    val id: Long,
    val text: String,
    val subText: String? = null,
    val rowFraction: Float,
    val colFraction: Float,
    val accentPaletteId: Int,
    val isBigCelebration: Boolean = false
)

/**
 * Active clear animation payload.
 */
data class ClearEffect(
    val id: Long,
    val clearedRows: Set<Int>,
    val clearedCols: Set<Int>,
    val cells: List<ClearingCell>,
    val primaryPaletteId: Int
)

/**
 * Result of placing a piece onto the board.
 */
data class PlacementOutcome(
    val newGrid: List<List<Int>>,
    val placedCells: Set<GridCoord>,
    val clearedRows: List<Int>,
    val clearedCols: List<Int>,
    val clearedCellSnapshots: List<ClearingCell>,
    val placementPoints: Int,
    val lineBonusPoints: Int,
    val isAllClear: Boolean
) {
    val linesClearedCount: Int get() = clearedRows.size + clearedCols.size
}

/**
 * Snapshot stored offline in SharedPreferences for seamless resume.
 */
data class SavedGameSnapshot(
    val gridFlat: List<Int>,
    val trayShapeIds: List<String?>,
    val trayPaletteIds: List<Int?>,
    val score: Int,
    val combo: Int,
    val gameLinesCleared: Int,
    val gameBestCombo: Int
)

/**
 * Complete UI state rendered by the Block Master screens.
 */
data class GameUiState(
    val screenMode: ScreenMode = ScreenMode.HOME,
    val overlay: GameOverlay = GameOverlay.NONE,
    val grid: List<List<Int>> = BlockPuzzleEngine.emptyGrid(),
    val tray: List<BlockPiece?> = listOf(null, null, null),
    val unplaceableSlots: Set<Int> = emptySet(),
    val score: Int = 0,
    val bestScore: Int = 0,
    val isNewBest: Boolean = false,
    val hasActiveSavedGame: Boolean = false,
    val combo: Int = 0,
    val gameBestCombo: Int = 0,
    val gameLinesCleared: Int = 0,
    val totalLinesCleared: Int = 0,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val trayGenerationId: Long = 0L,
    val lastPlacedCells: Set<GridCoord> = emptySet(),
    val lastPlacedStamp: Long = 0L,
    val clearEffect: ClearEffect? = null,
    val scorePopups: List<ScorePopup> = emptyList(),
    val shakeTrigger: Long = 0L
)
