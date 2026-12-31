package com.octelium.client.ui.services

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.octelium.client.R
import com.octelium.client.core.cluster.SERVICE_TYPES
import com.octelium.client.core.cluster.getServiceHostname
import com.octelium.client.core.cluster.getServicePublicURL
import com.octelium.client.core.cluster.getServiceTypeByKey
import com.octelium.client.core.cluster.getServiceTypeInfo
import com.octelium.client.core.cluster.isServiceWebBrowsable
import com.octelium.client.core.cluster.matchesNamespace
import com.octelium.client.core.cluster.printResourceNameWithDisplay
import com.octelium.client.core.cluster.tokenizeQuery
import com.octelium.client.core.domain.canConnect
import com.octelium.client.core.domain.getDomainState
import com.octelium.client.core.domain.isAuthenticated
import com.octelium.client.core.domain.isConnected
import com.octelium.client.core.domain.isConnectionBusy
import com.octelium.client.ui.ContentMaxWidth
import com.octelium.client.ui.DomainOperationBanner
import com.octelium.client.ui.MainViewModel
import com.octelium.client.ui.components.ButtonSize
import com.octelium.client.ui.components.ButtonVariant
import com.octelium.client.ui.components.CountBadge
import com.octelium.client.ui.components.EmptyState
import com.octelium.client.ui.components.ErrorState
import com.octelium.client.ui.components.FilterChip
import com.octelium.client.ui.components.IconTile
import com.octelium.client.ui.components.Notice
import com.octelium.client.ui.components.OctButton
import com.octelium.client.ui.components.OctIconButton
import com.octelium.client.ui.components.ResourceListSkeleton
import com.octelium.client.ui.components.SearchField
import com.octelium.client.ui.components.StatusDot
import com.octelium.client.ui.components.TextLinkButton
import com.octelium.client.ui.components.rememberFocusRing
import com.octelium.client.ui.components.rememberMutation
import com.octelium.client.ui.getDomainStatusLabel
import com.octelium.client.ui.getDomainStatusTone
import com.octelium.client.ui.getScreenPadding
import com.octelium.client.ui.rememberConnectLauncher
import com.octelium.client.ui.rememberOpenURL
import com.octelium.client.ui.theme.AlertTone
import com.octelium.client.ui.theme.OcteliumTheme
import com.octelium.client.ui.theme.Palette
import com.octelium.client.ui.theme.PlusJakartaSans
import octelium.api.client.daemon.v1.Daemonv1.DomainState
import octelium.api.main.user.v1.Userv1
import java.util.Locale
import kotlinx.coroutines.delay

private enum class FilterSheet {
    NAMESPACE,
    TYPE,
}

@Composable
fun ServicesScreen(vm: MainViewModel, onNavigateToConnection: () -> Unit) {
    val status by vm.status.collectAsStateWithLifecycle()
    val domain by vm.selectedDomain.collectAsStateWithLifecycle()
    val state = getDomainState(status, domain)
    val selected = domain

    if (selected == null || !isAuthenticated(state)) {
        Column(modifier = Modifier.padding(getScreenPadding())) {
            EmptyState(
                title = if (selected == null) "Set up your Cluster" else "Sign in to $selected",
                message = if (selected == null) {
                    "Add your primary domain to browse the Services available to you."
                } else {
                    "The Cluster resources are read directly from the Cluster API using your Session."
                },
                icon = if (selected == null) R.drawable.ic_shield else R.drawable.ic_log_in,
                action = {
                    OctButton(text = if (selected == null) "Get started" else "Sign in again", onClick = onNavigateToConnection)
                },
            )
        }
        return
    }

    key(selected) {
        ProvideTextStyle(TextStyle(fontFamily = PlusJakartaSans, letterSpacing = (-0.1).sp)) {
            ServiceList(vm, selected, state, onNavigateToConnection)
        }
    }
}

