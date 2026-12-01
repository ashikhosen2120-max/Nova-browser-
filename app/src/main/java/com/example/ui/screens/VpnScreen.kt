package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.VpnServerEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NovaCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.ZeXaNWaveBackground
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaBorderSubtle
import com.example.ui.theme.NovaErrorRed
import com.example.ui.theme.NovaErrorRedBg
import com.example.ui.theme.NovaPrimary
import com.example.ui.theme.NovaPrimaryContainer
import com.example.ui.theme.NovaSecondary
import com.example.ui.theme.NovaShieldGreen
import com.example.ui.theme.NovaShieldGreenBg
import com.example.ui.theme.NovaSurface
import com.example.ui.theme.NovaSurfaceElevated
import com.example.ui.theme.NovaSurfaceVariant
import com.example.ui.theme.NovaTertiary
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaWarningAmber
import com.example.ui.theme.NovaWarningAmberBg
import com.example.ui.theme.SpaceGroteskFamily
import com.example.vpn.VpnTunnelState
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun VpnScreen(
    vpnState: VpnTunnelState,
    servers: List<VpnServerEntity>,
    selectedServerId: Long?,
    autoConnect: Boolean,
    onSetAutoConnect: (Boolean) -> Unit,
    onSelectServer: (Long) -> Unit,
    onPrepareVpnIntent: () -> android.content.Intent?,
    onStartVpn: (Long) -> Unit,
    onStopVpn: () -> Unit,
    onVpnPermissionDenied: () -> Unit,
    onImportConfig: (String, String) -> String?,
    onSaveServer: (Long, String, String, String, String, String, String, String, String) -> String?,
    onDeleteServer: (VpnServerEntity) -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler(onBack = onBackToHome)

    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingServer by remember { mutableStateOf<VpnServerEntity?>(null) }
    var showServerPickerDialog by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    var pendingConnectServerId by remember { mutableStateOf<Long?>(null) }

    var publicIp by remember { mutableStateOf<String?>(null) }
    var isFetchingIp by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    var measuredLatencyMs by remember { mutableStateOf<Long?>(null) }
    var isMeasuringLatency by remember { mutableStateOf(false) }

    var durationSec by remember { mutableLongStateOf(0L) }

    val selectedServer = servers.firstOrNull { it.id == selectedServerId } ?: servers.firstOrNull()
    val isConnected = vpnState is VpnTunnelState.Connected
    val isConnecting = vpnState is VpnTunnelState.Connecting
    val isError = vpnState is VpnTunnelState.Error

    val isWireGuardBundled = remember {
        hasClass("com.wireguard.android.backend.GoBackend")
    }
    val isOpenVpnBundled = remember {
        hasNativeLibrary("openvpn") || hasNativeLibrary("ovpn")
    }

    // Real public IP lookup ONLY when VPN tunnel is actually connected (never fakes or leaks idle checks)
    LaunchedEffect(vpnState, refreshTrigger) {
        if (vpnState is VpnTunnelState.Connected) {
            isFetchingIp = true
            publicIp = fetchRealPublicIp()
            isFetchingIp = false
        } else {
            isFetchingIp = false
            publicIp = null
        }
    }

    // Real latency probe against selected server endpoint when configured
    LaunchedEffect(selectedServer?.id, selectedServer?.endpointHost, selectedServer?.endpointPort, refreshTrigger) {
        val target = selectedServer
        if (target == null) {
            measuredLatencyMs = null
            isMeasuringLatency = false
        } else {
            isMeasuringLatency = true
            measuredLatencyMs = measureRealEndpointLatencyMs(target.endpointHost, target.endpointPort)
            isMeasuringLatency = false
        }
    }

    // Actual connection duration ticker when connected
    LaunchedEffect(vpnState) {
        if (vpnState is VpnTunnelState.Connected) {
            while (true) {
                durationSec = ((System.currentTimeMillis() - vpnState.connectedSinceMs) / 1000L).coerceAtLeast(0L)
                delay(1000L)
            }
        } else {
            durationSec = 0L
        }
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val serverId = pendingConnectServerId
        pendingConnectServerId = null
        if (result.resultCode == Activity.RESULT_OK && serverId != null) {
            onStartVpn(serverId)
        } else if (result.resultCode != Activity.RESULT_OK) {
            onVpnPermissionDenied()
        }
    }

    val configPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val fileName = resolveFileName(context, uri)
                    ?.substringBeforeLast(".")
                    ?: "Imported VPN"
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: ""
                val err = onImportConfig(fileName, text)
                importError = err
            } catch (e: Exception) {
                importError = "Failed to read config file: ${e.message}"
            }
        }
    }

    val targetGlowColor = when (vpnState) {
        is VpnTunnelState.Connected -> NovaShieldGreen
        is VpnTunnelState.Connecting -> NovaWarningAmber
        is VpnTunnelState.Error -> NovaErrorRed
        VpnTunnelState.Disconnected -> NovaPrimary
    }
    val glowColor by animateColorAsState(
        targetValue = targetGlowColor,
        animationSpec = tween(durationMillis = 350),
        label = "vpn_glow_color"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "vpn_ring")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isConnecting) 2000 else 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vpn_ring_rotation"
    )

    ZeXaNWaveBackground(glowColor = glowColor) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1 & 2. Nova Browser Branding Header at Top
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                                        withStyle(SpanStyle(color = NovaTextPrimary)) { append(" VPN") }
                                    },
                                    fontFamily = SpaceGroteskFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Nova Browser • Android VpnService",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NovaTextSecondary
                                )
                            }
                        }

                        StatusPill(
                            label = if (isWireGuardBundled) "WireGuard Ready" else "Probe Only",
                            dotColor = if (isWireGuardBundled) NovaShieldGreen else NovaWarningAmber,
                            containerColor = if (isWireGuardBundled) NovaShieldGreenBg else NovaWarningAmberBg
                        )
                    }
                }

                // 3 & 4. Large Circular VPN Connect/Disconnect Button + Clear Status
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val buttonEnabled = isConnected || isConnecting || selectedServer != null
                        val activeRotation = if (isConnecting || isConnected) ringRotation else 0f

                        Box(
                            modifier = Modifier.size(204.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val outerStroke = 5.5.dp.toPx()
                                val innerStroke = 3.5.dp.toPx()
                                val outerInset = outerStroke / 2f + 4.dp.toPx()
                                val innerInset = outerInset + 14.dp.toPx()

                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(
                                            glowColor.copy(alpha = if (isConnected) 0.30f else 0.18f),
                                            Color.Transparent
                                        )
                                    ),
                                    radius = size.minDimension * 0.56f
                                )

                                val outerBrush = Brush.sweepGradient(
                                    listOf(
                                        glowColor,
                                        NovaSecondary,
                                        NovaTertiary.copy(alpha = 0.7f),
                                        glowColor
                                    )
                                )
                                val outerArcSize = Size(size.width - outerInset * 2, size.height - outerInset * 2)
                                val outerTopLeft = Offset(outerInset, outerInset)

                                drawArc(
                                    brush = outerBrush,
                                    startAngle = -55f + activeRotation,
                                    sweepAngle = 145f,
                                    useCenter = false,
                                    topLeft = outerTopLeft,
                                    size = outerArcSize,
                                    style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = outerBrush,
                                    startAngle = 125f + activeRotation,
                                    sweepAngle = 145f,
                                    useCenter = false,
                                    topLeft = outerTopLeft,
                                    size = outerArcSize,
                                    style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                                )

                                val innerArcSize = Size(size.width - innerInset * 2, size.height - innerInset * 2)
                                val innerTopLeft = Offset(innerInset, innerInset)

                                drawArc(
                                    color = NovaSecondary.copy(alpha = 0.6f),
                                    startAngle = 10f - activeRotation * 0.65f,
                                    sweepAngle = 115f,
                                    useCenter = false,
                                    topLeft = innerTopLeft,
                                    size = innerArcSize,
                                    style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = NovaPrimary.copy(alpha = 0.55f),
                                    startAngle = 190f - activeRotation * 0.65f,
                                    sweepAngle = 115f,
                                    useCenter = false,
                                    topLeft = innerTopLeft,
                                    size = innerArcSize,
                                    style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                                )
                            }

                            Surface(
                                onClick = {
                                    if (!buttonEnabled) {
                                        showAddDialog = true
                                    } else if (isConnected || isConnecting) {
                                        onStopVpn()
                                    } else if (selectedServer != null) {
                                        val consentIntent = onPrepareVpnIntent()
                                        if (consentIntent != null) {
                                            pendingConnectServerId = selectedServer.id
                                            vpnPermissionLauncher.launch(consentIntent)
                                        } else {
                                            onStartVpn(selectedServer.id)
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(142.dp)
                                    .clip(CircleShape)
                                    .testTag("vpn_connect_button"),
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(
                                    1.6.dp,
                                    when {
                                        isConnected -> NovaShieldGreen
                                        isError -> NovaErrorRed
                                        else -> NovaSecondary.copy(alpha = 0.78f)
                                    }
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.radialGradient(
                                                when {
                                                    isConnected -> listOf(NovaShieldGreenBg, Color(0xFF071B17))
                                                    isConnecting -> listOf(NovaWarningAmberBg, NovaSurface)
                                                    else -> listOf(NovaPrimaryContainer, NovaSurface)
                                                }
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isConnecting) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(32.dp),
                                                color = NovaWarningAmber,
                                                strokeWidth = 2.5.dp
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.PowerSettingsNew,
                                                contentDescription = "VPN Power",
                                                tint = if (isConnected) NovaShieldGreen else NovaSecondary,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                        AnimatedContent(
                                            targetState = when {
                                                isConnected -> "DISCONNECT"
                                                isConnecting -> "CONNECTING"
                                                selectedServer != null -> "CONNECT"
                                                else -> "ADD SERVER"
                                            },
                                            label = "vpn_btn_label"
                                        ) { label ->
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.2.sp,
                                                color = NovaTextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        StatusPill(
                            label = when (vpnState) {
                                is VpnTunnelState.Connected -> "Connected • ${vpnState.protocol}"
                                is VpnTunnelState.Connecting -> "Connecting • ${vpnState.endpoint}"
                                is VpnTunnelState.Error -> "Disconnected • Handshake Error"
                                VpnTunnelState.Disconnected -> "Disconnected"
                            },
                            dotColor = glowColor,
                            containerColor = when {
                                isConnected -> NovaShieldGreenBg
                                isConnecting -> NovaWarningAmberBg
                                isError -> NovaErrorRedBg
                                else -> NovaSurfaceElevated
                            }
                        )

                        if (!isWireGuardBundled || (selectedServer?.protocol == "OPENVPN" && !isOpenVpnBundled)) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NovaWarningAmberBg.copy(alpha = 0.75f),
                                border = BorderStroke(1.dp, NovaWarningAmber.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = if (selectedServer?.protocol == "OPENVPN" && !isOpenVpnBundled) {
                                        "OpenVPN native crypto backend (libopenvpn.so) is not bundled — OpenVPN connects run peer verification only. Use a WireGuard (.conf) profile for a live tunnel."
                                    } else {
                                        "Tunnel engine unavailable — connects run peer verification only and never simulate a tunnel."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NovaTextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // 6, 7 & 8. Compact Connection Information Section (Real Public IP, Duration, Latency, Tunnel)
                item {
                    NovaCard(highlighted = isConnected) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Connection Information",
                                style = MaterialTheme.typography.titleSmall,
                                color = NovaTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(
                                onClick = { refreshTrigger++ },
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("vpn_refresh_ip_button")
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Refresh IP and latency",
                                    tint = NovaSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VpnMetricTile(
                                icon = Icons.Default.Public,
                                label = "Public IP",
                                value = when {
                                    vpnState !is VpnTunnelState.Connected -> "Connect VPN"
                                    isFetchingIp -> "Checking…"
                                    !publicIp.isNullOrBlank() -> publicIp!!
                                    else -> "Unavailable"
                                },
                                valueColor = if (vpnState is VpnTunnelState.Connected && !publicIp.isNullOrBlank()) {
                                    NovaTextPrimary
                                } else {
                                    NovaTextMuted
                                },
                                modifier = Modifier.weight(1f)
                            )
                            VpnMetricTile(
                                icon = Icons.Default.Schedule,
                                label = "Duration",
                                value = if (isConnected) formatDuration(durationSec) else "—",
                                valueColor = if (isConnected) NovaShieldGreen else NovaTextMuted,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VpnMetricTile(
                                icon = Icons.Default.Speed,
                                label = "Endpoint Latency",
                                value = when {
                                    selectedServer == null -> "No Server"
                                    isMeasuringLatency -> "Probing…"
                                    measuredLatencyMs != null -> "${measuredLatencyMs} ms"
                                    else -> "Unreachable"
                                },
                                valueColor = when {
                                    measuredLatencyMs != null -> NovaSecondary
                                    else -> NovaTextMuted
                                },
                                modifier = Modifier.weight(1f)
                            )
                            VpnMetricTile(
                                icon = Icons.Default.VpnKey,
                                label = "Tunnel",
                                value = when (vpnState) {
                                    is VpnTunnelState.Connected -> "${vpnState.protocol} • ${vpnState.interfaceAddress}"
                                    is VpnTunnelState.Connecting -> "${vpnState.protocol} • Handshake"
                                    is VpnTunnelState.Error -> "Stopped"
                                    VpnTunnelState.Disconnected -> selectedServer?.let { "${it.protocol} • Ready" } ?: "Not Active"
                                },
                                valueColor = if (isConnected) NovaShieldGreen else NovaTextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (vpnState is VpnTunnelState.Connected) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val trafficSummary = if (vpnState.rxBytes > 0L || vpnState.txBytes > 0L) {
                                " • RX ${formatTrafficBytes(vpnState.rxBytes)} / TX ${formatTrafficBytes(vpnState.txBytes)}"
                            } else {
                                ""
                            }
                            Text(
                                text = "Endpoint: ${vpnState.endpoint} • DNS: ${vpnState.dns}$trafficSummary",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = NovaTextSecondary
                            )
                        }
                    }
                }

                if (vpnState is VpnTunnelState.Error) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NovaErrorRedBg,
                            border = BorderStroke(1.dp, NovaErrorRed.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = NovaErrorRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(vpnState.message, style = MaterialTheme.typography.bodySmall, color = NovaTextPrimary)
                            }
                        }
                    }
                }

                if (importError != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NovaErrorRedBg,
                            border = BorderStroke(1.dp, NovaErrorRed)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = NovaErrorRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(importError ?: "", style = MaterialTheme.typography.bodySmall, color = NovaTextPrimary, modifier = Modifier.weight(1f))
                                TextButton(onClick = { importError = null }) { Text("Dismiss") }
                            }
                        }
                    }
                }

                // 5. Server Location Selection with Flag & Server Name
                item {
                    val flag = selectedServer?.let { deriveCountryFlagFromServer(it.name, it.endpointHost) } ?: "🌐"
                    Surface(
                        onClick = {
                            if (servers.isNotEmpty()) showServerPickerDialog = true else showAddDialog = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = NovaSurfaceVariant.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, NovaSecondary.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = NovaPrimaryContainer,
                                    border = BorderStroke(1.dp, NovaBorder),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(text = flag, fontSize = 18.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedServer?.name ?: "Select Server Location",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = NovaTextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (selectedServer != null) {
                                            "${selectedServer.protocol} • ${selectedServer.endpointHost}:${selectedServer.endpointPort}"
                                        } else {
                                            "Import .conf/.ovpn or add endpoint manually"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NovaTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (servers.isNotEmpty()) Icons.Default.KeyboardArrowDown else Icons.Default.Add,
                                contentDescription = "Choose Server",
                                tint = NovaSecondary
                            )
                        }
                    }
                }

                // 9. Auto-connect Setting Card
                item {
                    NovaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Connect VPN",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NovaTextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Automatically start selected tunnel on launch when VPN permission is granted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NovaTextMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Switch(
                                checked = autoConnect,
                                onCheckedChange = onSetAutoConnect,
                                modifier = Modifier.testTag("vpn_autoconnect_switch")
                            )
                        }
                    }
                }

                // Import & Manual Add Controls
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { configPickerLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vpn_import_button"),
                            shape = RoundedCornerShape(16.dp),
                            color = NovaSurfaceElevated,
                            border = BorderStroke(1.dp, NovaBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.FileOpen, contentDescription = null, tint = NovaSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Import .conf/.ovpn", style = MaterialTheme.typography.labelLarge, color = NovaTextPrimary, maxLines = 1)
                            }
                        }
                        Surface(
                            onClick = { showAddDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vpn_add_button"),
                            shape = RoundedCornerShape(16.dp),
                            color = NovaPrimaryContainer,
                            border = BorderStroke(1.dp, NovaSecondary.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = NovaSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add Endpoint", style = MaterialTheme.typography.labelLarge, color = NovaTextPrimary, maxLines = 1)
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Saved Server Locations",
                        subtitle = "${servers.size} user-configured endpoint(s)"
                    )
                }

                if (servers.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.VpnLock,
                            title = "No VPN servers configured",
                            description = "Nova Browser never invents or bundles fake free VPN servers. Import your own WireGuard (.conf) or OpenVPN (.ovpn) profile, or add an endpoint manually."
                        )
                    }
                } else {
                    items(servers, key = { it.id }) { server ->
                        val isSelected = selectedServer?.id == server.id
                        val serverFlag = deriveCountryFlagFromServer(server.name, server.endpointHost)
                        Surface(
                            onClick = { onSelectServer(server.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) NovaPrimaryContainer.copy(alpha = 0.65f) else NovaSurfaceVariant,
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) NovaSecondary else NovaBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onSelectServer(server.id) }
                                )
                                Text(text = serverFlag, fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            server.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = NovaTextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StatusPill(
                                            label = server.protocol,
                                            dotColor = NovaSecondary,
                                            containerColor = NovaSurfaceElevated
                                        )
                                    }
                                    Text(
                                        "${server.endpointHost}:${server.endpointPort} • ${server.interfaceAddress}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NovaTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { editingServer = server },
                                    modifier = Modifier.testTag("vpn_edit_server_${server.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit VPN server", tint = NovaSecondary)
                                }
                                IconButton(onClick = { onDeleteServer(server) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete VPN server", tint = NovaTextMuted)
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
                                Text("VPN Tunnel Architecture", style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary)
                                Text(
                                    "NovaVpnService uses Android's VpnService API, requests consent via VpnService.prepare(), protects sockets from loops, and validates peer handshakes before calling Builder.establish(). Connected state is shown only when a live tunnel succeeds.",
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

    if (showServerPickerDialog) {
        AlertDialog(
            onDismissRequest = { showServerPickerDialog = false },
            title = { Text("Select VPN Server") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    servers.forEach { server ->
                        val isSelected = selectedServer?.id == server.id
                        val serverFlag = deriveCountryFlagFromServer(server.name, server.endpointHost)
                        Surface(
                            onClick = {
                                onSelectServer(server.id)
                                showServerPickerDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) NovaPrimaryContainer else NovaSurfaceVariant,
                            border = BorderStroke(1.dp, if (isSelected) NovaSecondary else NovaBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = serverFlag, fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(server.name, style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary)
                                    Text(
                                        "${server.protocol} • ${server.endpointHost}:${server.endpointPort}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NovaTextMuted
                                    )
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        onSelectServer(server.id)
                                        showServerPickerDialog = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showServerPickerDialog = false
                    showAddDialog = true
                }) {
                    Text("Add New")
                }
            },
            dismissButton = {
                TextButton(onClick = { showServerPickerDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showAddDialog || editingServer != null) {
        val currentEditing = editingServer
        AddVpnServerDialog(
            initialServer = currentEditing,
            onDismiss = {
                showAddDialog = false
                editingServer = null
            },
            onSave = { name, proto, host, port, addr, dns, pubKey, privKey ->
                val error = onSaveServer(
                    currentEditing?.id ?: 0L,
                    name,
                    proto,
                    host,
                    port,
                    addr,
                    dns,
                    pubKey,
                    privKey
                )
                if (error == null) {
                    showAddDialog = false
                    editingServer = null
                }
                error
            }
        )
    }
}

@Composable
private fun VpnMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = NovaSurface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, NovaBorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = NovaSecondary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = NovaTextMuted,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = JetBrainsMonoFamily,
                color = valueColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AddVpnServerDialog(
    initialServer: VpnServerEntity? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String) -> String?
) {
    var name by remember(initialServer?.id) { mutableStateOf(initialServer?.name ?: "") }
    var protocol by remember(initialServer?.id) { mutableStateOf(initialServer?.protocol ?: "WIREGUARD") }
    var host by remember(initialServer?.id) { mutableStateOf(initialServer?.endpointHost ?: "") }
    var port by remember(initialServer?.id) {
        mutableStateOf(initialServer?.endpointPort?.toString() ?: "51820")
    }
    var address by remember(initialServer?.id) {
        mutableStateOf(initialServer?.interfaceAddress ?: "10.0.0.2/32")
    }
    var dns by remember(initialServer?.id) { mutableStateOf(initialServer?.dnsServers ?: "1.1.1.1") }
    var publicKey by remember(initialServer?.id) { mutableStateOf(initialServer?.publicKey ?: "") }
    var privateKey by remember(initialServer?.id) { mutableStateOf(initialServer?.privateKey ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialServer == null) "Add VPN Endpoint" else "Edit VPN Endpoint") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = protocol == "WIREGUARD",
                        onClick = { protocol = "WIREGUARD"; if (port == "1194") port = "51820" },
                        label = { Text("WireGuard") }
                    )
                    FilterChip(
                        selected = protocol == "OPENVPN",
                        onClick = { protocol = "OPENVPN"; if (port == "51820") port = "1194" },
                        label = { Text("OpenVPN") }
                    )
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Profile Name") }, singleLine = true)
                OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Endpoint Host / IP") }, singleLine = true)
                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it },
                    label = { Text("Port") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Interface CIDR") }, singleLine = true)
                OutlinedTextField(value = dns, onValueChange = { dns = it }, label = { Text("DNS Server") }, singleLine = true)
                if (protocol == "WIREGUARD") {
                    OutlinedTextField(value = publicKey, onValueChange = { publicKey = it }, label = { Text("Peer Public Key") }, singleLine = true)
                    OutlinedTextField(value = privateKey, onValueChange = { privateKey = it }, label = { Text("Interface Private Key") }, singleLine = true)
                }
                if (errorMsg != null) {
                    Text(errorMsg ?: "", style = MaterialTheme.typography.bodySmall, color = NovaErrorRed)
                }
            }
        },
        confirmButton = {
            Button(onClick = { errorMsg = onSave(name, protocol, host, port, address, dns, publicKey, privateKey) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun resolveFileName(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    } catch (_: Exception) {
        null
    }
}

private fun hasNativeLibrary(name: String): Boolean {
    return try {
        System.loadLibrary(name)
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }
}

private fun hasClass(className: String): Boolean {
    return try {
        Class.forName(className)
        true
    } catch (_: Throwable) {
        false
    }
}

private fun formatTrafficBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
        bytes < 1024L * 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}

private suspend fun fetchRealPublicIp(): String? = withContext(Dispatchers.IO) {
    var conn: HttpURLConnection? = null
    try {
        conn = (URL("https://api.ipify.org").openConnection() as HttpURLConnection).apply {
            connectTimeout = 2500
            readTimeout = 2500
            requestMethod = "GET"
            useCaches = false
        }
        if (conn.responseCode == 200) {
            val body = conn.inputStream.bufferedReader().use { it.readText() }.trim()
            if (body.isNotBlank() && body.length <= 45 && body.none { it.isWhitespace() }) body else null
        } else {
            null
        }
    } catch (_: Exception) {
        null
    } finally {
        conn?.disconnect()
    }
}

private suspend fun measureRealEndpointLatencyMs(host: String, port: Int): Long? = withContext(Dispatchers.IO) {
    try {
        val startNs = System.nanoTime()
        val addr = InetAddress.getByName(host)
        Socket().use { socket ->
            socket.connect(InetSocketAddress(addr, port), 1800)
        }
        ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
    } catch (_: Exception) {
        null
    }
}

private fun formatDuration(totalSeconds: Long): String {
    val h = totalSeconds / 3600L
    val m = (totalSeconds % 3600L) / 60L
    val s = totalSeconds % 60L
    return String.format("%02d:%02d:%02d", h, m, s)
}

private fun deriveCountryFlagFromServer(name: String, host: String): String {
    val text = "${name.lowercase()} ${host.lowercase()}"
    val rules = listOf(
        listOf("us", "usa", "united states", "new york", "los angeles", "dallas", "miami", "seattle") to "🇺🇸",
        listOf("uk", "gb", "united kingdom", "london", "manchester") to "🇬🇧",
        listOf("de", "germany", "frankfurt", "berlin", "munich") to "🇩🇪",
        listOf("nl", "netherlands", "amsterdam") to "🇳🇱",
        listOf("jp", "japan", "tokyo", "osaka") to "🇯🇵",
        listOf("sg", "singapore") to "🇸🇬",
        listOf("ca", "canada", "toronto", "montreal", "vancouver") to "🇨🇦",
        listOf("fr", "france", "paris") to "🇫🇷",
        listOf("ch", "switzerland", "zurich") to "🇨🇭",
        listOf("se", "sweden", "stockholm") to "🇸🇪",
        listOf("au", "australia", "sydney", "melbourne") to "🇦🇺",
        listOf("in", "india", "mumbai", "bangalore") to "🇮🇳",
        listOf("kr", "korea", "seoul") to "🇰🇷",
        listOf("br", "brazil", "sao paulo") to "🇧🇷"
    )
    val tokens = text.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }.toSet()
    for ((keys, flag) in rules) {
        if (keys.any { k -> if (k.length <= 2) k in tokens else text.contains(k) }) {
            return flag
        }
    }
    return "🌐"
}
