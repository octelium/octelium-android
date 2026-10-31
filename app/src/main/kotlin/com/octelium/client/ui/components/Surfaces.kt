package com.octelium.client.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.octelium.client.R
import com.octelium.client.core.domain.ConnectivityTone
import com.octelium.client.core.domain.LabelTone
import com.octelium.client.ui.theme.AlertTone
import com.octelium.client.ui.theme.OcteliumTheme
import com.octelium.client.ui.theme.SuccessColor
import com.octelium.client.ui.theme.ToneColors
import com.octelium.client.ui.theme.getConnectivityToneColor
import com.octelium.client.ui.theme.getLabelToneColors
import kotlinx.coroutines.delay

val CardShape = RoundedCornerShape(16.dp)

val TileShape = RoundedCornerShape(10.dp)

fun Modifier.card(isDark: Boolean, background: Color, border: Color): Modifier = this
    .shadow(
        elevation = if (isDark) 0.dp else 2.dp,
        shape = CardShape,
        clip = false,
        ambientColor = Color(0x0F0F172A),
        spotColor = Color(0x140F172A),
    )
    .clip(CardShape)
    .background(background)
    .border(1.dp, border, CardShape)

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    description: String? = null,
    @DrawableRes icon: Int? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OcteliumTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .card(colors.isDark, colors.surface, colors.line),
    ) {
        if (title != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (icon != null) {
                    IconTile(icon = icon, size = 30.dp, iconSize = 15.dp, shape = RoundedCornerShape(8.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = colors.strong,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (description != null) {
                        Text(
                            text = description,
                            color = colors.muted,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        )
                    }
                }

                if (actions != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions,
                    )
                }
            }

            HorizontalDivider(color = colors.lineSubtle)
        }

        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        color = OcteliumTheme.colors.strong,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        letterSpacing = (-0.01).em,
    )
}

@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    addon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = OcteliumTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = title,
                    color = colors.strong,
                    style = MaterialTheme.typography.headlineSmall,
                )
                addon?.invoke()
            }

            if (description != null) {
                Text(
                    text = description,
                    modifier = Modifier.padding(top = 4.dp),
                    color = colors.muted,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }
        }

        if (actions != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}

@Composable
fun CountBadge(count: String, modifier: Modifier = Modifier) {
    val colors = OcteliumTheme.colors

    Text(
        text = count,
        modifier = modifier
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.line, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        color = colors.muted,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )
}

@Composable
fun InfoItem(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = OcteliumTheme.colors

    Column(modifier = modifier) {
        Text(
            text = title.uppercase(),
            color = colors.faint,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.06.em,
        )
        Box(modifier = Modifier.padding(top = 3.dp)) {
            content()
        }
    }
}

@Composable
fun InfoText(text: String, modifier: Modifier = Modifier, color: Color? = null) {
    Text(
        text = text,
        modifier = modifier,
        color = color ?: OcteliumTheme.colors.body,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
    )
}

