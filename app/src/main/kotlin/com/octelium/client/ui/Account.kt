package com.octelium.client.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.octelium.client.R
import com.octelium.client.core.cluster.getClusterDisplayName
import com.octelium.client.core.cluster.getUserDisplayName
import com.octelium.client.core.cluster.getUserEmail
import com.octelium.client.core.cluster.getUserPicURL
import com.octelium.client.core.domain.ConnectivityTone
import com.octelium.client.core.domain.LabelTone
import com.octelium.client.core.domain.getAuthenticationStateLabel
import com.octelium.client.core.domain.getConnectionStateLabel
import com.octelium.client.core.domain.getConnectionStateTone
import com.octelium.client.core.domain.getDomainState
import com.octelium.client.core.domain.isAuthenticated
import com.octelium.client.core.domain.isConnected
import com.octelium.client.core.domain.isConnectionBusy
import com.octelium.client.core.domain.printTimeAgo
import com.octelium.client.core.domain.printTimeUntil
import com.octelium.client.core.network.getNetworkLabel
import com.octelium.client.ui.components.Avatar
import com.octelium.client.ui.components.BrandTile
import com.octelium.client.ui.components.CopyText
import com.octelium.client.ui.components.InfoText
import com.octelium.client.ui.components.Label
import com.octelium.client.ui.components.StatusDot
import com.octelium.client.ui.components.rememberFocusRing
import com.octelium.client.ui.connection.InfoGrid
import com.octelium.client.ui.connection.TunnelCard
import com.octelium.client.ui.theme.AlertTone
import com.octelium.client.ui.theme.EmphasizedEasing
import com.octelium.client.ui.theme.OcteliumTheme
import com.octelium.client.ui.theme.getConnectivityToneColors
import kotlinx.coroutines.delay
import octelium.api.client.daemon.v1.Daemonv1.AuthenticationStatus
import octelium.api.client.daemon.v1.Daemonv1.DomainState
import java.time.Instant

fun getDomainStatusLabel(arg: DomainState?): String = when {
    arg == null -> "Not set up"
    isAuthenticated(arg) -> getConnectionStateLabel(arg.connection.state)
    else -> getAuthenticationStateLabel(arg.authentication.state)
}

fun getDomainStatusTone(arg: DomainState?): ConnectivityTone = when {
    arg == null -> ConnectivityTone.IDLE
    isAuthenticated(arg) -> getConnectionStateTone(arg.connection.state)
    arg.authentication.state == AuthenticationStatus.State.AUTHENTICATING ||
        arg.authentication.state == AuthenticationStatus.State.LOGGING_OUT -> ConnectivityTone.PENDING

    else -> ConnectivityTone.IDLE
}

@Composable
fun StatusPill(state: DomainState?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = OcteliumTheme.colors
    val tone = getDomainStatusTone(state)
    val label = getDomainStatusLabel(state)
    val tc = getConnectivityToneColors(tone, colors.isDark)

    val background by animateColorAsState(tc.background, tween(400), label = "background")
    val content by animateColorAsState(tc.content, tween(400), label = "content")
    val border by animateColorAsState(tc.border, tween(400), label = "border")
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, border, CircleShape)
            .indication(interaction, rememberFocusRing(CircleShape))
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                role = Role.Button,
                onClickLabel = "Open the Connection",
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatusDot(tone = tone, size = 7.dp, pulse = isConnectionBusy(state))

        AnimatedContent(
            targetState = label,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically(tween(260, easing = EmphasizedEasing)) { it / 2 })
                    .togetherWith(fadeOut(tween(120)) + slideOutVertically(tween(180)) { -it / 2 })
            },
            label = "status",
        ) { text ->
            Text(
                text = text,
                color = content,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun AccountButton(vm: MainViewModel, domain: String, onClick: () -> Unit) {
    val account by vm.account.collectAsStateWithLifecycle()
    val data = account?.takeIf { it.domain == domain }?.status
    val name = getUserDisplayName(data)
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .indication(interaction, rememberFocusRing(CircleShape))
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onClick)
            .semantics { contentDescription = if (name != null) "Account menu for $name" else "Account menu" },
        contentAlignment = Alignment.Center,
    ) {
        Avatar(url = getUserPicURL(data), name = name, size = 32.dp)
    }
}