private fun serviceKey(item: Userv1.Service): String = item.metadata.uid.ifEmpty { item.metadata.name }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceList(vm: MainViewModel, domain: String, domainState: DomainState?, onNavigateToConnection: () -> Unit) {
    val svm: ServicesViewModel = viewModel(
        key = "services-$domain",
        factory = viewModelFactory {
            initializer { ServicesViewModel(vm.cluster, domain) }
        },
    )

    val state by svm.state.collectAsStateWithLifecycle()
    val filter by svm.filter.collectAsStateWithLifecycle()
    val namespaces by svm.namespaces.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val layout = OcteliumTheme.layout
    val isReduced = OcteliumTheme.isReducedMotion

    var sheet by rememberSaveable { mutableStateOf<FilterSheet?>(null) }
    var selectedID by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = selectedID?.let { id -> state.items.find { serviceKey(it) == id } }

    LaunchedEffect(selectedID, selected, state.isLoading) {
        if (selected == null && !state.isLoading) {
            selectedID = null
        }
    }

    val count = state.totalCount?.takeIf { it > 0 } ?: state.items.size.takeIf {
        !state.hasMore && (it > 0 || (!state.isLoading && state.error == null))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isWide = maxWidth >= 760.dp && !layout.isShort
        val padding = if (isWide) 40.dp else if (maxWidth < 380.dp) 16.dp else 25.dp
        val width = minOf((maxWidth - padding * 2).coerceAtLeast(0.dp), if (isWide) 1080.dp else ContentMaxWidth)
        val header: @Composable () -> Unit = {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                DomainOperationBanner(vm, domainState)
                ServiceHeader(vm, domain, domainState, count, state.isRefreshing, onNavigateToConnection, svm::refresh)
            }
        }
        val controls: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OcteliumTheme.colors.app)
                    .padding(bottom = if (isWide) 24.dp else 12.dp),
            ) {
                ServiceFilters(svm, filter, isWide) {
                    focus.clearFocus()
                    sheet = it
                }
                if (state.error != null && state.items.isNotEmpty()) {
                    Notice(
                        modifier = Modifier.padding(top = 12.dp),
                        title = "Could not update services",
                        tone = AlertTone.ORANGE,
                        content = state.error.orEmpty(),
                        actions = { OctButton(text = "Try again", onClick = svm::refresh) },
                    )
                }
            }
        }

        BackHandler(enabled = isWide && selected != null) { selectedID = null }

        Column(modifier = Modifier.width(width)) {
            if (isWide) {
                header()
                controls()
            }

            Row(modifier = Modifier.fillMaxSize()) {
                ServiceResults(
                    svm = svm,
                    state = state,
                    domain = domain,
                    filter = filter,
                    selected = selected.takeIf { isWide },
                    header = if (isWide) null else header,
                    controls = if (isWide) null else controls,
                    modifier = Modifier.weight(1f),
                    onSelect = {
                        focus.clearFocus()
                        selectedID = serviceKey(it)
                    },
                )

                if (isWide) {
                    AnimatedContent(
                        targetState = selected,
                        contentKey = { it?.let(::serviceKey) },
                        transitionSpec = {
                            if (isReduced) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                (fadeIn(tween(160)) togetherWith fadeOut(tween(160)))
                                    .using(SizeTransform { _, _ -> spring(dampingRatio = 1f, stiffness = 420f) })
                            }
                        },
                        label = "service details",
                    ) { item ->
                        if (item != null) {
                            ServiceDetails(
                                item = item,
                                domain = domain,
                                isWide = true,
                                modifier = Modifier.width((width + 24.dp) / 2).padding(start = 24.dp, bottom = 20.dp),
                                onDismiss = { selectedID = null },
                                onFilterNamespace = svm::setNamespace,
                                onFilterType = svm::setType,
                            )
                        } else {
                            Spacer(modifier = Modifier.size(0.dp))
                        }
                    }
                }
            }
        }

        if (!isWide && selected != null) {
            ServiceSheet(onDismiss = { selectedID = null }) { close ->
                ServiceDetails(
                    item = selected,
                    domain = domain,
                    isWide = false,
                    onDismiss = close,
                    onFilterNamespace = svm::setNamespace,
                    onFilterType = svm::setType,
                )
            }
        }
    }

    when (sheet) {
        FilterSheet.NAMESPACE -> FilterSheetContent(
            title = "Namespace",
            icon = R.drawable.ic_layers,
            options = namespaces.map { FilterOption(it.metadata.name, printResourceNameWithDisplay(it.metadata)) },
            isSearchable = namespaces.size > 8,
            matches = { opt, query -> namespaces.find { it.metadata.name == opt.value }?.let { matchesNamespace(it, query) } ?: false },
            allLabel = "All namespaces",
            value = filter.namespace,
            onSelect = svm::setNamespace,
            onDismiss = { sheet = null },
        )

        FilterSheet.TYPE -> FilterSheetContent(
            title = "Type",
            icon = R.drawable.ic_funnel,
            options = SERVICE_TYPES.map {
                FilterOption(it.key, it.label, getServiceTypeStyle(it.type).icon, getServiceTypeStyle(it.type).palette)
            },
            allLabel = "All types",
            value = filter.typeKey,
            onSelect = svm::setType,
            onDismiss = { sheet = null },
        )

        null -> {}
    }
}

