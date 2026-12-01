package com.example.proxy

import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import com.example.data.db.ProxyProfileEntity
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ProxyBridgeState {
    data object Stopped : ProxyBridgeState
    data class Running(
        val localPort: Int,
        val profileName: String,
        val targetHost: String,
        val targetPort: Int,
        val activeConnections: Int,
        val bytesRelayed: Long,
        val webViewOverrideApplied: Boolean
    ) : ProxyBridgeState

    data class Error(val message: String) : ProxyBridgeState
}

/**
 * Android WebView (ProxyController) supports HTTP/HTTPS forward proxy rules,
 * not authenticated SOCKS5 directly. This bridge runs a real local loopback
 * HTTP/CONNECT forwarder on 127.0.0.1 and tunnels each connection over RFC 1928/1929
 * SOCKS5 to the active upstream proxy profile.
 */
class LocalSocks5ProxyBridge {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val executor: Executor = Executors.newCachedThreadPool()
    private val activeConnections = AtomicInteger(0)
    private val bytesRelayed = AtomicLong(0L)

    @Volatile
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var currentProfile: ProxyProfileEntity? = null

    private val _state = MutableStateFlow<ProxyBridgeState>(ProxyBridgeState.Stopped)
    val state: StateFlow<ProxyBridgeState> = _state.asStateFlow()

