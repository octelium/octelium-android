package com.octelium.client.ui.connection

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.octelium.client.core.domain.LabelTone
import com.octelium.client.core.domain.canConnect
import com.octelium.client.core.domain.canDisconnect
import com.octelium.client.core.domain.getAuthenticationStateLabel
import com.octelium.client.core.domain.getAuthenticationStateTone
import com.octelium.client.core.domain.getConnectionStateLabel
import com.octelium.client.core.domain.getConnectionStateTone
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
import com.octelium.client.core.domain.printTimeUntil
import com.octelium.client.core.network.getNetworkLabel
import com.octelium.client.ui.ClusterSwitcherSheet
import com.octelium.client.ui.ContentMaxWidth
import com.octelium.client.ui.DomainOperationBanner
import com.octelium.client.ui.MainViewModel
import com.octelium.client.ui.ScreenColumn
import com.octelium.client.ui.SignOutDialog
import com.octelium.client.ui.components.AlertBox
import com.octelium.client.ui.components.AlertText
import com.octelium.client.ui.components.Avatar
import com.octelium.client.ui.components.BrandTile
import com.octelium.client.ui.components.ButtonSize
import com.octelium.client.ui.components.ButtonVariant
import com.octelium.client.ui.components.CardShape
import com.octelium.client.ui.components.CopyText
import com.octelium.client.ui.components.ErrorBanner
import com.octelium.client.ui.components.InfoItem
import com.octelium.client.ui.components.InfoText
import com.octelium.client.ui.components.Label
import com.octelium.client.ui.components.Notice
import com.octelium.client.ui.components.OctButton
import com.octelium.client.ui.components.SectionCard
import com.octelium.client.ui.components.SkeletonBox
import com.octelium.client.ui.components.TextLinkButton
import com.octelium.client.ui.components.card
import com.octelium.client.ui.components.rememberFocusRing
import com.octelium.client.ui.components.rememberMutation
import com.octelium.client.ui.rememberConnectLauncher
import com.octelium.client.ui.theme.AlertTone
import com.octelium.client.ui.theme.EmphasizedEasing
import com.octelium.client.ui.theme.OcteliumTheme
import kotlinx.coroutines.delay
import octelium.api.client.daemon.v1.Daemonv1.ConnectionStatus
import octelium.api.client.daemon.v1.Daemonv1.DomainState
import java.time.Instant

private enum class HomeMode {
    WELCOME,
    SIGN_IN,
    CONNECTION,
}

private data class HomeKey(
    val mode: HomeMode,
    val domain: String?,
)

@Composable
fun ConnectionScreen(vm: MainViewModel, onNavigateToClusters: () -> Unit) {
    val status by vm.status.collectAsStateWithLifecycle()
    val domain by vm.selectedDomain.collectAsStateWithLifecycle()
    val authCallbackError by vm.authCallbackError.collectAsStateWithLifecycle()
    val isCompletingAuthentication by vm.isCompletingAuthentication.collectAsStateWithLifecycle()
    val layout = OcteliumTheme.layout
    val isReduced = OcteliumTheme.isReducedMotion
    val state = getDomainState(status, domain)

    val key = HomeKey(
        mode = when {
            domain == null -> HomeMode.WELCOME
            !isAuthenticated(state) -> HomeMode.SIGN_IN
            else -> HomeMode.CONNECTION
        },
        domain = domain,
    )

    ScreenColumn(
        maxWidth = if (key.mode == HomeMode.CONNECTION && layout.isExpanded) 1040.dp else ContentMaxWidth,
        isCentered = key.mode != HomeMode.CONNECTION,
    ) {
        DomainOperationBanner(vm, state)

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

        AnimatedContent(
            targetState = key,
            transitionSpec = {
                if (isReduced) {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                } else {
                    (fadeIn(tween(320, delayMillis = 80)) + scaleIn(tween(420, easing = EmphasizedEasing), initialScale = 0.96f))
                        .togetherWith(fadeOut(tween(140)))
                        .using(SizeTransform(clip = false))
                }
            },
            label = "home",
        ) { target ->
            when (target.mode) {
                HomeMode.WELCOME -> ClusterSignIn(vm)
                HomeMode.SIGN_IN -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ErrorBanner(error = getDomainState(status, target.domain)?.takeIf { it.hasLastError() }?.lastError)
                    ClusterSignIn(vm, domain = target.domain)
                    TextLinkButton(
                        text = "Use another Cluster",
                        onClick = onNavigateToClusters,
                        modifier = Modifier.padding(top = 8.dp),
                        icon = R.drawable.ic_layers,
                    )
                }

                HomeMode.CONNECTION -> target.domain?.let { ConnectionHome(vm, it, onNavigateToClusters) }
            }
        }
    }
}

