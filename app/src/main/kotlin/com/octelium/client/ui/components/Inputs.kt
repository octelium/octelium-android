package com.octelium.client.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.octelium.client.R
import com.octelium.client.ui.theme.OcteliumTheme

private val InputShape = RoundedCornerShape(10.dp)

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(bottom = 6.dp),
        color = OcteliumTheme.colors.strong,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
    )
}

@Composable
fun FieldDescription(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(bottom = 6.dp),
        color = OcteliumTheme.colors.muted,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
    )
}

private fun Modifier.focusGlow(color: Color): Modifier = drawBehind {
    val spread = 3.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(-spread, -spread),
        size = Size(size.width + spread * 2, size.height + spread * 2),
        cornerRadius = CornerRadius(13.dp.toPx()),
    )
}

@Composable
fun OctTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    @DrawableRes leadingIcon: Int? = null,
    trailing: (@Composable () -> Unit)? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null,
    enabled: Boolean = true,
    error: String? = null,
    isLarge: Boolean = false,
) {
    val shape = if (isLarge) RoundedCornerShape(14.dp) else InputShape
    val colors = OcteliumTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()
    var isRevealed by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = when {
            error != null -> Color(0xFFFA5252)
            isFocused -> colors.strong
            else -> colors.lineStrong
        },
        animationSpec = tween(150),
        label = "border",
    )
    val glowColor by animateColorAsState(
        targetValue = if (isFocused) colors.strong.copy(alpha = 0.12f) else Color.Transparent,
        animationSpec = tween(150),
        label = "glow",
    )

    Column(modifier = modifier) {
        if (label != null) {
            FieldLabel(text = label)
        }

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            interactionSource = interaction,
            textStyle = TextStyle(
                color = if (enabled) colors.strong else colors.faint,
                fontFamily = LocalTextStyle.current.fontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
            ),
            cursorBrush = SolidColor(colors.strong),
            visualTransformation = if (isPassword && !isRevealed) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
                imeAction = imeAction,
                autoCorrectEnabled = false,
            ),
            keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (isLarge) 54.dp else 46.dp)
                        .focusGlow(glowColor)
                        .clip(shape)
                        .background(if (enabled) colors.surface else colors.surface3)
                        .border(1.dp, borderColor, shape)
                        .padding(horizontal = if (isLarge) 16.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isLarge) 12.dp else 10.dp),
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            painter = painterResource(leadingIcon),
                            contentDescription = null,
                            tint = if (isFocused) colors.body else if (isLarge) colors.muted else colors.faint,
                            modifier = Modifier.size(if (isLarge) 20.dp else 17.dp),
                        )
                    }

                    Box(modifier = Modifier.weight(1f).padding(vertical = 11.dp)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                text = placeholder,
                                color = if (isLarge) colors.muted else colors.faint,
                                fontWeight = if (isLarge) FontWeight.Medium else FontWeight.Normal,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }

                    if (isPassword) {
                        OctIconButton(
                            icon = if (isRevealed) R.drawable.ic_eye_off else R.drawable.ic_eye,
                            contentDescription = if (isRevealed) "Hide" else "Show",
                            onClick = { isRevealed = !isRevealed },
                            size = 28.dp,
                            iconSize = 16.dp,
                        )
                    }

                    trailing?.invoke()
                }
            },
        )

        if (error != null) {
            Text(
                text = error,
                modifier = Modifier.padding(top = 4.dp),
                color = Color(0xFFFA5252),
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search…",
) {
    val focus = LocalFocusManager.current

    OctTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        leadingIcon = R.drawable.ic_search,
        imeAction = ImeAction.Search,
        onImeAction = { focus.clearFocus() },
        isLarge = true,
        trailing = if (value.isNotEmpty()) {
            {
                OctIconButton(
                    icon = R.drawable.ic_x,
                    contentDescription = "Clear search",
                    onClick = { onValueChange("") },
                    size = 28.dp,
                    iconSize = 15.dp,
                )
            }
        } else {
            null
        },
    )
}

data class SelectOption<T>(
    val value: T,
    val label: String,
)

@Composable
fun <T> SelectField(
    options: List<SelectOption<T>>,
    value: T?,
    onValueChange: (T?) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "Select",
    isClearable: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = OcteliumTheme.colors
    var isExpanded by remember { mutableStateOf(false) }
    val selected = options.find { it.value == value }
    val rotation by animateFloatAsState(if (isExpanded) 180f else 0f, tween(200), label = "rotation")

    Column(modifier = modifier) {
        if (label != null) {
            FieldLabel(text = label)
        }

        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(InputShape)
                    .background(if (enabled) colors.surface else colors.surface3)
                    .border(1.dp, if (isExpanded) colors.strong else colors.lineStrong, InputShape)
                    .clickable(
                        interactionSource = null,
                        indication = rememberFocusRing(InputShape),
                        enabled = enabled,
                        role = Role.DropdownList,
                    ) { isExpanded = true }
                    .padding(start = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selected?.label ?: placeholder,
                    modifier = Modifier.weight(1f),
                    color = if (selected == null) colors.faint else colors.strong,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (isClearable && selected != null) {
                    OctIconButton(
                        icon = R.drawable.ic_x,
                        contentDescription = "Clear",
                        onClick = { onValueChange(null) },
                        size = 28.dp,
                        iconSize = 15.dp,
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_down),
                        contentDescription = null,
                        tint = colors.faint,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(16.dp)
                            .graphicsLayer { rotationZ = rotation },
                    )
                }
            }

            DropdownMenu(
                expanded = isExpanded,
                onDismissRequest = { isExpanded = false },
                shape = RoundedCornerShape(12.dp),
                containerColor = colors.surface,
                border = BorderStroke(1.dp, colors.line),
            ) {
                for (itm in options) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = itm.label,
                                color = colors.strong,
                                fontWeight = if (itm.value == value) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp,
                            )
                        },
                        trailingIcon = if (itm.value == value) {
                            {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    tint = colors.strong,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            isExpanded = false
                            onValueChange(itm.value)
                        },
                    )
                }
            }
        }
    }
}

