package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.GameViewModel
import com.example.game.ScreenMode
import com.example.ui.components.GameBackground
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.BlockMasterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            BlockMasterTheme {
                val gameViewModel: GameViewModel = viewModel()
                val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()

                // Route hardware/gesture Back cleanly through Pause / Resume / Home
                BackHandler(enabled = uiState.screenMode == ScreenMode.PLAYING) {
                    gameViewModel.handleBackPress()
                }

                GameBackground {
                    AnimatedContent(
                        targetState = uiState.screenMode,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260)))
                                .togetherWith(fadeOut(tween(180)))
                        },
                        label = "screen_transition"
                    ) { mode ->
                        when (mode) {
                            ScreenMode.HOME -> HomeScreen(
                                uiState = uiState,
                                onPlayNew = gameViewModel::startNewGame,
                                onResumeSaved = gameViewModel::resumeSavedOrStartGame,
                                onToggleSound = gameViewModel::toggleSound,
                                onToggleHaptics = gameViewModel::toggleHaptics
                            )

                            ScreenMode.PLAYING -> GameScreen(
                                uiState = uiState,
                                onPiecePickup = gameViewModel::onPiecePickup,
                                onPlacePiece = gameViewModel::placeTrayPiece,
                                onInvalidDrop = gameViewModel::onInvalidDrop,
                                onPause = gameViewModel::pauseGame,
                                onResume = gameViewModel::resumeGame,
                                onRestart = gameViewModel::startNewGame,
                                onToggleSound = gameViewModel::toggleSound,
                                onToggleHaptics = gameViewModel::toggleHaptics,
                                onGoHome = gameViewModel::returnHome
                            )
                        }
                    }
                }
            }
        }
    }
}