@Composable
fun Mono(text: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    Text(
        text = text,
        modifier = modifier,
        color = OcteliumTheme.colors.body,
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun Label(
    text: String,
    modifier: Modifier = Modifier,
    tone: LabelTone = LabelTone.NEUTRAL,
    toneColors: ToneColors? = null,
    @DrawableRes icon: Int? = null,
    prefix: String? = null,
    isMono: Boolean = false,
    hasDot: Boolean = false,
) {
    val colors = OcteliumTheme.colors
    val tc = toneColors ?: getLabelToneColors(tone, colors.isDark)

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(tc.background)
            .border(1.dp, tc.border, CircleShape)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (hasDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(tc.content),
            )
        }

        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = tc.content,
                modifier = Modifier.size(12.dp),
            )
        }

        if (prefix != null) {
            Text(text = prefix, color = colors.faint, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
        }

        Text(
            text = text,
            color = tc.content,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontFamily = if (isMono) FontFamily.Monospace else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MetaLabel(
    text: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    @DrawableRes icon: Int? = null,
    iconTint: Color? = null,
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = OcteliumTheme.colors
    val shape = RoundedCornerShape(7.dp)
    val interaction = remember { MutableInteractionSource() }
    val focusRing = rememberFocusRing(shape)

    Row(
        modifier = modifier
            .heightIn(min = 24.dp)
            .clip(shape)
            .background(colors.surface2)
            .border(1.dp, colors.line, shape)
            .then(
                if (onClick != null) {
                    Modifier.indication(interaction, focusRing).clickable(
                        interactionSource = interaction,
                        indication = ripple(),
                        onClickLabel = onClickLabel,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = iconTint ?: colors.muted,
                modifier = Modifier.size(12.dp),
            )
        }

        if (label != null) {
            Text(text = label, color = colors.muted, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(12.dp)
                    .background(colors.line),
            )
        }

        Text(
            text = text,
            color = colors.body,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun StatusDot(
    tone: ConnectivityTone,
    modifier: Modifier = Modifier,
    size: Dp = 10.dp,
    pulse: Boolean = false,
) {
    val color = getConnectivityToneColor(tone, OcteliumTheme.colors.isDark)
    val isAnimated = !OcteliumTheme.isReducedMotion && (pulse || tone == ConnectivityTone.CONNECTED)

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        if (isAnimated) {
            val transition = rememberInfiniteTransition(label = "ping")
            val progress = transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    tween(if (pulse) 1000 else 2000, easing = LinearEasing),
                    RepeatMode.Restart,
                ),
                label = "ping",
            )
            val maxScale = if (pulse) 2f else 1.9f
            val maxAlpha = if (pulse) 0.6f else 0.4f

            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        val p = if (pulse) progress.value else (progress.value / 0.7f).coerceAtMost(1f)
                        val scale = 1f + (maxScale - 1f) * p
                        scaleX = scale
                        scaleY = scale
                        alpha = maxAlpha * (1f - p)
                    }
                    .clip(CircleShape)
                    .background(color),
            )
        }

        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color),
        )
    }
}

@Composable
fun IconTile(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    shape: RoundedCornerShape = TileShape,
    toneColors: ToneColors? = null,
) {
    val colors = OcteliumTheme.colors

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(toneColors?.background ?: colors.surface2)
            .border(1.dp, toneColors?.border ?: colors.line, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = toneColors?.content ?: colors.muted,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun BrandTile(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    status: ConnectivityTone? = null,
    isStatusPulsing: Boolean = false,
) {
    val colors = OcteliumTheme.colors
    val shape = RoundedCornerShape(size * 0.28f)

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(colors.brand)
                .then(if (colors.isDark) Modifier.border(1.dp, colors.lineStrong, shape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.logo_mark),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.brandFg),
                modifier = Modifier.size(size * 0.56f),
            )
        }

        if (status != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 3.dp, y = 3.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .padding(2.5.dp),
            ) {
                StatusDot(tone = status, size = (size * 0.24f).coerceAtLeast(8.dp), pulse = isStatusPulsing)
            }
        }
    }
}

@Composable
fun Notice(
    modifier: Modifier = Modifier,
    title: String? = null,
    @DrawableRes icon: Int? = R.drawable.ic_info,
    tone: AlertTone? = null,
    content: String,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = OcteliumTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val tc = tone?.getColors(colors.isDark)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tc?.background ?: colors.surface2)
            .border(1.dp, tc?.border ?: colors.line, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = tc?.content ?: colors.muted,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(16.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            if (title != null) {
                Text(text = title, color = tc?.content ?: colors.strong, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Text(
                text = content,
                modifier = Modifier.padding(top = 2.dp),
                color = if (tc != null) colors.body else colors.muted,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )

            if (actions != null) {
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        }
    }
}

@Composable
fun AlertBox(
    tone: AlertTone,
    modifier: Modifier = Modifier,
    title: String? = null,
    @DrawableRes icon: Int? = null,
    iconContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OcteliumTheme.colors
    val tc = tone.getColors(colors.isDark)
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tc.background)
            .border(1.dp, tc.border, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (iconContent != null) {
            Box(modifier = Modifier.padding(top = 2.dp).size(18.dp), contentAlignment = Alignment.Center) {
                iconContent()
            }
        } else if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = tc.content,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            if (title != null) {
                Text(text = title, color = tc.content, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(4.dp))
            }
            content()
        }
    }
}

@Composable
fun AlertText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        color = OcteliumTheme.colors.body,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    )
}