@Composable
private fun ConnectionHome(vm: MainViewModel, domain: String, onNavigateToClusters: () -> Unit) {
    val status by vm.status.collectAsStateWithLifecycle()
    val networkInfo by vm.networkInfo.collectAsStateWithLifecycle()
    val isOffline by vm.isOffline.collectAsStateWithLifecycle()
    val state = getDomainState(status, domain) ?: return
    val layout = OcteliumTheme.layout

    var signOutDomain by remember { mutableStateOf<String?>(null) }

    val hero: @Composable () -> Unit = {
        ConnectionHero(vm, domain, state)
    }

    val cluster: @Composable () -> Unit = {
        ClusterCard(vm, domain, state, onNavigateToClusters)
    }

    val tunnel: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = isConnected(state),
            enter = fadeIn(tween(300)) + expandVertically(tween(360, easing = EmphasizedEasing)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(260)),
        ) {
            TunnelCard(state, networkInfo = getNetworkLabel(networkInfo), modifier = Modifier.padding(bottom = 16.dp))
        }
    }

    val account: @Composable () -> Unit = {
        AccountCard(vm, domain, state, onSignOut = { signOutDomain = domain })
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(visible = isOffline) {
            Notice(
                modifier = Modifier.padding(bottom = 16.dp),
                title = "No network",
                icon = R.drawable.ic_wifi_off,
                tone = AlertTone.ORANGE,
                content = "This device is currently offline. Octelium reconnects automatically once a network becomes available.",
            )
        }

        if (layout.isExpanded) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    hero()
                    cluster()
                }
                Column(modifier = Modifier.weight(1f)) {
                    tunnel()
                    account()
                }
            }
        } else {
            hero()
            cluster()
            Spacer(modifier = Modifier.height(16.dp))
            tunnel()
            account()
        }
    }

    SignOutDialog(vm = vm, domain = signOutDomain, onDismiss = { signOutDomain = null })
}

