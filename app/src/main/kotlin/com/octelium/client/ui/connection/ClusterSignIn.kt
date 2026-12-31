package com.octelium.client.ui.connection

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.octelium.client.R
import com.octelium.client.core.domain.getDomainState
import com.octelium.client.core.domain.isConnectionBusy
import com.octelium.client.core.domain.isOperationActive
import com.octelium.client.core.domain.normalizeDomain
import com.octelium.client.core.domain.validateDomain
import com.octelium.client.ui.MainViewModel
import com.octelium.client.ui.PRIVACY_POLICY_URL
import com.octelium.client.ui.components.AlertBox
import com.octelium.client.ui.components.AlertText
import com.octelium.client.ui.components.ButtonShape
import com.octelium.client.ui.components.ButtonSize
import com.octelium.client.ui.components.OctButton
import com.octelium.client.ui.components.OctTextField
import com.octelium.client.ui.components.SectionCard
import com.octelium.client.ui.components.TextLinkButton
import com.octelium.client.ui.components.rememberMutation
import com.octelium.client.ui.rememberOpenURL
import com.octelium.client.ui.theme.AlertTone
import com.octelium.client.ui.theme.OcteliumTheme
import octelium.api.client.daemon.v1.Daemonv1.Operation

@Composable
fun ClusterSignIn(
    vm: MainViewModel,
    modifier: Modifier = Modifier,
    domain: String? = null,
    isCompact: Boolean = false,
    title: String? = null,
    description: String? = null,
    onSuccess: (String) -> Unit = {},
) {
    val colors = OcteliumTheme.colors
    val openURL = rememberOpenURL()
    val focus = LocalFocusManager.current
    val status by vm.status.collectAsStateWithLifecycle()
    val state = getDomainState(status, domain)
    val isBusy = isConnectionBusy(state) || isOperationActive(state?.lastOperation)

    var domainInput by rememberSaveable { mutableStateOf("") }
    var isPrivacyOpen by rememberSaveable { mutableStateOf(false) }

    val mutation = rememberMutation<Unit>(onSuccess = { domainInput = "" }) {
        val target = normalizeDomain(domain ?: domainInput)
        validateDomain(target)?.let { throw IllegalArgumentException(it) }

        val op = vm.authenticateBrowser(target)

        if (op.state == Operation.State.WAITING_FOR_USER && op.hasAction() && op.action.hasOpenURL()) {
            openURL(op.action.openURL.url)
        }

        onSuccess(op.domain.ifEmpty { target })
    }

    val submit = {
        if (!isBusy && !mutation.isPending) {
            focus.clearFocus()
            mutation.mutate(Unit)
        }
    }

    val form: @Composable ColumnScope.() -> Unit = {
        if (domain == null) {
            DomainLabel()
            OctTextField(
                value = domainInput,
                onValueChange = {
                    domainInput = it
                    mutation.reset()
                },
                placeholder = "access.example.com",
                leadingIcon = R.drawable.ic_globe,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go,
                onImeAction = submit,
                isLarge = !isCompact,
            )
        }

        AnimatedVisibility(visible = mutation.error != null) {
            AlertBox(
                tone = AlertTone.RED,
                modifier = Modifier.padding(top = if (domain == null) 14.dp else 0.dp),
                title = "Could not start sign in",
                icon = R.drawable.ic_circle_alert,
            ) {
                AlertText(text = mutation.error.orEmpty())
            }
        }

        if (isCompact) {
            PrivacyDetails()
            PrivacyPolicy()
        }

        val shadow = Shadow(
            radius = 14.dp,
            spread = (-5).dp,
            offset = DpOffset(0.dp, 8.dp),
            color = if (colors.isDark) Color(0x20FFFFFF) else Color(0x500F172A),
        )
        OctButton(
            text = "Continue in browser",
            onClick = submit,
            modifier = if (isCompact) {
                Modifier.padding(top = 8.dp)
            } else {
                Modifier.padding(top = 16.dp).height(54.dp).dropShadow(CircleShape, shadow)
            },
            size = ButtonSize.LG,
            shape = if (isCompact) ButtonShape else CircleShape,
            trailingIcon = R.drawable.ic_arrow_up_right,
            fullWidth = true,
            isLoading = mutation.isPending,
            enabled = !mutation.isPending && !isBusy,
        )
    }

    if (isCompact) {
        SectionCard(
            modifier = modifier,
            title = title ?: "Add a Cluster",
            description = description,
            icon = R.drawable.ic_plus,
            content = form,
        )
        return
    }

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = form)
        TextLinkButton(
            text = "What data is shared?",
            onClick = { isPrivacyOpen = !isPrivacyOpen },
            modifier = Modifier.padding(top = 14.dp).semantics {
                stateDescription = if (isPrivacyOpen) "Expanded" else "Collapsed"
            },
            icon = R.drawable.ic_shield_check,
            trailingIcon = R.drawable.ic_chevron_down,
            iconRotation = if (isPrivacyOpen) 180f else 0f,
        )
        AnimatedVisibility(visible = isPrivacyOpen) {
            PrivacyDetails()
        }
    }
}

@Composable
private fun DomainLabel() {
    val colors = OcteliumTheme.colors
    var isHelpOpen by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .clickable(role = Role.Button, onClickLabel = "Cluster domain help") { isHelpOpen = !isHelpOpen }
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text(text = "Cluster domain", color = colors.strong, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Icon(
            painter = painterResource(R.drawable.ic_circle_help),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(14.dp),
        )
    }

    AnimatedVisibility(visible = isHelpOpen) {
        Text(
            text = "Enter the domain your organization gave you, such as access.example.com. Leave out https:// and any path.",
            modifier = Modifier.padding(bottom = 12.dp),
            color = colors.muted,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        )
    }
}

@Composable
private fun PrivacyDetails() {
    Text(
        text = "Your Cluster uses your IP address, device name, OS and app-generated device ID for access control. " +
            "Session tokens are encrypted on this device. Octelium Labs receives none of this data.",
        modifier = Modifier.padding(top = 12.dp),
        color = OcteliumTheme.colors.muted,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    )
}

@Composable
internal fun PrivacyPolicy(modifier: Modifier = Modifier) {
    val openURL = rememberOpenURL()
    TextLinkButton(
        text = "Privacy policy",
        onClick = { openURL(PRIVACY_POLICY_URL) },
        modifier = modifier,
        trailingIcon = R.drawable.ic_external_link,
    )
}
