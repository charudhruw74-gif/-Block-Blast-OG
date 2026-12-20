package com.example.game

/**
 * Pure, deterministic game logic engine for the 10x10 block puzzle.
 * Easily testable on the JVM with zero Android dependencies.
 */
object BlockPuzzleEngine {

    fun emptyGrid(size: Int = BOARD_SIZE): List<List<Int>> =
        List(size) { List(size) { 0 } }

    /**
     * Checks whether [piece] can be placed with its top-left offset at ([anchorRow], [anchorCol])
     * without going out of bounds or overlapping any occupied cell (non-zero paletteId).
     */
    fun canPlace(
        grid: List<List<Int>>,
        piece: BlockPiece,
        anchorRow: Int,
        anchorCol: Int
    ): Boolean {
        val boardHeight = grid.size
        val boardWidth = if (boardHeight > 0) grid[0].size else 0
        for (offset in piece.cells) {
            val r = anchorRow + offset.row
            val c = anchorCol + offset.col
            if (r < 0 || r >= boardHeight || c < 0 || c >= boardWidth) {
                return false
            }
            if (grid[r][c] != 0) {
                return false
            }
        }
        return true
    }

    /**
     * Returns the rows and columns that WOULD become completely filled if [piece]
     * were dropped at ([anchorRow], [anchorCol]). Used for glowing drag anticipation.
     */
    fun previewClearingLines(
        grid: List<List<Int>>,
        piece: BlockPiece,
        anchorRow: Int,
        anchorCol: Int
    ): Pair<Set<Int>, Set<Int>> {
        if (!canPlace(grid, piece, anchorRow, anchorCol)) {
            return emptySet<Int>() to emptySet()
        }
        val virtualCells = piece.cells.map { GridCoord(anchorRow + it.row, anchorCol + it.col) }.toSet()
        val size = grid.size
        val fullRows = mutableSetOf<Int>()
        val fullCols = mutableSetOf<Int>()

        for (r in 0 until size) {
            if ((0 until size).all { c -> grid[r][c] != 0 || GridCoord(r, c) in virtualCells }) {
                fullRows.add(r)
            }
        }
        for (c in 0 until size) {
            if ((0 until size).all { r -> grid[r][c] != 0 || GridCoord(r, c) in virtualCells }) {
                fullCols.add(c)
            }
        }
        return fullRows to fullCols
    }

    /**
     * Places [piece] at ([anchorRow], [anchorCol]), clears any completed horizontal
     * and vertical lines simultaneously, and calculates points.
     *
     * Returns null if placement is invalid.
     */
    fun placePiece(
        grid: List<List<Int>>,
        piece: BlockPiece,
        anchorRow: Int,
        anchorCol: Int,
        previousCombo: Int
    ): PlacementOutcome? {
        if (!canPlace(grid, piece, anchorRow, anchorCol)) return null

        val size = grid.size
        val mutable = grid.map { it.toMutableList() }.toMutableList()
        val placedCoords = mutableSetOf<GridCoord>()

        for (offset in piece.cells) {
            val r = anchorRow + offset.row
            val c = anchorCol + offset.col
            mutable[r][c] = piece.paletteId
            placedCoords.add(GridCoord(r, c))
        }

        val fullRows = mutableListOf<Int>()
        val fullCols = mutableListOf<Int>()

        for (r in 0 until size) {
            if (mutable[r].all { it != 0 }) {
                fullRows.add(r)
            }
        }
        for (c in 0 until size) {
            if ((0 until size).all { r -> mutable[r][c] != 0 }) {
                fullCols.add(c)
            }
        }

        val fullRowSet = fullRows.toSet()
        val fullColSet = fullCols.toSet()
        val clearedSnapshots = mutableListOf<ClearingCell>()

        if (fullRows.isNotEmpty() || fullCols.isNotEmpty()) {
            for (r in 0 until size) {
                for (c in 0 until size) {
                    val rowHit = r in fullRowSet
                    val colHit = c in fullColSet
                    if (rowHit || colHit) {
                        clearedSnapshots.add(
                            ClearingCell(
                                row = r,
                                col = c,
                                paletteId = mutable[r][c],
                                isRowClear = rowHit,
                                isColClear = colHit
                            )
                        )
                    }
                }
            }
            for (r in fullRows) {
                for (c in 0 until size) mutable[r][c] = 0
            }
            for (c in fullCols) {
                for (r in 0 until size) mutable[r][c] = 0
            }
        }

        val linesCleared = fullRows.size + fullCols.size
        val isAllClear = linesCleared > 0 && mutable.all { row -> row.all { it == 0 } }
        val placementPoints = piece.cellCount

        val baseClearScore = when (linesCleared) {
            0 -> 0
            1 -> 10
            2 -> 30
            3 -> 60
            4 -> 100
            5 -> 150
            else -> linesCleared * 35
        }
        val nextCombo = if (linesCleared > 0) previousCombo + 1 else 0
        val comboBonus = if (linesCleared > 0 && nextCombo > 1) (nextCombo - 1) * 15 else 0
        val allClearBonus = if (isAllClear) 300 else 0
        val totalLineBonus = baseClearScore + comboBonus + allClearBonus

        return PlacementOutcome(
            newGrid = mutable.map { it.toList() },
            placedCells = placedCoords,
            clearedRows = fullRows,
            clearedCols = fullCols,
            clearedCellSnapshots = clearedSnapshots,
            placementPoints = placementPoints,
            lineBonusPoints = totalLineBonus,
            isAllClear = isAllClear
        )
    }

    /**
     * Checks whether [piece] can fit in at least one position on [grid].
     */
    fun canPieceFitAnywhere(grid: List<List<Int>>, piece: BlockPiece): Boolean {
        val size = grid.size
        for (r in 0..size - piece.rows) {
            for (c in 0..size - piece.cols) {
                if (canPlace(grid, piece, r, c)) {
                    return true
                }
            }
        }
        return false
    }

    /**
     * Returns the indices of remaining non-null tray pieces that cannot fit anywhere on the board.
     */
    fun findUnplaceableSlotIndices(grid: List<List<Int>>, tray: List<BlockPiece?>): Set<Int> {
        val result = mutableSetOf<Int>()
        tray.forEachIndexed { index, piece ->
            if (piece != null && !canPieceFitAnywhere(grid, piece)) {
                result.add(index)
            }
        }
        return result
    }

    /**
     * True if at least one available block in [tray] can be placed anywhere on [grid].
     */
    fun canAnyPieceFit(grid: List<List<Int>>, tray: List<BlockPiece?>): Boolean {
        return tray.any { piece -> piece != null && canPieceFitAnywhere(grid, piece) }
    }

    /**
     * Fraction [0..1] of cells currently occupied on the board.
     */
    fun occupancyRatio(grid: List<List<Int>>): Float {
        val total = grid.size * (grid.firstOrNull()?.size ?: 0)
        if (total == 0) return 0f
        val filled = grid.sumOf { row -> row.count { it != 0 } }
        return filled.toFloat() / total.toFloat()
    }
}
