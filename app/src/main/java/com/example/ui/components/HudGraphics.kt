package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AssistantStatus
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudBorderSubtle
import com.example.ui.theme.HudCrimson
import com.example.ui.theme.HudCyan
import com.example.ui.theme.HudDeepNavy
import com.example.ui.theme.HudMint
import com.example.ui.theme.HudObsidian
import com.example.ui.theme.HudPanelSurface
import java.io.File

/**
 * Full-bleed dark futuristic HUD background with radial atmospheric glow and subtle telemetry grid.
 */
@Composable
fun HudBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HudObsidian)
            .drawBehind {
                // Radial top-center atmospheric glow
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            HudCyan.copy(alpha = 0.13f),
                            HudDeepNavy.copy(alpha = 0.55f),
                            HudObsidian
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.12f),
                        radius = size.maxDimension * 0.72f
                    )
                )

                // Subtle telemetry grid
                val gridStep = 36.dp.toPx()
                val lineColor = HudCyan.copy(alpha = 0.045f)
                var x = 0f
                while (x <= size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += gridStep
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += gridStep
                }
            }
    ) {
        content()
    }
}

/**
 * Futuristic semi-transparent HUD container card with crisp border and subtle corner accent ticks.
 */
@Composable
fun HudPanelCard(
    modifier: Modifier = Modifier,
    accentColor: Color = HudCyan,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.drawBehind {
            val tick = 10.dp.toPx()
            val stroke = 2.dp.toPx()
            val glow = accentColor.copy(alpha = 0.65f)
            // Top-left bracket
            drawLine(glow, Offset(0f, tick), Offset(0f, 0f), stroke)
            drawLine(glow, Offset(0f, 0f), Offset(tick, 0f), stroke)
            // Bottom-right bracket
            drawLine(glow, Offset(size.width - tick, size.height), Offset(size.width, size.height), stroke)
            drawLine(glow, Offset(size.width, size.height - tick), Offset(size.width, size.height), stroke)
        },
        shape = RoundedCornerShape(16.dp),
        color = HudPanelSurface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, HudBorderSubtle.copy(alpha = 0.9f)),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun statusAccentColor(status: AssistantStatus): Color = when (status) {
    AssistantStatus.IDLE -> HudCyan
    AssistantStatus.LISTENING -> HudCrimson
    AssistantStatus.THINKING -> HudAmber
    AssistantStatus.SPEAKING -> HudMint
}

/**
 * Animated HUD Telemetry Status Pill showing IDLE / LISTENING / THINKING / SPEAKING.
 */
@Composable
fun StatusTelemetryPill(
    status: AssistantStatus,
    modifier: Modifier = Modifier
) {
    val accent by animateColorAsState(
        targetValue = statusAccentColor(status),
        animationSpec = tween(260),
        label = "status_pill_color"
    )
    val infinite = rememberInfiniteTransition(label = "status_dot_pulse")
    val dotAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (status == AssistantStatus.IDLE) 1400 else 550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "status_dot_alpha"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = dotAlpha))
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}

/**
 * Reactive futuristic voice orb visualizing IDLE, LISTENING (with RMS energy), THINKING, and SPEAKING.
 */
@Composable
fun AssistantStatusOrb(
    status: AssistantStatus,
    rmsLevel: Float,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val accent by animateColorAsState(
        targetValue = statusAccentColor(status),
        animationSpec = tween(250),
        label = "orb_accent"
    )
    val smoothRms by animateFloatAsState(
        targetValue = rmsLevel.coerceIn(0f, 1f),
        animationSpec = tween(90),
        label = "orb_rms"
    )
    val infinite = rememberInfiniteTransition(label = "orb_anim")
    val sweepAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.THINKING -> 1200
                    AssistantStatus.LISTENING -> 2000
                    AssistantStatus.SPEAKING -> 1800
                    AssistantStatus.IDLE -> 5000
                },
                easing = LinearEasing
            )
        ),
        label = "orb_rotation"
    )
    val breathe by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (status == AssistantStatus.IDLE) 2000 else 650,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breathe"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = this.size.minDimension * 0.36f
            val dynamicRadius = baseRadius * (breathe + smoothRms * 0.28f)

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.32f), Color.Transparent),
                    center = center,
                    radius = this.size.minDimension * 0.5f
                ),
                radius = this.size.minDimension * 0.5f,
                center = center
            )

            // Rotating segmented HUD arc
            drawArc(
                color = accent.copy(alpha = 0.85f),
                startAngle = sweepAngle,
                sweepAngle = 125f,
                useCenter = false,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = accent.copy(alpha = 0.35f),
                startAngle = sweepAngle + 180f,
                sweepAngle = 95f,
                useCenter = false,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Reactive inner energy ring
            drawCircle(
                color = accent.copy(alpha = 0.22f),
                radius = dynamicRadius.coerceAtMost(this.size.minDimension * 0.46f),
                center = center
            )
            drawCircle(
                color = accent,
                radius = baseRadius * 0.78f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        val icon = when (status) {
            AssistantStatus.IDLE -> Icons.Rounded.GraphicEq
            AssistantStatus.LISTENING -> Icons.Rounded.Mic
            AssistantStatus.THINKING -> Icons.Rounded.Psychology
            AssistantStatus.SPEAKING -> Icons.Rounded.RecordVoiceOver
        }
        Icon(
            imageVector = icon,
            contentDescription = status.label,
            tint = accent,
            modifier = Modifier.size(size * 0.38f)
        )
    }
}

/**
 * Renders the user's custom gallery photo, falling back cleanly to an optional res/drawable
 * resource if present, or finally to a crisp futuristic default HUD emblem.
 */
@Composable
fun OperatorAvatar(
    customPhotoLocalPath: String?,
    customPhotoUri: String?,
    fallbackDrawableId: Int?,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    accentColor: Color = HudCyan,
    onClick: (() -> Unit)? = null
) {
    val photoModel: Any? = when {
        !customPhotoLocalPath.isNullOrBlank() && File(customPhotoLocalPath).exists() ->
            File(customPhotoLocalPath)
        !customPhotoUri.isNullOrBlank() -> customPhotoUri
        else -> null
    }

    val avatarModifier = modifier
        .size(size)
        .clip(CircleShape)
        .background(HudDeepNavy)
        .border(1.8.dp, accentColor.copy(alpha = 0.85f), CircleShape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Box(
        modifier = avatarModifier,
        contentAlignment = Alignment.Center
    ) {
        when {
            photoModel != null -> {
                AsyncImage(
                    model = photoModel,
                    contentDescription = stringResource(R.string.cd_user_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            fallbackDrawableId != null && fallbackDrawableId != 0 -> {
                Image(
                    painter = painterResource(id = fallbackDrawableId),
                    contentDescription = stringResource(R.string.cd_user_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = stringResource(R.string.cd_user_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                )
            }
        }
    }
}