@Composable
private fun ServiceResults(
    svm: ServicesViewModel,
    state: ServicesState,
    domain: String,
    filter: ServicesFilter,
    selected: Userv1.Service?,
    header: (@Composable () -> Unit)?,
    controls: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    onSelect: (Userv1.Service) -> Unit,
) {
    val isReduced = OcteliumTheme.isReducedMotion
    val pinControls = !OcteliumTheme.layout.isShort
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 4
        }
    }

    LaunchedEffect(shouldLoadMore, state.items.size) {
        if (shouldLoadMore) {
            svm.loadMore()
        }
    }

    val tokens = tokenizeQuery(filter.search)

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = svm::refresh,
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            if (header != null && controls != null) {
                item(key = "header") { header() }
                if (pinControls) {
                    stickyHeader(key = "controls") { controls() }
                } else {
                    item(key = "controls") { controls() }
                }
            }

            if (state.items.isEmpty()) {
                item(key = "empty") {
                    ServiceListPlaceholder(state, filter.activeCount > 0, filter.search, svm)
                }
            } else {
                itemsIndexed(state.items, key = { _, itm -> "service-${serviceKey(itm)}" }) { index, itm ->
                    ServiceItem(
                        item = itm,
                        domain = domain,
                        tokens = tokens,
                        isFirst = index == 0,
                        isLast = index == state.items.lastIndex,
                        isSelected = selected == itm,
                        modifier = if (isReduced) Modifier else Modifier.animateItem(
                            fadeInSpec = tween(160),
                            placementSpec = spring(dampingRatio = 1f, stiffness = 420f),
                            fadeOutSpec = tween(160),
                        ),
                        onClick = { onSelect(itm) },
                    )
                }
            }

            if (state.isLoadingMore) {
                item(key = "more") {
                    Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = OcteliumTheme.colors.muted, strokeWidth = 2.dp)
                    }
                }
            }
        }

        if (state.isLoading && state.items.isNotEmpty()) {
            var showProgress by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(350)
                showProgress = true
            }
            if (showProgress) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = OcteliumTheme.colors.muted)
            }
        }
    }
}

