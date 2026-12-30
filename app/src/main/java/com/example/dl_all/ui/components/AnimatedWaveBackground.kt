package com.example.dl_all.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dl_all.ui.theme.DlAllTheme
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight native Compose Canvas background with translucent Gemini/Antigravity-inspired waves.
 * Uses simple trigonometric paths so APK size stays tiny and GPU/battery impact stays minimal.
 */
@Composable
fun AnimatedWaveBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = DlAllTheme.colors
    val infiniteTransition = rememberInfiniteTransition(label = "waveBackdrop")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val drift by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbDrift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.bgElevated, colors.bgBase, colors.bgBase)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft glowing radial aurora orbs (Antigravity / Gemini vibe)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.wave1, Color.Transparent),
                    center = Offset(w * (0.2f + drift * 0.08f), h * 0.08f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * (0.2f + drift * 0.08f), h * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.wave2, Color.Transparent),
                    center = Offset(w * (0.85f - drift * 0.06f), h * 0.22f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * (0.85f - drift * 0.06f), h * 0.22f)
            )

            // Translucent flowing bottom wave
            val wavePath = Path().apply {
                val baseY = h * 0.86f
                val amp = h * 0.024f
                moveTo(0f, h)
                lineTo(0f, baseY)
                val step = w / 48f
                var x = 0f
                while (x <= w + step) {
                    val y = baseY + sin((x / w) * 2.2f * PI + phase).toFloat() * amp
                    lineTo(x, y)
                    x += step
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                path = wavePath,
                brush = Brush.verticalGradient(
                    colors = listOf(colors.wave3, Color.Transparent),
                    startY = h * 0.82f,
                    endY = h
                )
            )
        }
        content()
    }
}

/**
 * Translucent wave header container used at the top of Dashboard and Onboarding.
 */
@Composable
fun WaveHeaderContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val colors = DlAllTheme.colors
    val infiniteTransition = rememberInfiniteTransition(label = "headerWave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "headerPhase"
    )

    Surface(
        modifier = modifier.clip(shape),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, colors.glassBorder.copy(alpha = if (colors.isDark) 0.45f else 0.35f))
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    colors = listOf(
                        colors.headerGlowStart.copy(alpha = 0.92f),
                        colors.headerGlowEnd.copy(alpha = 0.88f)
                    ),
                    start = Offset.Zero,
                    end = Offset(900f, 700f)
                )
            )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val path1 = Path().apply {
                    moveTo(0f, h)
                    val baseY = h * 0.62f
                    val amp = h * 0.08f
                    var x = 0f
                    val step = w / 40f
                    while (x <= w + step) {
                        val y = baseY + sin((x / w) * 2.1 * PI + phase).toFloat() * amp
                        lineTo(x, y)
                        x += step
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(path1, color = colors.wave1)

                val path2 = Path().apply {
                    moveTo(0f, h)
                    val baseY = h * 0.74f
                    val amp = h * 0.06f
                    var x = 0f
                    val step = w / 40f
                    while (x <= w + step) {
                        val y = baseY + sin((x / w) * 2.5 * PI - phase * 1.15f).toFloat() * amp
                        lineTo(x, y)
                        x += step
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(path2, color = colors.wave3)
            }
            content()
        }
    }
}

/**
 * Frosted glass-like card component harmonized for both Dark & Light modes.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    strong: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = DlAllTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val bg = if (strong) colors.glassSurfaceStrong else colors.glassSurface
    val border = BorderStroke(1.dp, colors.glassBorder)

    if (onClick != null) {
        Surface(
            modifier = modifier,
            onClick = onClick,
            shape = shape,
            color = bg,
            border = border,
            tonalElevation = if (colors.isDark) 0.dp else 1.dp,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = bg,
            border = border,
            tonalElevation = if (colors.isDark) 0.dp else 1.dp,
            content = content
        )
    }
}