@Composable
private fun ConnectionHero(vm: MainViewModel, domain: String, state: DomainState) {
    val colors = OcteliumTheme.colors
    val layout = OcteliumTheme.layout
    val haptic = LocalHapticFeedback.current
    val status by vm.status.collectAsStateWithLifecycle()
    val connection = state.connection
    val isConnected = isConnected(state)

    var tick by remember { mutableIntStateOf(0) }
    var isPermissionDenied by remember { mutableStateOf(false) }

    LaunchedEffect(isConnected, connection.connectedAt) {
        while (isConnected) {
            delay(1000)
            tick++
        }
    }

    val mutationConnect = rememberMutation<String> { vm.connect(it) }
    val mutationDisconnect = rememberMutation<String> { vm.disconnect(it) }

    val connect = rememberConnectLauncher(
        vm = vm,
        onDenied = { isPermissionDenied = true },
        onGranted = {
            isPermissionDenied = false
            mutationConnect.mutate(it)
        },
    )

    val tunnelDomain = getTunnelDomainState(status)?.domain
    val isOtherTunnel = tunnelDomain != null && tunnelDomain != domain
    val isBusy = isConnectionBusy(state) || mutationConnect.isPending || mutationDisconnect.isPending
    val isDisconnectable = canDisconnect(state)
    val now = remember(tick) { Instant.now() }

    val orbState = when {
        isConnectionBusy(state) || (mutationConnect.isPending && !isConnected) -> OrbState.BUSY
        isConnected -> OrbState.CONNECTED
        else -> OrbState.IDLE
    }

    val title = if (orbState == OrbState.BUSY && !isConnectionBusy(state)) {
        getConnectionStateLabel(ConnectionStatus.State.CONNECTING)
    } else {
        getConnectionStateLabel(connection.state)
    }

    val subtitle = when {
        isConnected && connection.hasConnectedAt() -> SUBTITLE_SECURED
        isConnected -> "Your traffic to the Cluster is secured"
        connection.state == ConnectionStatus.State.RECONNECTING -> "Restoring the secure tunnel"
        connection.state == ConnectionStatus.State.DISCONNECTING -> "Tearing down the secure tunnel"
        orbState == OrbState.BUSY -> "Establishing a secure tunnel"
        isOtherTunnel -> "$tunnelDomain is currently connected"
        else -> "Tap to connect this device to your Cluster"
    }

    val error = mutationConnect.error ?: mutationDisconnect.error ?: when {
        isPermissionDenied -> "The VPN permission was not granted. Octelium needs it in order to route the Cluster traffic of this device."
        isOtherTunnel -> "Only a single Cluster can be connected at a time on this device. Disconnect $tunnelDomain first."
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (layout.isTV) 0.dp else 8.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ErrorBanner(
            error = state.takeIf { it.hasLastError() }?.lastError,
            onRetry = { connect(domain) },
            isPending = mutationConnect.isPending,
        )

        ConnectOrb(
            state = orbState,
            onClick = {
                if (isDisconnectable) {
                    haptic.performHapticFeedback(HapticFeedbackType.ToggleOff)
                    mutationDisconnect.mutate(domain)
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.ToggleOn)
                    connect(domain)
                }
            },
            contentDescription = if (isDisconnectable) "Disconnect" else "Connect",
            stateDescription = title,
            size = if (layout.isTV) 176.dp else 208.dp,
            enabled = isDisconnectable || (canConnect(state) && !isBusy && !isOtherTunnel),
        )

        AnimatedContent(
            targetState = title,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(tween(320, easing = EmphasizedEasing)) { it / 2 })
                    .togetherWith(fadeOut(tween(120)) + slideOutVertically(tween(200)) { -it / 2 })
            },
            label = "title",
        ) { text ->
            Text(
                text = text,
                modifier = Modifier.padding(top = 12.dp),
                color = if (text == getConnectionStateLabel(ConnectionStatus.State.CONNECTED)) {
                    getConnectivityTitleColor(colors.isDark)
                } else {
                    colors.strong
                },
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                letterSpacing = (-0.02).em,
            )
        }

        AnimatedContent(
            targetState = subtitle,
            transitionSpec = { fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120)) },
            label = "subtitle",
        ) { text ->
            Text(
                text = if (text == SUBTITLE_SECURED) "Secured for ${printDuration(connection.connectedAt, now)}" else text,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .widthIn(max = 360.dp),
                color = colors.muted,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
            )
        }

        AnimatedVisibility(visible = error != null) {
            Text(
                text = error.orEmpty(),
                modifier = Modifier
                    .padding(top = 14.dp)
                    .widthIn(max = 420.dp),
                color = AlertTone.RED.getColors(colors.isDark).content,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private const val SUBTITLE_SECURED = "secured"

private fun getConnectivityTitleColor(isDark: Boolean): Color = if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857)

@Composable
private fun ClusterCard(vm: MainViewModel, domain: String, state: DomainState, onNavigateToClusters: () -> Unit) {
    val colors = OcteliumTheme.colors
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val account by vm.account.collectAsStateWithLifecycle()
    var isSwitching by remember { mutableStateOf(false) }

    val isSwitchable = prefs?.multiCluster == true && status?.domainsCount?.let { it > 1 } == true
    val clusterName = account?.takeIf { it.domain == domain }?.let { getClusterDisplayName(it.status) }
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .card(colors.isDark, colors.surface, colors.line)
            .then(
                if (isSwitchable) {
                    Modifier
                        .indication(interaction, rememberFocusRing(CardShape))
                        .clickable(interactionSource = interaction, indication = ripple(), onClickLabel = "Switch Cluster") {
                            isSwitching = true
                        }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BrandTile(
            size = 42.dp,
            status = getConnectionStateTone(state.connection.state),
            isStatusPulsing = isConnectionBusy(state),
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = domain,
                color = colors.strong,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = clusterName?.let { "Cluster $it" } ?: "Cluster domain",
                modifier = Modifier.padding(top = 2.dp),
                color = colors.muted,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Label(
            text = getAuthenticationStateLabel(state.authentication.state),
            tone = getAuthenticationStateTone(state.authentication.state),
            hasDot = true,
        )

        if (isSwitchable) {
            Icon(
                painter = painterResource(R.drawable.ic_chevrons_up_down),
                contentDescription = null,
                tint = colors.faint,
                modifier = Modifier.size(16.dp),
            )
        }
    }

    if (isSwitching) {
        ClusterSwitcherSheet(
            vm = vm,
            onDismiss = { isSwitching = false },
            onManageClusters = {
                isSwitching = false
                onNavigateToClusters()
            },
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
private fun TunnelCard(state: DomainState, networkInfo: String, modifier: Modifier = Modifier) {
    val connection = state.connection
    val dns = connection.dns

    SectionCard(
        modifier = modifier,
        title = "Tunnel",
        description = "The network configuration of this Connection",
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

@Composable
private fun AccountCard(vm: MainViewModel, domain: String, state: DomainState, onSignOut: () -> Unit) {
    val colors = OcteliumTheme.colors
    val account by vm.account.collectAsStateWithLifecycle()
    val data = account?.takeIf { it.domain == domain }?.status
    val authentication = state.authentication
    var now by remember(authentication) { mutableStateOf(Instant.now()) }

    LaunchedEffect(authentication) {
        while (true) {
            delay(60_000)
            now = Instant.now()
        }
    }

    SectionCard(
        title = "Account",
        description = "The identity this device is signed in with",
        icon = R.drawable.ic_user_round,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(url = getUserPicURL(data), name = getUserDisplayName(data), size = 44.dp)

            if (data == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBox(modifier = Modifier.size(width = 140.dp, height = 14.dp))
                    SkeletonBox(modifier = Modifier.size(width = 180.dp, height = 10.dp))
                }
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = getUserDisplayName(data) ?: "Unknown User",
                        color = colors.strong,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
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
                }
            }
        }

        InfoGrid(modifier = Modifier.padding(top = 16.dp)) {
            if (data != null) {
                item("User") { CopyText(value = data.user.metadata.name.ifEmpty { "—" }) }
                item("Session") { CopyText(value = data.session.metadata.name.ifEmpty { "—" }) }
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

        OctButton(
            text = "Sign out",
            onClick = onSignOut,
            modifier = Modifier.padding(top = 18.dp),
            variant = ButtonVariant.OUTLINE,
            icon = R.drawable.ic_log_out,
            isDanger = true,
            fullWidth = true,
        )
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