@Composable
private fun ServiceListPlaceholder(state: ServicesState, hasFilters: Boolean, search: String, svm: ServicesViewModel) {
    when {
        state.isLoading -> ResourceListSkeleton()
        state.error != null -> ErrorState(
            title = "Unable to load the Services",
            message = "The Cluster API could not be reached. Check that you are still signed in. ${state.error}",
            onRetry = svm::refresh,
        )

        else -> EmptyState(
            title = if (hasFilters) "No matching Services" else "No Service",
            message = when {
                search.isNotBlank() -> "Nothing matched “${search.trim()}”. Try another name, Namespace or type."
                hasFilters -> "No Service matches the current filters."
                else -> "You are not authorized to access any Service yet."
            },
            icon = if (hasFilters) R.drawable.ic_search_x else R.drawable.ic_panel_top,
            action = if (hasFilters) {
                {
                    OctButton(
                        text = "Clear filters",
                        onClick = svm::clearFilters,
                        variant = ButtonVariant.DEFAULT,
                        icon = R.drawable.ic_filter_x,
                    )
                }
            } else {
                null
            },
        )
    }
}

@Composable
private fun ServiceHeader(
    vm: MainViewModel,
    domain: String,
    domainState: DomainState?,
    count: Int?,
    isRefreshing: Boolean,
    onNavigateToConnection: () -> Unit,
    onRefresh: () -> Unit,
) {
    val colors = OcteliumTheme.colors
    val isConnected = isConnected(domainState)
    val tone = getDomainStatusTone(domainState)
    var isPermissionDenied by remember { mutableStateOf(false) }
    val mutation = rememberMutation<String> { vm.connect(it) }
    val connect = rememberConnectLauncher(
        vm = vm,
        onDenied = { isPermissionDenied = true },
        onGranted = {
            isPermissionDenied = false
            mutation.mutate(it)
        },
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Services",
            color = colors.strong,
            fontWeight = FontWeight.Bold,
            fontSize = 31.sp,
            lineHeight = 39.sp,
            letterSpacing = (-0.04).em,
        )

        if (count != null) {
            CountBadge(count = String.format(Locale.ROOT, "%,d", count))
        }

        Spacer(modifier = Modifier.weight(1f))

        if (canConnect(domainState)) {
            OctButton(
                text = "Connect",
                onClick = { connect(domain) },
                shape = CircleShape,
                isLoading = mutation.isPending,
            )
        } else {
            OctIconButton(
                icon = R.drawable.ic_refresh_cw,
                contentDescription = "Refresh the Services",
                onClick = onRefresh,
                size = 40.dp,
                iconSize = 19.dp,
                enabled = !isRefreshing,
            )
        }
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClickLabel = "Open the Connection", onClick = onNavigateToConnection)
            .padding(start = 3.dp, top = 7.dp, bottom = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusDot(tone = tone, size = 7.dp, pulse = isConnectionBusy(domainState))
        Text(
            text = getDomainStatusLabel(domainState),
            color = if (isConnected) Palette.EMERALD.getColors(colors.isDark).content else colors.muted,
            fontSize = 13.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Box(modifier = Modifier.size(3.dp).background(colors.faint, CircleShape))
        Text(
            text = domain,
            color = colors.muted,
            fontSize = 13.sp,
            lineHeight = 21.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    val error = mutation.error ?: if (isPermissionDenied) "The VPN permission was not granted." else null
    if (!isConnected && error != null) {
        Text(text = error, color = AlertTone.RED.getColors(colors.isDark).content, fontWeight = FontWeight.Medium, fontSize = 13.sp)
    }
}

@Composable
private fun ServiceFilters(
    svm: ServicesViewModel,
    filter: ServicesFilter,
    isWide: Boolean,
    onOpen: (FilterSheet) -> Unit,
) {
    val typeInfo = getServiceTypeByKey(filter.typeKey)
    val chips: @Composable (Modifier) -> Unit = { modifier ->
        Row(
            modifier = modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(if (isWide) 14.dp else 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                label = "Namespace",
                value = filter.namespace,
                icon = R.drawable.ic_layers,
                onClick = { onOpen(FilterSheet.NAMESPACE) },
                onClear = { svm.setNamespace(null) },
                isWide = isWide,
            )
            FilterChip(
                label = "Type",
                value = typeInfo?.label,
                icon = typeInfo?.let { getServiceTypeStyle(it.type).icon } ?: R.drawable.ic_funnel,
                onClick = { onOpen(FilterSheet.TYPE) },
                onClear = { svm.setType(null) },
                isWide = isWide,
            )

            if (filter.activeCount > 1) {
                TextLinkButton(text = "Clear", onClick = svm::clearFilters)
            }
        }
    }

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchField(
                value = filter.search,
                onValueChange = svm::setSearch,
                modifier = Modifier.weight(1f),
                placeholder = "Search services",
            )
            chips(Modifier.widthIn(max = 420.dp))
        }
    } else {
        SearchField(
            value = filter.search,
            onValueChange = svm::setSearch,
            modifier = Modifier.padding(top = 12.dp),
            placeholder = "Search services",
        )
        chips(Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 48.dp))
    }
}

