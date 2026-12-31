package com.octelium.client.ui.connection

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.octelium.client.R
import com.octelium.client.ui.theme.OcteliumTheme
import octelium.api.client.daemon.v1.Daemonv1.ConnectionStatus
import kotlin.math.abs
import kotlin.math.round

internal class OrbRotation(private var state: ConnectionStatus.State? = null) {
    var angle by mutableFloatStateOf(0f)
        private set
    var speed by mutableFloatStateOf(0f)
        private set

    suspend fun update(target: ConnectionStatus.State?, isReduced: Boolean) {
        val previous = state
        state = target
        if (isReduced) {
            reset()
            return
        }

        when (target) {
            ConnectionStatus.State.CONNECTING, ConnectionStatus.State.RECONNECTING -> spin(reverse = false)
            ConnectionStatus.State.DISCONNECTING -> spin(reverse = true)
            else -> {
                if (abs(speed) < 280f) {
                    if (target == ConnectionStatus.State.CONNECTED && previous != null && previous != target) {
                        accelerate(duration = 180, peak = 520f)
                    } else if (target == ConnectionStatus.State.DISCONNECTED &&
                        (previous == ConnectionStatus.State.CONNECTED || previous == ConnectionStatus.State.DISCONNECTING)
                    ) {
                        accelerate(duration = 160, peak = -520f)
                    }
                }
                settle()
            }
        }
    }

    private fun reset() {
        angle = 0f
        speed = 0f
    }

    private suspend fun accelerate(duration: Int, peak: Float) {
        val start = angle
        val initial = speed
        animate(0f, 1f, animationSpec = tween(duration, easing = LinearEasing)) { t, _ ->
            speed = initial + (peak - initial) * t * t * (3 - 2 * t)
            angle = start + duration / 1000f * (initial * t + (peak - initial) * t * t * t * (1 - t / 2))
        }
    }

    private suspend fun spin(reverse: Boolean) {
        val peak = if (reverse) -830f else 875f
        accelerate(duration = if (reverse) 340 else 480, peak = peak)
        var lastFrame = withInfiniteAnimationFrameNanos { it }
        while (true) {
            val frame = withInfiniteAnimationFrameNanos { it }
            angle = (angle + (frame - lastFrame) / 1_000_000_000f * peak) % 360f
            lastFrame = frame
        }
    }

    private suspend fun settle() {
        if (speed == 0f && angle == 0f) {
            return
        }

        val start = angle
        val initial = speed
        val duration = if (speed < 0f) 580 else 680
        val end = round((start + initial * duration / 2000f) / 45f) * 45f
        animate(0f, 1f, animationSpec = tween(duration, easing = LinearEasing)) { t, _ ->
            val remaining = 1 - t
            speed = initial * remaining * remaining * (1 + 2 * t)
            angle = end - (end - start) * remaining * remaining * remaining * (1 + t)
        }
        reset()
    }
}

