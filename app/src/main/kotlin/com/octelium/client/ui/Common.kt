package com.octelium.client.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.octelium.client.auth.openURL
import com.octelium.client.core.domain.getActiveOperation
import com.octelium.client.core.domain.getPendingOpenURL
import com.octelium.client.core.local.getErrorMessage
import com.octelium.client.ui.components.ConfirmDialog
import com.octelium.client.ui.components.OperationBanner
import com.octelium.client.ui.components.rememberMutation
import com.octelium.client.ui.theme.OcteliumTheme
import octelium.api.client.daemon.v1.Daemonv1.DomainState

val ContentMaxWidth = 720.dp
const val PRIVACY_POLICY_URL = "https://octelium.com/legal/privacy"

@Composable
fun getScreenPadding(): Dp {
    val layout = OcteliumTheme.layout
    return when {
        layout.isTV -> 32.dp
        layout.isWide -> 24.dp
        else -> 16.dp
    }
}

@Composable
fun ScreenColumn(
    modifier: Modifier = Modifier,
    maxWidth: Dp = ContentMaxWidth,
    isCentered: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val padding = getScreenPadding()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewport = maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = maxWidth + padding * 2)
                    .fillMaxWidth()
                    .then(if (isCentered) Modifier.heightIn(min = viewport) else Modifier)
                    .padding(horizontal = padding, vertical = 20.dp),
                verticalArrangement = if (isCentered) Arrangement.Center else Arrangement.Top,
                content = content,
            )
        }
    }
}

@Composable
fun rememberOpenURL(): (String) -> Unit {
    val context = LocalContext.current
    val toolbarColor = OcteliumTheme.colors.app.toArgb()

    return remember(context, toolbarColor) {
        { url ->
            try {
                openURL(context, url, toolbarColor)
            } catch (err: Exception) {
                Toast.makeText(context, getErrorMessage(err), Toast.LENGTH_LONG).show()
            }
        }
    }
}

@Composable
fun rememberConnectLauncher(
    vm: MainViewModel,
    onDenied: () -> Unit,
    onGranted: (String) -> Unit,
): (String) -> Unit {
    val context = LocalContext.current
    val hasRequestedNotifications by vm.hasRequestedNotifications.collectAsStateWithLifecycle()
    val vpnConsent by vm.vpnConsent.collectAsStateWithLifecycle()
    var disclosureDomain by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDomain by rememberSaveable { mutableStateOf<String?>(null) }

    val vpnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val domain = pendingDomain
        pendingDomain = null

        if (result.resultCode == Activity.RESULT_OK && domain != null) {
            onGranted(domain)
        } else {
            onDenied()
        }
    }

    val requestVPN: (String) -> Unit = { domain ->
        val intent = VpnService.prepare(context)
        if (intent == null) {
            onGranted(domain)
        } else {
            pendingDomain = domain
            vpnLauncher.launch(intent)
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pendingDomain?.let(requestVPN)
    }

    val requestPermissions: (String) -> Unit = { domain ->
        val shouldRequestNotifications = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            hasRequestedNotifications == false &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

        if (shouldRequestNotifications) {
            vm.setHasRequestedNotifications()
            pendingDomain = domain
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            requestVPN(domain)
        }
    }

    val consent = rememberMutation<String>(onSuccess = { domain ->
        disclosureDomain = null
        requestPermissions(domain)
    }) { vm.acceptVpnDisclosure(it) }

    disclosureDomain?.let { domain ->
        ConfirmDialog(
            isOpen = true,
            title = "Connect to $domain",
            text = "Octelium uses Android’s VPN service to send traffic for configured routes through an encrypted " +
                "tunnel to this Cluster, including in the background.\n\n" +
                "Full DNS is on by default. It also sends DNS queries for unrelated sites from other apps to the Cluster. " +
                "You can turn it off in Settings.\n\n" +
                "The Cluster operator may log requests and DNS queries. Octelium Labs receives neither.",
            confirmLabel = "Agree and connect",
            onConfirm = { consent.mutate(domain) },
            onDismiss = {
                if (!consent.isPending) {
                    disclosureDomain = null
                    consent.reset()
                }
            },
            isPending = consent.isPending,
            error = consent.error,
        )
    }

    return { domain ->
        if (domain in vpnConsent) {
            requestPermissions(domain)
        } else {
            disclosureDomain = domain
        }
    }
}

@Composable
fun DomainOperationBanner(vm: MainViewModel, state: DomainState?) {
    val openURL = rememberOpenURL()
    val mutationCancel = rememberMutation<String> { vm.cancelOperation(it) }

    OperationBanner(
        operation = getActiveOperation(state),
        pendingURL = getPendingOpenURL(state),
        onOpenURL = openURL,
        onCancel = { mutationCancel.mutate(it) },
        isCanceling = mutationCancel.isPending,
        error = mutationCancel.error,
    )
}

@Composable
fun SignOutDialog(vm: MainViewModel, domain: String?, onDismiss: () -> Unit) {
    val mutation = rememberMutation<String>(onSuccess = { onDismiss() }) { vm.logout(it) }

    ConfirmDialog(
        isOpen = domain != null,
        title = "Sign out",
        text = "Signing out of $domain disconnects the Cluster, invalidates the Session and removes the stored credentials of this device.",
        confirmLabel = "Sign out",
        isDanger = true,
        onConfirm = { domain?.let { mutation.mutate(it) } },
        onDismiss = {
            onDismiss()
            mutation.reset()
        },
        isPending = mutation.isPending,
        error = mutation.error,
    )
}