@Composable
private fun SheetItem(
    title: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    isDanger: Boolean = false,
) {
    val colors = OcteliumTheme.colors
    val color = if (isDanger) AlertTone.RED.getColors(colors.isDark).content else colors.strong
    val shape = RoundedCornerShape(12.dp)
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .indication(interaction, rememberFocusRing(shape))
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = if (isDanger) color else colors.muted,
            modifier = Modifier.size(19.dp),
        )
        Text(text = title, color = color, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSheet(
    vm: MainViewModel,
    domain: String,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = OcteliumTheme.colors
    val account by vm.account.collectAsStateWithLifecycle()
    val data = account?.takeIf { it.domain == domain }?.status
    val name = getUserDisplayName(data)
    val status by vm.status.collectAsStateWithLifecycle()
    val state = getDomainState(status, domain) ?: return
    val authentication = state.authentication
    var now by remember(authentication) { mutableStateOf(Instant.now()) }

    LaunchedEffect(authentication) {
        while (true) {
            delay(60_000)
            now = Instant.now()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 16.dp)) {
            Row(
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Avatar(url = getUserPicURL(data), name = name, size = 52.dp)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name ?: "Signed in",
                        color = colors.strong,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        letterSpacing = (-0.01).em,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    getUserEmail(data)?.let {
                        Text(
                            text = it,
                            color = colors.muted,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = domain,
                        color = colors.faint,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            InfoGrid(modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp)) {
                item("Authentication") { InfoText(getAuthenticationStateLabel(authentication.state)) }
                if (data != null) {
                    getClusterDisplayName(data)?.let { item("Cluster") { InfoText(it) } }
                    if (data.user.metadata.name.isNotEmpty()) {
                        item("User") { CopyText(value = data.user.metadata.name) }
                    }
                    if (data.session.metadata.name.isNotEmpty()) {
                        item("Session") { CopyText(value = data.session.metadata.name) }
                    }
                    item("Cluster-side state") {
                        val isSessionConnected = data.session.status.isConnected
                        Label(
                            text = if (isSessionConnected) "Connected" else "Not connected",
                            tone = if (isSessionConnected) LabelTone.EMERALD else LabelTone.SLATE,
                            hasDot = true,
                        )
                    }
                }
                item("Credentials updated") { InfoText(printTimeAgo(authentication.authenticatedAt, now)) }
                if (authentication.hasExpiresAt()) {
                    item("Credentials expire") { InfoText(printTimeUntil(authentication.expiresAt, now)) }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp), color = colors.line)

            SheetItem("Connection", R.drawable.ic_activity, onClick = { onNavigate(Routes.CONNECTION) })
            SheetItem("Cluster settings", R.drawable.ic_server, onClick = { onNavigate(SETTINGS_CLUSTER) })
            SheetItem("Manage Clusters", R.drawable.ic_layers, onClick = { onNavigate(SETTINGS_CLUSTERS) })
            SheetItem("Application settings", R.drawable.ic_settings, onClick = { onNavigate(Routes.SETTINGS) })

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.line)

            SheetItem("Sign out", R.drawable.ic_log_out, onClick = onSignOut, isDanger = true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClusterSwitcherSheet(vm: MainViewModel, onDismiss: () -> Unit, onManageClusters: () -> Unit) {
    val colors = OcteliumTheme.colors
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val selected by vm.selectedDomain.collectAsStateWithLifecycle()

    val domains = status?.domainsList.orEmpty()
    val current = getDomainState(status, selected)
    val visible = when {
        prefs?.multiCluster == true -> domains
        current != null -> listOf(current)
        else -> domains.take(1)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 16.dp)) {
            Text(
                text = "CLUSTERS",
                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
                color = colors.faint,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.06.em,
            )

            for (itm in visible) {
                val isSelected = itm.domain == selected
                val shape = RoundedCornerShape(12.dp)
                val interaction = remember(itm.domain) { MutableInteractionSource() }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(if (isSelected) colors.surface3 else Color.Transparent)
                        .indication(interaction, rememberFocusRing(shape))
                        .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button) {
                            vm.selectDomain(itm.domain)
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BrandTile(size = 34.dp, status = getDomainStatusTone(itm), isStatusPulsing = isConnectionBusy(itm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = itm.domain,
                            color = colors.strong,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(text = getDomainStatusLabel(itm), color = colors.muted, fontWeight = FontWeight.Medium, fontSize = 12.sp)
                    }

                    if (isSelected) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = "Selected",
                            tint = colors.strong,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.line)

            SheetItem("Manage Clusters", R.drawable.ic_layers, onClick = onManageClusters)

            if (current != null && isConnected(current)) {
                val networkInfo by vm.networkInfo.collectAsStateWithLifecycle()
                TunnelCard(current, networkInfo = getNetworkLabel(networkInfo), modifier = Modifier.padding(top = 12.dp))
            }
        }
    }
}