@Composable
fun ConnectOrb(
    state: ConnectionStatus.State?,
    onClick: () -> Unit,
    contentDescription: String,
    stateDescription: String,
    enabled: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = OcteliumTheme.colors
    val isReduced = OcteliumTheme.isReducedMotion
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val isFocused by interaction.collectIsFocusedAsState()
    val visible = animateFloatAsState(
        targetValue = if (state == null) 0f else 1f,
        animationSpec = tween(if (isReduced) 0 else 460),
        label = "rim",
    )
    val connected = animateFloatAsState(
        targetValue = if (state == ConnectionStatus.State.CONNECTED) 1f else 0f,
        animationSpec = tween(if (isReduced) 0 else 400),
        label = "connected",
    )
    val pulse = animateFloatAsState(
        targetValue = if (state == ConnectionStatus.State.CONNECTED) 1f else 0f,
        animationSpec = tween(if (isReduced || state != ConnectionStatus.State.CONNECTED) 0 else 950),
        label = "pulse",
    )
    val scale = animateFloatAsState(
        targetValue = if (isPressed && !isReduced) 0.96f else 1f,
        animationSpec = tween(130),
        label = "press",
    )
    val rotation = remember { OrbRotation(state) }

    LaunchedEffect(state, isReduced) {
        rotation.update(state, isReduced)
    }

    val isDark = colors.isDark
    val glow = if (isDark) Color(0xFF16DC90) else Color(0xFF0DBC80)
    val aura = if (isDark) Color(0xFF19191C) else Color.White
    val control = if (state != null) {
        Modifier
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                this.contentDescription = contentDescription
                this.stateDescription = stateDescription
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier.drawBehind {
            val radius = minOf(size.toPx() * 0.8f, center.y + 3.dp.toPx())
            drawCircle(Brush.radialGradient(listOf(aura, Color.Transparent), radius = radius), radius)
            if (connected.value > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(0.55f to glow, 1f to Color.Transparent, radius = radius),
                    radius = radius,
                    alpha = connected.value * 0.11f,
                )
            }
            if (pulse.value > 0f && pulse.value < 1f) {
                drawCircle(
                    color = glow.copy(alpha = 0.32f * connected.value * (1f - pulse.value)),
                    radius = size.toPx() * (0.48f + 0.16f * pulse.value),
                    style = Stroke(1.2.dp.toPx()),
                )
            }
            if (isFocused) {
                drawCircle(colors.focus, size.toPx() / 2 + 5.dp.toPx(), style = Stroke(2.dp.toPx()))
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    alpha = visible.value
                    scaleX = (0.86f + 0.14f * visible.value) * scale.value
                    scaleY = scaleX
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }
                .dropShadow(
                    CircleShape,
                    Shadow(28.dp, if (isDark) Color(0xBB000000) else Color(0x40254066), (-12).dp, DpOffset(0.dp, 24.dp)),
                )
                .dropShadow(
                    CircleShape,
                    Shadow(9.dp, if (isDark) Color(0x99000000) else Color(0x3016325B), (-4).dp, DpOffset(0.dp, 6.dp)),
                )
                .drawBehind {
                    val r = this.size.minDimension / 2
                    val unit = r / 111
                    val start = center - Offset(0.45f * r, r)
                    val end = center + Offset(0.45f * r, r)
                    fun gradient(light: List<Color>, dark: List<Color>) =
                        Brush.linearGradient(if (isDark) dark else light, start, end)

                    drawCircle(
                        brush = gradient(
                            listOf(Color.White, Color(0xFFF6F9FD), Color(0xFFDCE4EF)),
                            listOf(Color(0xFF38393E), Color(0xFF202024), Color(0xFF101013)),
                        ),
                    )
                    drawCircle(
                        brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.2f), Color.Transparent, Color.Black.copy(alpha = 0.1f))),
                        radius = r - unit / 2,
                        style = Stroke(unit),
                    )
                    drawCircle(
                        brush = gradient(
                            listOf(Color(0xFFB9C5D3), Color(0xFFD5DEE9), Color(0xFFF8FBFF)),
                            listOf(Color(0xFF09090B), Color(0xFF17171A), Color(0xFF292A30)),
                        ),
                        radius = 104 * unit,
                    )
                    drawCircle(
                        brush = gradient(
                            listOf(Color.White, Color(0xFFF9FBFE), Color(0xFFEDF2F8)),
                            listOf(Color(0xFF2C2D32), Color(0xFF1D1D21), Color(0xFF131315)),
                        ),
                        radius = 101 * unit,
                    )
                    if (connected.value > 0f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.82f to Color.Transparent,
                                0.92f to glow,
                                1f to Color.Transparent,
                                radius = r,
                            ),
                            alpha = connected.value * if (isDark) 0.24f else 0.13f,
                        )
                        drawCircle(
                            brush = gradient(
                                listOf(Color(0xFF4BE5AF), Color(0xFF09C884), Color(0xFF00AA71)),
                                listOf(Color(0xFF9BFFDA), Color(0xFF45EBAF), Color(0xFF0BD28D)),
                            ),
                            radius = 102.25f * unit,
                            style = Stroke(3.5f * unit),
                            alpha = connected.value,
                        )
                    }
                },
        )

        OcteliumMark(size, rotation, isDark)
        Box(modifier = Modifier.size(size).then(control))
    }
}

@Composable
private fun OcteliumMark(size: Dp, rotation: OrbRotation, isDark: Boolean) {
    val context = LocalContext.current
    val pixels = with(LocalDensity.current) { (size * (140f / 222f)).roundToPx() }
    val mark = remember(context, pixels) {
        requireNotNull(context.getDrawable(R.drawable.logo_mark)).toBitmap(pixels, pixels).asImageBitmap()
    }
    val tint = ColorFilter.tint(if (isDark) Color.White else Color.Black)

    Canvas(modifier = Modifier.size(size).testTag("Octelium mark").graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val offset = IntOffset((center.x - pixels / 2f).toInt(), (center.y - pixels / 2f).toInt())
        val exposure = rotation.speed * 0.022f
        val samples = (abs(exposure).toInt() + 1).coerceAtMost(15)
        repeat(samples) { i ->
            rotate(rotation.angle + exposure * ((i + 0.5f) / samples - 0.5f)) {
                drawImage(
                    image = mark,
                    dstOffset = offset,
                    dstSize = IntSize(pixels, pixels),
                    alpha = 1f / samples,
                    colorFilter = tint,
                    blendMode = BlendMode.Plus,
                )
            }
        }
    }
}