private fun highlight(text: String, tokens: List<String>, style: SpanStyle): AnnotatedString {
    if (tokens.isEmpty() || text.isEmpty()) {
        return AnnotatedString(text)
    }

    val lower = text.lowercase(Locale.ROOT)
    val marks = BooleanArray(text.length)

    for (token in tokens) {
        var idx = lower.indexOf(token)
        while (idx >= 0) {
            for (i in idx until minOf(idx + token.length, text.length)) {
                marks[i] = true
            }
            idx = lower.indexOf(token, idx + token.length)
        }
    }

    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            val isMarked = marks[i]
            var j = i
            while (j < text.length && marks[j] == isMarked) {
                j++
            }

            if (isMarked) {
                withStyle(style) { append(text.substring(i, j)) }
            } else {
                append(text.substring(i, j))
            }
            i = j
        }
    }
}

@Composable
private fun ServiceItem(
    item: Userv1.Service,
    domain: String,
    tokens: List<String>,
    isFirst: Boolean,
    isLast: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = OcteliumTheme.colors
    val openURL = rememberOpenURL()
    val isCompact = OcteliumTheme.layout.width < 380.dp
    val padding = if (isCompact) 12.dp else 16.dp
    val gap = if (isCompact) 10.dp else 13.dp
    val tile = if (isCompact) 38.dp else 42.dp
    val typeInfo = getServiceTypeInfo(item)
    val typeStyle = getServiceTypeStyle(item.spec.type)
    val hostname = getServiceHostname(item)
    val namespace = item.status.namespace
    val meta = listOfNotNull(
        typeInfo.label.takeIf { item.spec.type != Userv1.Service.Spec.Type.UNSET },
        namespace.takeIf { it.isNotEmpty() },
        item.spec.port.takeIf { it > 0 }?.toString(),
    ).joinToString("  ·  ")
    val highlightStyle = SpanStyle(
        background = Palette.AMBER.getColors(colors.isDark).background,
        color = Palette.AMBER.getColors(colors.isDark).content,
    )

    val top = if (isFirst) 20.dp else 0.dp
    val bottom = if (isLast) 20.dp else 0.dp
    val shape = RoundedCornerShape(top, top, bottom, bottom)
    val interaction = remember { MutableInteractionSource() }
    val background by animateColorAsState(
        targetValue = if (isSelected) colors.surface3 else colors.surface,
        animationSpec = tween(if (OcteliumTheme.isReducedMotion) 0 else 180),
        label = "selection",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.line)
            .padding(
                start = 1.dp,
                end = 1.dp,
                top = if (isFirst) 1.dp else 0.dp,
                bottom = if (isLast) 1.dp else 0.dp,
            )
            .clip(shape)
            .background(background)
            .indication(interaction, rememberFocusRing(shape))
            .clickable(interactionSource = interaction, indication = ripple(), onClickLabel = "Show details", onClick = onClick)
            .semantics { selected = isSelected },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 78.dp).padding(horizontal = padding, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(
                icon = typeStyle.icon,
                size = tile,
                iconSize = 22.dp,
                shape = RoundedCornerShape(13.dp),
                toneColors = typeStyle.palette.getColors(colors.isDark),
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        text = highlight(hostname, tokens, highlightStyle),
                        modifier = Modifier.weight(1f, fill = false),
                        color = colors.strong,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        lineHeight = 21.sp,
                        letterSpacing = (-0.02).em,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (item.spec.isPublic) {
                        val color = Palette.SKY.getColors(colors.isDark).content
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_globe),
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(text = "Public", color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (meta.isNotEmpty()) {
                    Text(
                        text = highlight(meta, tokens, highlightStyle),
                        color = colors.muted,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (item.spec.isPublic && isServiceWebBrowsable(item)) {
                OctButton(
                    text = "Open",
                    onClick = { openURL(getServicePublicURL(item, domain)) },
                    modifier = Modifier.height(34.dp),
                    shape = CircleShape,
                    size = ButtonSize.XS,
                    trailingIcon = R.drawable.ic_arrow_up_right,
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = if (isSelected) colors.strong else colors.faint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (!isLast) {
            HorizontalDivider(modifier = Modifier.padding(start = padding + tile + gap, end = padding), color = colors.line)
        }
    }
}

private data class FilterOption(
    val value: String,
    val label: String,
    val icon: Int? = null,
    val palette: Palette? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheetContent(
    title: String,
    icon: Int,
    options: List<FilterOption>,
    allLabel: String,
    value: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
    isSearchable: Boolean = false,
    matches: (FilterOption, List<String>) -> Boolean = { _, _ -> true },
) {
    val colors = OcteliumTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    val tokens = tokenizeQuery(query)
    val visible = if (tokens.isEmpty()) options else options.filter { matches(it, tokens) }

    ServiceSheet(onDismiss = onDismiss) { close ->
        Column(modifier = Modifier.padding(start = 25.dp, end = 25.dp, bottom = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    color = colors.strong,
                    fontWeight = FontWeight.Bold,
                    fontSize = 23.sp,
                    letterSpacing = (-0.03).em,
                )
                SheetCloseButton(onClick = close)
            }

            if (isSearchable) {
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.padding(bottom = 8.dp),
                    placeholder = "Search namespaces",
                )
            }

            LazyColumn(modifier = Modifier.heightIn(max = 520.dp).selectableGroup()) {
                if (tokens.isEmpty()) {
                    item(key = "all") {
                        FilterOptionRow(
                            label = allLabel,
                            icon = icon,
                            isSelected = value == null,
                            onClick = {
                                onSelect(null)
                                close()
                            },
                        )
                    }
                } else if (visible.isEmpty()) {
                    item { Text(text = "No matching namespaces", modifier = Modifier.padding(vertical = 12.dp), color = colors.muted) }
                }

                items(visible, key = { "option-${it.value}" }) { itm ->
                    FilterOptionRow(
                        label = itm.label,
                        icon = itm.icon ?: R.drawable.ic_layers,
                        palette = itm.palette,
                        isSelected = itm.value == value,
                        onClick = {
                            onSelect(itm.value)
                            close()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterOptionRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    icon: Int? = null,
    palette: Palette? = null,
) {
    val colors = OcteliumTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(if (isSelected) colors.surface3 else Color.Transparent)
            .indication(interaction, rememberFocusRing(shape))
            .selectable(selected = isSelected, interactionSource = interaction, indication = ripple(), role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null && palette == null) {
            Icon(painter = painterResource(icon), contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp))
        } else if (icon != null) {
            IconTile(
                icon = icon,
                size = 30.dp,
                iconSize = 16.dp,
                shape = RoundedCornerShape(8.dp),
                toneColors = palette?.getColors(colors.isDark),
            )
        }

        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = colors.strong,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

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
