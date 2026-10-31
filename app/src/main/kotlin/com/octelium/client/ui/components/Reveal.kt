package com.octelium.client.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.octelium.client.ui.theme.EmphasizedEasing
import com.octelium.client.ui.theme.OcteliumTheme

private const val REVEAL_STAGGER_MS = 70

@Composable
fun Reveal(
    modifier: Modifier = Modifier,
    index: Int = 0,
    content: @Composable () -> Unit,
) {
    val isReduced = OcteliumTheme.isReducedMotion
    val state = remember { MutableTransitionState(isReduced).apply { targetState = true } }

    val delay = index * REVEAL_STAGGER_MS

    AnimatedVisibility(
        visibleState = state,
        modifier = modifier,
        enter = fadeIn(tween(360, delayMillis = delay, easing = EmphasizedEasing)) +
            slideInVertically(tween(480, delayMillis = delay, easing = EmphasizedEasing)) { it / 6 },
    ) {
        content()
    }
}
