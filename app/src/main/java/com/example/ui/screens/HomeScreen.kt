package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameUiState
import com.example.ui.components.ArcadeButton
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentCyanDeep
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentMintDeep
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Inviting cosmic arcade title screen with floating 3D emblem, best-score showcase,
 * smart Resume / Play CTA, and offline sound/haptics toggles.
 */
@Composable
fun HomeScreen(
    uiState: GameUiState,
    onPlayNew: () -> Unit,
    onResumeSaved: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "home_idle")
    val floatY by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            // Floating 3D jewel-cube emblem
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .graphicsLayer {
                        translationY = floatY
                    }
                    .size(132.dp)
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(34.dp),
                        ambientColor = AccentCyan,
                        spotColor = AccentGold.copy(alpha = glowPulse * 0.7f)
                    )
                    .clip(RoundedCornerShape(34.dp))
                    .border(
                        width = 2.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(AccentGold, AccentCyan, Color(0xFFB063FF))
                        ),
                        shape = RoundedCornerShape(34.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_art_1797763118552),
                    contentDescription = stringResource(id = R.string.cd_logo_icon),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Dual-tone bold title
            Text(
                text = stringResource(id = R.string.title_block),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 48.sp,
                    letterSpacing = 4.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TextPrimary
            )
            Text(
                text = stringResource(id = R.string.title_master),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 40.sp,
                    letterSpacing = 5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = AccentGold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(id = R.string.subtitle_tagline),
                style = MaterialTheme.typography.titleMedium.copy(
                    letterSpacing = 1.5.sp
                ),
                color = AccentCyan.copy(alpha = 0.9f)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Best Score frosted showcase card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(GlassSurface)
                    .border(1.5.dp, GlassBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AccentGold.copy(alpha = 0.16f))
                        .border(1.dp, AccentGold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = stringResource(id = R.string.cd_trophy),
                        tint = AccentGold,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.label_best),
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentGold
                    )
                    Text(
                        text = uiState.bestScore.toString(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    if (uiState.totalLinesCleared > 0) {
                        Text(
                            text = stringResource(id = R.string.hint_stats_summary, uiState.totalLinesCleared),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Primary action(s)
            if (uiState.hasActiveSavedGame) {
                ArcadeButton(
                    text = stringResource(id = R.string.action_resume),
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onResumeSaved,
                    topColor = AccentMint,
                    bottomColor = Color(0xFF14B86F),
                    depthColor = AccentMintDeep,
                    contentColor = Color(0xFF062115),
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "resume_home_button"
                )
                Spacer(modifier = Modifier.height(12.dp))
                ArcadeButton(
                    text = stringResource(id = R.string.action_new_game),
                    icon = Icons.Rounded.Refresh,
                    onClick = onPlayNew,
                    topColor = AccentCyan,
                    bottomColor = Color(0xFF0091EA),
                    depthColor = AccentCyanDeep,
                    contentColor = Color(0xFF06162E),
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "new_game_button"
                )
            } else {
                ArcadeButton(
                    text = stringResource(id = R.string.action_play),
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onPlayNew,
                    topColor = AccentGold,
                    bottomColor = Color(0xFFFF9800),
                    depthColor = Color(0xFFB36300),
                    contentColor = Color(0xFF281400),
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "play_button"
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Quick toggle chips for Sound & Haptics
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeSettingChip(
                    label = stringResource(id = R.string.setting_sound),
                    enabled = uiState.soundEnabled,
                    onIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                    offIcon = Icons.AutoMirrored.Rounded.VolumeOff,
                    onClick = onToggleSound,
                    testTag = "home_sound_toggle"
                )
                HomeSettingChip(
                    label = stringResource(id = R.string.setting_haptics),
                    enabled = uiState.hapticsEnabled,
                    onIcon = Icons.Rounded.Vibration,
                    offIcon = Icons.Rounded.Vibration,
                    onClick = onToggleHaptics,
                    testTag = "home_haptics_toggle"
                )
            }
        }
    }
}

@Composable
private fun HomeSettingChip(
    label: String,
    enabled: Boolean,
    onIcon: androidx.compose.ui.graphics.vector.ImageVector,
    offIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(50.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .testTag(testTag)
            .clip(shape)
            .background(if (enabled) AccentCyan.copy(alpha = 0.16f) else GlassSurface)
            .border(
                width = 1.dp,
                color = if (enabled) AccentCyan.copy(alpha = 0.5f) else GlassBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Icon(
            imageVector = if (enabled) onIcon else offIcon,
            contentDescription = label,
            tint = if (enabled) AccentCyan else TextMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (enabled) TextPrimary else TextMuted
        )
    }
}
