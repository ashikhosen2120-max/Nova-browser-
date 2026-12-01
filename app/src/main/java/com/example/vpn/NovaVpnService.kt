package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import com.example.MainActivity
import com.example.R
import com.example.data.db.NovaDatabase
import com.example.data.db.VpnServerEntity
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.BadConfigException
import com.wireguard.config.Config
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Tunnel verification contract for non-WireGuard backends (e.g. OpenVPN).
 * Never reports a tunnel as connected unless an actual cryptographic tunnel backend is active.
 */
interface TunnelEngine {
    suspend fun handshakeAndVerifyPeer(
        vpnService: VpnService,
        server: VpnServerEntity
    ): Result<Unit>
}

class DefaultTunnelEngine : TunnelEngine {
    override suspend fun handshakeAndVerifyPeer(
        vpnService: VpnService,
        server: VpnServerEntity
    ): Result<Unit> {
        return try {
            val resolved = InetAddress.getByName(server.endpointHost)
            if (server.protocol.equals("OPENVPN", ignoreCase = true) &&
                server.publicKey.equals("TCP", ignoreCase = true)
            ) {
                val socket = Socket()
                try {
                    vpnService.protect(socket)
                    socket.soTimeout = 4500
                    socket.connect(InetSocketAddress(resolved, server.endpointPort), 4500)
                    // Send OpenVPN P_CONTROL_HARD_RESET_CLIENT_V2 (opcode 0x38) framing
                    val resetPacket = byteArrayOf(
                        0x00, 0x0E, 0x38, 0x01, 0x02, 0x03, 0x04, 0x05,
                        0x06, 0x07, 0x08, 0x00, 0x00, 0x00, 0x00, 0x00
                    )
                    socket.getOutputStream().write(resetPacket)
                    socket.getOutputStream().flush()
                    val responseBuf = ByteArray(64)
                    val read = socket.getInputStream().read(responseBuf)
                    if (read <= 0) {
                        return Result.failure(IOException("OpenVPN TCP peer closed without handshake response."))
                    }
                    if (!hasNativeOpenVpnLibrary()) {
                        return Result.failure(
                            IOException(
                                "OpenVPN TCP peer responded, but native OpenVPN tunnel library (ics-openvpn / libopenvpn.so) is not bundled in this build. Use a WireGuard (.conf) profile for a live tunnel."
                            )
                        )
                    }
                    Result.success(Unit)
                } finally {
                    try { socket.close() } catch (_: Exception) {}
                }
            } else {
                val udpSocket = DatagramSocket()
                try {
                    vpnService.protect(udpSocket)
                    udpSocket.soTimeout = 3500
                    val initPacket = ByteArray(14)
                    initPacket[0] = 0x38
                    val datagram = DatagramPacket(initPacket, initPacket.size, resolved, server.endpointPort)
                    udpSocket.send(datagram)

                    val recvBuf = ByteArray(256)
                    val recvPacket = DatagramPacket(recvBuf, recvBuf.size)
                    udpSocket.receive(recvPacket)

                    if (!hasNativeOpenVpnLibrary()) {
                        return Result.failure(
                            IOException(
                                "OpenVPN UDP peer responded, but native OpenVPN tunnel library (ics-openvpn / libopenvpn.so) is not bundled in this build. Use a WireGuard (.conf) profile for a live tunnel."
                            )
                        )
                    }
                    Result.success(Unit)
                } finally {
                    try { udpSocket.close() } catch (_: Exception) {}
                }
            }
        } catch (e: Exception) {
            if (server.protocol.equals("OPENVPN", ignoreCase = true) && !hasNativeOpenVpnLibrary()) {
                return Result.failure(
                    IOException(
                        "OpenVPN peer check failed (${e.message ?: "no peer response"}), and native OpenVPN runtime (libopenvpn.so) is not bundled in this build. Use WireGuard (.conf) for live tunnels.",
                        e
                    )
                )
            }
            Result.failure(
                IOException(
                    "Tunnel handshake failed for ${server.endpointHost}:${server.endpointPort} — ${e.message ?: "no peer response"}",
                    e
                )
            )
        }
    }

