package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.ProfileEntity
import com.example.data.prefs.BrowserPreferencesState
import com.example.data.prefs.SearchEngine
import com.example.ui.components.NovaCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.ZeXaNWaveBackground
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaErrorRed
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

@Composable
fun SettingsScreen(
    prefs: BrowserPreferencesState,
    profiles: List<ProfileEntity>,
    onSwitchProfile: (Long) -> Unit,
    onCreateProfile: (String, Long) -> String?,
    onClearProfileData: (Long) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onSetBlockThirdPartyCookies: (Boolean) -> Unit,
    onSetHttpsFirst: (Boolean) -> Unit,
    onSetSafeBrowsing: (Boolean) -> Unit,
    onSetJavaScriptEnabled: (Boolean) -> Unit,
    onSetClearOnExit: (Boolean) -> Unit,
    onClearBrowsingData: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler(onBack = onBackToHome)

    var showCreateProfileDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    val activeProfile = profiles.firstOrNull { it.id == prefs.activeProfileId } ?: profiles.firstOrNull()

    ZeXaNWaveBackground(glowColor = Color(activeProfile?.colorHex ?: 0xFF3B82F6)) {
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
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = NovaPrimaryContainer,
                                border = BorderStroke(1.dp, NovaSecondary.copy(alpha = 0.6f)),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Settings, contentDescription = null, tint = NovaSecondary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Settings & Profiles",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = NovaTextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Profile Isolation & Privacy Controls",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NovaTextSecondary
                                )
                            }
                        }
                        StatusPill(
                            label = "Active",
                            dotColor = NovaShieldGreen,
                            containerColor = NovaShieldGreenBg
                        )
                    }
                }

                // ZeXaN Profile Hero Card (no fake plans or promo codes)
                item {
                    val accent = Color(activeProfile?.colorHex ?: 0xFF3B82F6)
                    val profileName = activeProfile?.name ?: "Personal"
                    val initials = profileName.trim().take(2).ifBlank { "NB" }

                    NovaCard(highlighted = true) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                modifier = Modifier.size(72.dp),
                                shape = CircleShape,
                                color = accent.copy(alpha = 0.25f),
                                border = BorderStroke(2.dp, NovaSecondary)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = initials,
                                        color = NovaTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = profileName,
                                style = MaterialTheme.typography.titleLarge,
                                color = NovaTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Isolated bookmarks, history & browsing workspace",
                                style = MaterialTheme.typography.bodySmall,
                                color = NovaTextSecondary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(
                                    label = "Local Isolated Store",
                                    dotColor = NovaShieldGreen,
                                    containerColor = NovaShieldGreenBg
                                )
                                StatusPill(
                                    label = "${profiles.size} Profile(s)",
                                    dotColor = NovaSecondary,
                                    containerColor = NovaSurfaceElevated
                                )
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Browser Profiles",
                        subtitle = "Switch or manage local profiles",
                        trailing = {
                            FilledTonalButton(
                                onClick = { showCreateProfileDialog = true },
                                modifier = Modifier.testTag("settings_add_profile_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Profile")
                            }
                        }
                    )
                }

                items(profiles, key = { it.id }) { profile ->
                    val isActive = profile.id == prefs.activeProfileId
                    Surface(
                        onClick = { onSwitchProfile(profile.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isActive) NovaPrimaryContainer.copy(alpha = 0.65f) else NovaSurfaceVariant,
                        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) NovaSecondary else NovaBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(profile.colorHex).copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color(profile.colorHex))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(profile.name, style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary, fontWeight = FontWeight.SemiBold)
                                    if (isActive) {
                                        StatusPill(label = "Active", dotColor = NovaShieldGreen, containerColor = NovaShieldGreenBg)
                                    }
                                }
                                Text("Separate bookmarks & history store", style = MaterialTheme.typography.bodySmall, color = NovaTextMuted)
                            }
                            IconButton(onClick = { onClearProfileData(profile.id) }) {
                                Icon(Icons.Default.CleaningServices, contentDescription = "Clear profile data", tint = NovaTextSecondary)
                            }
                            if (profiles.size > 1) {
                                IconButton(onClick = { onDeleteProfile(profile.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete profile", tint = NovaTextMuted)
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Search Engine",
                        subtitle = "Used by the Home & Browser omnibox"
                    )
                }

                item {
                    NovaCard {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SearchEngine.entries.forEach { engine ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectSearchEngine(engine) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = prefs.searchEngine == engine,
                                        onClick = { onSelectSearchEngine(engine) }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.Default.Search, contentDescription = null, tint = NovaSecondary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(engine.label, style = MaterialTheme.typography.bodyLarge, color = NovaTextPrimary)
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Privacy & Security",
                        subtitle = "WebView hardening & data lifecycle"
                    )
                }

                item {
                    NovaCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SettingSwitchRow(
                                title = "Block Third-Party Cookies",
                                subtitle = "Prevent cross-site cookie tracking",
                                checked = prefs.blockThirdPartyCookies,
                                onCheckedChange = onSetBlockThirdPartyCookies
                            )
                            SettingSwitchRow(
                                title = "HTTPS-First Navigation",
                                subtitle = "Default typed domains to HTTPS://",
                                checked = prefs.httpsFirst,
                                onCheckedChange = onSetHttpsFirst
                            )
                            SettingSwitchRow(
                                title = "Google Safe Browsing",
                                subtitle = "Android WebView phishing & malware protection",
                                checked = prefs.safeBrowsingEnabled,
                                onCheckedChange = onSetSafeBrowsing
                            )
                            SettingSwitchRow(
                                title = "Enable JavaScript",
                                subtitle = "Disable for maximum attack surface reduction",
                                checked = prefs.javaScriptEnabled,
                                onCheckedChange = onSetJavaScriptEnabled
                            )
                            SettingSwitchRow(
                                title = "Clear Cache & Cookies on Exit",
                                subtitle = "Automatically wipe WebView storage when closing Nova",
                                checked = prefs.clearOnExit,
                                onCheckedChange = onSetClearOnExit
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = { showClearDataDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_clear_data_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NovaErrorRed)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Clear Browsing Data…")
                            }
                        }
                    }
                }

                item {
                    NovaCard {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = NovaShieldGreen, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Nova Browser Privacy Promise", style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary)
                                Text(
                                    "Nova Browser stores all profiles, bookmarks, history, proxy settings, and VPN endpoints locally on your device. No analytics, telemetry, or browsing history is ever collected or transmitted.",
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

    if (showCreateProfileDialog) {
        CreateProfileDialog(
            onDismiss = { showCreateProfileDialog = false },
            onSave = { name, color ->
                val error = onCreateProfile(name, color)
                if (error == null) showCreateProfileDialog = false
                error
            }
        )
    }

    if (showClearDataDialog) {
        ClearBrowsingDataDialog(
            onDismiss = { showClearDataDialog = false },
            onConfirm = { cache, cookies, storage, history ->
                onClearBrowsingData(cache, cookies, storage, history)
                showClearDataDialog = false
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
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
            Text(title, style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NovaTextMuted)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CreateProfileDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long) -> String?
) {
    var name by remember { mutableStateOf("") }
    val palette = listOf(0xFF3B82F6L, 0xFF10B981L, 0xFFA855F7L, 0xFFF59E0BL, 0xFF38BDF8L)
    var selectedColor by remember { mutableLongStateOf(palette.first()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Browser Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name (e.g., Work)") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    palette.forEach { hex ->
                        Surface(
                            onClick = { selectedColor = hex },
                            shape = CircleShape,
                            color = Color(hex),
                            border = if (selectedColor == hex) BorderStroke(3.dp, NovaTextPrimary) else null,
                            modifier = Modifier.size(32.dp)
                        ) {}
                    }
                }
                if (errorMsg != null) Text(errorMsg ?: "", style = MaterialTheme.typography.bodySmall, color = NovaErrorRed)
            }
        },
        confirmButton = {
            Button(onClick = { errorMsg = onSave(name, selectedColor) }) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ClearBrowsingDataDialog(
    onDismiss: () -> Unit,
    onConfirm: (Boolean, Boolean, Boolean, Boolean) -> Unit
) {
    var cache by remember { mutableStateOf(true) }
    var cookies by remember { mutableStateOf(true) }
    var storage by remember { mutableStateOf(true) }
    var history by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Browsing Data") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CheckOptionRow("WebView Cache", cache) { cache = it }
                CheckOptionRow("Cookies & Sessions", cookies) { cookies = it }
                CheckOptionRow("Site Storage & Form Data", storage) { storage = it }
                CheckOptionRow("Active Profile History", history) { history = it }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(cache, cookies, storage, history) },
                colors = ButtonDefaults.buttonColors(containerColor = NovaErrorRed)
            ) {
                Text("Clear Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CheckOptionRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = NovaTextPrimary)
    }
}
