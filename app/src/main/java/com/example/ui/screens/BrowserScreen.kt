package com.example.ui.screens

import android.content.Intent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.adblock.AdBlockerEngine
import com.example.adblock.BlockedRequestEvent
import com.example.browser.BrowserUtils
import com.example.browser.PageErrorInfo
import com.example.browser.SslErrorInfo
import com.example.browser.WebViewEventListener
import com.example.browser.WebViewPool
import com.example.data.db.BookmarkEntity
import com.example.data.db.DownloadEntity
import com.example.data.db.HistoryEntity
import com.example.data.prefs.BrowserPreferencesState
import com.example.ui.BrowserTab
import com.example.ui.components.NovaCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NovaBackground
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaBorderSubtle
import com.example.ui.theme.NovaErrorRed
import com.example.ui.theme.NovaErrorRedBg
import com.example.ui.theme.NovaIncognitoPurple
import com.example.ui.theme.NovaIncognitoPurpleBg
import com.example.ui.theme.NovaPrimary
import com.example.ui.theme.NovaPrimaryContainer
import com.example.ui.theme.NovaSecondary
import com.example.ui.theme.NovaShieldGreen
import com.example.ui.theme.NovaSurface
import com.example.ui.theme.NovaSurfaceElevated
import com.example.ui.theme.NovaSurfaceVariant
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaWarningAmber

