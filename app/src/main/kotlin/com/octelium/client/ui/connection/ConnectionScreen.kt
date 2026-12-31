package com.octelium.client.ui.connection

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.octelium.client.R
import com.octelium.client.core.cluster.getUserDisplayName
import com.octelium.client.core.cluster.getUserEmail
import com.octelium.client.core.cluster.getUserPicURL
import com.octelium.client.core.domain.canConnect
import com.octelium.client.core.domain.canDisconnect
import com.octelium.client.core.domain.getConnectionStateLabel
import com.octelium.client.core.domain.getDNSModeLabel
import com.octelium.client.core.domain.getDomainState
import com.octelium.client.core.domain.getImplementationModeLabel
import com.octelium.client.core.domain.getTunnelDomainState
import com.octelium.client.core.domain.getTunnelModeLabel
import com.octelium.client.core.domain.isAuthenticated
import com.octelium.client.core.domain.isConnected
import com.octelium.client.core.domain.isConnectionBusy
import com.octelium.client.core.domain.printDuration
import com.octelium.client.core.domain.printTimeAgo
import com.octelium.client.ui.AccountSheet
import com.octelium.client.ui.ClusterSwitcherSheet
import com.octelium.client.ui.DomainOperationBanner
import com.octelium.client.ui.MainViewModel
import com.octelium.client.ui.SETTINGS_CLUSTERS
import com.octelium.client.ui.SignOutDialog
import com.octelium.client.ui.components.AlertBox
import com.octelium.client.ui.components.AlertText
import com.octelium.client.ui.components.Avatar
import com.octelium.client.ui.components.ButtonSize
import com.octelium.client.ui.components.ButtonVariant
import com.octelium.client.ui.components.CardShape
import com.octelium.client.ui.components.CopyText
import com.octelium.client.ui.components.ErrorBanner
import com.octelium.client.ui.components.InfoItem
import com.octelium.client.ui.components.InfoText
import com.octelium.client.ui.components.Notice
import com.octelium.client.ui.components.OctButton
import com.octelium.client.ui.components.Reveal
import com.octelium.client.ui.components.SectionCard
import com.octelium.client.ui.components.TextLinkButton
import com.octelium.client.ui.components.rememberFocusRing
import com.octelium.client.ui.components.rememberMutation
import com.octelium.client.ui.rememberConnectLauncher
import com.octelium.client.ui.theme.AlertTone
import com.octelium.client.ui.theme.OcteliumTheme
import com.octelium.client.ui.theme.PlusJakartaSans
import kotlinx.coroutines.delay
import octelium.api.client.daemon.v1.Daemonv1.ConnectionStatus
import octelium.api.client.daemon.v1.Daemonv1.DomainState
import java.time.Instant

