package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.ProxyProfileEntity
import com.example.proxy.ProxyBridgeState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NovaCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.ZeXaNWaveBackground
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaErrorRed
import com.example.ui.theme.NovaErrorRedBg
import com.example.ui.theme.NovaPrimary
import com.example.ui.theme.NovaPrimaryContainer
import com.example.ui.theme.NovaSecondary
import com.example.ui.theme.NovaShieldGreen
import com.example.ui.theme.NovaShieldGreenBg
import com.example.ui.theme.NovaSurfaceElevated
import com.example.ui.theme.NovaSurfaceVariant
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaWarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProxyScreen(
    proxyRoutingEnabled: Boolean,
    proxyBridgeState: ProxyBridgeState,
    isWebViewProxySupported: Boolean,
    profiles: List<ProxyProfileEntity>,
    testingProxyIds: Set<Long>,
    onToggleRouting: (Boolean) -> Unit,
    onActivateProfile: (ProxyProfileEntity) -> Unit,
    onTestProfile: (ProxyProfileEntity) -> Unit,
    onSaveProfile: (Long, String, String, String, String, String, String) -> String?,
    onDeleteProfile: (ProxyProfileEntity) -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler(onBack = onBackToHome)

    var editingProfile by remember { mutableStateOf<ProxyProfileEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    val isRunning = proxyBridgeState is ProxyBridgeState.Running

    ZeXaNWaveBackground(glowColor = if (isRunning) NovaShieldGreen else NovaPrimary) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = NovaPrimaryContainer,
                            border = BorderStroke(1.dp, NovaSecondary.copy(alpha = 0.6f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Hub, contentDescription = null, tint = NovaSecondary, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "SOCKS5 Proxy",
                                style = MaterialTheme.typography.headlineSmall,
                                color = NovaTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Authenticated loopback HTTP-to-SOCKS5 bridge",
                                style = MaterialTheme.typography.bodySmall,
                                color = NovaTextSecondary
                            )
                        }
                    }
                }

                item {
                    NovaCard(highlighted = isRunning) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SOCKS5 Proxy Routing", style = MaterialTheme.typography.titleMedium, color = NovaTextPrimary, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = when (proxyBridgeState) {
                                        is ProxyBridgeState.Running -> "Bridge active on 127.0.0.1:${proxyBridgeState.localPort}"
                                        is ProxyBridgeState.Error -> "Bridge error: ${proxyBridgeState.message}"
                                        ProxyBridgeState.Stopped -> "Local HTTP-to-SOCKS5 bridge stopped"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NovaTextSecondary
                                )
                            }
                            Switch(
                                checked = proxyRoutingEnabled,
                                onCheckedChange = onToggleRouting,
                                modifier = Modifier.testTag("proxy_routing_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusPill(
                                label = if (isWebViewProxySupported) "WebView ProxyOverride: Supported" else "ProxyOverride Unsupported",
                                dotColor = if (isWebViewProxySupported) NovaShieldGreen else NovaWarningAmber,
                                containerColor = if (isWebViewProxySupported) NovaShieldGreenBg else NovaSurfaceElevated
                            )
                            if (proxyBridgeState is ProxyBridgeState.Running) {
                                StatusPill(
                                    label = "${formatBytes(proxyBridgeState.bytesRelayed)} relayed",
                                    dotColor = NovaSecondary,
                                    containerColor = NovaPrimaryContainer
                                )
                            }
                        }

                        if (proxyBridgeState is ProxyBridgeState.Running) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NovaSurfaceElevated,
                                border = BorderStroke(1.dp, NovaShieldGreen.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Upstream: ${proxyBridgeState.profileName} (${proxyBridgeState.targetHost}:${proxyBridgeState.targetPort})", style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary)
                                    Text("Loopback Listener: 127.0.0.1:${proxyBridgeState.localPort} • Active Sockets: ${proxyBridgeState.activeConnections}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily, color = NovaTextSecondary)
                                }
                            }
                        } else if (proxyBridgeState is ProxyBridgeState.Error) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NovaErrorRedBg,
                                border = BorderStroke(1.dp, NovaErrorRed.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    proxyBridgeState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NovaErrorRed,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                // ZeXaN-style Add Proxy action bar
                item {
                    Surface(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("proxy_add_button"),
                        shape = RoundedCornerShape(16.dp),
                        color = NovaPrimaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, NovaSecondary.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Add SOCKS5 Profile", style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary, fontWeight = FontWeight.SemiBold)
                                Text("Configure host, port, and optional RFC 1929 auth", style = MaterialTheme.typography.bodySmall, color = NovaTextSecondary)
                            }
                            Icon(Icons.Default.Add, contentDescription = "Add Proxy", tint = NovaSecondary)
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Saved Proxy Profiles",
                        subtitle = "${profiles.size} saved upstream configuration(s)"
                    )
                }

                if (profiles.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Hub,
                            title = "No SOCKS5 profiles saved",
                            description = "Add your SOCKS5 host, port, and optional RFC 1929 credentials to test connectivity and route WebView traffic through the local bridge."
                        )
                    }
                } else {
                    items(profiles, key = { it.id }) { profile ->
                        val isTesting = testingProxyIds.contains(profile.id)
                        Surface(
                            onClick = { onActivateProfile(profile) },
                            shape = RoundedCornerShape(18.dp),
                            color = if (profile.isActive) NovaPrimaryContainer.copy(alpha = 0.65f) else NovaSurfaceVariant,
                            border = BorderStroke(if (profile.isActive) 1.5.dp else 1.dp, if (profile.isActive) NovaSecondary else NovaBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = profile.isActive,
                                        onClick = { onActivateProfile(profile) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                profile.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = NovaTextPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (profile.isActive) {
                                                StatusPill(label = "Selected", dotColor = NovaSecondary, containerColor = NovaSurfaceElevated)
                                            }
                                        }
                                        Text(
                                            "${profile.host}:${profile.port}" +
                                                if (profile.username.isNotBlank()) " • auth: ${profile.username}" else " • no auth",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = NovaTextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { editingProfile = profile }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit proxy", tint = NovaTextSecondary)
                                    }
                                    IconButton(onClick = { onDeleteProfile(profile) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete proxy", tint = NovaTextMuted)
                                    }
                                }

                                if (!profile.lastTestMessage.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = profile.lastTestMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (profile.lastLatencyMs != null) NovaShieldGreen else NovaErrorRed
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    OutlinedButton(
                                        onClick = { onTestProfile(profile) },
                                        enabled = !isTesting,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("proxy_test_${profile.id}")
                                    ) {
                                        if (isTesting) {
                                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Testing…")
                                        } else {
                                            Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Test Connection")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    NovaCard {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = NovaSecondary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Why Nova Uses a Local Bridge", style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary)
                                Text(
                                    "Android WebView's ProxyController does not natively support authenticated SOCKS5 proxies. Nova Browser runs an authenticated local HTTP/CONNECT loopback bridge on 127.0.0.1, applies WebView ProxyOverride to that loopback port, and tunnels every WebView TCP stream through RFC 1928/1929 SOCKS5 with remote domain resolution.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NovaTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingProfile != null) {
        val target = editingProfile
        ProxyProfileDialog(
            initial = target,
            onDismiss = {
                showCreateDialog = false
                editingProfile = null
            },
            onSave = { name, host, port, user, pass, notes ->
                val error = onSaveProfile(target?.id ?: 0L, name, host, port, user, pass, notes)
                if (error == null) {
                    showCreateDialog = false
                    editingProfile = null
                }
                error
            }
        )
    }
}

@Composable
private fun ProxyProfileDialog(
    initial: ProxyProfileEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> String?
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var host by remember { mutableStateOf(initial?.host ?: "") }
    var port by remember { mutableStateOf(initial?.port?.toString() ?: "1080") }
    var username by remember { mutableStateOf(initial?.username ?: "") }
    var password by remember { mutableStateOf(initial?.password ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add SOCKS5 Proxy" else "Edit SOCKS5 Proxy") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Profile Name") }, singleLine = true)
                OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("SOCKS5 Host / IP") }, singleLine = true)
                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it },
                    label = { Text("Port (1–65535)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username (optional)") }, singleLine = true)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password (optional)") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Toggle password visibility")
                        }
                    }
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, singleLine = true)
                if (errorMsg != null) {
                    Text(errorMsg ?: "", style = MaterialTheme.typography.bodySmall, color = NovaErrorRed)
                }
            }
        },
        confirmButton = {
            Button(onClick = { errorMsg = onSave(name, host, port, username, password, notes) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
