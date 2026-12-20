package com.example

import com.example.game.BOARD_SIZE
import com.example.game.BlockCatalog
import com.example.game.BlockPuzzleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BlockPuzzleEngineTest {

    @Test
    fun canPlace_rejectsOutOfBoundsAndOverlap() {
        val empty = BlockPuzzleEngine.emptyGrid()
        val h3 = BlockCatalog.fromShapeId(1L, "h3", 1)!!

        assertTrue(BlockPuzzleEngine.canPlace(empty, h3, 0, 0))
        assertTrue(BlockPuzzleEngine.canPlace(empty, h3, 9, 7))
        assertFalse(BlockPuzzleEngine.canPlace(empty, h3, 9, 8))
        assertFalse(BlockPuzzleEngine.canPlace(empty, h3, -1, 0))

        val occupied = empty.map { it.toMutableList() }.also { it[0][2] = 3 }.map { it.toList() }
        assertFalse(BlockPuzzleEngine.canPlace(occupied, h3, 0, 0))
        assertTrue(BlockPuzzleEngine.canPlace(occupied, h3, 0, 3))
    }

    @Test
    fun placePiece_clearsSimultaneousRowAndColumn_andAwardsBonus() {
        val grid = BlockPuzzleEngine.emptyGrid().map { it.toMutableList() }
        // Fill row 4 except col 4
        for (c in 0 until BOARD_SIZE) {
            if (c != 4) grid[4][c] = 1
        }
        // Fill col 4 except row 4
        for (r in 0 until BOARD_SIZE) {
            if (r != 4) grid[r][4] = 2
        }

        val dot = BlockCatalog.fromShapeId(1L, "dot", 3)!!
        val outcome = BlockPuzzleEngine.placePiece(
            grid = grid.map { it.toList() },
            piece = dot,
            anchorRow = 4,
            anchorCol = 4,
            previousCombo = 0
        )

        assertNotNull(outcome)
        outcome!!
        assertEquals(listOf(4), outcome.clearedRows)
        assertEquals(listOf(4), outcome.clearedCols)
        assertEquals(2, outcome.linesClearedCount)
        assertEquals(1, outcome.placementPoints)
        assertTrue(outcome.isAllClear)
        // 2 lines = 30 + all clear bonus 300 = 330
        assertEquals(330, outcome.lineBonusPoints)
        assertTrue(outcome.newGrid.all { row -> row.all { it == 0 } })
    }

    @Test
    fun previewClearingLines_matchesActualClear() {
        val grid = BlockPuzzleEngine.emptyGrid().map { it.toMutableList() }
        for (c in 0 until BOARD_SIZE - 2) {
            grid[2][c] = 4
        }
        val h2 = BlockCatalog.fromShapeId(2L, "h2", 4)!!
        val (previewRows, previewCols) = BlockPuzzleEngine.previewClearingLines(grid, h2, 2, 8)
        assertEquals(setOf(2), previewRows)
        assertTrue(previewCols.isEmpty())
    }

    @Test
    fun gameOverDetection_detectsWhenNoPieceFits() {
        // Checkerboard pattern: 1x1 fits, but 2x1 / 2x2 do not
        val grid = List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c -> if ((r + c) % 2 == 0) 1 else 0 }
        }
        val sq2 = BlockCatalog.fromShapeId(1L, "sq2", 1)!!
        val h2 = BlockCatalog.fromShapeId(2L, "h2", 2)!!
        val dot = BlockCatalog.fromShapeId(3L, "dot", 3)!!

        assertFalse(BlockPuzzleEngine.canAnyPieceFit(grid, listOf(sq2, h2, null)))
        assertEquals(setOf(0, 1), BlockPuzzleEngine.findUnplaceableSlotIndices(grid, listOf(sq2, h2, dot)))
        assertTrue(BlockPuzzleEngine.canAnyPieceFit(grid, listOf(sq2, h2, dot)))
    }

    @Test
    fun placePiece_invalidMoveReturnsNull() {
        val grid = BlockPuzzleEngine.emptyGrid()
        val sq3 = BlockCatalog.fromShapeId(1L, "sq3", 1)!!
        assertNull(BlockPuzzleEngine.placePiece(grid, sq3, 8, 8, 0))
    }

    @Test
    fun generator_returnsThreePiecesWithoutDuplicateHugeSquares() {
        var uid = 0L
        val rng = Random(1234)
        repeat(50) {
            val tray = BlockCatalog.generateTray({ ++uid }, gridOccupancyRatio = 0.2f, random = rng)
            assertEquals(3, tray.size)
            assertTrue(tray.count { it.shapeId == "sq3" } <= 1)
        }
    }
}