@Composable
fun ConnectionScreen(vm: MainViewModel, onNavigate: (String) -> Unit) {
    val status by vm.status.collectAsStateWithLifecycle()
    val selected = vm.selectedDomain.collectAsStateWithLifecycle().value
    val state = getDomainState(status, selected)
    val isSignedIn = isAuthenticated(state)
    val layout = OcteliumTheme.layout
    val colors = OcteliumTheme.colors
    val haptic = LocalHapticFeedback.current
    val isOffline by vm.isOffline.collectAsStateWithLifecycle()
    var isPermissionDenied by remember(selected, isSignedIn) { mutableStateOf(false) }
    val mutationConnect = key(selected, isSignedIn) { rememberMutation<String> { vm.connect(it) } }
    val mutationDisconnect = key(selected, isSignedIn) { rememberMutation<String> { vm.disconnect(it) } }
    val connect = rememberConnectLauncher(
        vm = vm,
        onDenied = { isPermissionDenied = true },
        onGranted = {
            isPermissionDenied = false
            mutationDisconnect.reset()
            mutationConnect.mutate(it)
        },
    )

    val tunnelDomain = getTunnelDomainState(status)?.domain
    val isOtherTunnel = tunnelDomain != null && tunnelDomain != selected
    val isDisconnectable = canDisconnect(state)
    val isConnecting = mutationConnect.isPending
    val isDisconnecting = mutationDisconnect.isPending
    val connection = when {
        !isSignedIn -> null
        isDisconnecting && isDisconnectable -> ConnectionStatus.State.DISCONNECTING
        isConnecting && !isConnected(state) && !isConnectionBusy(state) -> ConnectionStatus.State.CONNECTING
        else -> state?.connection?.state
    }
    val title = when {
        connection != null -> getConnectionStateLabel(connection)
        selected != null -> "Sign in to $selected"
        else -> "Sign in to Octelium"
    }
    val subtitle = when {
        connection == null && selected == null -> "Connect this device to your Cluster."
        connection == null -> "Continue in your browser to renew your Session."
        connection == ConnectionStatus.State.CONNECTED -> "Tap the icon to disconnect."
        connection == ConnectionStatus.State.RECONNECTING -> "Restoring the secure tunnel…"
        connection == ConnectionStatus.State.DISCONNECTING -> "Closing the secure tunnel…"
        connection == ConnectionStatus.State.CONNECTING -> "Establishing a secure tunnel…"
        isOtherTunnel -> "$tunnelDomain is currently connected."
        else -> "Tap the icon to connect."
    }
    val error = mutationConnect.error ?: mutationDisconnect.error ?: when {
        isPermissionDenied -> "The VPN permission was not granted. Octelium needs it in order to route the Cluster traffic of this device."
        isOtherTunnel -> "Only a single Cluster can be connected at a time on this device. Disconnect $tunnelDomain first."
        else -> null
    }

    val hero: @Composable () -> Unit = {
        val height = if (layout.isShort) 204.dp else (layout.height * 0.45f - 96.dp).coerceIn(200.dp, 304.dp)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ConnectOrb(
                state = connection,
                onClick = {
                    if (selected != null) {
                        if (isDisconnectable) {
                            haptic.performHapticFeedback(HapticFeedbackType.ToggleOff)
                            mutationConnect.reset()
                            mutationDisconnect.mutate(selected)
                        } else {
                            haptic.performHapticFeedback(HapticFeedbackType.ToggleOn)
                            connect(selected)
                        }
                    }
                },
                contentDescription = if (isDisconnectable) "Disconnect" else "Connect",
                stateDescription = title,
                size = (height - 24.dp).coerceAtMost(222.dp),
                modifier = Modifier.fillMaxWidth().height(height),
                enabled = !isDisconnecting && (isDisconnectable || (canConnect(state) && !isConnecting && !isOtherTunnel)),
            )
            ConnectionHeading(title, subtitle, connection == ConnectionStatus.State.CONNECTED)
        }
    }

    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            DomainOperationBanner(vm, state)
            AuthenticationBanners(vm)
            ErrorBanner(
                error = state?.takeIf { it.hasLastError() }?.lastError,
                onRetry = if (isSignedIn && selected != null) ({ connect(selected) }) else null,
                isPending = isConnecting,
            )
            if (isSignedIn && selected != null) {
                if (isOffline) {
                    Notice(
                        modifier = Modifier.padding(bottom = 16.dp),
                        title = "No network",
                        icon = R.drawable.ic_wifi_off,
                        tone = AlertTone.ORANGE,
                        content = "This device is currently offline. Octelium reconnects automatically once a network becomes available.",
                    )
                }
                if (error != null) {
                    Text(
                        text = error,
                        modifier = Modifier.padding(bottom = 16.dp),
                        color = AlertTone.RED.getColors(colors.isDark).content,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                Reveal {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ConnectionAccount(vm, selected, onNavigate)
                    }
                }
            } else {
                Reveal { ClusterSignIn(vm, domain = selected) }
                if (selected != null) {
                    TextLinkButton(
                        text = "Use another Cluster",
                        onClick = { onNavigate(SETTINGS_CLUSTERS) },
                        modifier = Modifier.padding(top = 8.dp),
                        icon = R.drawable.ic_layers,
                    )
                }
            }
        }
    }

    ConnectionLayout(selected, isSignedIn, hero, body)
}

