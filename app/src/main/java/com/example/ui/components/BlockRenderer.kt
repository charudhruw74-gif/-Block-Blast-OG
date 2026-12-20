package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.BlockPiece
import com.example.ui.theme.BlockPalette
import com.example.ui.theme.BlockPalettes
import com.example.ui.theme.BoardCellEmpty
import com.example.ui.theme.BoardCellEmptyBorder

/**
 * Draws a recessed dark socket for an empty cell on the 10x10 board.
 */
fun DrawScope.drawEmptyCell(
    topLeft: Offset,
    cellSize: Float,
    isLinePreview: Boolean = false,
    previewColor: Color = Color.Transparent
) {
    val inset = cellSize * 0.055f
    val rectPos = Offset(topLeft.x + inset, topLeft.y + inset)
    val rectSize = Size(cellSize - inset * 2f, cellSize - inset * 2f)
    val corner = CornerRadius(cellSize * 0.18f, cellSize * 0.18f)

    // Subtle outer socket lip
    drawRoundRect(
        color = BoardCellEmpty,
        topLeft = rectPos,
        size = rectSize,
        cornerRadius = corner
    )

    // Recessed inner gradient
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF141936), Color(0xFF212854)),
            startY = rectPos.y,
            endY = rectPos.y + rectSize.height
        ),
        topLeft = Offset(rectPos.x + 1f, rectPos.y + 1f),
        size = Size(rectSize.width - 2f, rectSize.height - 2f),
        cornerRadius = corner
    )

    drawRoundRect(
        color = BoardCellEmptyBorder.copy(alpha = 0.55f),
        topLeft = rectPos,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = (cellSize * 0.03f).coerceAtLeast(1f))
    )

    if (isLinePreview) {
        drawRoundRect(
            color = previewColor.copy(alpha = 0.35f),
            topLeft = rectPos,
            size = rectSize,
            cornerRadius = corner
        )
    }
}

/**
 * Draws a crisp, glossy, 3D beveled jewel-style block cell at [topLeft].
 */
