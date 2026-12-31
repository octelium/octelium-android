package com.octelium.client.ui.services

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.octelium.client.R
import com.octelium.client.core.cluster.getServiceHostname
import com.octelium.client.core.cluster.getServicePrivateFQDN
import com.octelium.client.core.cluster.getServicePublicURL
import com.octelium.client.core.cluster.getServiceTypeInfo
import com.octelium.client.ui.components.IconTile
import com.octelium.client.ui.components.MetaLabel
import com.octelium.client.ui.components.copyToClipboard
import com.octelium.client.ui.rememberOpenURL
import com.octelium.client.ui.theme.OcteliumTheme
import com.octelium.client.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import octelium.api.main.user.v1.Userv1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ServiceSheet(onDismiss: () -> Unit, content: @Composable (close: () -> Unit) -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = OcteliumTheme.colors.surface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        content {
            scope.launch {
                sheet.hide()
                if (!sheet.isVisible) {
                    onDismiss()
                }
            }
        }
    }
}

@Composable
internal fun SheetCloseButton(onClick: () -> Unit) {
    val colors = OcteliumTheme.colors

    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_x),
            contentDescription = "Close",
            tint = colors.muted,
            modifier = Modifier.size(34.dp).background(colors.surface3, CircleShape).padding(8.dp),
        )
    }
}

@Composable
internal fun ServiceDetails(
    item: Userv1.Service,
    domain: String,
    isWide: Boolean,
    onDismiss: () -> Unit,
    onFilterNamespace: (String) -> Unit,
    onFilterType: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OcteliumTheme.colors
    val type = getServiceTypeInfo(item)
    val style = getServiceTypeStyle(item.spec.type)
    val namespace = item.status.namespace
    val description = listOf(item.metadata.displayName, item.metadata.description).filter { it.isNotEmpty() }.joinToString(" · ")
    val shape = RoundedCornerShape(20.dp)
    val panel = if (isWide) {
        Modifier.clip(shape).background(colors.surface).border(1.dp, colors.line, shape)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(panel)
            .verticalScroll(rememberScrollState())
            .padding(start = 25.dp, end = 25.dp, top = if (isWide) 26.dp else 0.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(if (isWide) 26.dp else 21.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(
                icon = style.icon,
                size = if (isWide) 54.dp else 48.dp,
                iconSize = 26.dp,
                shape = RoundedCornerShape(15.dp),
                toneColors = style.palette.getColors(colors.isDark),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = getServiceHostname(item),
                    color = colors.strong,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    lineHeight = 27.sp,
                    letterSpacing = (-0.03).em,
                )
                if (description.isNotEmpty()) {
                    Text(text = description, color = colors.muted, fontSize = 14.sp, lineHeight = 20.sp)
                }
            }
            SheetCloseButton(onClick = onDismiss)
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (item.spec.type != Userv1.Service.Spec.Type.UNSET) {
                MetaLabel(
                    text = type.label,
                    onClickLabel = "Show only the ${type.label} Services",
                    onClick = {
                        onFilterType(type.key)
                        onDismiss()
                    },
                )
            }
            if (namespace.isNotEmpty()) {
                MetaLabel(
                    text = namespace,
                    onClickLabel = "Show only the Services of the $namespace Namespace",
                    onClick = {
                        onFilterNamespace(namespace)
                        onDismiss()
                    },
                )
            }
            if (item.spec.port > 0) {
                MetaLabel(text = "Port ${item.spec.port}")
            }
            if (item.spec.isTLS) {
                MetaLabel(text = "TLS", icon = R.drawable.ic_lock, tint = Palette.EMERALD.getColors(colors.isDark).content)
            }
            if (item.spec.isPublic) {
                MetaLabel(text = "Public", icon = R.drawable.ic_globe, tint = Palette.SKY.getColors(colors.isDark).content)
            }
        }

        Column(modifier = Modifier.fillMaxWidth().clip(shape).border(1.dp, colors.line, shape)) {
            ServiceValue("Private hostname", getServicePrivateFQDN(item, domain))
            if (item.spec.isPublic) {
                ServiceValue("Public URL", getServicePublicURL(item, domain), isLink = true)
            }
            item.status.addressesList.forEach { ServiceValue("Private address", it) }
            ServiceValue("Resource name", item.metadata.name, isLast = true)
        }
    }
}

@Composable
private fun ServiceValue(label: String, value: String, isLink: Boolean = false, isLast: Boolean = false) {
    val colors = OcteliumTheme.colors
    val context = LocalContext.current
    val openURL = rememberOpenURL()
    val green = Palette.EMERALD.getColors(colors.isDark).content
    var isCopied by remember(value) { mutableStateOf(false) }

    LaunchedEffect(isCopied) {
        if (isCopied) {
            delay(1400)
            isCopied = false
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 77.dp).padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            AnimatedContent(
                targetState = isCopied,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                label = "copy confirmation",
            ) { copied ->
                Text(
                    text = if (copied) "Copied" else label,
                    color = if (copied) green else colors.muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp,
                )
            }
            Text(
                text = value,
                modifier = if (isLink) Modifier.clickable(role = Role.Button) { openURL(value) } else Modifier,
                color = if (isLink) Palette.SKY.getColors(colors.isDark).content else colors.strong,
                style = TextStyle(lineBreak = LineBreak.Paragraph),
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        }

        IconButton(onClick = {
            copyToClipboard(context, value)
            isCopied = true
        }) {
            Icon(
                painter = painterResource(if (isCopied) R.drawable.ic_check else R.drawable.ic_copy),
                contentDescription = "Copy $label",
                tint = if (isCopied) green else colors.muted,
                modifier = Modifier.size(18.dp),
            )
        }
    }

    if (!isLast) {
        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = colors.line)
    }
}
