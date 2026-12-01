package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.adblock.BlockedRequestEvent
import com.example.data.db.DownloadEntity
import com.example.data.db.FilterRuleEntity
import com.example.data.db.WhitelistEntity
import com.example.data.prefs.BrowserPreferencesState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NovaCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ZeXaNWaveBackground
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaPrimaryContainer
import com.example.ui.theme.NovaSecondary
import com.example.ui.theme.NovaShieldGreen
import com.example.ui.theme.NovaSurface
import com.example.ui.theme.NovaSurfaceElevated
import com.example.ui.theme.NovaSurfaceVariant
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary

@Composable
fun ToolsScreen(
    prefs: BrowserPreferencesState,
    sessionBlockedCount: Int,
    recentBlocked: List<BlockedRequestEvent>,
    filterRules: List<FilterRuleEntity>,
    whitelist: List<WhitelistEntity>,
    downloads: List<DownloadEntity>,
    onToggleAdBlock: (Boolean) -> Unit,
    onToggleTrackingProtection: (Boolean) -> Unit,
    onToggleStripTrackingParams: (Boolean) -> Unit,
    onAddFilterRule: (String) -> String?,
    onToggleFilterRule: (FilterRuleEntity) -> Unit,
    onDeleteFilterRule: (FilterRuleEntity) -> Unit,
    onAddWhitelistDomain: (String) -> Unit,
    onRemoveWhitelist: (WhitelistEntity) -> Unit,
    onOpenDownload: (DownloadEntity) -> Unit,
    onCancelDownload: (Long) -> Unit,
    onRetryDownload: (DownloadEntity) -> Unit,
    onDeleteDownload: (DownloadEntity) -> Unit,
    onShredData: () -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler(onBack = onBackToHome)

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddRuleDialog by remember { mutableStateOf(false) }
    var showAddWhitelistDialog by remember { mutableStateOf(false) }

    ZeXaNWaveBackground(glowColor = if (selectedTab == 2) NovaSecondary else NovaShieldGreen) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NovaPrimaryContainer,
                        border = BorderStroke(1.dp, NovaSecondary.copy(alpha = 0.6f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = NovaSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "Privacy & Tools",
                            style = MaterialTheme.typography.headlineSmall,
                            color = NovaTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "AdBlocker • Filter Lists • Download Manager",
                            style = MaterialTheme.typography.bodySmall,
                            color = NovaTextSecondary
                        )
                    }
                }

                // ZeXaN Pill Segmented Tab Switcher
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = NovaSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, NovaBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf(
                            "Ad Blocker",
                            "Filters & Allow",
                            "Downloads (${downloads.size})"
                        )
                        tabs.forEachIndexed { idx, label ->
                            val selected = selectedTab == idx
                            Surface(
                                onClick = { selectedTab = idx },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) NovaPrimaryContainer else Color.Transparent,
                                border = if (selected) BorderStroke(1.dp, NovaSecondary.copy(alpha = 0.55f)) else null
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) NovaSecondary else NovaTextMuted,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            item {
                                NovaCard(highlighted = prefs.adBlockEnabled) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Ad & Tracker Shield", style = MaterialTheme.typography.titleMedium, color = NovaTextPrimary, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${prefs.totalBlockedCount} total blocked • $sessionBlockedCount this session",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = NovaShieldGreen
                                            )
                                        }
                                        Switch(
                                            checked = prefs.adBlockEnabled,
                                            onCheckedChange = onToggleAdBlock,
                                            modifier = Modifier.testTag("tools_adblock_switch")
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    ToggleRow(
                                        title = "Tracking Protection",
                                        subtitle = "Block analytics & telemetry scripts",
                                        checked = prefs.trackingProtectionEnabled,
                                        onCheckedChange = onToggleTrackingProtection
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    ToggleRow(
                                        title = "Strip URL Tracking Parameters",
                                        subtitle = "Remove utm_*, fbclid, gclid, igshid from links",
                                        checked = prefs.stripTrackingParams,
                                        onCheckedChange = onToggleStripTrackingParams
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    FilledTonalButton(
                                        onClick = onShredData,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tools_shred_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Shred WebView Cache & Cookies Now")
                                    }
                                }
                            }

                            item {
                                NovaCard {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Default.Info, contentDescription = null, tint = NovaSecondary, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("WebView Filtering Capabilities & Limits", style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary)
                                            Text(
                                                "Nova Shield intercepts HTTP/HTTPS subresource requests inside WebViewClient.shouldInterceptRequest() before scripts, pixels, or ad frames load. Limitations: it does not perform CSS cosmetic element hiding (e.g. collapsing empty ad containers) or block requests made outside Nova's WebView.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = NovaTextSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                SectionHeader(
                                    title = "Recently Blocked Requests",
                                    subtitle = if (recentBlocked.isEmpty()) "Browse in Nova to see intercepted trackers" else "Tap Allow Site to whitelist"
                                )
                            }

                            if (recentBlocked.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Default.Shield,
                                        title = "No blocked requests logged yet",
                                        description = "Requests matching active filter rules during browsing appear here."
                                    )
                                }
                            } else {
                                items(recentBlocked.take(25), key = { it.id }) { event ->
                                    Surface(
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
                                                Text(event.requestHost, style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMonoFamily, color = NovaTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("On ${event.pageHost} • ${event.matchedRule}", style = MaterialTheme.typography.bodySmall, color = NovaTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            TextButton(onClick = { onAddWhitelistDomain(event.pageHost) }) {
                                                Text("Allow Site")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            item {
                                SectionHeader(
                                    title = "Website Whitelist",
                                    subtitle = "Sites where Ad Blocker is bypassed",
                                    trailing = {
                                        FilledTonalButton(onClick = { showAddWhitelistDialog = true }) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add Site")
                                        }
                                    }
                                )
                            }

                            if (whitelist.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Default.VerifiedUser,
                                        title = "No whitelisted sites",
                                        description = "Add domains that require ads or scripts to function properly."
                                    )
                                }
                            } else {
                                items(whitelist, key = { it.id }) { entry ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = NovaSurfaceVariant,
                                        border = BorderStroke(1.dp, NovaBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(entry.domain, style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMonoFamily, color = NovaTextPrimary, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { onRemoveWhitelist(entry) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Remove whitelist", tint = NovaTextMuted)
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                SectionHeader(
                                    title = "Filter Lists (${filterRules.count { it.isEnabled }} active)",
                                    subtitle = "Custom rules + built-in ad/tracker list",
                                    trailing = {
                                        FilledTonalButton(onClick = { showAddRuleDialog = true }) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add Rule")
                                        }
                                    }
                                )
                            }

                            items(filterRules, key = { it.id }) { rule ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = NovaSurfaceVariant,
                                    border = BorderStroke(1.dp, NovaBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.FilterList, contentDescription = null, tint = NovaSecondary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rule.pattern, style = MaterialTheme.typography.bodyMedium, fontFamily = JetBrainsMonoFamily, color = NovaTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(if (rule.isBuiltIn) "Built-in • ${rule.category}" else "Custom rule", style = MaterialTheme.typography.labelSmall, color = NovaTextMuted)
                                        }
                                        if (!rule.isBuiltIn) {
                                            IconButton(onClick = { onDeleteFilterRule(rule) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete rule", tint = NovaTextMuted)
                                            }
                                        }
                                        Switch(checked = rule.isEnabled, onCheckedChange = { onToggleFilterRule(rule) })
                                    }
                                }
                            }
                        }

                        2 -> {
                            item {
                                SectionHeader(
                                    title = "Download Manager",
                                    subtitle = "${downloads.size} downloaded file(s) • Android DownloadManager"
                                )
                            }
                            if (downloads.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Default.Download,
                                        title = "No downloads yet",
                                        description = "Files you download while browsing the web will automatically appear here and save to device storage."
                                    )
                                }
                            } else {
                                items(downloads, key = { it.id }) { dl ->
                                    DownloadRowCard(dl, onOpenDownload, onCancelDownload, onRetryDownload, onDeleteDownload)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddRuleDialog) {
        var ruleInput by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showAddRuleDialog = false },
            title = { Text("Add Custom Filter Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ruleInput,
                        onValueChange = { ruleInput = it },
                        label = { Text("Domain or ||domain.com^") },
                        singleLine = true
                    )
                    if (error != null) Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                Button(onClick = {
                    error = onAddFilterRule(ruleInput)
                    if (error == null) showAddRuleDialog = false
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddRuleDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddWhitelistDialog) {
        var domainInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddWhitelistDialog = false },
            title = { Text("Whitelist Website") },
            text = {
                OutlinedTextField(
                    value = domainInput,
                    onValueChange = { domainInput = it },
                    label = { Text("Domain (e.g., example.com)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (domainInput.isNotBlank()) {
                            onAddWhitelistDomain(domainInput)
                            showAddWhitelistDialog = false
                        }
                    },
                    enabled = domainInput.isNotBlank()
                ) { Text("Whitelist") }
            },
            dismissButton = {
                TextButton(onClick = { showAddWhitelistDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NovaTextMuted)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
