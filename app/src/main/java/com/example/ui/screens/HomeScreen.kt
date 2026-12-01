package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.browser.BrowserUtils
import com.example.data.db.BookmarkEntity
import com.example.data.db.HistoryEntity
import com.example.data.db.ProfileEntity
import com.example.data.prefs.BrowserPreferencesState
import com.example.proxy.ProxyBridgeState
import com.example.ui.NovaDestination
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FaviconBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.ZeXaNWaveBackground
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaBorderSubtle
import com.example.ui.theme.NovaErrorRed
import com.example.ui.theme.NovaIncognitoPurple
import com.example.ui.theme.NovaIncognitoPurpleBg
import com.example.ui.theme.NovaPrimary
import com.example.ui.theme.NovaSecondary
import com.example.ui.theme.NovaShieldGreen
import com.example.ui.theme.NovaShieldGreenBg
import com.example.ui.theme.NovaSurface
import com.example.ui.theme.NovaSurfaceElevated
import com.example.ui.theme.NovaSurfaceVariant
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaWarningAmber
import com.example.ui.theme.SpaceGroteskFamily
import com.example.vpn.VpnTunnelState

@Composable
fun HomeScreen(
    prefs: BrowserPreferencesState,
    activeProfile: ProfileEntity?,
    bookmarks: List<BookmarkEntity>,
    recentHistory: List<HistoryEntity>,
    vpnState: VpnTunnelState,
    proxyState: ProxyBridgeState,
    sessionBlockedCount: Int,
    onSearchOrUrl: (String) -> Unit,
    onOpenIncognitoQuery: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onNavigate: (NovaDestination) -> Unit,
    onAddBookmark: (String, String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onClearQuickSession: () -> Unit
) {
    var searchText by remember { mutableStateOf("") }
    var showAddBookmarkDialog by remember { mutableStateOf(false) }

    val submitSearch = {
        val q = searchText.trim()
        if (q.isNotEmpty()) {
            searchText = ""
            onSearchOrUrl(q)
        }
    }

    ZeXaNWaveBackground(glowColor = NovaPrimary) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Compact Header: Nova branding + privacy subtitle on left, profile badge on right
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(40.dp)
                                    .shadow(
                                        elevation = 10.dp,
                                        shape = RoundedCornerShape(12.dp),
                                        ambientColor = NovaSecondary,
                                        spotColor = NovaPrimary
                                    ),
                                shape = RoundedCornerShape(12.dp),
                                color = NovaSurfaceVariant,
                                border = BorderStroke(
                                    1.2.dp,
                                    Brush.linearGradient(listOf(NovaSecondary, NovaPrimary))
                                )
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.nova_launcher_icon),
                                    contentDescription = "Nova Browser Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = NovaTextPrimary)) { append("No") }
                                        withStyle(SpanStyle(color = NovaSecondary)) { append("va") }
                                        withStyle(SpanStyle(color = NovaTextPrimary)) { append(" Browser") }
                                    },
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Private • Local-First • Zero Telemetry",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NovaTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        StatusPill(
                            label = activeProfile?.name ?: "Personal",
                            dotColor = Color(activeProfile?.colorHex ?: 0xFF3B82F6),
                            modifier = Modifier.clickable { onNavigate(NovaDestination.SETTINGS) }
                        )
                    }
                }

                // 2. Compact Status Row: VPN status, Proxy status, Blocked Ads counter
                item {
                    val (vpnLabel, vpnColor) = when (vpnState) {
                        is VpnTunnelState.Connected -> "VPN: ${vpnState.serverName}" to NovaShieldGreen
                        is VpnTunnelState.Connecting -> "VPN: Sync" to NovaWarningAmber
                        is VpnTunnelState.Error -> "VPN: Error" to NovaErrorRed
                        VpnTunnelState.Disconnected -> "VPN: Off" to NovaTextMuted
                    }
                    val (proxyLabel, proxyColor) = when (proxyState) {
                        is ProxyBridgeState.Running -> "Proxy: ${proxyState.targetHost}" to NovaShieldGreen
                        is ProxyBridgeState.Error -> "Proxy: Error" to NovaErrorRed
                        ProxyBridgeState.Stopped -> "Proxy: Off" to NovaTextMuted
                    }
                    val adsLabel = if (prefs.adBlockEnabled) {
                        if (sessionBlockedCount > 0) "Blocked: ${prefs.totalBlockedCount} (+$sessionBlockedCount)"
                        else "Blocked: ${prefs.totalBlockedCount}"
                    } else {
                        "Shield: Off"
                    }
                    val adsColor = if (prefs.adBlockEnabled) NovaShieldGreen else NovaWarningAmber

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactHomeStatusChip(
                            label = vpnLabel,
                            dotColor = vpnColor,
                            containerColor = if (vpnState is VpnTunnelState.Connected) NovaShieldGreenBg else NovaSurfaceElevated,
                            onClick = { onNavigate(NovaDestination.VPN) },
                            modifier = Modifier.weight(1f)
                        )
                        CompactHomeStatusChip(
                            label = proxyLabel,
                            dotColor = proxyColor,
                            containerColor = if (proxyState is ProxyBridgeState.Running) NovaShieldGreenBg else NovaSurfaceElevated,
                            onClick = { onNavigate(NovaDestination.PROXY) },
                            modifier = Modifier.weight(1f)
                        )
                        CompactHomeStatusChip(
                            label = adsLabel,
                            dotColor = adsColor,
                            containerColor = if (prefs.adBlockEnabled) NovaShieldGreenBg else NovaSurfaceElevated,
                            onClick = { onNavigate(NovaDestination.TOOLS) },
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                }

                // 3 & 4. Compact Pill Search Bar + Single-Row Quick Actions (Browse, Incognito, Clear Data)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = NovaSurfaceElevated.copy(alpha = 0.94f),
                            border = BorderStroke(
                                1.1.dp,
                                Brush.horizontalGradient(
                                    listOf(NovaPrimary.copy(alpha = 0.7f), NovaSecondary.copy(alpha = 0.8f))
                                )
                            ),
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = NovaSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchText.isEmpty()) {
                                        Text(
                                            text = "Search ${prefs.searchEngine.label} or enter URL…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NovaTextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = searchText,
                                        onValueChange = { searchText = it },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("home_search_input")
                                            .onPreviewKeyEvent { event ->
                                                if (event.type == KeyEventType.KeyDown &&
                                                    (event.key == Key.Enter || event.key == Key.NumPadEnter)
                                                ) {
                                                    submitSearch()
                                                    true
                                                } else false
                                            },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = NovaTextPrimary,
                                            fontSize = 14.sp
                                        ),
                                        cursorBrush = SolidColor(NovaSecondary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                        keyboardActions = KeyboardActions(onGo = { submitSearch() })
                                    )
                                }
                                if (searchText.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        onClick = { submitSearch() },
                                        shape = CircleShape,
                                        color = NovaPrimary,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .testTag("home_search_submit")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = "Go",
                                                tint = NovaTextPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val q = searchText.trim()
                                    if (q.isNotEmpty()) {
                                        searchText = ""
                                        onSearchOrUrl(q)
                                    } else {
                                        onNewTab(false)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("home_new_tab_button"),
                                shape = RoundedCornerShape(13.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NovaPrimary,
                                    contentColor = NovaTextPrimary
                                )
                            ) {
                                Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Browse", maxLines = 1, style = MaterialTheme.typography.labelLarge)
                            }

                            FilledTonalButton(
                                onClick = {
                                    val q = searchText.trim()
                                    if (q.isNotEmpty()) {
                                        searchText = ""
                                        onOpenIncognitoQuery(q)
                                    } else {
                                        onNewTab(true)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("home_incognito_button"),
                                shape = RoundedCornerShape(13.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = NovaIncognitoPurpleBg,
                                    contentColor = NovaIncognitoPurple
                                )
                            ) {
                                Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Incognito", maxLines = 1, style = MaterialTheme.typography.labelLarge)
                            }

                            FilledTonalButton(
                                onClick = onClearQuickSession,
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("home_shred_button"),
                                shape = RoundedCornerShape(13.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = NovaSurfaceVariant,
                                    contentColor = NovaSecondary
                                )
                            ) {
                                Icon(
                                    Icons.Default.DeleteSweep,
                                    contentDescription = "Clear cache & cookies",
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // 5. Bookmarks Two-Column Grid
                item {
                    SectionHeader(
                        title = "Bookmarks",
                        subtitle = "${bookmarks.size} saved • ${activeProfile?.name ?: "Personal"}",
                        trailing = {
                            Surface(
                                onClick = { showAddBookmarkDialog = true },
                                shape = CircleShape,
                                color = NovaSurfaceElevated,
                                border = BorderStroke(1.dp, NovaBorder),
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("home_add_bookmark_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = "Add Bookmark",
                                        tint = NovaSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    )
                }

                if (bookmarks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Bookmark,
                            title = "No bookmarks yet",
                            description = "Tap + or star a page in the browser to save sites here."
                        )
                    }
                } else {
                    val rows = bookmarks.chunked(2)
                    items(rows) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { bm ->
                                Surface(
                                    onClick = { onSearchOrUrl(bm.url) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bookmark_card_${bm.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = NovaSurfaceVariant.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, NovaBorder.copy(alpha = 0.75f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FaviconBadge(
                                            faviconBase64 = bm.faviconBase64,
                                            fallbackTitle = bm.title,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = bm.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = NovaTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = BrowserUtils.extractDisplayHost(bm.url),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = NovaTextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteBookmark(bm.id) },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Remove bookmark",
                                                tint = NovaTextMuted,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // 6. Recent Activity as compact horizontal history cards (favicon, title, URL, visit time)
                item {
                    SectionHeader(
                        title = "Recent Activity",
                        subtitle = if (recentHistory.isEmpty()) "No browsing history recorded" else "${recentHistory.size} saved visit(s)"
                    )
                }

                if (recentHistory.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.History,
                            title = "Clean slate",
                            description = "Visited pages appear here. Incognito tabs are never logged."
                        )
                    }
                } else {
                    items(recentHistory.take(6), key = { it.id }) { item ->
                        val matchedFavicon = remember(item.url, bookmarks) {
                            bookmarks.firstOrNull { it.url == item.url }?.faviconBase64
                        }
                        Surface(
                            onClick = { onSearchOrUrl(item.url) },
                            modifier = Modifier.testTag("history_card_${item.id}"),
                            shape = RoundedCornerShape(14.dp),
                            color = NovaSurface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, NovaBorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FaviconBadge(
                                    faviconBase64 = matchedFavicon,
                                    fallbackTitle = item.title.ifBlank { BrowserUtils.extractDisplayHost(item.url) },
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title.ifBlank { BrowserUtils.extractDisplayHost(item.url) },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = NovaTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NovaTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = BrowserUtils.formatVisitTimestamp(item.visitedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NovaTextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBookmarkDialog) {
        AddBookmarkDialog(
            onDismiss = { showAddBookmarkDialog = false },
            onSave = { title, url ->
                val normalized = BrowserUtils.resolveInputToUrl(url, prefs.searchEngine, prefs.httpsFirst)
                onAddBookmark(title.ifBlank { BrowserUtils.extractDisplayHost(normalized) }, normalized)
                showAddBookmarkDialog = false
            }
        )
    }
}

@Composable
private fun AddBookmarkDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Bookmark") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL (e.g., https://eff.org)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (url.isNotBlank()) onSave(title, url) },
                enabled = url.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CompactHomeStatusChip(
    label: String,
    dotColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.5.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = NovaTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
