package com.example.game

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVVM ViewModel driving Block Master's gameplay loop, scoring, combos,
 * clear animations, offline persistence, audio, and haptics.
 */
class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = GamePreferencesRepository(application)
    val soundManager = SoundEffectsManager()
    private val vibrator: Vibrator? = obtainVibrator(application)

    private var uidCounter = 1L
    private var effectIdCounter = 1L
    private var popupIdCounter = 1L
    private var announcedNewBestThisRun = false
    private var pendingGameOverJob: Job? = null

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        soundManager.soundEnabled = _uiState.value.soundEnabled
    }

    private fun nextUid(): Long = uidCounter++

    private fun loadInitialState(): GameUiState {
        val saved = prefs.loadActiveGame()
        return GameUiState(
            screenMode = ScreenMode.HOME,
            overlay = GameOverlay.NONE,
            bestScore = prefs.bestScore,
            totalLinesCleared = prefs.totalLinesCleared,
            soundEnabled = prefs.soundEnabled,
            hapticsEnabled = prefs.hapticsEnabled,
            hasActiveSavedGame = saved != null && saved.trayShapeIds.any { it != null }
        )
    }

    fun startNewGame() {
        pendingGameOverJob?.cancel()
        soundManager.playClick()
        vibrateLight()
        announcedNewBestThisRun = false

        val freshGrid = BlockPuzzleEngine.emptyGrid()
        val freshTray = BlockCatalog.generateTray(::nextUid, gridOccupancyRatio = 0f)
        val unplaceable = BlockPuzzleEngine.findUnplaceableSlotIndices(freshGrid, freshTray)
        val newGen = effectIdCounter++

        _uiState.update { state ->
            state.copy(
                screenMode = ScreenMode.PLAYING,
                overlay = GameOverlay.NONE,
                grid = freshGrid,
                tray = freshTray,
                unplaceableSlots = unplaceable,
                score = 0,
                isNewBest = false,
                hasActiveSavedGame = true,
                combo = 0,
                gameBestCombo = 0,
                gameLinesCleared = 0,
                trayGenerationId = newGen,
                lastPlacedCells = emptySet(),
                clearEffect = null,
                scorePopups = emptyList()
            )
        }
        persistCurrentGame()
    }

    fun resumeSavedOrStartGame() {
        val saved = prefs.loadActiveGame()
        if (saved == null) {
            startNewGame()
            return
        }
        soundManager.playClick()
        vibrateLight()

        val restoredGrid = List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c -> saved.gridFlat[r * BOARD_SIZE + c] }
        }
        val restoredTray = List(3) { i ->
            val shapeId = saved.trayShapeIds[i]
            val paletteId = saved.trayPaletteIds[i]
            if (shapeId != null && paletteId != null) {
                BlockCatalog.fromShapeId(nextUid(), shapeId, paletteId)
            } else {
                null
            }
        }
        val finalTray = if (restoredTray.all { it == null }) {
            BlockCatalog.generateTray(::nextUid, BlockPuzzleEngine.occupancyRatio(restoredGrid))
        } else {
            restoredTray
        }
        val unplaceable = BlockPuzzleEngine.findUnplaceableSlotIndices(restoredGrid, finalTray)
        announcedNewBestThisRun = saved.score > 0 && saved.score >= prefs.bestScore

        _uiState.update { state ->
            state.copy(
                screenMode = ScreenMode.PLAYING,
                overlay = GameOverlay.NONE,
                grid = restoredGrid,
                tray = finalTray,
                unplaceableSlots = unplaceable,
                score = saved.score,
                isNewBest = announcedNewBestThisRun,
                hasActiveSavedGame = true,
                combo = saved.combo,
                gameLinesCleared = saved.gameLinesCleared,
                gameBestCombo = saved.gameBestCombo,
                trayGenerationId = effectIdCounter++,
                clearEffect = null,
                scorePopups = emptyList()
            )
        }
        if (!BlockPuzzleEngine.canAnyPieceFit(restoredGrid, finalTray)) {
            triggerGameOverDelayed()
        }
    }

    fun onPiecePickup() {
        soundManager.playPickup()
        vibrateLight()
    }

    fun onInvalidDrop() {
        soundManager.playInvalidDrop()
    }

    /**
     * Attempts to place the tray piece at [slotIndex] with its top-left offset at ([anchorRow], [anchorCol]).
     * Returns true if placement succeeded.
     */
    fun placeTrayPiece(slotIndex: Int, anchorRow: Int, anchorCol: Int): Boolean {
        val current = _uiState.value
        if (current.screenMode != ScreenMode.PLAYING || current.overlay != GameOverlay.NONE) {
            return false
        }
        val piece = current.tray.getOrNull(slotIndex) ?: return false

        val outcome = BlockPuzzleEngine.placePiece(
            grid = current.grid,
            piece = piece,
            anchorRow = anchorRow,
            anchorCol = anchorCol,
            previousCombo = current.combo
        ) ?: return false

        val linesCleared = outcome.linesClearedCount
        val nextCombo = if (linesCleared > 0) current.combo + 1 else 0
        val nextGameBestCombo = maxOf(current.gameBestCombo, nextCombo)
        val totalDelta = outcome.placementPoints + outcome.lineBonusPoints
        val newScore = current.score + totalDelta
        val prevBest = current.bestScore
        val newBest = maxOf(prevBest, newScore)
        val crossedBest = newScore > prevBest && prevBest > 0 && !announcedNewBestThisRun
        val becameNewBest = newScore > 0 && newScore >= newBest && newScore > prevBest

        if (becameNewBest) {
            prefs.bestScore = newBest
        }
        if (crossedBest) {
            announcedNewBestThisRun = true
        }

        val nextTotalLines = current.totalLinesCleared + linesCleared
        if (linesCleared > 0) {
            prefs.totalLinesCleared = nextTotalLines
        }

        // Update tray; refill immediately if all 3 slots are now empty
        val updatedTray = current.tray.toMutableList()
        updatedTray[slotIndex] = null
        val didRefill = updatedTray.all { it == null }
        val finalTray = if (didRefill) {
            BlockCatalog.generateTray(::nextUid, BlockPuzzleEngine.occupancyRatio(outcome.newGrid))
        } else {
            updatedTray.toList()
        }

        val unplaceable = BlockPuzzleEngine.findUnplaceableSlotIndices(outcome.newGrid, finalTray)
        val nowStamp = System.currentTimeMillis()

        // Audio & haptics
        if (outcome.isAllClear) {
            soundManager.playAllClear()
            vibrateStrong()
        } else if (linesCleared > 0) {
            soundManager.playLineClear(linesCleared, nextCombo)
            vibrateMedium()
        } else {
            soundManager.playPlace()
            vibrateLight()
        }
        if (crossedBest) {
            soundManager.playNewBest()
        }
        if (didRefill) {
            viewModelScope.launch {
                delay(140)
                soundManager.playTrayRefill()
            }
        }

        // Prepare clear effect & floating score popups
        val clearEffect = if (linesCleared > 0) {
            ClearEffect(
                id = effectIdCounter++,
                clearedRows = outcome.clearedRows.toSet(),
                clearedCols = outcome.clearedCols.toSet(),
                cells = outcome.clearedCellSnapshots,
                primaryPaletteId = piece.paletteId
            )
        } else null

        val newPopups = buildList {
            val centerRow = ((anchorRow + piece.rows / 2f) / BOARD_SIZE).coerceIn(0.18f, 0.85f)
            val centerCol = ((anchorCol + piece.cols / 2f) / BOARD_SIZE).coerceIn(0.20f, 0.80f)
            if (linesCleared > 0) {
                val headline = when {
                    outcome.isAllClear -> "PERFECT CLEAR!"
                    linesCleared >= 5 -> "MEGA CLEAR!"
                    linesCleared == 4 -> "QUAD!"
                    linesCleared == 3 -> "TRIPLE!"
                    linesCleared == 2 -> "DOUBLE!"
                    else -> "+$totalDelta"
                }
                val sub = buildString {
                    if (headline != "+$totalDelta") append("+$totalDelta")
                    if (nextCombo >= 2) {
                        if (isNotEmpty()) append("  •  ")
                        append("COMBO ×$nextCombo")
                    }
                }.ifEmpty { null }
                add(
                    ScorePopup(
                        id = popupIdCounter++,
                        text = headline,
                        subText = sub,
                        rowFraction = centerRow,
                        colFraction = centerCol,
                        accentPaletteId = piece.paletteId,
                        isBigCelebration = linesCleared >= 2 || nextCombo >= 2 || outcome.isAllClear
                    )
                )
            } else {
                add(
                    ScorePopup(
                        id = popupIdCounter++,
                        text = "+${outcome.placementPoints}",
                        rowFraction = centerRow,
                        colFraction = centerCol,
                        accentPaletteId = piece.paletteId,
                        isBigCelebration = false
                    )
                )
            }
        }

        _uiState.update { state ->
            state.copy(
                grid = outcome.newGrid,
                tray = finalTray,
                unplaceableSlots = unplaceable,
                score = newScore,
                bestScore = newBest,
                isNewBest = state.isNewBest || becameNewBest,
                hasActiveSavedGame = true,
                combo = nextCombo,
                gameBestCombo = nextGameBestCombo,
                gameLinesCleared = state.gameLinesCleared + linesCleared,
                totalLinesCleared = nextTotalLines,
                trayGenerationId = if (didRefill) effectIdCounter++ else state.trayGenerationId,
                lastPlacedCells = outcome.placedCells,
                lastPlacedStamp = nowStamp,
                clearEffect = clearEffect ?: state.clearEffect,
                scorePopups = state.scorePopups + newPopups,
                shakeTrigger = if (linesCleared >= 2 || outcome.isAllClear) nowStamp else state.shakeTrigger
            )
        }

        // Schedule cleanup of transient visual effects
        if (clearEffect != null) {
            val capturedId = clearEffect.id
            viewModelScope.launch {
                delay(520)
                _uiState.update { s ->
                    if (s.clearEffect?.id == capturedId) s.copy(clearEffect = null) else s
                }
            }
        }
        newPopups.forEach { popup ->
            viewModelScope.launch {
                delay(if (popup.isBigCelebration) 1150L else 700L)
                _uiState.update { s ->
                    s.copy(scorePopups = s.scorePopups.filterNot { it.id == popup.id })
                }
            }
        }

        // Check game over after placement, simultaneous line clearing, and optional tray refill
        if (!BlockPuzzleEngine.canAnyPieceFit(outcome.newGrid, finalTray)) {
            prefs.clearActiveGame()
            _uiState.update { it.copy(hasActiveSavedGame = false) }
            triggerGameOverDelayed()
        } else {
            persistCurrentGame()
        }

        return true
    }

    private fun triggerGameOverDelayed() {
        pendingGameOverJob?.cancel()
        pendingGameOverJob = viewModelScope.launch {
            delay(540)
            soundManager.playGameOver()
            vibrateStrong()
            _uiState.update { state ->
                if (state.screenMode == ScreenMode.PLAYING) {
                    state.copy(overlay = GameOverlay.GAME_OVER)
                } else state
            }
        }
    }

    fun pauseGame() {
        if (_uiState.value.screenMode != ScreenMode.PLAYING) return
        if (_uiState.value.overlay != GameOverlay.NONE) return
        soundManager.playClick()
        persistCurrentGame()
        _uiState.update { it.copy(overlay = GameOverlay.PAUSED) }
    }

    fun resumeGame() {
        if (_uiState.value.overlay != GameOverlay.PAUSED) return
        soundManager.playClick()
        _uiState.update { it.copy(overlay = GameOverlay.NONE) }
    }

    fun returnHome() {
        soundManager.playClick()
        if (_uiState.value.overlay != GameOverlay.GAME_OVER && _uiState.value.score > 0) {
            persistCurrentGame()
        }
        _uiState.update { state ->
            state.copy(
                screenMode = ScreenMode.HOME,
                overlay = GameOverlay.NONE,
                hasActiveSavedGame = prefs.hasSavedGame()
            )
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        prefs.soundEnabled = next
        soundManager.soundEnabled = next
        if (next) soundManager.playClick()
        _uiState.update { it.copy(soundEnabled = next) }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        prefs.hapticsEnabled = next
        _uiState.update { it.copy(hapticsEnabled = next) }
        if (next) vibrateLight()
    }

    fun handleBackPress(): Boolean {
        val state = _uiState.value
        return when {
            state.screenMode == ScreenMode.PLAYING && state.overlay == GameOverlay.NONE -> {
                pauseGame()
                true
            }
            state.screenMode == ScreenMode.PLAYING && state.overlay == GameOverlay.PAUSED -> {
                resumeGame()
                true
            }
            state.screenMode == ScreenMode.PLAYING && state.overlay == GameOverlay.GAME_OVER -> {
                returnHome()
                true
            }
            else -> false
        }
    }

    private fun persistCurrentGame() {
        val state = _uiState.value
        if (state.overlay == GameOverlay.GAME_OVER) return
        val flat = state.grid.flatten()
        val shapes = state.tray.map { it?.shapeId }
        val palettes = state.tray.map { it?.paletteId }
        prefs.saveActiveGame(
            SavedGameSnapshot(
                gridFlat = flat,
                trayShapeIds = shapes,
                trayPaletteIds = palettes,
                score = state.score,
                combo = state.combo,
                gameLinesCleared = state.gameLinesCleared,
                gameBestCombo = state.gameBestCombo
            )
        )
    }

    private fun vibrateLight() = vibrate(durationMs = 14L, amplitude = 60)
    private fun vibrateMedium() = vibrate(durationMs = 34L, amplitude = 150)
    private fun vibrateStrong() = vibrate(durationMs = 70L, amplitude = 220)

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!_uiState.value.hapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Throwable) {
            // Safe fallback if vibration service rejects request
        }
    }

    private fun obtainVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
    }
}
