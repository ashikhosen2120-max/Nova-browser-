package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.adblock.BlockedRequestEvent
import com.example.browser.BrowserUtils
import com.example.data.db.BookmarkEntity
import com.example.data.db.DownloadEntity
import com.example.data.db.HistoryEntity
import com.example.ui.BrowserTab
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FaviconBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaErrorRed
import com.example.ui.theme.NovaIncognitoPurple
import com.example.ui.theme.NovaIncognitoPurpleBg
import com.example.ui.theme.NovaPrimary
import com.example.ui.theme.NovaPrimaryContainer
import com.example.ui.theme.NovaSecondary
import com.example.ui.theme.NovaShieldGreen
import com.example.ui.theme.NovaSurface
import com.example.ui.theme.NovaSurfaceVariant
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabSwitcherSheet(
    tabs: List<BrowserTab>,
    activeTabId: String,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onCloseAllIncognito: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NovaSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Open Tabs (${tabs.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = NovaTextPrimary
                )
                if (tabs.any { it.isIncognito }) {
                    TextButton(onClick = onCloseAllIncognito) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear Incognito")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onNewTab(false); onDismiss() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_new_tab"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Tab")
                }
                FilledTonalButton(
                    onClick = { onNewTab(true); onDismiss() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_new_incognito"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Incognito")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val isSelected = tab.id == activeTabId
                    val borderColor = when {
                        isSelected && tab.isIncognito -> NovaIncognitoPurple
                        isSelected -> NovaPrimary
                        else -> NovaBorder
                    }
                    Surface(
                        onClick = { onSelectTab(tab.id); onDismiss() },
                        shape = RoundedCornerShape(14.dp),
                        color = if (tab.isIncognito) NovaIncognitoPurpleBg.copy(alpha = 0.6f) else NovaSurfaceVariant,
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (tab.isIncognito) {
                                Icon(
                                    Icons.Default.VisibilityOff,
                                    contentDescription = "Incognito tab",
                                    tint = NovaIncognitoPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            } else {
                                FaviconBadge(
                                    faviconBase64 = tab.faviconBase64,
                                    fallbackTitle = tab.title
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tab.title.ifBlank { "New Tab" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NovaTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = BrowserUtils.extractDisplayHost(tab.url),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NovaTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onCloseTab(tab.id) }) {
                                Icon(Icons.Default.Close, contentDescription = "Close tab", tint = NovaTextSecondary)
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksSheet(
    bookmarks: List<BookmarkEntity>,
    onOpenUrl: (String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NovaSurface) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Bookmarks", style = MaterialTheme.typography.titleLarge, color = NovaTextPrimary)
            Spacer(modifier = Modifier.height(12.dp))
            if (bookmarks.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Bookmark,
                    title = "No bookmarks yet",
                    description = "Tap the star in the address bar to save pages to this profile."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(bookmarks, key = { it.id }) { bm ->
                        Surface(
                            onClick = { onOpenUrl(bm.url); onDismiss() },
                            shape = RoundedCornerShape(14.dp),
                            color = NovaSurfaceVariant,
                            border = BorderStroke(1.dp, NovaBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FaviconBadge(
                                    faviconBase64 = bm.faviconBase64,
                                    fallbackTitle = bm.title
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.title, style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(bm.url, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily, color = NovaTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete bookmark", tint = NovaTextMuted)
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorySheet(
    history: List<HistoryEntity>,
    onOpenUrl: (String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NovaSurface) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Browsing History", style = MaterialTheme.typography.titleLarge, color = NovaTextPrimary)
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Text("Clear All", color = NovaErrorRed)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (history.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.History,
                    title = "History is empty",
                    description = "Pages visited in normal tabs for this profile are listed here."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(history, key = { it.id }) { item ->
                        Surface(
                            onClick = { onOpenUrl(item.url); onDismiss() },
                            shape = RoundedCornerShape(14.dp),
                            color = NovaSurfaceVariant,
                            border = BorderStroke(1.dp, NovaBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.url, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily, color = NovaTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(BrowserUtils.formatVisitTimestamp(item.visitedAt), style = MaterialTheme.typography.labelSmall, color = NovaTextSecondary)
                                }
                                IconButton(onClick = { onDeleteItem(item.id) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove entry", tint = NovaTextMuted)
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsSheet(
    downloads: List<DownloadEntity>,
    onOpen: (DownloadEntity) -> Unit,
    onCancel: (Long) -> Unit,
    onRetry: (DownloadEntity) -> Unit,
    onDelete: (DownloadEntity) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NovaSurface) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Downloads", style = MaterialTheme.typography.titleLarge, color = NovaTextPrimary)
            Spacer(modifier = Modifier.height(12.dp))
            if (downloads.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Download,
                    title = "No downloads yet",
                    description = "Files downloaded in Nova Browser are stored privately and managed here."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(downloads, key = { it.id }) { dl ->
                        DownloadRowCard(dl, onOpen, onCancel, onRetry, onDelete)
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
fun DownloadRowCard(
    dl: DownloadEntity,
    onOpen: (DownloadEntity) -> Unit,
    onCancel: (Long) -> Unit,
    onRetry: (DownloadEntity) -> Unit,
    onDelete: (DownloadEntity) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NovaSurfaceVariant,
        border = BorderStroke(1.dp, NovaBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        dl.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = NovaTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${dl.status} • ${formatBytes(dl.downloadedBytes)}" +
                            if (dl.totalBytes > 0) " / ${formatBytes(dl.totalBytes)}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (dl.status == "FAILED") NovaErrorRed else NovaTextSecondary
                    )
                    if (!dl.errorMessage.isNullOrBlank()) {
                        Text(dl.errorMessage, style = MaterialTheme.typography.bodySmall, color = NovaErrorRed)
                    }
                }
                when (dl.status) {
                    "COMPLETED" -> {
                        IconButton(onClick = { onOpen(dl) }) {
                            Icon(Icons.Default.OpenInNew, contentDescription = "Open file", tint = NovaSecondary)
                        }
                    }
                    "DOWNLOADING", "QUEUED" -> {
                        IconButton(onClick = { onCancel(dl.id) }) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel download", tint = NovaErrorRed)
                        }
                    }
                    else -> {
                        IconButton(onClick = { onRetry(dl) }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Retry download", tint = NovaPrimary)
                        }
                    }
                }
                IconButton(onClick = { onDelete(dl) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete download", tint = NovaTextMuted)
                }
            }
            if (dl.status == "DOWNLOADING" && dl.totalBytes > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (dl.downloadedBytes.toFloat() / dl.totalBytes.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = NovaPrimary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockedRequestsSheet(
    currentHost: String?,
    isWhitelisted: Boolean,
    recentBlocked: List<BlockedRequestEvent>,
    onToggleWhitelist: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NovaSurface) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = NovaShieldGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Nova Shield", style = MaterialTheme.typography.titleLarge, color = NovaTextPrimary)
                }
                if (!currentHost.isNullOrBlank()) {
                    FilledTonalButton(onClick = { onToggleWhitelist(currentHost) }) {
                        Text(if (isWhitelisted) "Remove Whitelist" else "Whitelist Site")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (recentBlocked.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Shield,
                    title = "No blocked subresources yet",
                    description = "Ads and trackers intercepted by WebView request filtering appear here."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recentBlocked.take(40), key = { it.id }) { event ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NovaSurfaceVariant,
                            border = BorderStroke(1.dp, NovaBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        event.requestHost,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NovaTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "Rule: ${event.matchedRule} • on ${event.pageHost}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NovaTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusPill(label = event.category, dotColor = NovaShieldGreen, containerColor = NovaPrimaryContainer)
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var idx = 0
    while (value >= 1024 && idx < units.lastIndex) {
        value /= 1024.0
        idx++
    }
    return if (idx == 0) "${bytes} B" else String.format("%.1f %s", value, units[idx])
}
