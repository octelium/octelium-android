package com.octelium.client.ui.theme

import android.content.Context
import android.content.res.Configuration
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val EmphasizedEasing: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

val LocalIsReducedMotion = staticCompositionLocalOf { false }

fun isReducedMotion(context: Context): Boolean = try {
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
} catch (err: SecurityException) {
    false
}

fun isTV(configuration: Configuration): Boolean =
    configuration.uiMode and Configuration.UI_MODE_TYPE_MASK == Configuration.UI_MODE_TYPE_TELEVISION

@Immutable
data class WindowLayout(
    val width: Dp = 0.dp,
    val height: Dp = 0.dp,
    val isTV: Boolean = false,
) {
    val isWide: Boolean
        get() = width >= 600.dp || isTV

    val isExpanded: Boolean
        get() = width >= 840.dp

    val isShort: Boolean
        get() = height > 0.dp && height < 600.dp
}

val LocalWindowLayout = staticCompositionLocalOf { WindowLayout() }
