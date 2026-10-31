package com.octelium.client.ui.connection

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.octelium.client.R
import com.octelium.client.ui.theme.EmphasizedEasing
import com.octelium.client.ui.theme.OcteliumTheme
import com.octelium.client.ui.theme.PendingColor
import com.octelium.client.ui.theme.SuccessColor
import com.octelium.client.ui.theme.SuccessColorDeep
import com.octelium.client.ui.theme.SuccessColorLight

enum class OrbState {
    IDLE,
    BUSY,
    CONNECTED,
}

private const val CORE_RATIO = 0.27f

@Composable
fun ConnectOrb(
    state: OrbState,
    onClick: () -> Unit,
    contentDescription: String,
    stateDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    enabled: Boolean = true,
) {
    val colors = OcteliumTheme.colors
    val isReduced = OcteliumTheme.isReducedMotion

    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val isFocused by interaction.collectIsFocusedAsState()

    val connected = animateFloatAsState(
        targetValue = if (state == OrbState.CONNECTED) 1f else 0f,
        animationSpec = tween(700, easing = EmphasizedEasing),
        label = "connected",
    )
    val busy = animateFloatAsState(
        targetValue = if (state == OrbState.BUSY) 1f else 0f,
        animationSpec = tween(350),
        label = "busy",
    )
    val scale = animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
        label = "scale",
    )
    val iconColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.faint
            state == OrbState.CONNECTED -> Color.White
            state == OrbState.BUSY -> PendingColor
            else -> colors.strong
        },
        animationSpec = tween(450),
        label = "icon",
    )

    val ripple: State<Float>? = if (state == OrbState.CONNECTED && !isReduced) {
        rememberInfiniteTransition(label = "ripple").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
            label = "ripple",
        )
    } else {
        null
    }

    val spin: State<Float>? = if (state == OrbState.BUSY && !isReduced) {
        rememberInfiniteTransition(label = "spin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
            label = "spin",
        )
    } else {
        null
    }

    val track = colors.line
    val focus = colors.focus
    val surface = colors.surface
    val border = colors.lineStrong
    val isDark = colors.isDark
    val coreSize = size * CORE_RATIO * 2

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                val center = Offset(this.size.width / 2, this.size.height / 2)
                val outer = this.size.minDimension / 2
                val core = outer * 2 * CORE_RATIO * scale.value
                val c = connected.value
                val b = busy.value
                val ringStroke = 1.5.dp.toPx()

                if (c > 0f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(SuccessColor.copy(alpha = (if (isDark) 0.28f else 0.22f) * c), Color.Transparent),
                            center = center,
                            radius = outer,
                        ),
                        radius = outer,
                        center = center,
                    )
                }

                val inner = core + 14.dp.toPx()
                val middle = core + (outer - core) * 0.6f

                drawCircle(
                    color = lerp(track, SuccessColor.copy(alpha = 0.45f), c),
                    radius = inner,
                    center = center,
                    style = Stroke(ringStroke),
                )
                drawCircle(
                    color = lerp(track.copy(alpha = 0.55f), SuccessColor.copy(alpha = 0.22f), c),
                    radius = middle,
                    center = center,
                    style = Stroke(ringStroke),
                )

                ripple?.let { r ->
                    for (offset in listOf(0f, 0.5f)) {
                        val p = (r.value + offset) % 1f
                        drawCircle(
                            color = SuccessColor.copy(alpha = 0.4f * (1f - p) * c),
                            radius = inner + (outer - inner) * p,
                            center = center,
                            style = Stroke(2.dp.toPx() * (1f - p * 0.5f)),
                        )
                    }
                }

                if (b > 0f) {
                    val arc = inner * 2
                    drawArc(
                        color = PendingColor.copy(alpha = b),
                        startAngle = (spin?.value ?: 0f) - 90f,
                        sweepAngle = if (spin != null) 96f else 360f,
                        useCenter = false,
                        topLeft = Offset(center.x - inner, center.y - inner),
                        size = Size(arc, arc),
                        style = Stroke(3.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                if (!isDark && c < 1f) {
                    drawCircle(
                        color = Color(0xFF0F172A).copy(alpha = 0.07f * (1f - c)),
                        radius = core + 3.dp.toPx(),
                        center = center + Offset(0f, 2.dp.toPx()),
                    )
                }

                drawCircle(color = surface, radius = core, center = center)

                if (c > 0f) {
                    drawCircle(
                        brush = Brush.verticalGradient(
                            colors = listOf(SuccessColorLight, SuccessColorDeep),
                            startY = center.y - core,
                            endY = center.y + core,
                        ),
                        alpha = c,
                        radius = core,
                        center = center,
                    )
                }

                drawCircle(
                    color = border.copy(alpha = 1f - c),
                    radius = core,
                    center = center,
                    style = Stroke(1.dp.toPx()),
                )

                if (isFocused) {
                    drawCircle(
                        color = focus,
                        radius = core + 5.dp.toPx(),
                        center = center,
                        style = Stroke(2.5.dp.toPx()),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(coreSize)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .clip(CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics {
                    this.contentDescription = contentDescription
                    this.stateDescription = stateDescription
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_power),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(coreSize * 0.36f),
            )
        }
    }
}
