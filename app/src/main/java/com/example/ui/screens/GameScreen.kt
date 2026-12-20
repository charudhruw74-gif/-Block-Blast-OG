package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.game.BOARD_SIZE
import com.example.game.BlockPiece
import com.example.game.BlockPuzzleEngine
import com.example.game.GameOverlay
import com.example.game.GameUiState
import com.example.game.GridCoord
import com.example.ui.components.BlockPieceCanvas
import com.example.ui.components.GameBoardView
import com.example.ui.components.HudIconButton
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentMint
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraySlotBg
import com.example.ui.theme.TraySurface
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private data class ActiveDrag(
    val slotIndex: Int,
    val piece: BlockPiece,
    val pointerRoot: Offset
)

/**
 * Full-screen responsive Block Master gameplay screen supporting both compact portrait phones
 * and expanded landscape/tablet layouts with pixel-accurate drag-and-drop snapping.
 */
@Composable
fun GameScreen(
    uiState: GameUiState,
    onPiecePickup: () -> Unit,
    onPlacePiece: (slotIndex: Int, row: Int, col: Int) -> Boolean,
    onInvalidDrop: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    var rootBounds by remember { mutableStateOf(Rect.Zero) }
    var gridBounds by remember { mutableStateOf(Rect.Zero) }
    var activeDrag by remember { mutableStateOf<ActiveDrag?>(null) }

    // Cancel drag immediately if overlay opens or tray changes underneath
    LaunchedEffect(uiState.overlay, uiState.trayGenerationId) {
        if (uiState.overlay != GameOverlay.NONE) {
            activeDrag = null
        }
    }

    val cellSizePx = if (gridBounds.width > 0f) gridBounds.width / BOARD_SIZE else 0f
    val density = LocalDensity.current

    // Compute floating piece center with finger-lift offset so player's thumb never blocks sight
    val floatingCenterRoot: Offset? = activeDrag?.let { drag ->
        val liftPx = if (cellSizePx > 0f) {
            cellSizePx * (drag.piece.rows * 0.52f + 1.35f)
        } else {
            with(density) { 88.dp.toPx() }
        }
        Offset(drag.pointerRoot.x, drag.pointerRoot.y - liftPx)
    }

    // Compute snapped grid anchor for ghost preview and line completion anticipation
    val ghostAnchor: GridCoord? = remember(activeDrag, floatingCenterRoot, gridBounds, cellSizePx, uiState.grid) {
        val drag = activeDrag ?: return@remember null
        val center = floatingCenterRoot ?: return@remember null
        if (cellSizePx <= 0f || gridBounds.width <= 0f) return@remember null

        val pieceWidthPx = drag.piece.cols * cellSizePx
        val pieceHeightPx = drag.piece.rows * cellSizePx
        val topLeftX = center.x - pieceWidthPx / 2f
        val topLeftY = center.y - pieceHeightPx / 2f

        val rawCol = ((topLeftX - gridBounds.left) / cellSizePx).roundToInt()
        val rawRow = ((topLeftY - gridBounds.top) / cellSizePx).roundToInt()

        // Only consider near-board drops
        if (rawRow < -1 || rawCol < -1 || rawRow > BOARD_SIZE || rawCol > BOARD_SIZE) {
            return@remember null
        }

        if (BlockPuzzleEngine.canPlace(uiState.grid, drag.piece, rawRow, rawCol)) {
            GridCoord(rawRow, rawCol)
        } else {
            null
        }
    }

    val (previewClearRows, previewClearCols) = remember(activeDrag, ghostAnchor, uiState.grid) {
        val drag = activeDrag
        val anchor = ghostAnchor
        if (drag != null && anchor != null) {
            BlockPuzzleEngine.previewClearingLines(uiState.grid, drag.piece, anchor.row, anchor.col)
        } else {
            emptySet<Int>() to emptySet()
        }
    }

    val latestActiveDrag by rememberUpdatedState(activeDrag)
    val latestGhostAnchor by rememberUpdatedState(ghostAnchor)
    val latestOnPlacePiece by rememberUpdatedState(onPlacePiece)
    val latestOnInvalidDrop by rememberUpdatedState(onInvalidDrop)
    val latestOnPiecePickup by rememberUpdatedState(onPiecePickup)
    val latestOverlay by rememberUpdatedState(uiState.overlay)

    val handleDragStart: (Int, BlockPiece, Offset) -> Unit = { slotIndex, piece, rootPos ->
        if (latestOverlay == GameOverlay.NONE) {
            latestOnPiecePickup()
            activeDrag = ActiveDrag(slotIndex, piece, rootPos)
        }
    }
    val handleDragMove: (Offset) -> Unit = { rootPos ->
        activeDrag = latestActiveDrag?.copy(pointerRoot = rootPos)
    }
    val handleDragEnd: (Boolean) -> Unit = { movedEnough ->
        val drag = latestActiveDrag
        val anchor = latestGhostAnchor
        activeDrag = null
        if (drag != null) {
            if (anchor != null) {
                latestOnPlacePiece(drag.slotIndex, anchor.row, anchor.col)
            } else if (movedEnough) {
                latestOnInvalidDrop()
            }
        }
    }
    val handleDragCancel: () -> Unit = {
        activeDrag = null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootBounds = coords.boundsInRoot()
            }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val isWideLayout = maxWidth > maxHeight * 1.12f && maxWidth >= 600.dp

            if (isWideLayout) {
                // Canonical landscape / tablet split layout: Board left, HUD + Tray right
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        val boardSide = minOf(maxWidth, maxHeight) * 0.96f
                        GameBoardView(
                            grid = uiState.grid,
                            ghostPiece = activeDrag?.piece,
                            ghostAnchor = ghostAnchor,
                            previewClearRows = previewClearRows,
                            previewClearCols = previewClearCols,
                            lastPlacedCells = uiState.lastPlacedCells,
                            lastPlacedStamp = uiState.lastPlacedStamp,
                            clearEffect = uiState.clearEffect,
                            scorePopups = uiState.scorePopups,
                            shakeTrigger = uiState.shakeTrigger,
                            onGridBoundsChanged = { gridBounds = it },
                            modifier = Modifier.size(boardSide)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GameHudHeader(
                            uiState = uiState,
                            onPause = onPause,
                            onRestart = onRestart,
                            onToggleSound = onToggleSound
                        )
                        ComboBadgeBar(combo = uiState.combo, linesCleared = uiState.gameLinesCleared)
                        PieceTray(
                            tray = uiState.tray,
                            unplaceableSlots = uiState.unplaceableSlots,
                            trayGenerationId = uiState.trayGenerationId,
                            draggingSlotIndex = activeDrag?.slotIndex,
                            isVertical = false,
                            onDragStart = handleDragStart,
                            onDragMove = handleDragMove,
                            onDragEnd = handleDragEnd,
                            onDragCancel = handleDragCancel
                        )
                    }
                }
            } else {
                // Classic mobile portrait layout: HUD top, 10x10 board center, 3-piece tray bottom
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GameHudHeader(
                            uiState = uiState,
                            onPause = onPause,
                            onRestart = onRestart,
                            onToggleSound = onToggleSound
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ComboBadgeBar(combo = uiState.combo, linesCleared = uiState.gameLinesCleared)
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val boardSide = minOf(maxWidth, maxHeight) * 0.98f
                        GameBoardView(
                            grid = uiState.grid,
                            ghostPiece = activeDrag?.piece,
                            ghostAnchor = ghostAnchor,
                            previewClearRows = previewClearRows,
                            previewClearCols = previewClearCols,
                            lastPlacedCells = uiState.lastPlacedCells,
                            lastPlacedStamp = uiState.lastPlacedStamp,
                            clearEffect = uiState.clearEffect,
                            scorePopups = uiState.scorePopups,
                            shakeTrigger = uiState.shakeTrigger,
                            onGridBoundsChanged = { gridBounds = it },
                            modifier = Modifier.size(boardSide)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (uiState.score == 0 && uiState.tray.all { it != null }) {
                            Text(
                                text = stringResource(id = R.string.hint_drag_blocks),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = TextSecondary.copy(alpha = 0.78f),
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        PieceTray(
                            tray = uiState.tray,
                            unplaceableSlots = uiState.unplaceableSlots,
                            trayGenerationId = uiState.trayGenerationId,
                            draggingSlotIndex = activeDrag?.slotIndex,
                            isVertical = false,
                            onDragStart = handleDragStart,
                            onDragMove = handleDragMove,
                            onDragEnd = handleDragEnd,
                            onDragCancel = handleDragCancel
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }

        // Floating dragged 3D block rendered at exact board cell scale above the finger
        val currentDrag = activeDrag
        val centerRoot = floatingCenterRoot
        if (currentDrag != null && centerRoot != null && cellSizePx > 0f) {
            val dragCellDp: Dp = with(density) { cellSizePx.toDp() }
            val pieceW = currentDrag.piece.cols * cellSizePx
            val pieceH = currentDrag.piece.rows * cellSizePx
            val localX = centerRoot.x - rootBounds.left - pieceW / 2f
            val localY = centerRoot.y - rootBounds.top - pieceH / 2f

            Box(
                modifier = Modifier
                    .zIndex(20f)
                    .offset { IntOffset(localX.roundToInt(), localY.roundToInt()) }
                    .graphicsLayer {
                        shadowElevation = 18f
                        scaleX = if (ghostAnchor != null) 1.0f else 1.05f
                        scaleY = if (ghostAnchor != null) 1.0f else 1.05f
                    }
            ) {
                BlockPieceCanvas(
                    piece = currentDrag.piece,
                    cellSize = dragCellDp,
                    alpha = 0.96f,
                    extraGlow = if (previewClearRows.isNotEmpty() || previewClearCols.isNotEmpty()) 0.35f else 0.08f
                )
            }
        }

        // Pause Modal Overlay
        AnimatedVisibility(
            visible = uiState.overlay == GameOverlay.PAUSED,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.zIndex(30f)
        ) {
            PauseOverlay(
                soundEnabled = uiState.soundEnabled,
                hapticsEnabled = uiState.hapticsEnabled,
                onResume = onResume,
                onRestart = onRestart,
                onToggleSound = onToggleSound,
                onToggleHaptics = onToggleHaptics,
                onHome = onGoHome
            )
        }

        // Game Over Modal Overlay
        AnimatedVisibility(
            visible = uiState.overlay == GameOverlay.GAME_OVER,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.92f, animationSpec = tween(260)),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f),
            modifier = Modifier.zIndex(30f)
        ) {
            GameOverOverlay(
                uiState = uiState,
                onPlayAgain = onRestart,
                onHome = onGoHome
            )
        }
    }
}

@Composable
private fun GameHudHeader(
    uiState: GameUiState,
    onPause: () -> Unit,
    onRestart: () -> Unit,
    onToggleSound: () -> Unit
) {
    val animatedScore by animateIntAsState(
        targetValue = uiState.score,
        animationSpec = tween(durationMillis = 280),
        label = "score_counter"
    )
    val animatedBest by animateIntAsState(
        targetValue = uiState.bestScore,
        animationSpec = tween(durationMillis = 280),
        label = "best_counter"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        // Top action & title row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudIconButton(
                    icon = Icons.Rounded.Pause,
                    contentDescription = stringResource(id = R.string.cd_pause),
                    onClick = onPause,
                    testTag = "pause_button"
                )
                HudIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = stringResource(id = R.string.cd_restart),
                    onClick = onRestart,
                    testTag = "restart_button"
                )
            }

            HudIconButton(
                icon = if (uiState.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = stringResource(
                    id = if (uiState.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                ),
                tint = if (uiState.soundEnabled) AccentCyan else TextSecondary,
                onClick = onToggleSound,
                testTag = "sound_toggle_button"
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Score & Best Score twin frosted glass cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScoreStatCard(
                label = stringResource(id = R.string.label_score),
                value = animatedScore.toString(),
                accentColor = AccentCyan,
                modifier = Modifier
                    .weight(1f)
                    .testTag("score_counter")
            )
            ScoreStatCard(
                label = stringResource(id = R.string.label_best),
                value = animatedBest.toString(),
                accentColor = AccentGold,
                showCrown = true,
                showNewBadge = uiState.isNewBest && uiState.score > 0,
                modifier = Modifier
                    .weight(1f)
                    .testTag("best_score_counter")
            )
        }
    }
}