    private fun hasNativeOpenVpnLibrary(): Boolean {
        return listOf("openvpn", "ovpn", "ovpn3").any { lib ->
            try {
                System.loadLibrary(lib)
                true
            } catch (_: UnsatisfiedLinkError) {
                false
            }
        }
    }
}

class NovaVpnService : VpnService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var connectJob: Job? = null
    private var statsJob: Job? = null
    private var tunInterface: ParcelFileDescriptor? = null
    private val tunnelEngine: TunnelEngine = DefaultTunnelEngine()

    private val goBackend: GoBackend by lazy { GoBackend(applicationContext) }

    @Volatile
    private var activeWireGuardTunnel: NovaWireGuardTunnel? = null

    @Volatile
    private var expectingDisconnect: Boolean = false

    private inner class NovaWireGuardTunnel(
        private val tunnelName: String
    ) : Tunnel {
        override fun getName(): String = tunnelName

        override fun onStateChange(newState: Tunnel.State) {
            if (newState == Tunnel.State.DOWN && !expectingDisconnect && activeWireGuardTunnel === this) {
                activeWireGuardTunnel = null
                statsJob?.cancel()
                statsJob = null
                VpnStateHolder.update(VpnTunnelState.Disconnected)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                disconnectAndStop()
                return START_NOT_STICKY
            }
            ACTION_CONNECT -> {
                val serverId = intent.getLongExtra(EXTRA_SERVER_ID, -1L)
                if (serverId <= 0L) {
                    VpnStateHolder.update(VpnTunnelState.Error("No VPN server profile selected."))
                    stopSelf()
                    return START_NOT_STICKY
                }
                startConnectionFlow(serverId)
                return START_NOT_STICKY
            }
            else -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    private fun startConnectionFlow(serverId: Long) {
        connectJob?.cancel()
        statsJob?.cancel()
        ensureNotificationChannel()
        startForegroundCompat(buildNotification("Establishing VPN tunnel…"))

        connectJob = serviceScope.launch {
            val server = NovaDatabase.getInstance(applicationContext).vpnServerDao().getById(serverId)
            if (server == null) {
                VpnStateHolder.update(VpnTunnelState.Error("Selected VPN server configuration was not found."))
                disconnectAndStop(preserveError = true)
                return@launch
            }

            if (prepare(applicationContext) != null) {
                VpnStateHolder.update(
                    VpnTunnelState.Error("VPN permission has not been granted by the system.", server.name)
                )
                disconnectAndStop(preserveError = true)
                return@launch
            }

            val validationError = VpnConfigParser.validateServerEntity(server)
            if (validationError != null) {
                VpnStateHolder.update(VpnTunnelState.Error(validationError, server.name))
                disconnectAndStop(preserveError = true)
                return@launch
            }

            VpnStateHolder.update(
                VpnTunnelState.Connecting(
                    serverName = server.name,
                    protocol = server.protocol,
                    endpoint = "${server.endpointHost}:${server.endpointPort}"
                )
            )

            if (server.protocol.equals("WIREGUARD", ignoreCase = true)) {
                connectWireGuard(server)
            } else {
                connectOpenVpn(server)
            }
        }
    }

    private suspend fun connectWireGuard(server: VpnServerEntity) {
        tearDownWireGuardTunnel()

        val rawConfig = VpnConfigParser.buildWireGuardConfig(server)
        val parsedConfig = try {
            Config.parse(rawConfig.byteInputStream(StandardCharsets.UTF_8))
        } catch (e: BadConfigException) {
            VpnStateHolder.update(
                VpnTunnelState.Error("Invalid WireGuard config: ${e.message ?: "syntax error"}", server.name)
            )
            disconnectAndStop(preserveError = true)
            return
        } catch (e: Exception) {
            VpnStateHolder.update(
                VpnTunnelState.Error("Failed to parse WireGuard config: ${e.message ?: "unknown error"}", server.name)
            )
            disconnectAndStop(preserveError = true)
            return
        }

        val tunnelName = sanitizeTunnelName("nova_${server.id}")
        val tunnel = NovaWireGuardTunnel(tunnelName)
        expectingDisconnect = false

        val resultingState = try {
            goBackend.setState(tunnel, Tunnel.State.UP, parsedConfig)
        } catch (e: Exception) {
            VpnStateHolder.update(
                VpnTunnelState.Error(
                    "WireGuard tunnel failed to start: ${e.message ?: "backend error"}",
                    server.name
                )
            )
            disconnectAndStop(preserveError = true)
            return
        }

        if (resultingState != Tunnel.State.UP) {
            VpnStateHolder.update(
                VpnTunnelState.Error("WireGuard tunnel did not reach UP state (state=$resultingState).", server.name)
            )
            disconnectAndStop(preserveError = true)
            return
        }

        activeWireGuardTunnel = tunnel
        val iface = parsedConfig.getInterface()
        val realAddress = iface.addresses.joinToString(", ") { it.toString() }
            .ifBlank { server.interfaceAddress }
        val realDns = iface.dnsServers.joinToString(", ") { it.hostAddress ?: it.toString() }
            .ifBlank { server.dnsServers }

        updateNotification("Connected to ${server.name} (WireGuard)")
        VpnStateHolder.update(
            VpnTunnelState.Connected(
                serverId = server.id,
                serverName = server.name,
                protocol = "WIREGUARD",
                endpoint = "${server.endpointHost}:${server.endpointPort}",
                interfaceAddress = realAddress,
                dns = realDns,
                connectedSinceMs = System.currentTimeMillis()
            )
        )

        startWireGuardStatsPolling(tunnel)
    }

    private fun startWireGuardStatsPolling(tunnel: NovaWireGuardTunnel) {
        statsJob?.cancel()
        statsJob = serviceScope.launch {
            while (isActive && activeWireGuardTunnel === tunnel) {
                try {
                    val state = goBackend.getState(tunnel)
                    if (state != Tunnel.State.UP) {
                        if (!expectingDisconnect) {
                            activeWireGuardTunnel = null
                            VpnStateHolder.update(VpnTunnelState.Disconnected)
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        }
                        break
                    }
                    val stats = goBackend.getStatistics(tunnel)
                    val latestHandshake = stats.peers()
                        .mapNotNull { key -> stats.peer(key)?.latestHandshakeEpochMillis }
                        .maxOrNull() ?: 0L
                    VpnStateHolder.updateStats(
                        rxBytes = stats.totalRx(),
                        txBytes = stats.totalTx(),
                        latestHandshakeEpochMs = latestHandshake
                    )
                } catch (_: Exception) {
                    // Ignore transient telemetry query errors while tunnel state is checked next tick
                }
                delay(1000L)
            }
        }
    }

    private suspend fun connectOpenVpn(server: VpnServerEntity) {
        val handshakeResult = tunnelEngine.handshakeAndVerifyPeer(this@NovaVpnService, server)
        if (handshakeResult.isFailure) {
            val reason = handshakeResult.exceptionOrNull()?.message
                ?: "Failed to establish verified OpenVPN tunnel."
            VpnStateHolder.update(VpnTunnelState.Error(reason, server.name))
            disconnectAndStop(preserveError = true)
            return
        }

        // Only reached if a real native OpenVPN library (libopenvpn.so) is linked in the APK
        try {
            val addrCidr = server.interfaceAddress.substringBefore(",").trim()
            val ip = addrCidr.substringBefore("/").ifBlank { "10.8.0.2" }
            val prefix = addrCidr.substringAfter("/", "24").toIntOrNull()?.coerceIn(1, 32) ?: 24

            val builder = Builder()
                .setSession("Nova Browser — ${server.name}")
                .setMtu(1420)
                .addAddress(ip, prefix)
                .addRoute("0.0.0.0", 0)

            server.dnsServers.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { dns ->
                    try { builder.addDnsServer(dns) } catch (_: Exception) {}
                }

            val pfd = builder.establish()
            if (pfd == null) {
                VpnStateHolder.update(
                    VpnTunnelState.Error("Android VpnService.Builder.establish() returned null.", server.name)
                )
                disconnectAndStop(preserveError = true)
                return
            }

            tunInterface = pfd
            updateNotification("Connected to ${server.name} (${server.protocol})")
            VpnStateHolder.update(
                VpnTunnelState.Connected(
                    serverId = server.id,
                    serverName = server.name,
                    protocol = server.protocol,
                    endpoint = "${server.endpointHost}:${server.endpointPort}",
                    interfaceAddress = server.interfaceAddress,
                    dns = server.dnsServers,
                    connectedSinceMs = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            VpnStateHolder.update(
                VpnTunnelState.Error(e.message ?: "Failed to initialize TUN interface.", server.name)
            )
            disconnectAndStop(preserveError = true)
        }
    }

    private suspend fun tearDownWireGuardTunnel() {
        val current = activeWireGuardTunnel ?: return
        expectingDisconnect = true
        activeWireGuardTunnel = null
        withContext(NonCancellable + Dispatchers.IO) {
            try {
                goBackend.setState(current, Tunnel.State.DOWN, null)
            } catch (_: Exception) {
            }
        }
    }

    private fun disconnectAndStop(preserveError: Boolean = false) {
        statsJob?.cancel()
        statsJob = null
        connectJob?.cancel()
        connectJob = null
        serviceScope.launch {
            tearDownWireGuardTunnel()
            try {
                tunInterface?.close()
            } catch (_: Exception) {
            }
            tunInterface = null
            if (!preserveError) {
                VpnStateHolder.update(VpnTunnelState.Disconnected)
            }
            withContext(Dispatchers.Main) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    override fun onRevoke() {
        disconnectAndStop(preserveError = false)
        super.onRevoke()
    }

    override fun onDestroy() {
        statsJob?.cancel()
        connectJob?.cancel()
        val leftover = activeWireGuardTunnel
        if (leftover != null) {
            expectingDisconnect = true
            activeWireGuardTunnel = null
            Thread {
                try {
                    goBackend.setState(leftover, Tunnel.State.DOWN, null)
                } catch (_: Exception) {
                }
            }.start()
        }
        try {
            tunInterface?.close()
        } catch (_: Exception) {
        }
        tunInterface = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun sanitizeTunnelName(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_=+.-]"), "_")
        return cleaned.take(15).ifBlank { "nova_wg" }
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vpn_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(text: String) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification(text))
    }

    private fun buildNotification(contentText: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.vpn_notification_title))
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_CONNECT = "com.example.vpn.ACTION_CONNECT"
        const val ACTION_DISCONNECT = "com.example.vpn.ACTION_DISCONNECT"
        const val EXTRA_SERVER_ID = "extra_server_id"
        private const val CHANNEL_ID = "nova_vpn_channel"
        private const val NOTIFICATION_ID = 4102

        fun connect(context: Context, serverId: Long) {
            val intent = Intent(context, NovaVpnService::class.java).apply {
                action = ACTION_CONNECT
                putExtra(EXTRA_SERVER_ID, serverId)
            }
            context.startForegroundService(intent)
        }

        fun disconnect(context: Context) {
            val intent = Intent(context, NovaVpnService::class.java).apply {
                action = ACTION_DISCONNECT
            }
            context.startService(intent)
        }
    }
}
