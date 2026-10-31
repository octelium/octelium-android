package com.octelium.client.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.octelium.client.BuildConfig
import com.octelium.client.R
import com.octelium.client.core.domain.DNS_MODES
import com.octelium.client.core.domain.DomainSettingsForm
import com.octelium.client.core.domain.L3_MODES
import com.octelium.client.core.domain.LabelTone
import com.octelium.client.core.domain.TUNNEL_MODES
import com.octelium.client.core.domain.canConnect
import com.octelium.client.core.domain.canDisconnect
import com.octelium.client.core.domain.getAuthenticationStateLabel
import com.octelium.client.core.domain.getAuthenticationStateTone
import com.octelium.client.core.domain.getDNSModeOptionLabel
import com.octelium.client.core.domain.getDomainSettingsForm
import com.octelium.client.core.domain.getDomainState
import com.octelium.client.core.domain.getL3ModeLabel
import com.octelium.client.core.domain.getTunnelModeLabel
import com.octelium.client.core.domain.isAuthenticated
import com.octelium.client.core.domain.isConnected
import com.octelium.client.core.domain.isConnectionBusy
import com.octelium.client.core.domain.toDomainSettings
import com.octelium.client.core.domain.validateDomainSettingsForm
import com.octelium.client.core.prefs.ThemeMode
import com.octelium.client.core.prefs.getThemeModeLabel
import com.octelium.client.runtime.RuntimeState
import com.octelium.client.ui.MainViewModel
import com.octelium.client.ui.ScreenColumn
import com.octelium.client.ui.SignOutDialog
import com.octelium.client.ui.getDomainStatusLabel
import com.octelium.client.ui.getDomainStatusTone
import com.octelium.client.ui.components.AlertBox
import com.octelium.client.ui.components.AlertText
import com.octelium.client.ui.components.BrandTile
import com.octelium.client.ui.components.ButtonSize
import com.octelium.client.ui.components.ButtonVariant
import com.octelium.client.ui.components.CardShape
import com.octelium.client.ui.components.ConfirmDialog
import com.octelium.client.ui.components.Label
import com.octelium.client.ui.components.Notice
import com.octelium.client.ui.components.OctButton
import com.octelium.client.ui.components.OctIconButton
import com.octelium.client.ui.components.OctTextField
import com.octelium.client.ui.components.PageHeader
import com.octelium.client.ui.components.SectionCard
import com.octelium.client.ui.components.Segment
import com.octelium.client.ui.components.SegmentedControl
import com.octelium.client.ui.components.SelectField
import com.octelium.client.ui.components.SelectOption
import com.octelium.client.ui.components.SettingRow
import com.octelium.client.ui.components.SwitchRow
import com.octelium.client.ui.components.TextLinkButton
import com.octelium.client.ui.components.card
import com.octelium.client.ui.components.rememberFocusRing
import com.octelium.client.ui.components.rememberMutation
import com.octelium.client.ui.connection.ClusterSignIn
import com.octelium.client.ui.rememberConnectLauncher
import com.octelium.client.ui.rememberOpenURL
import com.octelium.client.ui.theme.AlertTone
import com.octelium.client.ui.theme.EmphasizedEasing
import com.octelium.client.ui.theme.OcteliumTheme
import octelium.api.client.daemon.v1.Daemonv1.DomainState

enum class SettingsSection(
    val key: String,
    val description: String,
) {
    APPLICATION(
        "application",
        "Preferences for this Android application, independent of any Cluster.",
    ),
    CLUSTER(
        "cluster",
        "Connection policy for the selected Cluster. Changes apply on the next Connection.",
    ),
    CLUSTERS(
        "clusters",
        "Add, select, sign out of, or remove Cluster domains from this device.",
    ),
}

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    requestedSection: String?,
    onRequestedSectionConsumed: () -> Unit,
    onNavigateToConnection: () -> Unit,
    onNavigateToDiagnostics: () -> Unit,
) {
    val domain by vm.selectedDomain.collectAsStateWithLifecycle()
    var sectionKey by rememberSaveable { mutableStateOf(requestedSection ?: SettingsSection.APPLICATION.key) }

    LaunchedEffect(requestedSection) {
        if (requestedSection != null) {
            sectionKey = requestedSection
            onRequestedSectionConsumed()
        }
    }

    val section = SettingsSection.entries.find { it.key == sectionKey }
        ?.takeIf { it != SettingsSection.CLUSTER || domain != null }
        ?: SettingsSection.APPLICATION

    ScreenColumn {
        PageHeader(title = "Settings", description = section.description)

        SegmentedControl(
            segments = listOf(
                Segment(SettingsSection.APPLICATION, "Application"),
                Segment(SettingsSection.CLUSTER, "Cluster", enabled = domain != null),
                Segment(SettingsSection.CLUSTERS, "Clusters"),
            ),
            value = section,
            onValueChange = { sectionKey = it.key },
            modifier = Modifier.padding(bottom = 20.dp),
        )

        AnimatedContent(
            targetState = section,
            transitionSpec = {
                (fadeIn(tween(220, delayMillis = 40)) + slideInVertically(tween(300, easing = EmphasizedEasing)) { it / 30 })
                    .togetherWith(fadeOut(tween(100)))
            },
            label = "section",
        ) { target ->
            when (target) {
                SettingsSection.APPLICATION -> AppSettings(vm, onNavigateToDiagnostics)
                SettingsSection.CLUSTER -> domain?.let { d ->
                    key(d) {
                        DomainSettings(vm, d)
                    }
                }

                SettingsSection.CLUSTERS -> Clusters(vm, onNavigateToConnection)
            }
        }
    }
}