@Composable
private fun ScoreStatCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    showCrown: Boolean = false,
    showNewBadge: Boolean = false
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(GlassSurface)
            .border(
                width = 1.4.dp,
                color = if (showNewBadge) AccentGold.copy(alpha = 0.85f) else GlassBorder,
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (showCrown) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = stringResource(id = R.string.cd_trophy),
                        tint = AccentGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TextPrimary,
                maxLines = 1
            )
        }

        if (showNewBadge) {
            Text(
                text = "NEW",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
                color = Color(0xFF281500),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(AccentGold, RoundedCornerShape(50.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun ComboBadgeBar(combo: Int, linesCleared: Int) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = combo >= 2,
            enter = fadeIn() + scaleIn(initialScale = 0.7f),
            exit = fadeOut() + scaleOut()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(AccentGold.copy(alpha = 0.25f), AccentCoral.copy(alpha = 0.28f))
                        ),
                        shape = RoundedCornerShape(50.dp)
                    )
                    .border(1.dp, AccentGold.copy(alpha = 0.7f), RoundedCornerShape(50.dp))
                    .padding(horizontal = 12.dp, vertical = 3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = AccentGold,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = stringResource(id = R.string.label_combo_banner, combo),
                    style = MaterialTheme.typography.labelSmall.copy(color = AccentGold, fontSize = 11.sp)
                )
            }
        }

        if (combo < 2 && linesCleared > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(GlassSurface, RoundedCornerShape(50.dp))
                    .border(1.dp, GlassBorder, RoundedCornerShape(50.dp))
                    .padding(horizontal = 12.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${stringResource(id = R.string.label_lines)}: $linesCleared",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentMint
                )
            }
        }
    }
}