    fun isWebViewProxyOverrideSupported(): Boolean {
        return try {
            WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)
        } catch (_: Throwable) {
            false
        }
    }

    @Synchronized
    fun start(profile: ProxyProfileEntity) {
        stopInternal(clearWebView = false)
        currentProfile = profile
        activeConnections.set(0)
        bytesRelayed.set(0L)

        try {
            val server = ServerSocket(0, 64, InetAddress.getByName("127.0.0.1"))
            serverSocket = server
            val localPort = server.localPort

            val overrideApplied = applyWebViewProxy("127.0.0.1:$localPort")
            _state.value = ProxyBridgeState.Running(
                localPort = localPort,
                profileName = profile.name,
                targetHost = profile.host,
                targetPort = profile.port,
                activeConnections = 0,
                bytesRelayed = 0L,
                webViewOverrideApplied = overrideApplied
            )

            acceptJob = scope.launch {
                while (!server.isClosed) {
                    try {
                        val client = server.accept()
                        launch { handleClient(client, profile, localPort, overrideApplied) }
                    } catch (_: IOException) {
                        break
                    }
                }
            }
        } catch (e: Exception) {
            stopInternal(clearWebView = true)
            _state.value = ProxyBridgeState.Error(e.message ?: "Failed to start local SOCKS5 bridge")
        }
    }

    @Synchronized
    fun stop() {
        stopInternal(clearWebView = true)
        _state.value = ProxyBridgeState.Stopped
    }

    private fun stopInternal(clearWebView: Boolean) {
        acceptJob?.cancel()
        acceptJob = null
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        currentProfile = null
        if (clearWebView && isWebViewProxyOverrideSupported()) {
            try {
                ProxyController.getInstance().clearProxyOverride(executor) {}
            } catch (_: Throwable) {
            }
        }
    }

    private fun applyWebViewProxy(hostPort: String): Boolean {
        if (!isWebViewProxyOverrideSupported()) return false
        return try {
            val config = ProxyConfig.Builder()
                .addProxyRule(hostPort)
                .addBypassRule("127.0.0.1")
                .addBypassRule("localhost")
                .build()
            ProxyController.getInstance().setProxyOverride(config, executor) {}
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun publishStats(profile: ProxyProfileEntity, localPort: Int, overrideApplied: Boolean) {
        if (serverSocket?.isClosed == false && currentProfile?.id == profile.id) {
            _state.value = ProxyBridgeState.Running(
                localPort = localPort,
                profileName = profile.name,
                targetHost = profile.host,
                targetPort = profile.port,
                activeConnections = activeConnections.get(),
                bytesRelayed = bytesRelayed.get(),
                webViewOverrideApplied = overrideApplied
            )
        }
    }

    private fun handleClient(
        client: Socket,
        profile: ProxyProfileEntity,
        localPort: Int,
        overrideApplied: Boolean
    ) {
        activeConnections.incrementAndGet()
        publishStats(profile, localPort, overrideApplied)
        var upstream: Socket? = null
        try {
            val clientIn = BufferedInputStream(client.getInputStream())
            val clientOut = client.getOutputStream()
            val headerBlock = readHttpHeaderBlock(clientIn) ?: return
            val lines = headerBlock.split("\r\n")
            if (lines.isEmpty()) return
            val requestLine = lines[0]
            val parts = requestLine.split(" ")
            if (parts.size < 3) return

            val method = parts[0].uppercase()
            val target = parts[1]

            if (method == "CONNECT") {
                val hostPort = target.split(":")
                val targetHost = hostPort[0]
                val targetPort = hostPort.getOrNull(1)?.toIntOrNull() ?: 443

                upstream = Socks5Protocol.dialThroughSocks5(
                    proxyHost = profile.host,
                    proxyPort = profile.port,
                    username = profile.username,
                    password = profile.password,
                    targetHost = targetHost,
                    targetPort = targetPort
                )
                clientOut.write("HTTP/1.1 200 Connection Established\r\nProxy-Agent: Nova-SOCKS5-Bridge\r\n\r\n".toByteArray(StandardCharsets.US_ASCII))
                clientOut.flush()
                relayBidirectional(clientIn, clientOut, upstream.getInputStream(), upstream.getOutputStream(), profile, localPort, overrideApplied)
            } else {
                // Plain HTTP request forwarding over SOCKS5
                val uri = URI(target)
                val hostHeader = lines.drop(1).firstOrNull { it.startsWith("Host:", ignoreCase = true) }
                    ?.substringAfter(":")?.trim()
                val targetHost = uri.host ?: hostHeader?.substringBefore(":") ?: return
                val targetPort = if (uri.port > 0) uri.port else (hostHeader?.substringAfter(":", "")?.toIntOrNull() ?: 80)

                val path = buildString {
                    append(if (uri.rawPath.isNullOrEmpty()) "/" else uri.rawPath)
                    if (!uri.rawQuery.isNullOrEmpty()) {
                        append("?").append(uri.rawQuery)
                    }
                }
                val rewrittenFirstLine = "$method $path ${parts[2]}"
                val rewrittenHeaders = buildString {
                    append(rewrittenFirstLine).append("\r\n")
                    for (line in lines.drop(1)) {
                        if (line.isNotEmpty() && !line.startsWith("Proxy-Connection:", ignoreCase = true)) {
                            append(line).append("\r\n")
                        }
                    }
                    append("Connection: close\r\n\r\n")
                }

                upstream = Socks5Protocol.dialThroughSocks5(
                    proxyHost = profile.host,
                    proxyPort = profile.port,
                    username = profile.username,
                    password = profile.password,
                    targetHost = targetHost,
                    targetPort = targetPort
                )
                val upOut = upstream.getOutputStream()
                upOut.write(rewrittenHeaders.toByteArray(StandardCharsets.ISO_8859_1))
                upOut.flush()
                relayBidirectional(clientIn, clientOut, upstream.getInputStream(), upOut, profile, localPort, overrideApplied)
            }
        } catch (_: Exception) {
            try {
                client.getOutputStream().write("HTTP/1.1 502 Bad Gateway\r\n\r\n".toByteArray(StandardCharsets.US_ASCII))
            } catch (_: Exception) {
            }
        } finally {
            try {
                upstream?.close()
            } catch (_: Exception) {
            }
            try {
                client.close()
            } catch (_: Exception) {
            }
            activeConnections.decrementAndGet()
            publishStats(profile, localPort, overrideApplied)
        }
    }

    private fun relayBidirectional(
        clientIn: InputStream,
        clientOut: OutputStream,
        upIn: InputStream,
        upOut: OutputStream,
        profile: ProxyProfileEntity,
        localPort: Int,
        overrideApplied: Boolean
    ) {
        val t1 = Thread {
            copyStream(clientIn, upOut, profile, localPort, overrideApplied)
            try { upOut.close() } catch (_: Exception) {}
        }
        t1.start()
        copyStream(upIn, clientOut, profile, localPort, overrideApplied)
        try { clientOut.close() } catch (_: Exception) {}
        try { t1.join(1500) } catch (_: Exception) {}
    }

    private fun copyStream(
        input: InputStream,
        output: OutputStream,
        profile: ProxyProfileEntity,
        localPort: Int,
        overrideApplied: Boolean
    ) {
        val buf = ByteArray(16 * 1024)
        try {
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                output.write(buf, 0, read)
                output.flush()
                val total = bytesRelayed.addAndGet(read.toLong())
                if (total % (64 * 1024) < read) {
                    publishStats(profile, localPort, overrideApplied)
                }
            }
        } catch (_: IOException) {
        }
    }

    private fun readHttpHeaderBlock(input: InputStream): String? {
        val baos = ByteArrayOutputStream()
        var matchState = 0
        while (baos.size() < 32 * 1024) {
            val b = input.read()
            if (b == -1) return null
            baos.write(b)
            matchState = when (matchState) {
                0 -> if (b == '\r'.code) 1 else 0
                1 -> if (b == '\n'.code) 2 else if (b == '\r'.code) 1 else 0
                2 -> if (b == '\r'.code) 3 else 0
                3 -> if (b == '\n'.code) return baos.toString(StandardCharsets.ISO_8859_1.name()) else 0
                else -> 0
            }
        }
        return null
    }
}