@Composable
fun BrowserScreen(
    tabs: List<BrowserTab>,
    activeTab: BrowserTab,
    prefs: BrowserPreferencesState,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    downloads: List<DownloadEntity>,
    recentBlocked: List<BlockedRequestEvent>,
    webViewPool: WebViewPool,
    webViewListener: WebViewEventListener,
    isPageWhitelisted: Boolean,
    onNavigateUrl: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onGoHome: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onCloseAllIncognito: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onFindInPage: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onClearFind: () -> Unit,
    onToggleWhitelist: (String) -> Unit,
    onOpenExternally: () -> Unit,
    onOpenDownload: (DownloadEntity) -> Unit,
    onCancelDownload: (Long) -> Unit,
    onRetryDownload: (DownloadEntity) -> Unit,
    onDeleteDownload: (DownloadEntity) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var urlBarText by remember(activeTab.id) { mutableStateOf(activeTab.url) }
    var isEditingUrl by remember(activeTab.id) { mutableStateOf(false) }

    LaunchedEffect(activeTab.url, activeTab.id) {
        if (!isEditingUrl) {
            urlBarText = activeTab.url
        }
    }

    var showTabsSheet by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showDownloadsSheet by remember { mutableStateOf(false) }
    var showBlockedSheet by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }

    val isBookmarked = bookmarks.any { it.url == activeTab.url }
    val currentHost = AdBlockerEngine.extractHost(activeTab.url)

    val submitOmnibox = {
        isEditingUrl = false
        focusManager.clearFocus()
        onNavigateUrl(urlBarText)
    }

    BackHandler {
        if (showFindBar) {
            showFindBar = false
            findQuery = ""
            onClearFind()
        } else if (activeTab.canGoBack) {
            onBack()
        } else {
            onGoHome()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBackground)
    ) {
        AnimatedVisibility(visible = activeTab.isIncognito) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NovaIncognitoPurpleBg)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.VisibilityOff,
                    contentDescription = null,
                    tint = NovaIncognitoPurple,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Incognito Mode • Temporary session only",
                    style = MaterialTheme.typography.labelMedium,
                    color = NovaIncognitoPurple
                )
            }
        }

        // ZeXaN dark navy top address bar
        Surface(
            color = NovaSurface,
            border = BorderStroke(1.dp, NovaBorderSubtle)
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { showBlockedSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = NovaSurfaceElevated,
                        border = BorderStroke(1.dp, NovaBorder),
                        modifier = Modifier.testTag("browser_shield_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (activeTab.sslError != null) Icons.Default.GppBad
                                else if (BrowserUtils.isSecureHttps(activeTab.url)) Icons.Default.Lock
                                else Icons.Default.LockOpen,
                                contentDescription = if (activeTab.sslError != null) "Certificate error"
                                else if (BrowserUtils.isSecureHttps(activeTab.url)) "Secure HTTPS"
                                else "Non-HTTPS",
                                tint = if (activeTab.sslError != null) NovaErrorRed
                                else if (BrowserUtils.isSecureHttps(activeTab.url)) NovaShieldGreen
                                else NovaWarningAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Blocked count",
                                tint = if (prefs.adBlockEnabled && !isPageWhitelisted) NovaSecondary else NovaTextMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            if (activeTab.blockedCount > 0) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${activeTab.blockedCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NovaShieldGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Pill-shaped dark navy URL/Search input
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(22.dp),
                        color = NovaSurfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            when {
                                activeTab.isIncognito -> NovaIncognitoPurple.copy(alpha = 0.7f)
                                isEditingUrl -> NovaSecondary.copy(alpha = 0.85f)
                                else -> NovaBorder
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicTextField(
                                value = urlBarText,
                                onValueChange = {
                                    isEditingUrl = true
                                    urlBarText = it
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("browser_url_input")
                                    .onFocusChanged { focusState ->
                                        if (!focusState.isFocused) {
                                            isEditingUrl = false
                                            urlBarText = activeTab.url
                                        }
                                    }
                                    .onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown &&
                                            (event.key == Key.Enter || event.key == Key.NumPadEnter)
                                        ) {
                                            submitOmnibox()
                                            true
                                        } else false
                                    },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = NovaTextPrimary,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 13.sp
                                ),
                                cursorBrush = SolidColor(NovaSecondary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(onGo = { submitOmnibox() })
                            )
                            if (isEditingUrl && urlBarText.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear URL",
                                    tint = NovaTextMuted,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { urlBarText = "" }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Load URL",
                                    tint = NovaSecondary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .testTag("browser_url_go")
                                        .clickable { submitOmnibox() }
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onToggleBookmark,
                        shape = RoundedCornerShape(14.dp),
                        color = if (isBookmarked) NovaWarningAmber.copy(alpha = 0.14f) else NovaSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isBookmarked) NovaWarningAmber.copy(alpha = 0.55f) else NovaBorder
                        ),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("browser_bookmark_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Toggle bookmark",
                                tint = if (isBookmarked) NovaWarningAmber else NovaTextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                if (activeTab.isLoading) {
                    LinearProgressIndicator(
                        progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .testTag("browser_loading_progress"),
                        color = if (activeTab.isIncognito) NovaIncognitoPurple else NovaSecondary,
                        trackColor = NovaSurfaceVariant
                    )
                }
            }
        }

        AnimatedVisibility(visible = showFindBar) {
            Surface(color = NovaSurfaceElevated, border = BorderStroke(1.dp, NovaBorder)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = NovaSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicTextField(
                        value = findQuery,
                        onValueChange = {
                            findQuery = it
                            onFindInPage(it)
                        },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = TextStyle(color = NovaTextPrimary, fontSize = 14.sp),
                        cursorBrush = SolidColor(NovaSecondary)
                    )
                    IconButton(onClick = { onFindNext(false) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Previous match", tint = NovaTextPrimary)
                    }
                    IconButton(onClick = { onFindNext(true) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Next match", tint = NovaTextPrimary)
                    }
                    IconButton(
                        onClick = {
                            showFindBar = false
                            findQuery = ""
                            onClearFind()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close find", tint = NovaTextSecondary)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { container ->
                    val targetWebView = webViewPool.getOrCreate(
                        tabId = activeTab.id,
                        isIncognito = activeTab.isIncognito,
                        isDesktopMode = activeTab.isDesktopMode,
                        initialUrl = activeTab.url,
                        prefs = prefs,
                        listener = webViewListener
                    )
                    if (container.childCount != 1 || container.getChildAt(0) !== targetWebView) {
                        container.removeAllViews()
                        (targetWebView.parent as? ViewGroup)?.removeView(targetWebView)
                        container.addView(
                            targetWebView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                }
            )

            // Secure SSL Error Overlay (never allows bypassing invalid certificates)
            val sslErr = activeTab.sslError
            if (sslErr != null) {
                SslBlockedOverlay(
                    error = sslErr,
                    canGoBack = activeTab.canGoBack,
                    onGoBack = onBack,
                    onGoHome = onGoHome,
                    onReload = onReloadOrStop
                )
            } else {
                val pageErr = activeTab.pageError
                if (pageErr != null) {
                    PageErrorOverlay(
                        error = pageErr,
                        onRetry = onReloadOrStop,
                        onGoHome = onGoHome
                    )
                }
            }
        }

        // Compact ZeXaN bottom browser toolbar
        Surface(
            color = NovaSurface,
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(
                    listOf(NovaBorderSubtle, NovaPrimary.copy(alpha = 0.45f), NovaBorderSubtle)
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        isEditingUrl = false
                        focusManager.clearFocus()
                        onBack()
                    },
                    enabled = activeTab.canGoBack,
                    modifier = Modifier.testTag("browser_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = if (activeTab.canGoBack) NovaTextPrimary else NovaTextMuted
                    )
                }

                IconButton(
                    onClick = {
                        isEditingUrl = false
                        focusManager.clearFocus()
                        onForward()
                    },
                    enabled = activeTab.canGoForward,
                    modifier = Modifier.testTag("browser_forward_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Forward",
                        tint = if (activeTab.canGoForward) NovaTextPrimary else NovaTextMuted
                    )
                }

                IconButton(
                    onClick = {
                        isEditingUrl = false
                        focusManager.clearFocus()
                        onReloadOrStop()
                    },
                    modifier = Modifier.testTag("browser_reload_button")
                ) {
                    Icon(
                        imageVector = if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                        contentDescription = if (activeTab.isLoading) "Stop loading" else "Reload page",
                        tint = NovaSecondary
                    )
                }

                IconButton(
                    onClick = onGoHome,
                    modifier = Modifier.testTag("browser_home_button")
                ) {
                    Icon(Icons.Default.Home, contentDescription = "Go to Home", tint = NovaTextPrimary)
                }

                Surface(
                    onClick = { showTabsSheet = true },
                    shape = RoundedCornerShape(9.dp),
                    color = if (activeTab.isIncognito) NovaIncognitoPurpleBg else NovaPrimaryContainer,
                    border = BorderStroke(
                        1.5.dp,
                        if (activeTab.isIncognito) NovaIncognitoPurple else NovaSecondary
                    ),
                    modifier = Modifier.testTag("browser_tabs_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${tabs.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (activeTab.isIncognito) NovaIncognitoPurple else NovaSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.testTag("browser_menu_button")
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Browser menu", tint = NovaTextPrimary)
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("New Tab") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                            onClick = { showOverflowMenu = false; onNewTab(false) }
                        )
                        DropdownMenuItem(
                            text = { Text("New Incognito Tab") },
                            leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null) },
                            onClick = { showOverflowMenu = false; onNewTab(true) }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(if (activeTab.isDesktopMode) "Desktop Mode: ON" else "Desktop Mode: OFF")
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.DesktopWindows,
                                    contentDescription = null,
                                    tint = if (activeTab.isDesktopMode) NovaPrimary else NovaTextSecondary
                                )
                            },
                            onClick = { showOverflowMenu = false; onToggleDesktopMode() }
                        )
                        DropdownMenuItem(
                            text = { Text("Find in Page") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            onClick = { showOverflowMenu = false; showFindBar = true }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Bookmarks (${bookmarks.size})") },
                            leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null) },
                            onClick = { showOverflowMenu = false; showBookmarksSheet = true }
                        )
                        DropdownMenuItem(
                            text = { Text("History") },
                            leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                            onClick = { showOverflowMenu = false; showHistorySheet = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Downloads (${downloads.size})") },
                            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                            onClick = { showOverflowMenu = false; showDownloadsSheet = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Open in External App") },
                            leadingIcon = { Icon(Icons.Default.OpenInBrowser, contentDescription = null) },
                            onClick = { showOverflowMenu = false; onOpenExternally() }
                        )
                        DropdownMenuItem(
                            text = { Text("Share URL") },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, activeTab.url)
                                    putExtra(Intent.EXTRA_SUBJECT, activeTab.title)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Link"))
                            }
                        )
                    }
                }
            }
        }
    }

    if (showTabsSheet) {
        TabSwitcherSheet(
            tabs = tabs,
            activeTabId = activeTab.id,
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onNewTab = onNewTab,
            onCloseAllIncognito = onCloseAllIncognito,
            onDismiss = { showTabsSheet = false }
        )
    }

    if (showBookmarksSheet) {
        BookmarksSheet(
            bookmarks = bookmarks,
            onOpenUrl = onNavigateUrl,
            onDeleteBookmark = onDeleteBookmark,
            onDismiss = { showBookmarksSheet = false }
        )
    }

    if (showHistorySheet) {
        HistorySheet(
            history = history,
            onOpenUrl = onNavigateUrl,
            onDeleteItem = onDeleteHistoryItem,
            onClearAll = onClearHistory,
            onDismiss = { showHistorySheet = false }
        )
    }

    if (showDownloadsSheet) {
        DownloadsSheet(
            downloads = downloads,
            onOpen = onOpenDownload,
            onCancel = onCancelDownload,
            onRetry = onRetryDownload,
            onDelete = onDeleteDownload,
            onDismiss = { showDownloadsSheet = false }
        )
    }

    if (showBlockedSheet) {
        BlockedRequestsSheet(
            currentHost = currentHost,
            isWhitelisted = isPageWhitelisted,
            recentBlocked = recentBlocked,
            onToggleWhitelist = onToggleWhitelist,
            onDismiss = { showBlockedSheet = false }
        )
    }
}