data class Segment<T>(
    val value: T,
    val label: String,
    val enabled: Boolean = true,
    @DrawableRes val icon: Int? = null,
)

@Composable
fun <T> SegmentedControl(
    segments: List<Segment<T>>,
    value: T,
    onValueChange: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OcteliumTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val itemShape = RoundedCornerShape(9.dp)
    val gap = 4.dp
    val selectedIdx = segments.indexOfFirst { it.value == value }.coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface3)
            .border(1.dp, colors.lineSubtle, shape)
            .padding(4.dp),
    ) {
        val itemWidth = (maxWidth - gap * (segments.size - 1)) / segments.size
        val indicatorOffset = animateDpAsState(
            targetValue = (itemWidth + gap) * selectedIdx,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
            label = "indicator",
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(indicatorOffset.value.roundToPx(), 0) }
                .width(itemWidth)
                .height(36.dp)
                .shadow(if (colors.isDark) 0.dp else 1.dp, itemShape, clip = false)
                .clip(itemShape)
                .background(if (colors.isDark) colors.surfaceActive else colors.surface),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (itm in segments) {
                val isSelected = itm.value == value
                val contentColor by animateColorAsState(
                    targetValue = when {
                        !itm.enabled -> colors.faint
                        isSelected -> colors.strong
                        else -> colors.muted
                    },
                    animationSpec = tween(180),
                    label = "content",
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(itemShape)
                        .clickable(
                            interactionSource = null,
                            indication = rememberFocusRing(itemShape),
                            enabled = itm.enabled && !isSelected,
                            role = Role.Tab,
                        ) { onValueChange(itm.value) },
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (itm.icon != null) {
                        Icon(
                            painter = painterResource(itm.icon),
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(15.dp),
                        )
                    }

                    Text(
                        text = itm.label,
                        color = contentColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun FilterChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    @DrawableRes icon: Int? = null,
    onClear: (() -> Unit)? = null,
    isWide: Boolean = false,
) {
    val colors = OcteliumTheme.colors
    val isActive = value != null
    val shape = if (isWide) RoundedCornerShape(14.dp) else CircleShape
    val height = if (isWide) 54.dp else 36.dp

    val background by animateColorAsState(if (isActive) colors.inverse else colors.surface, tween(180), label = "background")
    val content by animateColorAsState(if (isActive) colors.inverseFg else colors.body, tween(180), label = "content")
    val border by animateColorAsState(if (isActive) colors.inverse else if (isWide) colors.lineStrong else colors.line, tween(180), label = "border")

    Row(
        modifier = modifier
            .heightIn(min = height)
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = height)
                .clip(shape)
                .clickable(
                    interactionSource = null,
                    indication = rememberFocusRing(shape),
                    role = Role.DropdownList,
                    onClick = onClick,
                )
                .padding(
                    start = if (isWide) 18.dp else 12.dp,
                    end = if (isActive && onClear != null) 0.dp else if (isWide) 18.dp else 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isWide) 12.dp else 8.dp),
        ) {
            if (icon != null) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(if (isWide) 18.dp else 16.dp),
                )
            }

            Text(
                text = value ?: label,
                modifier = Modifier.widthIn(max = 180.dp),
                color = content,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (isWide) 14.sp else 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!isActive || onClear == null) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_down),
                    contentDescription = null,
                    tint = content.copy(alpha = 0.7f),
                    modifier = Modifier.size(if (isWide) 18.dp else 16.dp),
                )
            }
        }

        if (isActive && onClear != null) {
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = height)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = null,
                        indication = rememberFocusRing(CircleShape),
                        role = Role.Button,
                        onClick = onClear,
                    )
                    .semantics { contentDescription = "Remove the $label filter" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_x),
                    contentDescription = null,
                    tint = content.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun OctSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = OcteliumTheme.colors

    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.inverseFg,
            checkedTrackColor = colors.inverse,
            checkedBorderColor = colors.inverse,
            uncheckedThumbColor = colors.faint,
            uncheckedTrackColor = colors.surface3,
            uncheckedBorderColor = colors.lineStrong,
        ),
    )
}
