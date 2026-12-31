package com.octelium.client.ui

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.octelium.client.R
import com.octelium.client.core.domain.getDomainState
import com.octelium.client.core.domain.isAuthenticated
import com.octelium.client.core.prefs.ThemeMode
import com.octelium.client.core.prefs.resolveTheme
import com.octelium.client.runtime.RuntimeState
import com.octelium.client.ui.components.AlertBox
import com.octelium.client.ui.components.AlertText
import com.octelium.client.ui.components.BrandTile
import com.octelium.client.ui.components.ButtonVariant
import com.octelium.client.ui.components.ConfirmDialog
import com.octelium.client.ui.components.OctButton
import com.octelium.client.ui.connection.ConnectionScreen
import com.octelium.client.ui.diagnostics.DiagnosticsScreen
import com.octelium.client.ui.services.ServicesScreen
import com.octelium.client.ui.settings.SettingsScreen
import com.octelium.client.ui.theme.AlertTone
import com.octelium.client.ui.theme.EmphasizedEasing
import com.octelium.client.ui.theme.LocalWindowLayout
import com.octelium.client.ui.theme.OcteliumTheme
import com.octelium.client.ui.theme.PlusJakartaSans
import com.octelium.client.ui.theme.WindowLayout
import com.octelium.client.ui.theme.isTV
import android.graphics.Color as AndroidColor

object Routes {
    const val CONNECTION = "connection"
    const val SERVICES = "services"
    const val SETTINGS = "settings"
    const val DIAGNOSTICS = "diagnostics"
}

const val SETTINGS_CLUSTER = "settings#cluster"
const val SETTINGS_CLUSTERS = "settings#clusters"

@Composable
fun OcteliumUI(vm: MainViewModel) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val isDark = resolveTheme(prefs?.theme ?: ThemeMode.SYSTEM, isSystemInDarkTheme())
    val context = LocalContext.current

    DisposableEffect(isDark) {
        val style = if (isDark) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        (context as? ComponentActivity)?.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose {}
    }

    OcteliumTheme(isDark = isDark) {
        Surface(modifier = Modifier.fillMaxSize(), color = OcteliumTheme.colors.app) {
            val runtime by vm.runtimeState.collectAsStateWithLifecycle()

            AnimatedContent(
                targetState = runtime,
                contentKey = { it::class },
                transitionSpec = { fadeIn(tween(280, delayMillis = 60)) togetherWith fadeOut(tween(160)) },
                label = "runtime",
            ) { state ->
                when (state) {
                    RuntimeState.Loading -> SplashScreen()
                    is RuntimeState.Failed -> StartupErrorScreen(vm, state)
                    is RuntimeState.Ready -> MainScaffold(vm)
                }
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    val colors = OcteliumTheme.colors
    val isReduced = OcteliumTheme.isReducedMotion

    val breath = if (!isReduced) {
        rememberInfiniteTransition(label = "splash").animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(tween(1400, easing = EmphasizedEasing), RepeatMode.Reverse),
            label = "splash",
        )
    } else {
        null
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BrandTile(
            size = 88.dp,
            modifier = Modifier.graphicsLayer {
                val scale = breath?.value ?: 1f
                scaleX = scale
                scaleY = scale
            },
        )
        Spacer(modifier = Modifier.height(32.dp))
        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.faint, strokeWidth = 2.dp)
    }
}

@Composable
private fun StartupErrorScreen(vm: MainViewModel, state: RuntimeState.Failed) {
    val colors = OcteliumTheme.colors
    var isConfirmingReset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BrandTile(size = 76.dp)

        Text(
            text = "Octelium could not start",
            modifier = Modifier.padding(top = 28.dp),
            color = colors.strong,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            letterSpacing = (-0.02).em,
            textAlign = TextAlign.Center,
        )

        AlertBox(
            tone = AlertTone.RED,
            modifier = Modifier
                .padding(top = 20.dp)
                .widthIn(max = 480.dp),
            icon = R.drawable.ic_triangle_alert,
        ) {
            AlertText(text = state.message)
        }

        Row(
            modifier = Modifier.padding(top = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OctButton(text = "Try again", onClick = vm::retryStart, icon = R.drawable.ic_refresh_cw)

            if (state.isResettable) {
                OctButton(
                    text = "Reset local state",
                    onClick = { isConfirmingReset = true },
                    variant = ButtonVariant.OUTLINE,
                    isDanger = true,
                )
            }
        }
    }

    ConfirmDialog(
        isOpen = isConfirmingReset,
        title = "Reset the local state",
        text = "Resetting removes every stored Cluster domain, its credentials and its settings from this device. You will have to sign in again.",
        confirmLabel = "Reset",
        isDanger = true,
        onConfirm = {
            isConfirmingReset = false
            vm.resetState()
        },
        onDismiss = { isConfirmingReset = false },
    )
}

