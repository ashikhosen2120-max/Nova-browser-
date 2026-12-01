package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProxyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.VpnScreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NovaBackground
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaPrimary
import com.example.ui.theme.NovaPrimaryContainer
import com.example.ui.theme.NovaSecondary
import com.example.ui.theme.NovaSurface
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary

@Composable
fun NovaAppShell(viewModel: NovaViewModel) {
    val context = LocalContext.current
    val currentDest by viewModel.currentDestination.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val proxyProfiles by viewModel.proxyProfiles.collectAsStateWithLifecycle()
    val proxyBridgeState by viewModel.proxyBridgeState.collectAsStateWithLifecycle()
    val testingProxyIds by viewModel.testingProxyIds.collectAsStateWithLifecycle()
    val vpnServers by viewModel.vpnServers.collectAsStateWithLifecycle()
    val vpnState by viewModel.vpnState.collectAsStateWithLifecycle()
    val filterRules by viewModel.filterRules.collectAsStateWithLifecycle()
    val whitelist by viewModel.whitelist.collectAsStateWithLifecycle()
    val sessionBlockedCount by viewModel.sessionBlockedCount.collectAsStateWithLifecycle()
    val recentBlocked by viewModel.recentBlocked.collectAsStateWithLifecycle()
    val pendingExternalLink by viewModel.pendingExternalLink.collectAsStateWithLifecycle()
    val pendingDownloadPrompt by viewModel.pendingDownloadPrompt.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.proceedWithPendingDownload()
    }

    LaunchedEffect(pendingDownloadPrompt) {
        if (pendingDownloadPrompt != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.proceedWithPendingDownload()
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    val activeProfile = profiles.firstOrNull { it.id == prefs.activeProfileId } ?: profiles.firstOrNull()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = NovaBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    ZeXaNPillBottomBar(
                        currentDest = currentDest,
                        onNavigate = { viewModel.navigateTo(it) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = NovaSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NovaDestination.entries.forEach { dest ->
                            val selected = currentDest == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(dest) },
                                modifier = Modifier.testTag("nav_rail_${dest.route}"),
                                icon = {
                                    Icon(
                                        imageVector = destinationIcon(dest, selected),
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NovaSecondary,
                                    selectedTextColor = NovaTextPrimary,
                                    indicatorColor = NovaPrimaryContainer,
                                    unselectedIconColor = NovaTextMuted,
                                    unselectedTextColor = NovaTextMuted
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentDest) {
                        NovaDestination.HOME -> HomeScreen(
                            prefs = prefs,
                            activeProfile = activeProfile,
                            bookmarks = bookmarks,
                            recentHistory = history,
                            vpnState = vpnState,
                            proxyState = proxyBridgeState,
                            sessionBlockedCount = sessionBlockedCount,
                            onSearchOrUrl = { viewModel.openInputOrBrowser(it, isIncognito = false) },
                            onOpenIncognitoQuery = { viewModel.openInputOrBrowser(it, isIncognito = true) },
                            onNewTab = { incognito -> viewModel.openInputOrBrowser("", isIncognito = incognito) },
                            onNavigate = { viewModel.navigateTo(it) },
                            onAddBookmark = { title, url -> viewModel.addBookmark(title, url) },
                            onDeleteBookmark = { viewModel.deleteBookmark(it) },
                            onClearQuickSession = {
                                viewModel.clearBrowsingData(
                                    clearCache = true,
                                    clearCookies = true,
                                    clearStorage = true,
                                    clearHistory = false
                                )
                            }
                        )

                        NovaDestination.BROWSER -> BrowserScreen(
                            tabs = tabs,
                            activeTab = activeTab,
                            prefs = prefs,
                            bookmarks = bookmarks,
                            history = history,
                            downloads = downloads,
                            recentBlocked = recentBlocked,
                            webViewPool = viewModel.webViewPool,
                            webViewListener = viewModel.webViewListener,
                            isPageWhitelisted = viewModel.adBlocker.isPageWhitelisted(activeTab.url),
                            onNavigateUrl = { viewModel.openUrlInActiveTab(it, switchToBrowser = false) },
                            onBack = { viewModel.goBack() },
                            onForward = { viewModel.goForward() },
                            onReloadOrStop = { viewModel.reloadOrStop() },
                            onGoHome = { viewModel.navigateTo(NovaDestination.HOME) },
                            onSelectTab = { viewModel.selectTab(it) },
                            onCloseTab = { viewModel.closeTab(it) },
                            onNewTab = { viewModel.openNewTab(isIncognito = it) },
                            onCloseAllIncognito = { viewModel.closeAllIncognitoTabs() },
                            onToggleDesktopMode = { viewModel.toggleDesktopMode() },
                            onToggleBookmark = { viewModel.toggleBookmarkForCurrentTab() },
                            onDeleteBookmark = { viewModel.deleteBookmark(it) },
                            onDeleteHistoryItem = { viewModel.deleteHistoryItem(it) },
                            onClearHistory = { viewModel.clearCurrentProfileHistory() },
                            onFindInPage = { viewModel.findInPage(it) },
                            onFindNext = { viewModel.findNext(it) },
                            onClearFind = { viewModel.clearFindInPage() },
                            onToggleWhitelist = { viewModel.toggleWhitelistForDomain(it) },
                            onOpenExternally = { viewModel.requestOpenCurrentUrlExternally() },
                            onOpenDownload = { viewModel.openDownload(it) },
                            onCancelDownload = { viewModel.cancelDownload(it) },
                            onRetryDownload = { viewModel.retryDownload(it) },
                            onDeleteDownload = { viewModel.deleteDownload(it) }
                        )

                        NovaDestination.VPN -> VpnScreen(
                            vpnState = vpnState,
                            servers = vpnServers,
                            selectedServerId = prefs.selectedVpnServerId,
                            autoConnect = prefs.vpnAutoConnect,
                            onSetAutoConnect = { viewModel.setVpnAutoConnect(it) },
                            onSelectServer = { viewModel.selectVpnServer(it) },
                            onPrepareVpnIntent = { viewModel.prepareVpnIntent() },
                            onStartVpn = { viewModel.startVpnConnection(it) },
                            onStopVpn = { viewModel.stopVpnConnection() },
                            onVpnPermissionDenied = { viewModel.onVpnPermissionDenied() },
                            onImportConfig = { name, text -> viewModel.importVpnConfig(name, text) },
                            onSaveServer = { id, n, p, h, port, addr, dns, pub, priv ->
                                viewModel.saveVpnServer(id, n, p, h, port, addr, dns, pub, priv)
                            },
                            onDeleteServer = { viewModel.deleteVpnServer(it) },
                            onBackToHome = { viewModel.navigateTo(NovaDestination.HOME) }
                        )

                        NovaDestination.PROXY -> ProxyScreen(
                            proxyRoutingEnabled = prefs.proxyRoutingEnabled,
                            proxyBridgeState = proxyBridgeState,
                            isWebViewProxySupported = viewModel.isWebViewProxySupported,
                            profiles = proxyProfiles,
                            testingProxyIds = testingProxyIds,
                            onToggleRouting = { viewModel.toggleProxyRouting(it) },
                            onActivateProfile = { viewModel.activateProxyProfile(it) },
                            onTestProfile = { viewModel.testProxyProfile(it) },
                            onSaveProfile = { id, n, h, p, u, pw, notes ->
                                viewModel.saveProxyProfile(id, n, h, p, u, pw, notes)
                            },
                            onDeleteProfile = { viewModel.deleteProxyProfile(it) },
                            onBackToHome = { viewModel.navigateTo(NovaDestination.HOME) }
                        )

                        NovaDestination.TOOLS -> ToolsScreen(
                            prefs = prefs,
                            sessionBlockedCount = sessionBlockedCount,
                            recentBlocked = recentBlocked,
                            filterRules = filterRules,
                            whitelist = whitelist,
                            downloads = downloads,
                            onToggleAdBlock = { viewModel.setAdBlockEnabled(it) },
                            onToggleTrackingProtection = { viewModel.setTrackingProtection(it) },
                            onToggleStripTrackingParams = { viewModel.setStripTrackingParams(it) },
                            onAddFilterRule = { viewModel.addCustomFilterRule(it) },
                            onToggleFilterRule = { viewModel.toggleFilterRule(it) },
                            onDeleteFilterRule = { viewModel.deleteCustomFilterRule(it) },
                            onAddWhitelistDomain = { viewModel.toggleWhitelistForDomain(it) },
                            onRemoveWhitelist = { viewModel.removeWhitelist(it) },
                            onOpenDownload = { viewModel.openDownload(it) },
                            onCancelDownload = { viewModel.cancelDownload(it) },
                            onRetryDownload = { viewModel.retryDownload(it) },
                            onDeleteDownload = { viewModel.deleteDownload(it) },
                            onShredData = {
                                viewModel.clearBrowsingData(
                                    clearCache = true,
                                    clearCookies = true,
                                    clearStorage = true,
                                    clearHistory = false
                                )
                            },
                            onBackToHome = { viewModel.navigateTo(NovaDestination.HOME) }
                        )

                        NovaDestination.SETTINGS -> SettingsScreen(
                            prefs = prefs,
                            profiles = profiles,
                            onSwitchProfile = { viewModel.switchProfile(it) },
                            onCreateProfile = { name, color -> viewModel.createProfile(name, color) },
                            onClearProfileData = { viewModel.clearProfileData(it) },
                            onDeleteProfile = { viewModel.deleteProfile(it) },
                            onSelectSearchEngine = { viewModel.setSearchEngine(it) },
                            onSetBlockThirdPartyCookies = { viewModel.setBlockThirdPartyCookies(it) },
                            onSetHttpsFirst = { viewModel.setHttpsFirst(it) },
                            onSetSafeBrowsing = { viewModel.setSafeBrowsing(it) },
                            onSetJavaScriptEnabled = { viewModel.setJavaScriptEnabled(it) },
                            onSetClearOnExit = { viewModel.setClearOnExit(it) },
                            onClearBrowsingData = { cache, cookies, storage, hist ->
                                viewModel.clearBrowsingData(cache, cookies, storage, hist)
                            },
                            onBackToHome = { viewModel.navigateTo(NovaDestination.HOME) }
                        )
                    }
                }
            }
        }
    }

    val externalUri = pendingExternalLink
    if (externalUri != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissExternalLink() },
            title = { Text("Open External Link?") },
            text = {
                Text(
                    text = "This link leaves Nova Browser:\n$externalUri",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = NovaTextSecondary
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.confirmExternalLink() }) {
                    Text("Open External App")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissExternalLink() }) {
                    Text("Stay in Nova")
                }
            }
        )
    }
}