@Composable
private fun ConnectionLayout(
    domain: String?,
    isSignedIn: Boolean,
    hero: @Composable () -> Unit,
    body: @Composable () -> Unit,
) {
    val layout = OcteliumTheme.layout
    val sideBySide = layout.isExpanded || (layout.isWide && layout.isShort)

    ProvideTextStyle(TextStyle(fontFamily = PlusJakartaSans, letterSpacing = (-0.1).sp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            val viewport = maxHeight
            val scroll = rememberScrollState()
            LaunchedEffect(isSignedIn, domain) {
                scroll.scrollTo(0)
            }
            Column(
                modifier = Modifier
                    .widthIn(max = if (sideBySide) 960.dp else 490.dp)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .heightIn(min = viewport)
                    .padding(horizontal = 25.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (sideBySide) {
                    Row(
                        modifier = Modifier.heightIn(min = viewport).padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) { hero() }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            body()
                            if (!isSignedIn) {
                                PrivacyPolicy(Modifier.padding(top = 12.dp))
                            }
                        }
                    }
                } else {
                    hero()
                    Spacer(modifier = Modifier.height(if (layout.height < 740.dp) 20.dp else 36.dp))
                    body()
                    Spacer(modifier = Modifier.weight(1f))
                    if (!isSignedIn) {
                        PrivacyPolicy(Modifier.padding(top = 12.dp, bottom = 22.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionHeading(title: String, subtitle: String, isConnected: Boolean) {
    val colors = OcteliumTheme.colors
    val green = if (colors.isDark) Color(0xFF40DBA0) else Color(0xFF06885D)
    AnimatedContent(
        targetState = title,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
        label = "title",
    ) { text ->
        Text(
            text = text,
            color = if (isConnected) green else colors.strong,
            fontWeight = FontWeight.Bold,
            fontSize = 31.sp,
            lineHeight = 39.sp,
            letterSpacing = (-0.04).em,
            textAlign = TextAlign.Center,
        )
    }

    AnimatedContent(
        targetState = subtitle,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
        label = "subtitle",
    ) { text ->
        Text(
            text = text,
            modifier = Modifier.padding(top = 9.dp),
            color = if (colors.isDark) Color(0xFFB1B1B8) else Color(0xFF516076),
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 24.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AuthenticationBanners(vm: MainViewModel) {
    val authCallbackError by vm.authCallbackError.collectAsStateWithLifecycle()
    val isCompletingAuthentication by vm.isCompletingAuthentication.collectAsStateWithLifecycle()

    AnimatedVisibility(visible = isCompletingAuthentication) {
        AlertBox(
            tone = AlertTone.BLUE,
            modifier = Modifier.padding(bottom = 20.dp),
            title = "Completing the sign in",
            iconContent = {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = AlertTone.BLUE.getColors(OcteliumTheme.colors.isDark).content,
                    strokeWidth = 2.dp,
                )
            },
        ) {
            AlertText(text = "The Cluster is verifying your browser authentication.")
        }
    }

    authCallbackError?.let {
        AlertBox(
            tone = AlertTone.RED,
            modifier = Modifier.padding(bottom = 20.dp),
            title = "Could not complete the sign in",
            icon = R.drawable.ic_circle_alert,
        ) {
            AlertText(text = it)
            Spacer(modifier = Modifier.height(10.dp))
            OctButton(
                text = "Dismiss",
                onClick = vm::dismissAuthCallbackError,
                variant = ButtonVariant.OUTLINE,
                size = ButtonSize.XS,
                isDanger = true,
            )
        }
    }
}

@Composable
private fun ConnectionAccount(vm: MainViewModel, domain: String, onNavigate: (String) -> Unit) {
    val colors = OcteliumTheme.colors
    val account by vm.account.collectAsStateWithLifecycle()
    val data = account?.takeIf { it.domain == domain }?.status
    val name = getUserDisplayName(data)
    var isSwitching by remember(domain) { mutableStateOf(false) }
    var isAccountOpen by remember(domain) { mutableStateOf(false) }
    var signOutDomain by remember(domain) { mutableStateOf<String?>(null) }
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape),
    ) {
        AccountRow(
            label = "Cluster",
            value = domain,
            onClick = { isSwitching = true },
            trailingIcon = R.drawable.ic_chevrons_up_down,
        ) {
            val tile = RoundedCornerShape(12.dp)
            Icon(
                painter = painterResource(R.drawable.ic_globe),
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(39.dp).background(colors.app, tile).border(1.dp, colors.line, tile).padding(10.dp),
            )
        }

        HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp), color = colors.line)

        AccountRow(
            label = "Account",
            value = getUserEmail(data) ?: name ?: "Signed in",
            onClick = { isAccountOpen = true },
            trailingIcon = R.drawable.ic_chevron_right,
        ) {
            Avatar(url = getUserPicURL(data), name = name, size = 39.dp)
        }
    }

    TextLinkButton(
        text = "Sign out",
        onClick = { signOutDomain = domain },
        modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
        icon = R.drawable.ic_log_out,
    )

    if (isSwitching) {
        ClusterSwitcherSheet(
            vm = vm,
            onDismiss = { isSwitching = false },
            onManageClusters = {
                isSwitching = false
                onNavigate(SETTINGS_CLUSTERS)
            },
        )
    }

    if (isAccountOpen) {
        AccountSheet(
            vm = vm,
            domain = domain,
            onDismiss = { isAccountOpen = false },
            onNavigate = {
                isAccountOpen = false
                onNavigate(it)
            },
            onSignOut = {
                isAccountOpen = false
                signOutDomain = domain
            },
        )
    }

    SignOutDialog(vm = vm, domain = signOutDomain, onDismiss = { signOutDomain = null })
}

@Composable
private fun AccountRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    @DrawableRes trailingIcon: Int,
    leading: @Composable () -> Unit,
) {
    val colors = OcteliumTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 78.dp)
            .indication(interaction, rememberFocusRing(CardShape))
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        leading()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = label, color = colors.muted, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp)
            Text(
                text = value,
                color = colors.strong,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                letterSpacing = (-0.25).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painter = painterResource(trailingIcon),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun StatTile(title: String, value: String, modifier: Modifier = Modifier) {
    val colors = OcteliumTheme.colors
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surface2, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        InfoItem(title = title) {
            Text(
                text = value,
                color = colors.strong,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun TunnelCard(state: DomainState, networkInfo: String, modifier: Modifier = Modifier) {
    val connection = state.connection
    val dns = connection.dns
    var now by remember(connection.connectedAt) { mutableStateOf(Instant.now()) }

    LaunchedEffect(connection.connectedAt) {
        while (true) {
            delay(1000)
            now = Instant.now()
        }
    }

    SectionCard(
        modifier = modifier,
        title = "Tunnel",
        description = if (connection.hasConnectedAt()) {
            "Secured for ${printDuration(connection.connectedAt, now)}"
        } else {
            "The network configuration of this Connection"
        },
        icon = R.drawable.ic_network,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Protocol", getTunnelModeLabel(connection.tunnelMode), Modifier.weight(1f))
                StatTile("Implementation", getImplementationModeLabel(connection.implementationMode), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(
                    "DNS",
                    getDNSModeLabel(dns.mode) + if (connection.hasDns() && !dns.isConfigured) " (not applied)" else "",
                    Modifier.weight(1f),
                )
                StatTile("MTU", if (connection.mtu > 0) connection.mtu.toString() else "—", Modifier.weight(1f))
            }
        }

        val addresses = connection.addressesList.flatMap { listOf(it.v4, it.v6) }.filter { it.isNotEmpty() }
        if (addresses.isNotEmpty()) {
            InfoItem(title = "Addresses", modifier = Modifier.padding(top = 16.dp)) {
                Column {
                    addresses.forEach { CopyText(value = it) }
                }
            }
        }

        if (dns.serversCount > 0) {
            InfoItem(title = "DNS servers", modifier = Modifier.padding(top = 12.dp)) {
                Column {
                    dns.serversList.forEach { CopyText(value = it) }
                }
            }
        }

        InfoGrid(modifier = Modifier.padding(top = 12.dp)) {
            item("Connected") { InfoText(printTimeAgo(connection.connectedAt)) }
            item("Network") { InfoText(networkInfo) }
        }
    }
}

class InfoGridScope {
    val items = mutableListOf<Pair<String, @Composable () -> Unit>>()

    fun item(title: String, content: @Composable () -> Unit) {
        items.add(title to content)
    }
}

@Composable
fun InfoGrid(modifier: Modifier = Modifier, columns: Int = 2, builder: InfoGridScope.() -> Unit) {
    val scope = InfoGridScope().apply(builder)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        scope.items.chunked(columns).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { (title, content) ->
                    InfoItem(title = title, modifier = Modifier.weight(1f)) {
                        content()
                    }
                }

                repeat(columns - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