private data class NavItem(
    val route: String,
    val title: String,
    @DrawableRes val icon: Int,
)

private fun AnimatedContentTransitionScope<NavBackStackEntry>.getEnterTransition(isReduced: Boolean): EnterTransition {
    if (isReduced) {
        return fadeIn(tween(150))
    }

    if (targetState.destination.route == Routes.DIAGNOSTICS) {
        return fadeIn(tween(220)) + slideInHorizontally(tween(360, easing = EmphasizedEasing)) { it / 6 }
    }

    return fadeIn(tween(240, delayMillis = 40, easing = EmphasizedEasing)) +
        slideInVertically(tween(320, easing = EmphasizedEasing)) { it / 40 } +
        scaleIn(tween(320, easing = EmphasizedEasing), initialScale = 0.99f)
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.getExitTransition(isReduced: Boolean): ExitTransition {
    if (!isReduced && initialState.destination.route == Routes.DIAGNOSTICS) {
        return fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { it / 6 }
    }

    return fadeOut(tween(if (isReduced) 150 else 120))
}

@Composable
private fun MainScaffold(vm: MainViewModel) {
    val colors = OcteliumTheme.colors
    val isReduced = OcteliumTheme.isReducedMotion
    val configuration = LocalConfiguration.current
    val navController = rememberNavController()
    val status by vm.status.collectAsStateWithLifecycle()
    val domain by vm.selectedDomain.collectAsStateWithLifecycle()
    val isAuthenticated = isAuthenticated(getDomainState(status, domain))

    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: Routes.CONNECTION
    val isSettings = route == Routes.SETTINGS || route == Routes.DIAGNOSTICS

    var requestedSection by remember { mutableStateOf<String?>(null) }

    val items = listOfNotNull(
        NavItem(
            Routes.CONNECTION,
            if (isAuthenticated) "Connection" else "Sign in",
            if (isAuthenticated) R.drawable.ic_shield_check else R.drawable.ic_log_in,
        ),
        if (isAuthenticated) NavItem(Routes.SERVICES, "Services", R.drawable.ic_layout_grid) else null,
        NavItem(Routes.SETTINGS, "Settings", R.drawable.ic_settings),
    )

    val navigate: (String) -> Unit = { target ->
        val route = if (target.startsWith("${Routes.SETTINGS}#")) {
            requestedSection = target.substringAfter("#")
            Routes.SETTINGS
        } else {
            target
        }

        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val layout = WindowLayout(width = maxWidth, height = maxHeight, isTV = isTV(configuration))

        CompositionLocalProvider(LocalWindowLayout provides layout) {
            Scaffold(
                modifier = if (layout.isTV) Modifier.padding(horizontal = 24.dp, vertical = 12.dp) else Modifier,
                containerColor = colors.app,
                topBar = {
                    TopBar(
                        vm = vm,
                        route = route,
                        onNavigate = navigate,
                        onClose = if (isSettings) ({ navController.popBackStack() }) else null,
                    )
                },
                bottomBar = {
                    if (!layout.isWide && isAuthenticated && !isSettings) {
                        BottomBar(route, items.filter { it.route != Routes.SETTINGS }, navigate)
                    }
                },
            ) { padding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .consumeWindowInsets(padding),
                ) {
                    if (layout.isWide) {
                        SideRail(route, items, navigate)
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.CONNECTION,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .imePadding(),
                        enterTransition = { getEnterTransition(isReduced) },
                        exitTransition = { getExitTransition(isReduced) },
                        popEnterTransition = { fadeIn(tween(if (isReduced) 150 else 220)) },
                        popExitTransition = { getExitTransition(isReduced) },
                    ) {
                        composable(Routes.CONNECTION) {
                            ConnectionScreen(vm, onNavigate = navigate)
                        }

                        composable(Routes.SERVICES) {
                            ServicesScreen(vm, onNavigateToConnection = { navigate(Routes.CONNECTION) })
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                vm = vm,
                                requestedSection = requestedSection,
                                onRequestedSectionConsumed = { requestedSection = null },
                                onNavigateToConnection = { navigate(Routes.CONNECTION) },
                                onNavigateToDiagnostics = { navController.navigate(Routes.DIAGNOSTICS) },
                            )
                        }

                        composable(Routes.DIAGNOSTICS) {
                            DiagnosticsScreen(vm)
                        }
                    }
                }
            }
        }
    }
}