fun DrawScope.drawJewelBlockCell(
    topLeft: Offset,
    cellSize: Float,
    palette: BlockPalette,
    alpha: Float = 1f,
    scale: Float = 1f,
    extraGlow: Float = 0f,
    isUnplaceableDim: Boolean = false
) {
    val cx = topLeft.x + cellSize / 2f
    val cy = topLeft.y + cellSize / 2f
    val scaledSize = cellSize * scale
    val inset = scaledSize * 0.045f
    val x = cx - scaledSize / 2f + inset
    val y = cy - scaledSize / 2f + inset
    val w = (scaledSize - inset * 2f).coerceAtLeast(2f)
    val h = w
    val r = w * 0.19f
    val corner = CornerRadius(r, r)
    val bevel = w * 0.155f

    val effectiveAlpha = if (isUnplaceableDim) alpha * 0.42f else alpha

    // Subtle colored aura glow (used when previewing line clear or freshly placed)
    if (extraGlow > 0.01f) {
        drawRoundRect(
            color = palette.particle.copy(alpha = (0.48f * extraGlow).coerceIn(0f, 0.7f)),
            topLeft = Offset(x - w * 0.10f, y - w * 0.10f),
            size = Size(w * 1.20f, h * 1.20f),
            cornerRadius = CornerRadius(r * 1.35f, r * 1.35f)
        )
    }

    // Drop shadow underneath block for tactile depth
    drawRoundRect(
        color = Color(0xFF06091A).copy(alpha = 0.46f * effectiveAlpha),
        topLeft = Offset(x + w * 0.02f, y + h * 0.08f),
        size = Size(w * 0.98f, h * 0.96f),
        cornerRadius = corner
    )

    // Base deep shadow shell
    drawRoundRect(
        color = palette.bottomShadow.copy(alpha = effectiveAlpha),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = corner
    )

    // Slight clip-free 4-facet beveled pyramid illusion using trapezoidal Paths
    val innerX = x + bevel
    val innerY = y + bevel
    val innerW = (w - bevel * 2f).coerceAtLeast(1f)
    val innerH = (h - bevel * 2f).coerceAtLeast(1f)

    // Top facet (brightest)
    val topPath = Path().apply {
        moveTo(x + r * 0.45f, y + r * 0.15f)
        lineTo(x + w - r * 0.45f, y + r * 0.15f)
        lineTo(innerX + innerW, innerY)
        lineTo(innerX, innerY)
        close()
    }
    drawPath(topPath, color = palette.topLight.copy(alpha = effectiveAlpha))

    // Left facet (medium-light)
    val leftPath = Path().apply {
        moveTo(x + r * 0.15f, y + r * 0.45f)
        lineTo(innerX, innerY)
        lineTo(innerX, innerY + innerH)
        lineTo(x + r * 0.15f, y + h - r * 0.45f)
        close()
    }
    drawPath(leftPath, color = palette.leftLight.copy(alpha = effectiveAlpha))

    // Right facet (medium-dark)
    val rightPath = Path().apply {
        moveTo(x + w - r * 0.15f, y + r * 0.45f)
        lineTo(x + w - r * 0.15f, y + h - r * 0.45f)
        lineTo(innerX + innerW, innerY + innerH)
        lineTo(innerX + innerW, innerY)
        close()
    }
    drawPath(rightPath, color = palette.rightShadow.copy(alpha = effectiveAlpha))

    // Bottom facet (deepest)
    val bottomPath = Path().apply {
        moveTo(innerX, innerY + innerH)
        lineTo(innerX + innerW, innerY + innerH)
        lineTo(x + w - r * 0.45f, y + h - r * 0.15f)
        lineTo(x + r * 0.45f, y + h - r * 0.15f)
        close()
    }
    drawPath(bottomPath, color = palette.bottomShadow.copy(alpha = effectiveAlpha))

    // Center raised cushion face with diagonal glossy gradient
    val innerCorner = CornerRadius(r * 0.55f, r * 0.55f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                palette.innerGlow.copy(alpha = effectiveAlpha),
                palette.base.copy(alpha = effectiveAlpha),
                palette.rightShadow.copy(alpha = effectiveAlpha * 0.92f)
            ),
            start = Offset(innerX, innerY),
            end = Offset(innerX + innerW, innerY + innerH)
        ),
        topLeft = Offset(innerX, innerY),
        size = Size(innerW, innerH),
        cornerRadius = innerCorner
    )

    // Top-left glossy specular streak
    drawRoundRect(
        color = palette.specular.copy(alpha = 0.65f * effectiveAlpha),
        topLeft = Offset(innerX + innerW * 0.10f, innerY + innerH * 0.10f),
        size = Size(innerW * 0.62f, innerH * 0.22f),
        cornerRadius = CornerRadius(innerH * 0.14f, innerH * 0.14f)
    )

    // Crisp micro catchlight dot
    drawCircle(
        color = Color.White.copy(alpha = 0.72f * effectiveAlpha),
        radius = (w * 0.055f).coerceAtLeast(1.2f),
        center = Offset(x + bevel * 0.95f, y + bevel * 0.95f)
    )

    // Subtle crisp outer rim border
    drawRoundRect(
        color = palette.topLight.copy(alpha = 0.35f * effectiveAlpha),
        topLeft = Offset(x + 0.5f, y + 0.5f),
        size = Size(w - 1f, h - 1f),
        cornerRadius = corner,
        style = Stroke(width = (w * 0.032f).coerceAtLeast(1f))
    )

    // Extra white flash overlay during glowing anticipation or pop
    if (extraGlow > 0.15f) {
        drawRoundRect(
            color = Color.White.copy(alpha = (0.35f * extraGlow).coerceIn(0f, 0.55f)),
            topLeft = Offset(x, y),
            size = Size(w, h),
            cornerRadius = corner
        )
    }

    // Subtle muted red tint if piece is unplaceable in the tray
    if (isUnplaceableDim) {
        drawRoundRect(
            color = Color(0xFF1F0E1B).copy(alpha = 0.35f),
            topLeft = Offset(x, y),
            size = Size(w, h),
            cornerRadius = corner
        )
    }
}

/**
 * Draws the translucent snapped ghost preview of a dragged piece on the grid.
 */
fun DrawScope.drawGhostBlockCell(
    topLeft: Offset,
    cellSize: Float,
    palette: BlockPalette,
    pulse: Float = 1f
) {
    val inset = cellSize * 0.06f
    val rectPos = Offset(topLeft.x + inset, topLeft.y + inset)
    val rectSize = Size(cellSize - inset * 2f, cellSize - inset * 2f)
    val corner = CornerRadius(cellSize * 0.19f, cellSize * 0.19f)

    drawRoundRect(
        color = palette.base.copy(alpha = 0.30f + 0.12f * pulse),
        topLeft = rectPos,
        size = rectSize,
        cornerRadius = corner
    )
    drawRoundRect(
        color = palette.topLight.copy(alpha = 0.72f + 0.18f * pulse),
        topLeft = rectPos,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = (cellSize * 0.055f).coerceAtLeast(1.5f))
    )
}

/**
 * Standalone Compose preview of a [BlockPiece], used inside the bottom tray and floating drag overlay.
 */
@Composable
fun BlockPieceCanvas(
    piece: BlockPiece,
    cellSize: Dp,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    isUnplaceableDim: Boolean = false,
    extraGlow: Float = 0f
) {
    val palette = BlockPalettes.byId(piece.paletteId)
    val widthDp = cellSize * piece.cols
    val heightDp = cellSize * piece.rows

    Canvas(modifier = modifier.size(width = widthDp, height = heightDp)) {
        val cellPx = cellSize.toPx()
        piece.cells.forEach { offset ->
            drawJewelBlockCell(
                topLeft = Offset(offset.col * cellPx, offset.row * cellPx),
                cellSize = cellPx,
                palette = palette,
                alpha = alpha,
                extraGlow = extraGlow,
                isUnplaceableDim = isUnplaceableDim
            )
        }
    }
}