@Composable
private fun SettingRowText(title: String, description: String?, isEnabled: Boolean = true) {
    val colors = OcteliumTheme.colors

    Column {
        Text(
            text = title,
            color = if (isEnabled) colors.strong else colors.faint,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
        )
        if (description != null) {
            Text(
                text = description,
                modifier = Modifier.padding(top = 2.dp),
                color = colors.muted,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    isLast: Boolean = false,
    isStacked: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = OcteliumTheme.colors

    val interaction = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier
            .indication(interaction, rememberFocusRing(RectangleShape))
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (isStacked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(clickModifier)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingRowText(title, description)

                if (trailing != null) {
                    trailing()
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .then(clickModifier)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SettingRowText(title, description)
                }

                if (trailing != null) {
                    trailing()
                }
            }
        }

        if (!isLast) {
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = colors.lineSubtle)
        }
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    isLast: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = OcteliumTheme.colors
    val interaction = remember { MutableInteractionSource() }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .indication(interaction, rememberFocusRing(RectangleShape))
                .toggleable(
                    value = checked,
                    interactionSource = interaction,
                    indication = ripple(),
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                SettingRowText(title, description, enabled)
            }

            OctSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
        }

        if (!isLast) {
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = colors.lineSubtle)
        }
    }
}

@Composable
fun CopyText(
    value: String,
    modifier: Modifier = Modifier,
    isMono: Boolean = true,
    hideText: Boolean = false,
) {
    val colors = OcteliumTheme.colors
    val context = LocalContext.current
    var isCopied by remember { mutableStateOf(false) }

    LaunchedEffect(isCopied) {
        if (isCopied) {
            delay(1200)
            isCopied = false
        }
    }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (!hideText) {
            if (isMono) {
                Mono(text = value, modifier = Modifier.weight(1f, fill = false))
            } else {
                InfoText(text = value, modifier = Modifier.weight(1f, fill = false))
            }
        }

        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = isCopied,
                transitionSpec = { (fadeIn(tween(150)) + scaleIn(initialScale = 0.6f)) togetherWith fadeOut(tween(100)) },
                label = "copy",
            ) { copied ->
                OctIconButton(
                    icon = if (copied) R.drawable.ic_check_check else R.drawable.ic_copy,
                    contentDescription = if (copied) "Copied" else "Copy to clipboard",
                    onClick = {
                        copyToClipboard(context, value)
                        isCopied = true
                    },
                    size = 30.dp,
                    iconSize = 15.dp,
                    tint = if (copied) SuccessColor else colors.muted,
                )
            }
        }
    }
}

fun copyToClipboard(context: Context, value: String) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("Octelium", value))
}

@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    @DrawableRes icon: Int = R.drawable.ic_inbox,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = OcteliumTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 220.dp)
            .clip(CardShape)
            .background(colors.surface.copy(alpha = 0.6f))
            .drawBehind {
                drawRoundRect(
                    color = colors.lineStrong,
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                    cornerRadius = CornerRadius(16.dp.toPx()),
                )
            }
            .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        IconTile(icon = icon, size = 48.dp, iconSize = 22.dp, shape = RoundedCornerShape(14.dp))

        Text(
            text = title,
            modifier = Modifier.padding(top = 16.dp),
            color = colors.strong,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
        )

        if (message != null) {
            Text(
                text = message,
                modifier = Modifier.padding(top = 4.dp),
                color = colors.muted,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
        }

        if (action != null) {
            Box(modifier = Modifier.padding(top = 20.dp)) {
                action()
            }
        }
    }
}

@Composable
fun ErrorState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    AlertBox(tone = AlertTone.RED, modifier = modifier, title = title, icon = R.drawable.ic_circle_alert) {
        AlertText(text = message)
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(10.dp))
            OctButton(
                text = "Try again",
                onClick = onRetry,
                variant = ButtonVariant.OUTLINE,
                size = ButtonSize.XS,
                icon = R.drawable.ic_refresh_cw,
                isDanger = true,
            )
        }
    }
}

@Composable
fun SkeletonBox(modifier: Modifier = Modifier, shape: RoundedCornerShape = RoundedCornerShape(6.dp)) {
    val colors = OcteliumTheme.colors
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha = transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "skeleton",
    )

    Box(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha.value }
            .clip(shape)
            .background(colors.surface3),
    )
}

@Composable
fun ResourceListSkeleton(count: Int = 5) {
    val colors = OcteliumTheme.colors

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .card(colors.isDark, colors.surface, colors.line)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SkeletonBox(modifier = Modifier.size(40.dp), shape = TileShape)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.45f).height(14.dp))
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.7f).height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SkeletonBox(modifier = Modifier.width(84.dp).height(22.dp))
                        SkeletonBox(modifier = Modifier.width(72.dp).height(22.dp))
                        SkeletonBox(modifier = Modifier.width(48.dp).height(22.dp))
                    }
                }
            }
        }
    }
}
