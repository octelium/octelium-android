package com.octelium.client.ui.services

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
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
import com.octelium.client.core.cluster.getServicePrivateFQDN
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
import com.octelium.client.ui.ContentMaxWidth
import com.octelium.client.ui.DomainOperationBanner
import com.octelium.client.ui.MainViewModel
import com.octelium.client.ui.components.ButtonSize
import com.octelium.client.ui.components.ButtonVariant
import com.octelium.client.ui.components.CardShape
import com.octelium.client.ui.components.CopyText
import com.octelium.client.ui.components.CountBadge
import com.octelium.client.ui.components.EmptyState
import com.octelium.client.ui.components.ErrorState
import com.octelium.client.ui.components.FilterChip
import com.octelium.client.ui.components.IconTile
import com.octelium.client.ui.components.InfoItem
import com.octelium.client.ui.components.MetaLabel
import com.octelium.client.ui.components.Notice
import com.octelium.client.ui.components.OctButton
import com.octelium.client.ui.components.OctIconButton
import com.octelium.client.ui.components.PageHeader
import com.octelium.client.ui.components.ResourceListSkeleton
import com.octelium.client.ui.components.SearchField
import com.octelium.client.ui.components.TextLinkButton
import com.octelium.client.ui.components.card
import com.octelium.client.ui.components.rememberFocusRing
import com.octelium.client.ui.components.rememberMutation
import com.octelium.client.ui.getScreenPadding
import com.octelium.client.ui.rememberConnectLauncher
import com.octelium.client.ui.rememberOpenURL
import com.octelium.client.ui.theme.AlertTone
import com.octelium.client.ui.theme.EmphasizedEasing
import com.octelium.client.ui.theme.OcteliumTheme
import com.octelium.client.ui.theme.Palette
import octelium.api.main.user.v1.Userv1
import java.util.Locale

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

    ServiceList(vm, selected)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceList(vm: MainViewModel, domain: String) {
    val colors = OcteliumTheme.colors
    val svm: ServicesViewModel = viewModel(
        key = "services-$domain",
        factory = viewModelFactory {
            initializer { ServicesViewModel(vm.cluster, domain) }
        },
    )

    val status by vm.status.collectAsStateWithLifecycle()
    val state by svm.state.collectAsStateWithLifecycle()
    val filter by svm.filter.collectAsStateWithLifecycle()
    val namespaces by svm.namespaces.collectAsStateWithLifecycle()
    val domainState = getDomainState(status, domain)

    var sheet by remember { mutableStateOf<FilterSheet?>(null) }

    val tokens = tokenizeQuery(filter.search)
    val typeInfo = getServiceTypeByKey(filter.typeKey)
    val hasFilters = tokens.isNotEmpty() || filter.namespace != null || typeInfo != null
    val listState = rememberLazyListState()
    val padding = getScreenPadding()
    val itemModifier = Modifier
        .widthIn(max = ContentMaxWidth)
        .fillMaxWidth()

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

    val count = when {
        state.isLoading -> null
        tokens.isNotEmpty() -> state.items.size
        else -> state.totalCount?.takeIf { it > 0 } ?: state.items.size.takeIf { !state.hasMore }
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = svm::refresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = padding, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "header") {
                Column(modifier = itemModifier) {
                    DomainOperationBanner(vm, domainState)

                    PageHeader(
                        title = "Services",
                        description = "The Services you are authorized to access at $domain",
                        addon = count?.let { { CountBadge(count = String.format(Locale.ROOT, "%,d", it)) } },
                        actions = {
                            OctIconButton(
                                icon = R.drawable.ic_refresh_cw,
                                contentDescription = "Refresh the Services",
                                onClick = svm::refresh,
                                variant = ButtonVariant.DEFAULT,
                                iconSize = 16.dp,
                            )
                        },
                    )

                    if (!isConnected(domainState)) {
                        NotConnectedNotice(vm, domain, canConnect(domainState))
                    }

                    SearchField(
                        value = filter.search,
                        onValueChange = svm::setSearch,
                        placeholder = "Search by name, Namespace, type or port",
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            label = "Namespace",
                            value = filter.namespace,
                            icon = R.drawable.ic_layers,
                            onClick = { sheet = FilterSheet.NAMESPACE },
                            onClear = { svm.setNamespace(null) },
                        )

                        FilterChip(
                            label = "Type",
                            value = typeInfo?.label,
                            icon = typeInfo?.let { getServiceTypeStyle(it.type).icon } ?: R.drawable.ic_funnel,
                            onClick = { sheet = FilterSheet.TYPE },
                            onClear = { svm.setType(null) },
                        )

                        AnimatedVisibility(visible = hasFilters, enter = fadeIn(), exit = fadeOut()) {
                            TextLinkButton(
                                text = "Clear",
                                icon = R.drawable.ic_filter_x,
                                onClick = svm::clearFilters,
                            )
                        }
                    }
                }
            }

            when {
                state.isLoading -> item(key = "loading") {
                    Box(modifier = itemModifier) {
                        ResourceListSkeleton()
                    }
                }

                state.error != null && state.items.isEmpty() -> item(key = "error") {
                    ErrorState(
                        title = "Unable to load the Services",
                        message = "The Cluster API could not be reached. Check that you are still signed in. ${state.error}",
                        onRetry = svm::refresh,
                        modifier = itemModifier,
                    )
                }

                state.items.isEmpty() -> item(key = "empty") {
                    EmptyState(
                        title = if (hasFilters) "No matching Services" else "No Service",
                        message = when {
                            tokens.isNotEmpty() -> "Nothing matched “${filter.search.trim()}”. Try another name, Namespace or type."
                            hasFilters -> "No Service matches the current filters."
                            else -> "You are not authorized to access any Service yet."
                        },
                        icon = if (hasFilters) R.drawable.ic_search_x else R.drawable.ic_panel_top,
                        modifier = itemModifier,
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

                else -> items(state.items, key = { it.metadata.uid.ifEmpty { it.metadata.name } }) { itm ->
                    ServiceItem(
                        item = itm,
                        domain = domain,
                        tokens = tokens,
                        modifier = itemModifier.animateItem(),
                        onFilterNamespace = if (filter.namespace == itm.status.namespace) null else svm::setNamespace,
                        onFilterType = if (filter.typeKey == getServiceTypeInfo(itm).key) null else svm::setType,
                    )
                }
            }

            if (state.isLoadingMore) {
                item(key = "more") {
                    Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.muted, strokeWidth = 2.dp)
                    }
                }
            }
        }
    }

    when (sheet) {
        FilterSheet.NAMESPACE -> FilterSheetContent(
            title = "Namespace",
            options = namespaces.map { FilterOption(it.metadata.name, printResourceNameWithDisplay(it.metadata)) },
            isSearchable = namespaces.size > 8,
            matches = { opt, query -> namespaces.find { it.metadata.name == opt.value }?.let { matchesNamespace(it, query) } ?: false },
            allLabel = "All Namespaces",
            value = filter.namespace,
            onSelect = {
                svm.setNamespace(it)
                sheet = null
            },
            onDismiss = { sheet = null },
        )

        FilterSheet.TYPE -> FilterSheetContent(
            title = "Type",
            options = SERVICE_TYPES.map {
                FilterOption(it.key, it.label, getServiceTypeStyle(it.type).icon, getServiceTypeStyle(it.type).palette)
            },
            allLabel = "All types",
            value = filter.typeKey,
            onSelect = {
                svm.setType(it)
                sheet = null
            },
            onDismiss = { sheet = null },
        )

        null -> {}
    }
}