@Composable
private fun SslBlockedOverlay(
    error: SslErrorInfo,
    canGoBack: Boolean,
    onGoBack: () -> Unit,
    onGoHome: () -> Unit,
    onReload: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        NovaCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.Default.GppBad,
                    contentDescription = "SSL Certificate Error",
                    tint = NovaErrorRed,
                    modifier = Modifier.size(32.dp)
                )
                Column {
                    Text(
                        text = "Connection Blocked",
                        style = MaterialTheme.typography.headlineSmall,
                        color = NovaErrorRed
                    )
                    Text(
                        text = error.primaryErrorLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = NovaTextPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NovaErrorRedBg,
                border = BorderStroke(1.dp, NovaErrorRed.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Nova Browser strictly blocks connections with untrusted or invalid SSL/TLS certificates and does not permit bypassing certificate errors.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NovaTextPrimary
                    )
                    if (error.failingUrl.isNotBlank()) {
                        Text(
                            text = error.failingUrl,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NovaTextSecondary
                        )
                    }
                    if (!error.certificateIssuedTo.isNullOrBlank()) {
                        Text(
                            text = "Cert: ${error.certificateIssuedTo}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NovaTextMuted
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = if (canGoBack) onGoBack else onGoHome,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ssl_error_back_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NovaPrimary)
                ) {
                    Text(if (canGoBack) "Go Back Safely" else "Return Home")
                }
                FilledTonalButton(
                    onClick = onReload,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
private fun PageErrorOverlay(
    error: PageErrorInfo,
    onRetry: () -> Unit,
    onGoHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        NovaCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.Default.WifiOff,
                    contentDescription = "Page Load Error",
                    tint = NovaWarningAmber,
                    modifier = Modifier.size(30.dp)
                )
                Column {
                    Text("Unable to Reach Site", style = MaterialTheme.typography.headlineSmall, color = NovaTextPrimary)
                    Text(error.description, style = MaterialTheme.typography.bodySmall, color = NovaTextSecondary)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (error.failingUrl.isNotBlank()) {
                Text(
                    text = error.failingUrl,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = NovaTextMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onRetry, modifier = Modifier.weight(1f)) {
                    Text("Try Again")
                }
                FilledTonalButton(onClick = onGoHome, modifier = Modifier.weight(1f)) {
                    Text("Home")
                }
            }
        }
    }
}