@Composable
private fun ZeXaNPillBottomBar(
    currentDest: NovaDestination,
    onNavigate: (NovaDestination) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(NovaBackground)
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = NovaSurface.copy(alpha = 0.96f),
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(
                    listOf(
                        NovaPrimary.copy(alpha = 0.55f),
                        NovaSecondary.copy(alpha = 0.65f),
                        NovaPrimary.copy(alpha = 0.55f)
                    )
                )
            ),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NovaDestination.entries.forEachIndexed { index, dest ->
                    val selected = currentDest == dest
                    val itemColor by animateColorAsState(
                        targetValue = if (selected) NovaSecondary else NovaTextMuted,
                        label = "nav_color_${dest.route}"
                    )
                    val indicatorWidth by animateDpAsState(
                        targetValue = if (selected) 18.dp else 0.dp,
                        animationSpec = spring(),
                        label = "nav_indicator_${dest.route}"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = NovaSecondary.copy(alpha = 0.25f)),
                                onClick = { onNavigate(dest) }
                            )
                            .testTag("nav_${dest.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = destinationIcon(dest, selected),
                                contentDescription = dest.label,
                                tint = itemColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = dest.label,
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) NovaTextPrimary else NovaTextMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .width(indicatorWidth)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) NovaSecondary else Color.Transparent
                                    )
                            )
                        }
                    }

                    if (index < NovaDestination.entries.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(22.dp)
                                .background(NovaBorder.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }
    }
}

private fun destinationIcon(destination: NovaDestination, selected: Boolean): ImageVector {
    return when (destination) {
        NovaDestination.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
        NovaDestination.BROWSER -> if (selected) Icons.Filled.Public else Icons.Outlined.Public
        NovaDestination.VPN -> if (selected) Icons.Filled.VpnKey else Icons.Outlined.VpnKey
        NovaDestination.PROXY -> if (selected) Icons.Filled.Hub else Icons.Outlined.Hub
        NovaDestination.TOOLS -> if (selected) Icons.Filled.Build else Icons.Outlined.Build
        NovaDestination.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
    }
}
