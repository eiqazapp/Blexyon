package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun SemanticRadarCanvas(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "radar_sweep")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "sweep_angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "pulse"
    )

    val emerald = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val amber = MaterialTheme.colorScheme.tertiary
    val ringColor = MaterialTheme.colorScheme.outline

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = min(size.width, size.height) * 0.42f

        // Concentric radar rings
        listOf(0.32f, 0.58f, 0.82f, 1f).forEach { factor ->
            drawCircle(
                color = ringColor.copy(alpha = 0.55f),
                radius = radius * factor,
                center = center,
                style = Stroke(width = 2.5f)
            )
        }

        // Crosshairs
        drawLine(
            color = ringColor.copy(alpha = 0.4f),
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 1.5f
        )
        drawLine(
            color = ringColor.copy(alpha = 0.4f),
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 1.5f
        )

        // Rotating sweep sector
        rotate(degrees = angle, pivot = center) {
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to Color.Transparent,
                    0.75f to Color.Transparent,
                    0.96f to emerald.copy(alpha = 0.35f),
                    1.0f to cyan.copy(alpha = 0.7f),
                    center = center
                ),
                startAngle = 0f,
                sweepAngle = 72f,
                useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f)
            )
            drawLine(
                color = emerald,
                start = center,
                end = Offset(center.x + radius, center.y),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }

        // Opportunity signal blips
        val blips = listOf(
            Offset(center.x + radius * 0.52f, center.y - radius * 0.38f) to emerald,
            Offset(center.x - radius * 0.60f, center.y + radius * 0.28f) to cyan,
            Offset(center.x + radius * 0.20f, center.y + radius * 0.62f) to amber
        )
        blips.forEach { (pos, color) ->
            drawCircle(
                color = color.copy(alpha = 0.28f * pulse),
                radius = 22f * pulse,
                center = pos
            )
            drawCircle(
                color = color,
                radius = 8f,
                center = pos
            )
        }
        drawCircle(color = emerald, radius = 10f, center = center)
    }
}

@Composable
fun CrossLingualNetworkCanvas(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "lang_orbit")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "orbit_phase"
    )
    val glow by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "core_glow"
    )

    val emerald = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val amber = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val orbitRadius = min(size.width, size.height) * 0.36f

        drawCircle(
            color = outline.copy(alpha = 0.5f),
            radius = orbitRadius,
            center = center,
            style = Stroke(width = 2.5f)
        )

        // 7 orbiting language nodes converging to the center
        for (i in 0 until 7) {
            val theta = phase + (i * (2f * PI / 7f)).toFloat()
            val node = Offset(
                x = center.x + orbitRadius * cos(theta),
                y = center.y + orbitRadius * sin(theta)
            )
            val nodeColor = when (i % 3) {
                0 -> cyan
                1 -> emerald
                else -> amber
            }
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(nodeColor.copy(alpha = 0.7f), emerald.copy(alpha = 0.25f)),
                    start = node,
                    end = center
                ),
                start = node,
                end = center,
                strokeWidth = 3f
            )
            drawCircle(color = nodeColor.copy(alpha = 0.25f), radius = 18f, center = node)
            drawCircle(color = nodeColor, radius = 9f, center = node)
        }

        // Central synthesized briefing hub
        drawCircle(
            color = emerald.copy(alpha = 0.22f * glow),
            radius = orbitRadius * 0.48f,
            center = center
        )
        drawCircle(
            color = emerald,
            radius = orbitRadius * 0.28f,
            center = center,
            style = Stroke(width = 5f)
        )
        drawCircle(
            color = cyan,
            radius = orbitRadius * 0.14f,
            center = center
        )
    }
}

@Composable
fun ZeroNoiseShieldCanvas(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shield_flow")
    val wave by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "wave"
    )

    val emerald = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val amber = MaterialTheme.colorScheme.tertiary
    val noiseColor = MaterialTheme.colorScheme.onSurfaceVariant

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val shieldW = min(size.width, size.height) * 0.56f
        val shieldH = shieldW * 1.15f

        // Incoming deflected noise particles on the left
        for (i in 0 until 5) {
            val yOffset = (i - 2) * (shieldH * 0.18f)
            val startX = center.x - shieldW * 0.88f + (wave * 40f)
            val endX = center.x - shieldW * 0.42f
            drawLine(
                color = noiseColor.copy(alpha = 0.45f),
                start = Offset(startX, center.y + yOffset),
                end = Offset(endX, center.y + yOffset * 1.3f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }

        // Shield polygon
        val shieldPath = Path().apply {
            moveTo(center.x, center.y - shieldH * 0.5f)
            lineTo(center.x + shieldW * 0.45f, center.y - shieldH * 0.25f)
            lineTo(center.x + shieldW * 0.36f, center.y + shieldH * 0.22f)
            lineTo(center.x, center.y + shieldH * 0.5f)
            lineTo(center.x - shieldW * 0.36f, center.y + shieldH * 0.22f)
            lineTo(center.x - shieldW * 0.45f, center.y - shieldH * 0.25f)
            close()
        }
        drawPath(
            path = shieldPath,
            brush = Brush.verticalGradient(
                colors = listOf(emerald.copy(alpha = 0.24f), cyan.copy(alpha = 0.12f))
            )
        )
        drawPath(
            path = shieldPath,
            color = emerald,
            style = Stroke(width = 5f)
        )

        // Single pure Early Signal amber beam passing through
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(emerald, amber),
                startX = center.x,
                endX = center.x + shieldW * 0.82f
            ),
            start = Offset(center.x, center.y),
            end = Offset(center.x + shieldW * 0.78f, center.y),
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = amber.copy(alpha = 0.3f),
            radius = 20f + (wave * 8f),
            center = Offset(center.x + shieldW * 0.78f, center.y)
        )
        drawCircle(
            color = amber,
            radius = 10f,
            center = Offset(center.x + shieldW * 0.78f, center.y)
        )
    }
}