private fun startSettingsActivity(context: Context, intent: Intent, error: String) {
    try {
        context.startActivity(intent)
    } catch (err: ActivityNotFoundException) {
        Toast.makeText(context, error, Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun ChevronIcon() {
    Icon(
        painter = painterResource(R.drawable.ic_chevron_right),
        contentDescription = null,
        tint = OcteliumTheme.colors.faint,
        modifier = Modifier.size(18.dp),
    )
}

@Composable
private fun ExternalIcon() {
    Icon(
        painter = painterResource(R.drawable.ic_arrow_up_right),
        contentDescription = null,
        tint = OcteliumTheme.colors.faint,
        modifier = Modifier.size(16.dp),
    )
}

@Composable
private fun AppSettings(vm: MainViewModel, onNavigateToDiagnostics: () -> Unit) {
    val context = LocalContext.current
    val openURL = rememberOpenURL()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val runtime by vm.runtimeState.collectAsStateWithLifecycle()
    val info = (runtime as? RuntimeState.Ready)?.info

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionCard(
            title = "Appearance",
            description = "How this application looks on this device",
            icon = R.drawable.ic_sun_moon,
            padding = 0.dp,
        ) {
            SettingRow(
                title = "Theme",
                description = "System follows the appearance of your device.",
                isStacked = true,
                isLast = true,
            ) {
                SegmentedControl(
                    segments = ThemeMode.entries.map {
                        Segment(
                            value = it,
                            label = getThemeModeLabel(it),
                            icon = when (it) {
                                ThemeMode.SYSTEM -> R.drawable.ic_monitor
                                ThemeMode.LIGHT -> R.drawable.ic_sun
                                ThemeMode.DARK -> R.drawable.ic_moon
                            },
                        )
                    },
                    value = prefs?.theme ?: ThemeMode.SYSTEM,
                    onValueChange = vm::setTheme,
                )
            }
        }

        SectionCard(
            title = "VPN and notifications",
            description = "How Android runs and reports the Connection",
            icon = R.drawable.ic_shield,
            padding = 0.dp,
        ) {
            SettingRow(
                title = "Always-on VPN",
                description = "Let Android keep the Octelium Connection of your primary Cluster running at all times.",
                onClick = {
                    startSettingsActivity(context, Intent(Settings.ACTION_VPN_SETTINGS), "The VPN settings are not available")
                },
            ) {
                ChevronIcon()
            }

            SettingRow(
                title = "Notifications",
                description = "Choose how Octelium shows the state of the Connection.",
                isLast = true,
                onClick = {
                    startSettingsActivity(
                        context,
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        "The notification settings are not available",
                    )
                },
            ) {
                ChevronIcon()
            }
        }

        SectionCard(
            title = "Clusters",
            description = "How the Clusters of this device are presented",
            icon = R.drawable.ic_layers,
            padding = 0.dp,
        ) {
            SwitchRow(
                title = "Multiple Clusters",
                description = "Show every configured domain in the Cluster switcher. Most people only need one domain.",
                checked = prefs?.multiCluster ?: false,
                onCheckedChange = vm::setMultiCluster,
                isLast = true,
            )
        }

        SectionCard(
            title = "About",
            description = "Octelium is free and open source software",
            icon = R.drawable.ic_info,
            padding = 0.dp,
        ) {
            SettingRow(
                title = "Current version",
                description = if (BuildConfig.RELEASE_TAG.isNotEmpty()) {
                    "The version installed on this device."
                } else {
                    "This build was not created from a release tag."
                },
            ) {
                ValueText(BuildConfig.RELEASE_TAG.ifEmpty { "Development build" })
            }

            SettingRow(title = "liboctelium", description = "The embedded Octelium client library.") {
                ValueText(getLibVersion(info?.version))
            }

            SettingRow(
                title = "Diagnostics",
                description = "Runtime information and logs for troubleshooting.",
                onClick = onNavigateToDiagnostics,
            ) {
                ChevronIcon()
            }

            SettingRow(
                title = "Documentation",
                description = "octelium.com/docs",
                onClick = { openURL("https://octelium.com/docs") },
            ) {
                ExternalIcon()
            }

            SettingRow(
                title = "Source code",
                description = "github.com/octelium/octelium",
                onClick = { openURL("https://github.com/octelium/octelium") },
                isLast = true,
            ) {
                ExternalIcon()
            }
        }
    }
}

fun getLibVersion(version: String?): String {
    if (!version.isNullOrEmpty()) {
        return version
    }

    if (BuildConfig.LIBOCTELIUM_COMMIT.isNotEmpty()) {
        return BuildConfig.LIBOCTELIUM_COMMIT.take(12)
    }

    return "—"
}

@Composable
private fun ValueText(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 8.dp),
        color = OcteliumTheme.colors.strong,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun DomainSettings(vm: MainViewModel, domain: String) {
    val colors = OcteliumTheme.colors
    val status by vm.status.collectAsStateWithLifecycle()
    val state = getDomainState(status, domain)

    val current = getDomainSettingsForm(state?.takeIf { it.hasSettings() }?.settings)
    var baseline by remember(domain, current) { mutableStateOf(current) }
    var form by remember(domain, current) { mutableStateOf(current) }
    var isAdvanced by rememberSaveable { mutableStateOf(false) }

    val mutation = rememberMutation<DomainSettingsForm>(
        onSuccess = { baseline = it },
    ) {
        vm.updateDomainSettings(domain, toDomainSettings(domain, it))
    }

    val formError = validateDomainSettingsForm(form)
    val isDirty = form != baseline

    val update: (DomainSettingsForm) -> Unit = {
        mutation.reset()
        form = it
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (isConnected(state)) {
            Notice(
                title = "Already connected",
                content = "Saving does not reconfigure the active Connection. Reconnect in order to apply the new settings.",
            )
        }

        mutation.error?.let {
            AlertBox(tone = AlertTone.RED, title = "Could not save", icon = R.drawable.ic_circle_alert) {
                AlertText(text = it)
            }
        }

        formError?.let {
            AlertBox(tone = AlertTone.ORANGE, title = "Check the settings", icon = R.drawable.ic_triangle_alert) {
                AlertText(text = it)
            }
        }

        AnimatedVisibility(visible = mutation.isSuccess && !isDirty) {
            AlertBox(tone = AlertTone.GREEN, title = "Saved", icon = R.drawable.ic_check) {
                AlertText(text = "The settings of $domain were stored.")
            }
        }

        SectionCard(
            title = "Connection",
            description = "Stored on this device and used by the next Connection of $domain",
            icon = R.drawable.ic_plug_zap,
            padding = 0.dp,
        ) {
            SwitchRow(
                title = "Auto connect",
                description = "Connect this Cluster whenever Octelium starts and usable credentials are available.",
                checked = form.autoConnect,
                onCheckedChange = { update(form.copy(autoConnect = it)) },
            )

            SettingRow(title = "Tunnel mode") {
                SelectField(
                    options = TUNNEL_MODES.map { SelectOption(it, getTunnelModeLabel(it)) },
                    value = form.tunnelMode,
                    onValueChange = { it?.let { v -> update(form.copy(tunnelMode = v)) } },
                    modifier = Modifier.width(150.dp),
                )
            }

            SettingRow(
                title = "DNS",
                description = "Android cannot route DNS queries per domain. While connected, the Cluster DNS resolves the DNS queries of the other apps unless DNS is disabled.",
                isLast = true,
                isStacked = true,
            ) {
                SelectField(
                    options = DNS_MODES.map { SelectOption(it, getDNSModeOptionLabel(it)) },
                    value = form.dnsMode,
                    onValueChange = { it?.let { v -> update(form.copy(dnsMode = v)) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        TextLinkButton(
            text = if (isAdvanced) "Hide advanced settings" else "Show advanced settings",
            onClick = { isAdvanced = !isAdvanced },
            trailingIcon = R.drawable.ic_chevron_down,
            iconRotation = if (isAdvanced) 180f else 0f,
        )

        AnimatedVisibility(
            visible = isAdvanced,
            enter = fadeIn() + expandVertically(tween(300, easing = EmphasizedEasing)),
            exit = fadeOut() + shrinkVertically(),
        ) {
            SectionCard(
                title = "Networking",
                description = "Leave these settings on Automatic unless instructed otherwise",
                icon = R.drawable.ic_network,
                padding = 0.dp,
            ) {
                SettingRow(title = "IP mode") {
                    SelectField(
                        options = L3_MODES.map { SelectOption(it, getL3ModeLabel(it)) },
                        value = form.l3Mode,
                        onValueChange = { it?.let { v -> update(form.copy(l3Mode = v)) } },
                        modifier = Modifier.width(150.dp),
                    )
                }

                SettingRow(title = "MTU", description = "Leave it empty in order to let Octelium choose.", isLast = true) {
                    OctTextField(
                        value = form.mtu,
                        onValueChange = { update(form.copy(mtu = it.filter { c -> c.isDigit() }.take(4))) },
                        modifier = Modifier.width(110.dp),
                        placeholder = "Auto",
                        keyboardType = KeyboardType.Number,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isDirty,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .card(colors.isDark, colors.surface, colors.lineStrong)
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Unsaved changes", color = colors.strong, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        text = "Save them to use them on the next Connection.",
                        color = colors.muted,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                    )
                }

                OctButton(
                    text = "Discard",
                    onClick = {
                        form = baseline
                        mutation.reset()
                    },
                    variant = ButtonVariant.SUBTLE,
                    enabled = !mutation.isPending,
                )
                OctButton(
                    text = "Save",
                    onClick = { mutation.mutate(form) },
                    icon = R.drawable.ic_save,
                    isLoading = mutation.isPending,
                    enabled = formError == null,
                )
            }
        }
    }
}

@Composable
private fun Clusters(vm: MainViewModel, onNavigateToConnection: () -> Unit) {
    val status by vm.status.collectAsStateWithLifecycle()
    val domains = status?.domainsList.orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ClusterSignIn(
            vm = vm,
            isCompact = true,
            title = if (domains.isNotEmpty()) "Add another Cluster" else "Add a Cluster",
            description = if (domains.isNotEmpty()) {
                "The selected domain becomes the primary Cluster."
            } else {
                "Enter your Cluster domain to sign in and connect this device."
            },
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (itm in domains) {
                key(itm.domain) {
                    ClusterItem(vm, itm, onNavigateToConnection)
                }
            }
        }
    }
}

private enum class ClusterAction {
    CONNECT,
    DISCONNECT,
    DELETE,
}

@Composable
private fun ClusterItem(vm: MainViewModel, item: DomainState, onNavigateToConnection: () -> Unit) {
    val colors = OcteliumTheme.colors
    val openURL = rememberOpenURL()
    val selected by vm.selectedDomain.collectAsStateWithLifecycle()
    var isDeleting by remember { mutableStateOf(false) }
    var signOutDomain by remember { mutableStateOf<String?>(null) }
    var isMenuOpen by remember { mutableStateOf(false) }
    var isPermissionDenied by remember { mutableStateOf(false) }

    val mutation = rememberMutation<ClusterAction>(onSuccess = { isDeleting = false }) { action ->
        when (action) {
            ClusterAction.CONNECT -> vm.connect(item.domain)
            ClusterAction.DISCONNECT -> vm.disconnect(item.domain)
            ClusterAction.DELETE -> vm.deleteDomain(item.domain)
        }
    }

    val mutationAuth = rememberMutation<Unit> {
        vm.selectDomain(item.domain)
        val op = vm.authenticateBrowser(item.domain)
        if (op.hasAction() && op.action.hasOpenURL()) {
            openURL(op.action.openURL.url)
        }
    }

    val connect = rememberConnectLauncher(
        vm = vm,
        onDenied = { isPermissionDenied = true },
        onGranted = {
            isPermissionDenied = false
            mutation.mutate(ClusterAction.CONNECT)
        },
    )

    val open = {
        vm.selectDomain(item.domain)
        onNavigateToConnection()
    }

    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .card(colors.isDark, colors.surface, if (item.domain == selected) colors.lineStrong else colors.line),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .indication(interaction, rememberFocusRing(CardShape))
                .clickable(interactionSource = interaction, indication = ripple(), onClickLabel = "Open", onClick = open)
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BrandTile(size = 40.dp, status = getDomainStatusTone(item), isStatusPulsing = isConnectionBusy(item))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = item.domain,
                        modifier = Modifier.weight(1f, fill = false),
                        color = colors.strong,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.domain == selected) {
                        Label(text = "Selected", tone = LabelTone.SKY)
                    }
                }

                FlowRow(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Label(
                        text = getAuthenticationStateLabel(item.authentication.state),
                        tone = getAuthenticationStateTone(item.authentication.state),
                        hasDot = true,
                    )
                    if (isAuthenticated(item)) {
                        Label(text = getDomainStatusLabel(item), tone = LabelTone.SLATE)
                    }
                    if (item.settings.autoConnect) {
                        Label(text = "Auto connect", tone = LabelTone.NEUTRAL)
                    }
                }
            }

            Box {
                OctIconButton(
                    icon = R.drawable.ic_ellipsis_vertical,
                    contentDescription = "More actions for ${item.domain}",
                    onClick = { isMenuOpen = true },
                )

                DropdownMenu(
                    expanded = isMenuOpen,
                    onDismissRequest = { isMenuOpen = false },
                    shape = RoundedCornerShape(12.dp),
                    containerColor = colors.surface,
                    border = BorderStroke(1.dp, colors.line),
                ) {
                    MenuItem("Open", R.drawable.ic_arrow_right) {
                        isMenuOpen = false
                        open()
                    }

                    if (isAuthenticated(item)) {
                        MenuItem("Sign out", R.drawable.ic_log_out) {
                            isMenuOpen = false
                            signOutDomain = item.domain
                        }
                    }

                    HorizontalDivider(color = colors.line)

                    MenuItem("Remove", R.drawable.ic_trash_2, isDanger = true) {
                        isMenuOpen = false
                        isDeleting = true
                    }
                }
            }
        }

        HorizontalDivider(color = colors.lineSubtle)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isAuthenticated(item)) {
                if (canDisconnect(item)) {
                    OctButton(
                        text = "Disconnect",
                        onClick = { mutation.mutate(ClusterAction.DISCONNECT) },
                        variant = ButtonVariant.OUTLINE,
                        size = ButtonSize.XS,
                        icon = R.drawable.ic_plug,
                        isLoading = mutation.isPending && mutation.variables == ClusterAction.DISCONNECT,
                    )
                } else {
                    OctButton(
                        text = "Connect",
                        onClick = { connect(item.domain) },
                        size = ButtonSize.XS,
                        icon = R.drawable.ic_plug_zap,
                        enabled = canConnect(item),
                        isLoading = mutation.isPending && mutation.variables == ClusterAction.CONNECT,
                    )
                }
            } else {
                OctButton(
                    text = "Sign in",
                    onClick = { mutationAuth.mutate(Unit) },
                    size = ButtonSize.XS,
                    icon = R.drawable.ic_log_in,
                    enabled = !isConnectionBusy(item) && !mutation.isPending,
                    isLoading = mutationAuth.isPending,
                )
            }
        }

        val error = if (!isDeleting) {
            mutation.error ?: mutationAuth.error
                ?: if (isPermissionDenied) "The VPN permission was not granted." else null
        } else {
            null
        }

        if (error != null) {
            Text(
                text = error,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                color = AlertTone.RED.getColors(colors.isDark).content,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
            )
        }
    }

    SignOutDialog(vm = vm, domain = signOutDomain, onDismiss = { signOutDomain = null })

    ConfirmDialog(
        isOpen = isDeleting,
        title = "Remove the Cluster",
        text = "Removing ${item.domain} signs out and deletes both the credentials and the locally stored settings of the Cluster.",
        confirmLabel = "Remove",
        isDanger = true,
        onConfirm = { mutation.mutate(ClusterAction.DELETE) },
        onDismiss = {
            isDeleting = false
            mutation.reset()
        },
        isPending = mutation.isPending,
        error = mutation.error,
    )
}

@Composable
private fun MenuItem(text: String, icon: Int, isDanger: Boolean = false, onClick: () -> Unit) {
    val colors = OcteliumTheme.colors
    val color = if (isDanger) AlertTone.RED.getColors(colors.isDark).content else colors.strong

    DropdownMenuItem(
        text = { Text(text = text, color = color, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) },
        leadingIcon = {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = if (isDanger) color else colors.muted,
                modifier = Modifier.size(16.dp),
            )
        },
        onClick = onClick,
    )
}