@Composable
private fun NotConnectedNotice(vm: MainViewModel, domain: String, isConnectable: Boolean) {
    val colors = OcteliumTheme.colors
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

    Notice(
        modifier = Modifier.padding(bottom = 16.dp),
        title = "Not connected",
        tone = AlertTone.BLUE,
        content = "You can browse the Services of the Cluster while disconnected. Connect in order to actually reach them from this device.",
        actions = if (isConnectable) {
            {
                OctButton(
                    text = "Connect",
                    onClick = { connect(domain) },
                    size = ButtonSize.XS,
                    icon = R.drawable.ic_plug_zap,
                    isLoading = mutation.isPending,
                )

                val error = mutation.error ?: if (isPermissionDenied) "The VPN permission was not granted." else null
                if (error != null) {
                    Text(
                        text = error,
                        color = AlertTone.RED.getColors(colors.isDark).content,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                    )
                }
            }
        } else {
            null
        },
    )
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
    modifier: Modifier = Modifier,
    onFilterNamespace: ((String) -> Unit)?,
    onFilterType: ((String) -> Unit)?,
) {
    val colors = OcteliumTheme.colors
    val openURL = rememberOpenURL()
    var isExpanded by rememberSaveable(item.metadata.uid, item.metadata.name) { mutableStateOf(false) }

    val typeInfo = getServiceTypeInfo(item)
    val typeStyle = getServiceTypeStyle(item.spec.type)
    val hostname = getServiceHostname(item)
    val name = hostname.substringBefore(".")
    val suffix = if (hostname.contains(".")) "." + hostname.substringAfter(".") else ""
    val namespace = item.status.namespace
    val subtitle = listOf(item.metadata.displayName, item.metadata.description).filter { it.isNotEmpty() }.joinToString("  ·  ")
    val highlightStyle = SpanStyle(
        background = Palette.AMBER.getColors(colors.isDark).background,
        color = Palette.AMBER.getColors(colors.isDark).content,
    )

    val borderColor by animateColorAsState(if (isExpanded) colors.lineStrong else colors.line, tween(200), label = "border")
    val rotation by animateFloatAsState(if (isExpanded) 180f else 0f, tween(260, easing = EmphasizedEasing), label = "rotation")
    val interaction = remember { MutableInteractionSource() }

    Column(modifier = modifier.card(colors.isDark, colors.surface, borderColor)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .indication(interaction, rememberFocusRing(CardShape))
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    onClickLabel = if (isExpanded) "Hide the details" else "Show the details",
                ) { isExpanded = !isExpanded }
                .padding(start = 14.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconTile(
                    icon = typeStyle.icon,
                    size = 40.dp,
                    iconSize = 20.dp,
                    toneColors = typeStyle.palette.getColors(colors.isDark),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = buildAnnotatedString {
                            append(highlight(name, tokens, highlightStyle))
                            withStyle(SpanStyle(color = colors.faint, fontWeight = FontWeight.Medium)) {
                                append(highlight(suffix, tokens, highlightStyle))
                            }
                        },
                        color = colors.strong,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = (-0.01).em,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = highlight(subtitle, tokens, highlightStyle),
                            modifier = Modifier.padding(top = 1.dp),
                            color = colors.muted,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (item.spec.isPublic && isServiceWebBrowsable(item)) {
                    OctButton(
                        text = "Open",
                        onClick = { openURL(getServicePublicURL(item, domain)) },
                        modifier = Modifier.padding(top = 5.dp),
                        variant = ButtonVariant.DEFAULT,
                        size = ButtonSize.XS,
                        trailingIcon = R.drawable.ic_arrow_up_right,
                    )
                }

                Icon(
                    painter = painterResource(R.drawable.ic_chevron_down),
                    contentDescription = null,
                    tint = colors.faint,
                    modifier = Modifier
                        .padding(top = 11.dp, end = 2.dp)
                        .size(18.dp)
                        .graphicsLayer { rotationZ = rotation },
                )
            }

            FlowRow(
                modifier = Modifier.padding(start = 52.dp, top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (item.spec.type != Userv1.Service.Spec.Type.UNSET) {
                    MetaLabel(
                        text = typeInfo.label,
                        onClickLabel = "Show only the ${typeInfo.label} Services",
                        onClick = onFilterType?.let { { it(typeInfo.key) } },
                    )
                }

                if (namespace.isNotEmpty()) {
                    MetaLabel(
                        text = namespace,
                        icon = R.drawable.ic_layers,
                        onClickLabel = "Show only the Services of the $namespace Namespace",
                        onClick = onFilterNamespace?.let { { it(namespace) } },
                    )
                }

                if (item.spec.port > 0) {
                    MetaLabel(text = item.spec.port.toString(), label = "Port")
                }

                if (item.spec.isTLS) {
                    MetaLabel(text = "TLS", icon = R.drawable.ic_lock, iconTint = Palette.EMERALD.getColors(colors.isDark).content)
                }

                if (item.spec.isPublic) {
                    MetaLabel(text = "Public", icon = R.drawable.ic_globe, iconTint = Palette.SKY.getColors(colors.isDark).content)
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn(tween(200)) + expandVertically(tween(280, easing = EmphasizedEasing)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(220)),
        ) {
            ServiceDetails(item, domain)
        }
    }
}

@Composable
private fun ServiceDetails(item: Userv1.Service, domain: String) {
    val colors = OcteliumTheme.colors
    val openURL = rememberOpenURL()

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = colors.lineSubtle)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface2)
                .padding(start = 66.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InfoItem(title = "Private hostname") {
                CopyText(value = getServicePrivateFQDN(item, domain))
            }

            if (item.spec.isPublic) {
                val url = getServicePublicURL(item, domain)
                InfoItem(title = "Public URL") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = url,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(role = Role.Button) { openURL(url) },
                            color = Palette.SKY.getColors(colors.isDark).content,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                        )
                        CopyText(value = url, hideText = true)
                    }
                }
            }

            InfoItem(title = "Resource name") {
                CopyText(value = item.metadata.name)
            }

            if (item.status.addressesCount > 0) {
                InfoItem(title = "Private addresses") {
                    Column {
                        item.status.addressesList.forEach { CopyText(value = it) }
                    }
                }
            }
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp).navigationBarsPadding()) {
            Text(
                text = "Filter by ${title.lowercase(Locale.ROOT)}",
                modifier = Modifier.padding(start = 12.dp, bottom = 12.dp),
                color = colors.strong,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
            )

            if (isSearchable) {
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                    placeholder = "Search the ${title}s",
                )
            }

            LazyColumn(modifier = Modifier.heightIn(max = 520.dp)) {
                if (tokens.isEmpty()) {
                    item(key = "all") {
                        FilterOptionRow(label = allLabel, isSelected = value == null, onClick = { onSelect(null) })
                    }
                }

                items(visible, key = { it.value }) { itm ->
                    FilterOptionRow(
                        label = itm.label,
                        icon = itm.icon,
                        palette = itm.palette,
                        isSelected = itm.value == value,
                        onClick = { onSelect(itm.value) },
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
            .heightIn(min = 50.dp)
            .clip(shape)
            .background(if (isSelected) colors.surface3 else Color.Transparent)
            .indication(interaction, rememberFocusRing(shape))
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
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
