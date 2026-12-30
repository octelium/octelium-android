package com.octelium.client.ui.connection

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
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
import com.octelium.client.ui.components.BrandTile
import com.octelium.client.ui.components.ButtonSize
import com.octelium.client.ui.components.OctButton
import com.octelium.client.ui.components.OctTextField
import com.octelium.client.ui.components.Reveal
import com.octelium.client.ui.components.SectionCard
import com.octelium.client.ui.components.TextLinkButton
import com.octelium.client.ui.components.card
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
    val status by vm.status.collectAsStateWithLifecycle()
    val state = getDomainState(status, domain)
    val isBusy = isConnectionBusy(state) || isOperationActive(state?.lastOperation)

    var domainInput by rememberSaveable { mutableStateOf("") }

    val mutation = rememberMutation<Unit>(onSuccess = { domainInput = "" }) {
        val target = normalizeDomain(domain ?: domainInput)
        validateDomain(target)?.let { throw IllegalArgumentException(it) }

        val op = vm.authenticateBrowser(target)

        if (op.state == Operation.State.WAITING_FOR_USER && op.hasAction() && op.action.hasOpenURL()) {
            openURL(op.action.openURL.url)
        }

        onSuccess(op.domain.ifEmpty { target })
    }

    val layout = OcteliumTheme.layout
    val isSideBySide = !isCompact && layout.isWide && layout.isShort
    val privacy: @Composable () -> Unit = {
        Text(
            text = "Your Cluster or identity provider verifies sign-in. Your Cluster uses your IP address, device name, " +
                "OS and app-generated device ID for access control. Session tokens are encrypted on this device. " +
                "Octelium Labs receives none of this data.",
            modifier = Modifier.padding(top = 12.dp),
            color = colors.muted,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        )
        TextLinkButton(text = "Privacy policy", onClick = { openURL(PRIVACY_POLICY_URL) })
    }

    val form: @Composable ColumnScope.() -> Unit = {
        if (domain == null) {
            OctTextField(
                value = domainInput,
                onValueChange = {
                    domainInput = it
                    mutation.reset()
                },
                label = "Cluster domain",
                placeholder = "example.com",
                leadingIcon = R.drawable.ic_globe,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go,
                onImeAction = { mutation.mutate(Unit) },
            )
        }

        AnimatedVisibility(
            visible = mutation.error != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            AlertBox(
                tone = AlertTone.RED,
                modifier = Modifier.padding(top = if (domain == null) 14.dp else 0.dp),
                title = "Could not start sign in",
                icon = R.drawable.ic_circle_alert,
            ) {
                AlertText(text = mutation.error.orEmpty())
            }
        }

        if (!isSideBySide) {
            privacy()
        }

        OctButton(
            text = "Continue in browser",
            onClick = { mutation.mutate(Unit) },
            modifier = Modifier.padding(top = 8.dp),
            size = ButtonSize.LG,
            icon = R.drawable.ic_log_in,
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

    val heading: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title ?: if (domain != null) "Sign in to $domain" else "Welcome to Octelium",
                modifier = Modifier.padding(top = 8.dp),
                color = colors.strong,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                letterSpacing = (-0.02).em,
                textAlign = TextAlign.Center,
            )

            Text(
                text = description ?: if (domain != null) {
                    "Continue in your browser to renew the Session of this Cluster."
                } else {
                    "Enter your Cluster domain to securely sign in and connect this device."
                },
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = 400.dp),
                color = colors.muted,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center,
            )
        }
    }

    val card: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .card(colors.isDark, colors.surface, colors.line)
                .padding(20.dp),
            content = form,
        )
    }

    val hint: @Composable () -> Unit = {
        Row(
            modifier = Modifier.widthIn(max = 400.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_shield_check),
                contentDescription = null,
                tint = colors.faint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "Signing in opens the Cluster Portal in your browser",
                color = colors.faint,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
            )
        }
    }

    if (isSideBySide) {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Reveal(index = 0) { heading() }
                privacy()
            }

            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Reveal(index = 2) { card() }
                Reveal(index = 3, modifier = Modifier.padding(top = 16.dp)) { hint() }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Reveal(index = 0) { SignInHero() }
        Reveal(index = 1) { heading() }
        Reveal(index = 2, modifier = Modifier.padding(top = 28.dp)) { card() }
        Reveal(index = 3, modifier = Modifier.padding(top = 18.dp)) { hint() }
    }
}

@Composable
private fun SignInHero(heroSize: Dp = 176.dp) {
    val colors = OcteliumTheme.colors
    val isReduced = OcteliumTheme.isReducedMotion

    val breath = if (!isReduced) {
        rememberInfiniteTransition(label = "aura").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Reverse),
            label = "aura",
        )
    } else {
        null
    }

    val aura = if (colors.isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF475569).copy(alpha = 0.16f)
    val ring = colors.line

    Box(
        modifier = Modifier
            .size(heroSize)
            .drawBehind {
                val b = breath?.value ?: 0.5f
                val radius = size.minDimension / 2

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(aura.copy(alpha = aura.alpha * (0.7f + 0.3f * b)), Color.Transparent),
                        radius = radius * (0.85f + 0.15f * b),
                    ),
                    radius = radius,
                )
                drawCircle(color = ring, radius = radius * 0.56f, style = Stroke(1.dp.toPx()))
                drawCircle(color = ring.copy(alpha = ring.alpha * 0.5f), radius = radius * 0.8f, style = Stroke(1.dp.toPx()))
            },
        contentAlignment = Alignment.Center,
    ) {
        BrandTile(size = heroSize * 0.43f)
    }
}
