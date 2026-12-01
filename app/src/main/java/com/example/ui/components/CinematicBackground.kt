package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrightBurgundy
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.DarkBurgundy
import com.example.ui.theme.DeepCinemaBg
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.WarmGoldMuted
import kotlin.math.PI
import kotlin.math.sin

private data class CinemaParticle(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val phase: Float,
    val isGold: Boolean,
    val alpha: Float
)

@Composable
fun rememberReduceMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        isReduceMotion(context)
    }
}

private fun isReduceMotion(context: Context): Boolean {
    return try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    } catch (_: Exception) {
        false
    }
}

@Composable
fun Cinematic3DBackground(
    modifier: Modifier = Modifier,
    parallaxOffsetPx: Float = 0f,
    showTheaterGlow: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val reduceMotion = rememberReduceMotionEnabled()

    val driftProgress: Float
    val particleProgress: Float
    if (reduceMotion) {
        driftProgress = 0.25f
        particleProgress = 0.1f
    } else {
        val transition = rememberInfiniteTransition(label = "cinema_3d_bg")
        val drift by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "spotlight_drift"
        )
        val particles by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "particle_cycle"
        )
        driftProgress = drift
        particleProgress = particles
    }

    val particles = remember {
        List(20) { idx ->
            CinemaParticle(
                xFraction = ((idx * 37 + 13) % 97) / 100f,
                yFraction = ((idx * 53 + 7) % 95) / 100f,
                radiusDp = 1.3f + (idx % 4) * 0.75f,
                speedFactor = 0.6f + (idx % 3) * 0.35f,
                phase = idx * 0.52f,
                isGold = idx % 3 != 0,
                alpha = 0.15f + (idx % 4) * 0.07f
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianBlack, DeepCinemaBg, ObsidianBlack)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val parallaxY = (parallaxOffsetPx * 0.18f).coerceIn(-180f, 180f)

            // 1. Top ambient Deep Burgundy -> Brighter Burgundy 3D spotlight
            val topSpotCenter = Offset(
                x = w * (0.22f + 0.56f * driftProgress),
                y = h * 0.10f - parallaxY * 0.5f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BrightBurgundy.copy(alpha = 0.24f),
                        CinemaRed.copy(alpha = 0.14f),
                        DarkBurgundy.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = topSpotCenter,
                    radius = size.maxDimension * 0.64f
                ),
                center = topSpotCenter,
                radius = size.maxDimension * 0.64f
            )

            // 2. Secondary Soft Pale Gold aura
            val goldSpotCenter = Offset(
                x = w * (0.82f - 0.52f * driftProgress),
                y = h * 0.28f - parallaxY * 0.3f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LuxuryGold.copy(alpha = 0.12f),
                        WarmGoldMuted.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = goldSpotCenter,
                    radius = size.maxDimension * 0.46f
                ),
                center = goldSpotCenter,
                radius = size.maxDimension * 0.46f
            )

            // 3. Lower-corner Deep Burgundy floor reflection
            val bottomSpotCenter = Offset(
                x = w * 0.20f,
                y = h * 0.90f + parallaxY * 0.25f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DeepCrimson.copy(alpha = 0.22f),
                        DarkBurgundy.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = bottomSpotCenter,
                    radius = size.maxDimension * 0.52f
                ),
                center = bottomSpotCenter,
                radius = size.maxDimension * 0.52f
            )

            // 4. Subtle 3D perspective depth lines
            val horizonY = h * 0.42f - parallaxY * 0.2f
            val centerPoint = Offset(w * 0.5f, horizonY)
            for (i in -3..3) {
                val endX = w * 0.5f + i * (w * 0.26f)
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            LuxuryGold.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        start = centerPoint,
                        end = Offset(endX, h)
                    ),
                    start = centerPoint,
                    end = Offset(endX, h),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // 5. Optional theater screen glow for Splash / Login
            if (showTheaterGlow) {
                val screenRectWidth = w * 0.74f
                val screenRectHeight = h * 0.19f
                val screenLeft = (w - screenRectWidth) / 2f
                val screenTop = h * 0.10f
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            LuxuryGold.copy(alpha = 0.16f),
                            BrightBurgundy.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, screenTop + screenRectHeight * 0.5f),
                        radius = screenRectWidth * 0.76f
                    ),
                    topLeft = Offset(screenLeft, screenTop),
                    size = Size(screenRectWidth, screenRectHeight)
                )
                val arcPath = Path().apply {
                    moveTo(w * 0.08f, h * 0.36f)
                    quadraticTo(w * 0.5f, h * 0.315f, w * 0.92f, h * 0.36f)
                }
                drawPath(
                    path = arcPath,
                    color = LuxuryGold.copy(alpha = 0.14f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            // 6. Floating 3D Pale Gold & Bright Burgundy dust particles
            val twoPi = (2.0 * PI).toFloat()
            particles.forEach { p ->
                val yTravel = ((p.yFraction - particleProgress * p.speedFactor) % 1f + 1f) % 1f
                val xSway = sin(particleProgress * twoPi + p.phase) * 0.025f
                val px = ((p.xFraction + xSway).coerceIn(0.02f, 0.98f)) * w
                val py = (yTravel * h + parallaxY * (0.2f * p.speedFactor)).let {
                    ((it % h) + h) % h
                }
                val glowColor = if (p.isGold) LuxuryGold else BrightBurgundy
                val r = p.radiusDp.dp.toPx()
                drawCircle(
                    color = glowColor.copy(alpha = p.alpha * 0.35f),
                    radius = r * 2.4f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = glowColor.copy(alpha = p.alpha),
                    radius = r,
                    center = Offset(px, py)
                )
            }
        }
        content()
    }
}
