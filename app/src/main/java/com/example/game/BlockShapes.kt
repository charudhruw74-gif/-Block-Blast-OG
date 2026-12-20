package com.example.game

import com.example.ui.theme.BlockPalettes
import kotlin.random.Random

/**
 * Relative grid coordinate within a block shape, normalized so minimum row and col are 0.
 */
data class CellOffset(val row: Int, val col: Int)

/**
 * Immutable definition of a block template in the 10x10 catalog.
 */
data class BlockShapeTemplate(
    val shapeId: String,
    val cells: List<CellOffset>,
    val weight: Int,
    val preferredPaletteId: Int
) {
    val rows: Int = (cells.maxOfOrNull { it.row } ?: 0) + 1
    val cols: Int = (cells.maxOfOrNull { it.col } ?: 0) + 1
    val cellCount: Int = cells.size
}

/**
 * An instantiated draggable piece sitting in one of the 3 tray slots.
 */
data class BlockPiece(
    val uid: Long,
    val shapeId: String,
    val cells: List<CellOffset>,
    val paletteId: Int,
    val rows: Int,
    val cols: Int
) {
    val cellCount: Int get() = cells.size
}

object BlockCatalog {

    val templates: List<BlockShapeTemplate> = listOf(
        // Single dot (1x1)
        BlockShapeTemplate("dot", listOf(CellOffset(0, 0)), weight = 8, preferredPaletteId = BlockPalettes.Amber.id),

        // Lines of 2
        BlockShapeTemplate("h2", listOf(CellOffset(0, 0), CellOffset(0, 1)), weight = 9, preferredPaletteId = BlockPalettes.Sapphire.id),
        BlockShapeTemplate("v2", listOf(CellOffset(0, 0), CellOffset(1, 0)), weight = 9, preferredPaletteId = BlockPalettes.Sapphire.id),

        // Lines of 3
        BlockShapeTemplate("h3", listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2)), weight = 10, preferredPaletteId = BlockPalettes.Tangerine.id),
        BlockShapeTemplate("v3", listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0)), weight = 10, preferredPaletteId = BlockPalettes.Tangerine.id),

        // Lines of 4
        BlockShapeTemplate("h4", listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(0, 3)), weight = 7, preferredPaletteId = BlockPalettes.Ruby.id),
        BlockShapeTemplate("v4", listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0), CellOffset(3, 0)), weight = 7, preferredPaletteId = BlockPalettes.Ruby.id),

        // Lines of 5
        BlockShapeTemplate("h5", listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(0, 3), CellOffset(0, 4)), weight = 4, preferredPaletteId = BlockPalettes.Ruby.id),
        BlockShapeTemplate("v5", listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0), CellOffset(3, 0), CellOffset(4, 0)), weight = 4, preferredPaletteId = BlockPalettes.Ruby.id),

        // Squares
        BlockShapeTemplate(
            "sq2",
            listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1)),
            weight = 11,
            preferredPaletteId = BlockPalettes.Emerald.id
        ),
        BlockShapeTemplate(
            "sq3",
            listOf(
                CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2),
                CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2),
                CellOffset(2, 0), CellOffset(2, 1), CellOffset(2, 2)
            ),
            weight = 5,
            preferredPaletteId = BlockPalettes.Ruby.id
        ),

        // Rectangles 2x3 & 3x2
        BlockShapeTemplate(
            "r2x3",
            listOf(
                CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2),
                CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2)
            ),
            weight = 5,
            preferredPaletteId = BlockPalettes.Emerald.id
        ),
        BlockShapeTemplate(
            "r3x2",
            listOf(
                CellOffset(0, 0), CellOffset(0, 1),
                CellOffset(1, 0), CellOffset(1, 1),
                CellOffset(2, 0), CellOffset(2, 1)
            ),
            weight = 5,
            preferredPaletteId = BlockPalettes.Emerald.id
        ),

        // Small corners (2x2 L)
        BlockShapeTemplate("c_tl", listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 0)), weight = 8, preferredPaletteId = BlockPalettes.Amethyst.id),
        BlockShapeTemplate("c_tr", listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 1)), weight = 8, preferredPaletteId = BlockPalettes.Amethyst.id),
        BlockShapeTemplate("c_bl", listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(1, 1)), weight = 8, preferredPaletteId = BlockPalettes.Amethyst.id),
        BlockShapeTemplate("c_br", listOf(CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1)), weight = 8, preferredPaletteId = BlockPalettes.Amethyst.id),

        // Big corners (3x3 L)
        BlockShapeTemplate(
            "L_tl",
            listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 0), CellOffset(2, 0)),
            weight = 5,
            preferredPaletteId = BlockPalettes.Sapphire.id
        ),
        BlockShapeTemplate(
            "L_tr",
            listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 2), CellOffset(2, 2)),
            weight = 5,
            preferredPaletteId = BlockPalettes.Sapphire.id
        ),
        BlockShapeTemplate(
            "L_bl",
            listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0), CellOffset(2, 1), CellOffset(2, 2)),
            weight = 5,
            preferredPaletteId = BlockPalettes.Sapphire.id
        ),
        BlockShapeTemplate(
            "L_br",
            listOf(CellOffset(0, 2), CellOffset(1, 2), CellOffset(2, 0), CellOffset(2, 1), CellOffset(2, 2)),
            weight = 5,
            preferredPaletteId = BlockPalettes.Sapphire.id
        ),

        // T shapes
        BlockShapeTemplate(
            "t_up",
            listOf(CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2)),
            weight = 5,
            preferredPaletteId = BlockPalettes.Amber.id
        ),
        BlockShapeTemplate(
            "t_down",
            listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 1)),
            weight = 5,
            preferredPaletteId = BlockPalettes.Amber.id
        ),

        // Z / S shapes
        BlockShapeTemplate(
            "z_h",
            listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(1, 2)),
            weight = 4,
            preferredPaletteId = BlockPalettes.Tangerine.id
        ),
        BlockShapeTemplate(
            "s_h",
            listOf(CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 0), CellOffset(1, 1)),
            weight = 4,
            preferredPaletteId = BlockPalettes.Amethyst.id
        )
    )

    private val templateById: Map<String, BlockShapeTemplate> = templates.associateBy { it.shapeId }

    fun fromShapeId(uid: Long, shapeId: String, paletteId: Int): BlockPiece? {
        val tpl = templateById[shapeId] ?: return null
        return BlockPiece(
            uid = uid,
            shapeId = tpl.shapeId,
            cells = tpl.cells,
            paletteId = paletteId,
            rows = tpl.rows,
            cols = tpl.cols
        )
    }

    /**
     * Generates a balanced set of 3 pieces.
     * Avoids stacking multiple huge 3x3 squares in a single tray and favors variety of colors.
     */
    fun generateTray(
        nextUid: () -> Long,
        gridOccupancyRatio: Float = 0f,
        random: Random = Random.Default
    ): List<BlockPiece> {
        val chosenTemplates = mutableListOf<BlockShapeTemplate>()
        val usedPaletteIds = mutableSetOf<Int>()

        repeat(3) {
            val pool = templates.filter { candidate ->
                val alreadyHasHuge = chosenTemplates.any { it.shapeId == "sq3" }
                if (alreadyHasHuge && candidate.shapeId == "sq3") return@filter false
                // When board is crowded, avoid double 5-line pieces
                val alreadyHasFive = chosenTemplates.any { it.shapeId == "h5" || it.shapeId == "v5" }
                if (gridOccupancyRatio > 0.55f && alreadyHasFive && (candidate.shapeId == "h5" || candidate.shapeId == "v5")) {
                    return@filter false
                }
                true
            }

            val weightedPool = pool.map { tpl ->
                var w = tpl.weight
                if (gridOccupancyRatio > 0.6f && tpl.cellCount <= 3) {
                    w += 5
                }
                if (chosenTemplates.any { it.shapeId == tpl.shapeId }) {
                    w = (w / 3).coerceAtLeast(1)
                }
                tpl to w
            }

            val totalWeight = weightedPool.sumOf { it.second }
            var roll = random.nextInt(totalWeight)
            var picked = weightedPool.first().first
            for ((tpl, weight) in weightedPool) {
                roll -= weight
                if (roll < 0) {
                    picked = tpl
                    break
                }
            }
            chosenTemplates.add(picked)
        }

        return chosenTemplates.map { tpl ->
            val paletteId = pickDistinctPalette(tpl.preferredPaletteId, usedPaletteIds, random)
            usedPaletteIds.add(paletteId)
            BlockPiece(
                uid = nextUid(),
                shapeId = tpl.shapeId,
                cells = tpl.cells,
                paletteId = paletteId,
                rows = tpl.rows,
                cols = tpl.cols
            )
        }
    }

    private fun pickDistinctPalette(
        preferred: Int,
        used: Set<Int>,
        random: Random
    ): Int {
        val allIds = BlockPalettes.all.map { it.id }
        val available = allIds.filterNot { it in used }
        return if (preferred in available && random.nextFloat() < 0.55f) {
            preferred
        } else if (available.isNotEmpty()) {
            available[random.nextInt(available.size)]
        } else {
            allIds[random.nextInt(allIds.size)]
        }
    }
}
