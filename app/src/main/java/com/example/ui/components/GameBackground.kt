package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.theme.CosmicIndigo
import com.example.ui.theme.CosmicVoid
import kotlin.math.sin
import kotlin.random.Random

private data class StarMote(
    val xFraction: Float,
    val yFraction: Float,
    val radiusFraction: Float,
    val speedFactor: Float,
    val phase: Float,
    val color: Color
)

/**
 * Full-bleed atmospheric gradient backdrop layered over the generated cosmic bokeh drawable
 * with subtle slowly drifting ambient light motes.
 */
@Composable
fun GameBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val motes = remember {
        val rng = Random(42)
        val palette = listOf(
            Color(0xFF7BE8FF),
            Color(0xFFFFD670),
            Color(0xFFD5A6FF),
            Color(0xFF8CFFB8)
        )
        List(18) { i ->
            StarMote(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radiusFraction = 0.004f + rng.nextFloat() * 0.006f,
                speedFactor = 0.5f + rng.nextFloat() * 1.1f,
                phase = rng.nextFloat() * 6.28f,
                color = palette[i % palette.size]
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "bg_ambient")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CosmicIndigo, CosmicVoid)
                )
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_game_bg_1797763118689),
            contentDescription = stringResource(id = R.string.cd_background_art),
            contentScale = ContentScale.Crop,
            alpha = 0.72f,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle radial focus vignette so the center board shines clearly
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x3029357A),
                        Color(0x660F122C),
                        Color(0xCC0A0C20)
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                    radius = size.maxDimension * 0.78f
                )
            )

            val baseRadius = size.minDimension
            motes.forEach { mote ->
                val twinkle = 0.22f + 0.35f * ((sin(drift * mote.speedFactor + mote.phase) + 1f) * 0.5f)
                val dy = sin(drift + mote.phase) * 14f
                drawCircle(
                    color = mote.color.copy(alpha = twinkle),
                    radius = (baseRadius * mote.radiusFraction).coerceAtLeast(1.8f),
                    center = Offset(
                        x = size.width * mote.xFraction,
                        y = (size.height * mote.yFraction + dy).coerceIn(0f, size.height)
                    )
                )
            }
        }

        content()
    }
}
