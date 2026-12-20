package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BOARD_SIZE
import com.example.game.BlockPiece
import com.example.game.ClearEffect
import com.example.game.GridCoord
import com.example.game.ScorePopup
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BlockPalettes
import com.example.ui.theme.BoardFrameInner
import com.example.ui.theme.BoardFrameOuter
import com.example.ui.theme.GlassBorder
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class ClearParticle(
    val startRow: Int,
    val startCol: Int,
    val angle: Float,
    val speed: Float,
    val sizeFactor: Float,
    val color: Color
)

/**
 * Interactive 10x10 block puzzle board with 3D beveled frame, ghost preview,
 * anticipation line highlight, glowing energy beams, exploding sparkle particles,
 * spring placement bounce, and floating score/combo popups.
 */
@Composable
fun GameBoardView(
    grid: List<List<Int>>,
    ghostPiece: BlockPiece?,
    ghostAnchor: GridCoord?,
    previewClearRows: Set<Int>,
    previewClearCols: Set<Int>,
    lastPlacedCells: Set<GridCoord>,
    lastPlacedStamp: Long,
    clearEffect: ClearEffect?,
    scorePopups: List<ScorePopup>,
    shakeTrigger: Long,
    onGridBoundsChanged: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    val boardDesc = stringResource(id = R.string.cd_game_board)

    // Spring pop animation for newly placed cells
    val placePop = remember { Animatable(1f) }
    LaunchedEffect(lastPlacedStamp) {
        if (lastPlacedStamp > 0L) {
            placePop.snapTo(0.72f)
            placePop.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    // Glowing clear sweep + particle explosion animation
    val clearProgress = remember { Animatable(1f) }
    LaunchedEffect(clearEffect?.id) {
        if (clearEffect != null) {
            clearProgress.snapTo(0f)
            clearProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
            )
        }
    }

    // Subtle board shake for multi-line clears
    val shakeAnim = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0L) {
            shakeAnim.snapTo(1f)
            shakeAnim.animateTo(0f, tween(durationMillis = 280, easing = LinearEasing))
        }
    }

    // Precompute deterministic particle trajectories whenever clearEffect changes
    val particles = remember(clearEffect?.id) {
        if (clearEffect == null) emptyList()
        else {
            val rng = Random(clearEffect.id)
            buildList {
                clearEffect.cells.forEach { cell ->
                    val pal = BlockPalettes.byId(cell.paletteId)
                    val perCell = if (clearEffect.cells.size > 20) 2 else 4
                    repeat(perCell) {
                        add(
                            ClearParticle(
                                startRow = cell.row,
                                startCol = cell.col,
                                angle = rng.nextFloat() * 6.283f,
                                speed = 0.8f + rng.nextFloat() * 1.9f,
                                sizeFactor = 0.08f + rng.nextFloat() * 0.11f,
                                color = if (rng.nextFloat() < 0.35f) Color.White else pal.particle
                            )
                        )
                    }
                }
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ghost_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_val"
    )

    val shakeOffsetX = (sin(shakeAnim.value * 36f) * shakeAnim.value * 11f).roundToInt()
    val shakeOffsetY = (cos(shakeAnim.value * 29f) * shakeAnim.value * 5f).roundToInt()

    val frameBorderColor = when {
        clearEffect != null -> AccentGold.copy(alpha = 0.5f + 0.5f * (1f - clearProgress.value))
        previewClearRows.isNotEmpty() || previewClearCols.isNotEmpty() ->
            AccentCyan.copy(alpha = 0.55f + 0.40f * pulse)
        else -> GlassBorder
    }

    val outerShape = RoundedCornerShape(22.dp)
    val innerShape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .offset { IntOffset(shakeOffsetX, shakeOffsetY) }
            .shadow(
                elevation = 20.dp,
                shape = outerShape,
                ambientColor = Color(0xFF000000),
                spotColor = if (clearEffect != null) AccentGold else Color(0xFF3E4CFF)
            )
            .clip(outerShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BoardFrameOuter.copy(alpha = 0.94f),
                        Color(0xFF1A2049).copy(alpha = 0.96f)
                    )
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        frameBorderColor,
                        Color(0x443B498C)
                    )
                ),
                shape = outerShape
            )
            .padding(8.dp)
            .semantics { contentDescription = boardDesc }
            .testTag("game_board")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .background(BoardFrameInner)
                .padding(3.dp)
                .onGloballyPositioned { coords ->
                    onGridBoundsChanged(coords.boundsInRoot())
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val boardPx = size.minDimension
                val cellSize = boardPx / BOARD_SIZE
                val offsetX = (size.width - boardPx) / 2f
                val offsetY = (size.height - boardPx) / 2f

                val ghostPalette = ghostPiece?.let { BlockPalettes.byId(it.paletteId) }
                val ghostSet = if (ghostPiece != null && ghostAnchor != null) {
                    ghostPiece.cells.map { GridCoord(ghostAnchor.row + it.row, ghostAnchor.col + it.col) }.toSet()
                } else {
                    emptySet()
                }

                // 1. Draw recessed empty sockets
                for (r in 0 until BOARD_SIZE) {
                    for (c in 0 until BOARD_SIZE) {
                        val inPreviewLine = r in previewClearRows || c in previewClearCols
                        drawEmptyCell(
                            topLeft = Offset(offsetX + c * cellSize, offsetY + r * cellSize),
                            cellSize = cellSize,
                            isLinePreview = inPreviewLine,
                            previewColor = ghostPalette?.particle ?: AccentCyan
                        )
                    }
                }

                // 2. Draw glowing line anticipation wash behind blocks
                if (ghostPalette != null && (previewClearRows.isNotEmpty() || previewClearCols.isNotEmpty())) {
                    val glowAlpha = 0.22f + 0.16f * pulse
                    previewClearRows.forEach { r ->
                        drawRoundRect(
                            color = ghostPalette.particle.copy(alpha = glowAlpha),
                            topLeft = Offset(offsetX, offsetY + r * cellSize),
                            size = Size(boardPx, cellSize),
                            cornerRadius = CornerRadius(cellSize * 0.22f, cellSize * 0.22f)
                        )
                    }
                    previewClearCols.forEach { c ->
                        drawRoundRect(
                            color = ghostPalette.particle.copy(alpha = glowAlpha),
                            topLeft = Offset(offsetX + c * cellSize, offsetY),
                            size = Size(cellSize, boardPx),
                            cornerRadius = CornerRadius(cellSize * 0.22f, cellSize * 0.22f)
                        )
                    }
                }

                // 3. Draw occupied 3D jewel blocks
                val animatePop = placePop.value < 0.999f
                for (r in 0 until BOARD_SIZE) {
                    for (c in 0 until BOARD_SIZE) {
                        val paletteId = grid[r][c]
                        if (paletteId != 0) {
                            val coord = GridCoord(r, c)
                            val inPreviewLine = r in previewClearRows || c in previewClearCols
                            val palette = BlockPalettes.byId(paletteId)
                            val scale = if (animatePop && coord in lastPlacedCells) placePop.value else 1f
                            val glow = when {
                                inPreviewLine -> 0.48f + 0.36f * pulse
                                animatePop && coord in lastPlacedCells -> (1f - placePop.value).coerceIn(0f, 0.7f)
                                else -> 0f
                            }
                            drawJewelBlockCell(
                                topLeft = Offset(offsetX + c * cellSize, offsetY + r * cellSize),
                                cellSize = cellSize,
                                palette = palette,
                                scale = scale,
                                extraGlow = glow
                            )
                        }
                    }
                }

                // 4. Draw translucent snapped ghost preview of dragged block
                if (ghostPalette != null && ghostSet.isNotEmpty()) {
                    ghostSet.forEach { coord ->
                        if (coord.row in 0 until BOARD_SIZE && coord.col in 0 until BOARD_SIZE) {
                            drawGhostBlockCell(
                                topLeft = Offset(offsetX + coord.col * cellSize, offsetY + coord.row * cellSize),
                                cellSize = cellSize,
                                palette = ghostPalette,
                                pulse = pulse
                            )
                        }
                    }
                }

                // 5. Draw active line clear beam & exploding shrinking blocks
                if (clearEffect != null && clearProgress.value < 1f) {
                    val t = clearProgress.value
                    val beamAlpha = (1f - t).coerceIn(0f, 1f)
                    val primaryPalette = BlockPalettes.byId(clearEffect.primaryPaletteId)

                    clearEffect.clearedRows.forEach { r ->
                        val cy = offsetY + r * cellSize + cellSize / 2f
                        val beamH = cellSize * (1.15f - t * 0.75f)
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    primaryPalette.particle.copy(alpha = 0f),
                                    Color.White.copy(alpha = beamAlpha * 0.9f),
                                    primaryPalette.topLight.copy(alpha = beamAlpha * 0.8f),
                                    Color.White.copy(alpha = beamAlpha * 0.9f),
                                    primaryPalette.particle.copy(alpha = 0f)
                                )
                            ),
                            topLeft = Offset(offsetX, cy - beamH / 2f),
                            size = Size(boardPx, beamH),
                            cornerRadius = CornerRadius(beamH / 2f, beamH / 2f)
                        )
                    }

                    clearEffect.clearedCols.forEach { c ->
                        val cx = offsetX + c * cellSize + cellSize / 2f
                        val beamW = cellSize * (1.15f - t * 0.75f)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    primaryPalette.particle.copy(alpha = 0f),
                                    Color.White.copy(alpha = beamAlpha * 0.9f),
                                    primaryPalette.topLight.copy(alpha = beamAlpha * 0.8f),
                                    Color.White.copy(alpha = beamAlpha * 0.9f),
                                    primaryPalette.particle.copy(alpha = 0f)
                                )
                            ),
                            topLeft = Offset(cx - beamW / 2f, offsetY),
                            size = Size(beamW, boardPx),
                            cornerRadius = CornerRadius(beamW / 2f, beamW / 2f)
                        )
                    }

                    // Shrinking glowing cleared tiles
                    clearEffect.cells.forEach { cell ->
                        val cellScale = (1f + sin(t * 3.14159f) * 0.18f - t * 0.88f).coerceAtLeast(0.05f)
                        drawJewelBlockCell(
                            topLeft = Offset(offsetX + cell.col * cellSize, offsetY + cell.row * cellSize),
                            cellSize = cellSize,
                            palette = BlockPalettes.byId(cell.paletteId),
                            alpha = beamAlpha,
                            scale = cellScale,
                            extraGlow = 0.85f * beamAlpha
                        )
                    }

                    // Exploding sparkle particles
                    particles.forEach { p ->
                        val dist = cellSize * p.speed * t
                        val px = offsetX + (p.startCol + 0.5f) * cellSize + cos(p.angle) * dist
                        val py = offsetY + (p.startRow + 0.5f) * cellSize + sin(p.angle) * dist - t * t * cellSize * 0.35f
                        val radius = (cellSize * p.sizeFactor * (1f - t * 0.65f)).coerceAtLeast(1.2f)
                        drawCircle(
                            color = p.color.copy(alpha = beamAlpha),
                            radius = radius,
                            center = Offset(px, py)
                        )
                    }
                }
            }

            // 6. Floating animated score & combo popups
            scorePopups.forEach { popup ->
                FloatingScoreBanner(
                    popup = popup,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun FloatingScoreBanner(
    popup: ScorePopup,
    modifier: Modifier = Modifier
) {
    val progress = remember(popup.id) { Animatable(0f) }
    LaunchedEffect(popup.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (popup.isBigCelebration) 1100 else 680,
                easing = FastOutSlowInEasing
            )
        )
    }

    val scale = when {
        progress.value < 0.22f -> 0.5f + (progress.value / 0.22f) * (if (popup.isBigCelebration) 0.72f else 0.58f)
        progress.value < 0.40f -> (if (popup.isBigCelebration) 1.22f else 1.08f) - ((progress.value - 0.22f) / 0.18f) * 0.14f
        else -> if (popup.isBigCelebration) 1.08f else 0.94f
    }
    val alpha = when {
        progress.value < 0.65f -> 1f
        else -> ((1f - progress.value) / 0.35f).coerceIn(0f, 1f)
    }

    val palette = BlockPalettes.byId(popup.accentPaletteId)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                translationY = -progress.value * (if (popup.isBigCelebration) 110f else 72f)
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
        ) {
            Text(
                text = popup.text,
                style = if (popup.isBigCelebration) {
                    MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                color = if (popup.isBigCelebration) AccentGold else palette.topLight,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(
                        color = Color(0xAA0C0F26),
                        shape = RoundedCornerShape(50.dp)
                    )
                    .border(
                        width = if (popup.isBigCelebration) 1.5.dp else 1.dp,
                        color = (if (popup.isBigCelebration) AccentGold else palette.topLight).copy(alpha = 0.7f),
                        shape = RoundedCornerShape(50.dp)
                    )
                    .padding(horizontal = if (popup.isBigCelebration) 18.dp else 12.dp, vertical = 4.dp)
            )
            if (popup.subText != null) {
                Text(
                    text = popup.subText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
        }
    }
}
