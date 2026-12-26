package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.services.CoreVoiceState
import com.example.ui.theme.JarvisThemeExtras
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HolographicCore(
    voiceState: CoreVoiceState,
    rmsLevel: Float,
    modifier: Modifier = Modifier,
    coreSize: Dp = 216.dp,
    onClick: () -> Unit
) {
    val extended = JarvisThemeExtras.colors
    val primaryColor = when (voiceState) {
        CoreVoiceState.IDLE -> extended.cyanGlow
        CoreVoiceState.LISTENING -> extended.success
        CoreVoiceState.THINKING -> extended.warning
        CoreVoiceState.SPEAKING -> extended.cyanGlow
        CoreVoiceState.ERROR -> MaterialTheme.colorScheme.error
    }
    val secondaryColor = when (voiceState) {
        CoreVoiceState.THINKING -> extended.cyanGlow
        else -> extended.azureAccent
    }

    val infiniteTransition = rememberInfiniteTransition(label = "core_anim")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voiceState) {
                    CoreVoiceState.THINKING -> 4200
                    CoreVoiceState.LISTENING -> 6800
                    CoreVoiceState.SPEAKING -> 5500
                    else -> 14000
                },
                easing = LinearEasing
            )
        ),
        label = "outer_angle"
    )
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voiceState) {
                    CoreVoiceState.THINKING -> 2800
                    else -> 9500
                },
                easing = LinearEasing
            )
        ),
        label = "inner_angle"
    )
    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voiceState) {
                    CoreVoiceState.LISTENING, CoreVoiceState.SPEAKING -> 700
                    CoreVoiceState.THINKING -> 900
                    else -> 2400
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )
    val smoothRms by animateFloatAsState(
        targetValue = rmsLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 400f, dampingRatio = 0.7f),
        label = "smooth_rms"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val stateLabel = when (voiceState) {
        CoreVoiceState.IDLE -> "JARVIS core ready. Tap to speak"
        CoreVoiceState.LISTENING -> "JARVIS listening. Tap to stop"
        CoreVoiceState.THINKING -> "JARVIS processing request"
        CoreVoiceState.SPEAKING -> "JARVIS speaking. Tap to interrupt"
        CoreVoiceState.ERROR -> "JARVIS voice error. Tap to retry"
    }

    Box(
        modifier = modifier
            .size(coreSize)
            .clip(CircleShape)
            .testTag("jarvis_core_button")
            .semantics { contentDescription = stateLabel }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = primaryColor, bounded = true),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f
            val glowRadius = maxR * (0.86f + smoothRms * 0.14f) * breathe

            // Radial atmospheric glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.28f + smoothRms * 0.22f),
                        secondaryColor.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = glowRadius
                ),
                radius = maxR,
                center = center
            )

            // Outer dashed compass ticks
            val tickRadius = maxR * 0.90f
            for (i in 0 until 48) {
                val deg = i * 7.5f + outerAngle * 0.35f
                val rad = Math.toRadians(deg.toDouble())
                val innerFactor = if (i % 4 == 0) 0.88f else 0.94f
                val start = Offset(
                    center.x + (tickRadius * innerFactor * cos(rad)).toFloat(),
                    center.y + (tickRadius * innerFactor * sin(rad)).toFloat()
                )
                val end = Offset(
                    center.x + (tickRadius * cos(rad)).toFloat(),
                    center.y + (tickRadius * sin(rad)).toFloat()
                )
                drawLine(
                    color = primaryColor.copy(alpha = if (i % 4 == 0) 0.65f else 0.22f),
                    start = start,
                    end = end,
                    strokeWidth = if (i % 4 == 0) 2.2f else 1.2f,
                    cap = StrokeCap.Round
                )
            }

            // Outer segmented orbital arcs
            val outerArcR = maxR * 0.77f
            rotate(degrees = outerAngle, pivot = center) {
                val arcSize = Size(outerArcR * 2f, outerArcR * 2f)
                val topLeft = Offset(center.x - outerArcR, center.y - outerArcR)
                listOf(0f to 68f, 95f to 52f, 185f to 80f, 290f to 48f).forEach { (start, sweep) ->
                    drawArc(
                        color = primaryColor.copy(alpha = 0.85f),
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                }
            }

            // Secondary counter-rotating ring
            val midArcR = maxR * 0.62f
            rotate(degrees = innerAngle, pivot = center) {
                val arcSize = Size(midArcR * 2f, midArcR * 2f)
                val topLeft = Offset(center.x - midArcR, center.y - midArcR)
                listOf(20f to 105f, 155f to 75f, 260f to 75f).forEach { (start, sweep) ->
                    drawArc(
                        color = secondaryColor.copy(alpha = 0.8f),
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 8f, cap = StrokeCap.Butt)
                    )
                }
            }

            // Inner glowing ring
            val innerRingR = maxR * (0.44f + smoothRms * 0.05f)
            drawCircle(
                color = primaryColor.copy(alpha = 0.92f),
                radius = innerRingR,
                center = center,
                style = Stroke(width = 3.5f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.55f),
                        secondaryColor.copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = innerRingR
                ),
                radius = innerRingR,
                center = center
            )

            // Center diamond reactor prism
            val prism = maxR * 0.24f * (0.94f + breathe * 0.06f + smoothRms * 0.16f)
            val diamond = Path().apply {
                moveTo(center.x, center.y - prism * 1.15f)
                lineTo(center.x + prism * 0.85f, center.y)
                lineTo(center.x, center.y + prism * 1.15f)
                lineTo(center.x - prism * 0.85f, center.y)
                close()
            }
            drawPath(
                path = diamond,
                color = Color.White.copy(alpha = 0.85f),
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = maxR * 0.085f * (0.95f + smoothRms * 0.35f),
                center = center
            )
        }
    }
}

@Composable
fun VoiceWaveformBars(
    voiceState: CoreVoiceState,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val extended = JarvisThemeExtras.colors
    val color = when (voiceState) {
        CoreVoiceState.LISTENING -> extended.success
        CoreVoiceState.THINKING -> extended.warning
        CoreVoiceState.SPEAKING -> extended.cyanGlow
        CoreVoiceState.ERROR -> MaterialTheme.colorScheme.error
        CoreVoiceState.IDLE -> extended.cyanGlow.copy(alpha = 0.35f)
    }
    val infiniteTransition = rememberInfiniteTransition(label = "wave_anim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing)
        ),
        label = "wave_phase"
    )

    val barCount = 19
    Row(
        modifier = modifier.height(34.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(
            modifier = Modifier
                .width(196.dp)
                .height(32.dp)
        ) {
            val spacing = size.width / barCount
            val barWidth = spacing * 0.48f
            val centerIndex = barCount / 2f
            for (i in 0 until barCount) {
                val distNorm = 1f - abs(i - centerIndex) / centerIndex
                val wave = when (voiceState) {
                    CoreVoiceState.LISTENING ->
                        (0.28f + rmsLevel * 0.72f) * (0.45f + 0.55f * abs(sin(phase + i * 0.65f)))
                    CoreVoiceState.SPEAKING ->
                        0.32f + 0.62f * abs(sin(phase * 1.4f + i * 0.55f))
                    CoreVoiceState.THINKING ->
                        0.22f + 0.42f * abs(sin(phase + i * 0.45f))
                    else -> 0.14f
                }
                val h = (size.height * wave * (0.42f + distNorm * 0.58f)).coerceIn(4f, size.height)
                val x = i * spacing + (spacing - barWidth) / 2f
                val y = (size.height - h) / 2f
                drawRoundRect(
                    color = color.copy(alpha = 0.45f + distNorm * 0.55f),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
    }
}