@Composable
private fun PieceTray(
    tray: List<BlockPiece?>,
    unplaceableSlots: Set<Int>,
    trayGenerationId: Long,
    draggingSlotIndex: Int?,
    isVertical: Boolean,
    onDragStart: (slotIndex: Int, piece: BlockPiece, pointerRoot: Offset) -> Unit,
    onDragMove: (pointerRoot: Offset) -> Unit,
    onDragEnd: (movedEnough: Boolean) -> Unit,
    onDragCancel: () -> Unit
) {
    val trayShape = RoundedCornerShape(22.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(trayShape)
            .background(TraySurface)
            .border(1.5.dp, GlassBorder, trayShape)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("block_tray")
    ) {
        if (isVertical) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                tray.forEachIndexed { index, piece ->
                    TraySlot(
                        slotIndex = index,
                        piece = piece,
                        trayGenerationId = trayGenerationId,
                        isDragging = draggingSlotIndex == index,
                        isUnplaceable = index in unplaceableSlots,
                        onDragStart = onDragStart,
                        onDragMove = onDragMove,
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragCancel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tray.forEachIndexed { index, piece ->
                    TraySlot(
                        slotIndex = index,
                        piece = piece,
                        trayGenerationId = trayGenerationId,
                        isDragging = draggingSlotIndex == index,
                        isUnplaceable = index in unplaceableSlots,
                        onDragStart = onDragStart,
                        onDragMove = onDragMove,
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragCancel,
                        modifier = Modifier
                            .weight(1f)
                            .height(104.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TraySlot(
    slotIndex: Int,
    piece: BlockPiece?,
    trayGenerationId: Long,
    isDragging: Boolean,
    isUnplaceable: Boolean,
    onDragStart: (slotIndex: Int, piece: BlockPiece, pointerRoot: Offset) -> Unit,
    onDragMove: (pointerRoot: Offset) -> Unit,
    onDragEnd: (movedEnough: Boolean) -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var slotBounds by remember { mutableStateOf(Rect.Zero) }
    val pieceDesc = stringResource(id = R.string.cd_block_piece)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragMove by rememberUpdatedState(onDragMove)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)

    // Staggered spring entrance animation on tray refill
    val spawnScale = remember(trayGenerationId, piece?.uid) { Animatable(if (piece != null) 0.25f else 1f) }
    LaunchedEffect(trayGenerationId, piece?.uid) {
        if (piece != null) {
            delay(slotIndex * 65L)
            spawnScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val slotShape = RoundedCornerShape(16.dp)
    val borderColor = when {
        piece != null && isUnplaceable -> AccentCoral.copy(alpha = 0.50f)
        else -> Color(0x286A7ECC)
    }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(slotShape)
            .background(TraySlotBg)
            .border(1.dp, borderColor, slotShape)
            .onGloballyPositioned { coords ->
                slotBounds = coords.boundsInRoot()
            }
            .testTag("tray_slot_$slotIndex")
            .then(
                if (piece != null) {
                    Modifier
                        .semantics { contentDescription = pieceDesc }
                        .pointerInput(piece.uid, isUnplaceable) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startRoot = slotBounds.topLeft + down.position
                                var maxDistance = 0f
                                currentOnDragStart(slotIndex, piece, startRoot)
                                val dragged = drag(down.id) { change ->
                                    change.consume()
                                    val posRoot = slotBounds.topLeft + change.position
                                    val dist = (posRoot - startRoot).getDistance()
                                    if (dist > maxDistance) maxDistance = dist
                                    currentOnDragMove(posRoot)
                                }
                                if (dragged) {
                                    currentOnDragEnd(maxDistance > 28f)
                                } else {
                                    currentOnDragCancel()
                                }
                            }
                        }
                } else {
                    Modifier
                }
            )
    ) {
        if (piece != null && !isDragging) {
            // Fit any shape cleanly inside the tray slot with generous padding
            val maxDim = maxOf(piece.rows, piece.cols).coerceAtLeast(1)
            val usableW = maxWidth - 18.dp
            val usableH = maxHeight - 18.dp
            val cellDp = minOf(usableW / piece.cols, usableH / piece.rows, 24.dp)
            val adjustedCellDp = if (maxDim == 1) minOf(cellDp, 26.dp) else cellDp

            BlockPieceCanvas(
                piece = piece,
                cellSize = adjustedCellDp,
                isUnplaceableDim = isUnplaceable,
                modifier = Modifier.graphicsLayer {
                    scaleX = spawnScale.value
                    scaleY = spawnScale.value
                }
            )
        }
    }
}