private fun isNavItemSelected(current: String?, item: NavItem): Boolean =
    current == item.route || (current == Routes.DIAGNOSTICS && item.route == Routes.SETTINGS)

@Composable
private fun BottomBar(route: String, items: List<NavItem>, navigate: (String) -> Unit) {
    val colors = OcteliumTheme.colors

    Column(modifier = Modifier.navigationBarsPadding().padding(horizontal = 25.dp)) {
        HorizontalDivider(color = colors.line)

        Row(modifier = Modifier.fillMaxWidth().selectableGroup()) {
            for (itm in items) {
                val isSelected = route == itm.route
                val color = if (isSelected) colors.strong else colors.muted
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { navigate(itm.route) })
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        painter = painterResource(itm.icon),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = itm.title,
                        color = color,
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun SideRail(route: String, items: List<NavItem>, navigate: (String) -> Unit) {
    val colors = OcteliumTheme.colors

    Row {
        NavigationRail(
            containerColor = colors.app,
            windowInsets = WindowInsets(0),
            modifier = Modifier
                .fillMaxHeight()
                .width(96.dp)
                .padding(top = 12.dp),
        ) {
            for (itm in items) {
                val isSelected = isNavItemSelected(route, itm)

                NavigationRailItem(
                    selected = isSelected,
                    onClick = { navigate(itm.route) },
                    modifier = Modifier.padding(vertical = 4.dp),
                    icon = {
                        Icon(painter = painterResource(itm.icon), contentDescription = null, modifier = Modifier.size(21.dp))
                    },
                    label = {
                        Text(
                            text = itm.title,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = colors.inverseFg,
                        selectedTextColor = colors.strong,
                        indicatorColor = colors.inverse,
                        unselectedIconColor = colors.muted,
                        unselectedTextColor = colors.muted,
                    ),
                )
            }
        }

        VerticalDivider(color = colors.line)
    }
}

@Composable
private fun TopBar(vm: MainViewModel, route: String, onNavigate: (String) -> Unit, onClose: (() -> Unit)?) {
    val colors = OcteliumTheme.colors
    val layout = OcteliumTheme.layout
    val status by vm.status.collectAsStateWithLifecycle()
    val selected by vm.selectedDomain.collectAsStateWithLifecycle()
    val current = getDomainState(status, selected)

    var isAccountOpen by remember(selected, isAuthenticated(current)) { mutableStateOf(false) }
    var signOutDomain by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.background(colors.app).statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (layout.isShort) 52.dp else 68.dp)
                .padding(start = 25.dp, end = 19.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.logo_wordmark),
                contentDescription = "Octelium",
                colorFilter = ColorFilter.tint(if (colors.isDark) Color.White else Color.Black),
                modifier = Modifier.width(117.dp),
            )

            Spacer(modifier = Modifier.weight(1f))

            if (route != Routes.SERVICES && selected != null && (layout.isWide || (route != Routes.CONNECTION && layout.width >= 380.dp))) {
                StatusPill(state = current, onClick = { onNavigate(Routes.CONNECTION) })
            }

            val domain = selected
            if (!layout.isWide) {
                IconButton(onClick = onClose ?: { onNavigate(Routes.SETTINGS) }) {
                    Icon(
                        painter = painterResource(if (onClose != null) R.drawable.ic_x else R.drawable.ic_settings),
                        contentDescription = if (onClose != null) "Close" else "Settings",
                        tint = colors.strong,
                        modifier = Modifier
                            .size(40.dp)
                            .background(colors.surface, CircleShape)
                            .border(1.dp, colors.line, CircleShape)
                            .padding(10.dp),
                    )
                }
            } else if (domain != null && isAuthenticated(current)) {
                AccountButton(vm, domain, onClick = { isAccountOpen = true })
            }
        }
    }

    val domain = selected
    if (isAccountOpen && domain != null && isAuthenticated(current)) {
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
