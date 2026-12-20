package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameUiState
import com.example.ui.components.ArcadeButton
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralDeep
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentCyanDeep
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentMintDeep
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Frosted glass Pause modal with Resume, Restart, Sound/Haptics toggles, and Home navigation.
 */
@Composable
fun PauseOverlay(
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xB8090C20))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        val cardShape = RoundedCornerShape(28.dp)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .shadow(24.dp, cardShape)
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xF2222A5A), Color(0xF2151B3E))
                    )
                )
                .border(1.8.dp, GlassBorder, cardShape)
                .padding(24.dp)
                .testTag("pause_overlay")
        ) {
            Text(
                text = stringResource(id = R.string.title_paused),
                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 2.sp),
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(18.dp))

            OverlaySettingRow(
                icon = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                label = stringResource(id = R.string.setting_sound),
                checked = soundEnabled,
                onCheckedChange = { onToggleSound() },
                testTag = "pause_sound_switch"
            )
            Spacer(modifier = Modifier.height(10.dp))
            OverlaySettingRow(
                icon = Icons.Rounded.Vibration,
                label = stringResource(id = R.string.setting_haptics),
                checked = hapticsEnabled,
                onCheckedChange = { onToggleHaptics() },
                testTag = "pause_haptics_switch"
            )

            Spacer(modifier = Modifier.height(22.dp))

            ArcadeButton(
                text = stringResource(id = R.string.action_resume),
                icon = Icons.Rounded.PlayArrow,
                onClick = onResume,
                topColor = AccentMint,
                bottomColor = Color(0xFF14B86F),
                depthColor = AccentMintDeep,
                contentColor = Color(0xFF062115),
                modifier = Modifier.fillMaxWidth(),
                testTag = "resume_button"
            )
            Spacer(modifier = Modifier.height(12.dp))
            ArcadeButton(
                text = stringResource(id = R.string.action_restart),
                icon = Icons.Rounded.Refresh,
                onClick = onRestart,
                topColor = AccentCyan,
                bottomColor = Color(0xFF0091EA),
                depthColor = AccentCyanDeep,
                contentColor = Color(0xFF06162E),
                modifier = Modifier.fillMaxWidth(),
                testTag = "pause_restart_button"
            )
            Spacer(modifier = Modifier.height(12.dp))
            ArcadeButton(
                text = stringResource(id = R.string.action_home),
                icon = Icons.Rounded.Home,
                onClick = onHome,
                topColor = Color(0xFF424E8C),
                bottomColor = Color(0xFF2B3468),
                depthColor = Color(0xFF181E40),
                contentColor = TextPrimary,
                modifier = Modifier.fillMaxWidth(),
                testTag = "pause_home_button"
            )
        }
    }
}

@Composable
private fun OverlaySettingRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GlassSurfaceElevated)
            .border(1.dp, Color(0x338098FF), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) AccentCyan else TextMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AccentCyan,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color(0xFF141836)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

/**
 * Celebratory / encouraging Game Over screen displaying final score, best score,
 * lines cleared, max combo, and instant Play Again action.
 */
@Composable
fun GameOverOverlay(
    uiState: GameUiState,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trophyTransition = rememberInfiniteTransition(label = "gameover_trophy")
    val pulse by trophyTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trophy_pulse"
    )

    val isNewRecord = uiState.isNewBest && uiState.score > 0
    val cardShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xC8070A1B))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .shadow(28.dp, cardShape, spotColor = if (isNewRecord) AccentGold else AccentCoral)
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xF5242C5E), Color(0xF5141A3C))
                    )
                )
                .border(
                    width = 2.dp,
                    color = if (isNewRecord) AccentGold.copy(alpha = 0.85f) else GlassBorder,
                    shape = cardShape
                )
                .padding(24.dp)
                .testTag("game_over_overlay")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .graphicsLayer {
                        if (isNewRecord) {
                            scaleX = pulse
                            scaleY = pulse
                        }
                    }
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(
                        if (isNewRecord) AccentGold.copy(alpha = 0.22f)
                        else AccentCoral.copy(alpha = 0.18f)
                    )
                    .border(
                        width = 2.dp,
                        color = if (isNewRecord) AccentGold else AccentCoral.copy(alpha = 0.7f),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = if (isNewRecord) Icons.Rounded.EmojiEvents else Icons.Rounded.SentimentDissatisfied,
                    contentDescription = null,
                    tint = if (isNewRecord) AccentGold else AccentCoral,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isNewRecord) {
                Text(
                    text = stringResource(id = R.string.label_new_best),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 13.sp,
                        letterSpacing = 1.6.sp
                    ),
                    color = AccentGold
                )
                Spacer(modifier = Modifier.height(2.dp))
            }

            Text(
                text = stringResource(id = R.string.title_game_over),
                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 1.5.sp),
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(id = R.string.subtitle_no_moves),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Primary Score readout
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x88101430))
                    .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                    .padding(vertical = 14.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.label_score),
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentCyan
                )
                Text(
                    text = uiState.score.toString(),
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 42.sp),
                    color = TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Secondary stat pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniResultStat(
                    label = stringResource(id = R.string.label_best),
                    value = uiState.bestScore.toString(),
                    accent = AccentGold,
                    modifier = Modifier.weight(1f)
                )
                MiniResultStat(
                    label = stringResource(id = R.string.label_lines),
                    value = uiState.gameLinesCleared.toString(),
                    accent = AccentMint,
                    modifier = Modifier.weight(1f)
                )
                MiniResultStat(
                    label = stringResource(id = R.string.label_best_combo),
                    value = "×${uiState.gameBestCombo.coerceAtLeast(1)}",
                    accent = AccentCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            ArcadeButton(
                text = stringResource(id = R.string.action_play_again),
                icon = Icons.Rounded.Refresh,
                onClick = onPlayAgain,
                topColor = AccentGold,
                bottomColor = Color(0xFFFF9800),
                depthColor = Color(0xFFB36300),
                contentColor = Color(0xFF281400),
                modifier = Modifier.fillMaxWidth(),
                testTag = "play_again_button"
            )
            Spacer(modifier = Modifier.height(10.dp))
            ArcadeButton(
                text = stringResource(id = R.string.action_home),
                icon = Icons.Rounded.Home,
                onClick = onHome,
                topColor = Color(0xFF424E8C),
                bottomColor = Color(0xFF2B3468),
                depthColor = AccentCoralDeep.copy(alpha = 0f).let { Color(0xFF181E40) },
                contentColor = TextPrimary,
                modifier = Modifier.fillMaxWidth(),
                testTag = "game_over_home_button"
            )
        }
    }
}

@Composable
private fun MiniResultStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(GlassSurfaceElevated)
            .border(1.dp, Color(0x338098FF), RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
            color = accent,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
    }
}
