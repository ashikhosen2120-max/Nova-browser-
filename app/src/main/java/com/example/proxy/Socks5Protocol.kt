package com.example.proxy

import com.example.data.db.ProxyProfileEntity
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.StandardCharsets

sealed interface Socks5TestResult {
    data class Success(val latencyMs: Long, val message: String) : Socks5TestResult
    data class Failure(val message: String) : Socks5TestResult
}

data class ProxyValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

object Socks5Protocol {
    private const val SOCKS_VERSION: Byte = 0x05
    private const val METHOD_NO_AUTH: Byte = 0x00
    private const val METHOD_USER_PASS: Byte = 0x02
    private const val METHOD_NO_ACCEPTABLE: Byte = 0xFF.toByte()
    private const val CMD_CONNECT: Byte = 0x01
    private const val ATYP_IPV4: Byte = 0x01
    private const val ATYP_DOMAIN: Byte = 0x03
    private const val ATYP_IPV6: Byte = 0x04

    fun validateConfig(
        name: String,
        host: String,
        portText: String,
        username: String,
        password: String
    ): ProxyValidationResult {
        if (name.trim().isEmpty()) {
            return ProxyValidationResult(false, "Profile name is required.")
        }
        val cleanHost = host.trim()
        if (cleanHost.isEmpty()) {
            return ProxyValidationResult(false, "Proxy host or IP address is required.")
        }
        if (cleanHost.any { it.isWhitespace() || it.isISOControl() } || cleanHost.contains("://")) {
            return ProxyValidationResult(false, "Enter a valid hostname or IP without scheme (e.g., 127.0.0.1 or proxy.example.com).")
        }
        val port = portText.trim().toIntOrNull()
            ?: return ProxyValidationResult(false, "Port must be a valid integer between 1 and 65535.")
        if (port !in 1..65535) {
            return ProxyValidationResult(false, "Port must be between 1 and 65535.")
        }
        if (username.toByteArray(StandardCharsets.UTF_8).size > 255 ||
            password.toByteArray(StandardCharsets.UTF_8).size > 255
        ) {
            return ProxyValidationResult(false, "SOCKS5 username and password must each be <= 255 bytes.")
        }
        if (password.isNotEmpty() && username.isEmpty()) {
            return ProxyValidationResult(false, "Username is required when a password is specified.")
        }
        return ProxyValidationResult(true)
    }

    /**
     * Performs a real TCP connection and RFC 1928 / RFC 1929 SOCKS5 handshake
     * against the configured proxy server.
     */
    fun testConnection(
        profile: ProxyProfileEntity,
        timeoutMs: Int = 5000
    ): Socks5TestResult {
        val start = System.currentTimeMillis()
        val socket = Socket()
        return try {
            socket.soTimeout = timeoutMs
            socket.connect(InetSocketAddress(profile.host.trim(), profile.port), timeoutMs)
            val input = socket.getInputStream()
            val output = socket.getOutputStream()

            val authLabel = performGreetingAndAuth(
                input = input,
                output = output,
                username = profile.username,
                password = profile.password
            )
            val elapsed = System.currentTimeMillis() - start
            Socks5TestResult.Success(
                latencyMs = elapsed,
                message = "SOCKS5 handshake succeeded ($authLabel) in ${elapsed} ms"
            )
        } catch (e: IOException) {
            Socks5TestResult.Failure(e.message ?: "SOCKS5 connection failed")
        } catch (e: Exception) {
            Socks5TestResult.Failure(e.message ?: "Unexpected proxy error")
        } finally {
            try {
                socket.close()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Connects to the target host:port through the given SOCKS5 proxy server
     * and returns an open connected Socket ready for bidirectional relaying.
     */
    @Throws(IOException::class)
    fun dialThroughSocks5(
        proxyHost: String,
        proxyPort: Int,
        username: String,
        password: String,
        targetHost: String,
        targetPort: Int,
        timeoutMs: Int = 10_000
    ): Socket {
        val socket = Socket()
        try {
            socket.soTimeout = timeoutMs
            socket.connect(InetSocketAddress(proxyHost.trim(), proxyPort), timeoutMs)
            val input = socket.getInputStream()
            val output = socket.getOutputStream()

            performGreetingAndAuth(input, output, username, password)
            sendConnectRequest(input, output, targetHost, targetPort)
            socket.soTimeout = 0 // allow long-lived streams once established
            return socket
        } catch (e: Exception) {
            try {
                socket.close()
            } catch (_: Exception) {
            }
            if (e is IOException) throw e
            throw IOException(e.message ?: "SOCKS5 dial failed", e)
        }
    }

    @Throws(IOException::class)
    private fun performGreetingAndAuth(
        input: InputStream,
        output: OutputStream,
        username: String,
        password: String
    ): String {
        val hasCredentials = username.isNotEmpty()
        val greeting = if (hasCredentials) {
            byteArrayOf(SOCKS_VERSION, 0x02, METHOD_NO_AUTH, METHOD_USER_PASS)
        } else {
            byteArrayOf(SOCKS_VERSION, 0x01, METHOD_NO_AUTH)
        }
        output.write(greeting)
        output.flush()

        val resp = ByteArray(2)
        readFully(input, resp)
        if (resp[0] != SOCKS_VERSION) {
            throw IOException("Invalid SOCKS version from server: 0x${resp[0].toUByte().toString(16)}")
        }
        return when (resp[1]) {
            METHOD_NO_AUTH -> "No Auth"
            METHOD_USER_PASS -> {
                if (!hasCredentials) {
                    throw IOException("Proxy requires username/password authentication.")
                }
                val userBytes = username.toByteArray(StandardCharsets.UTF_8)
                val passBytes = password.toByteArray(StandardCharsets.UTF_8)
                val authPacket = ByteArray(3 + userBytes.size + passBytes.size)
                authPacket[0] = 0x01 // RFC 1929 subnegotiation version
                authPacket[1] = userBytes.size.toByte()
                System.arraycopy(userBytes, 0, authPacket, 2, userBytes.size)
                authPacket[2 + userBytes.size] = passBytes.size.toByte()
                System.arraycopy(passBytes, 0, authPacket, 3 + userBytes.size, passBytes.size)
                output.write(authPacket)
                output.flush()

                val authResp = ByteArray(2)
                readFully(input, authResp)
                if (authResp[1] != 0x00.toByte()) {
                    throw IOException("SOCKS5 username/password authentication rejected (code ${authResp[1].toUByte()}).")
                }
                "RFC 1929 User/Pass"
            }
            METHOD_NO_ACCEPTABLE -> throw IOException("SOCKS5 proxy rejected authentication methods.")
            else -> throw IOException("Unsupported SOCKS5 auth method: 0x${resp[1].toUByte().toString(16)}")
        }
    }

    @Throws(IOException::class)
    private fun sendConnectRequest(
        input: InputStream,
        output: OutputStream,
        targetHost: String,
        targetPort: Int
    ) {
        val hostBytes = targetHost.toByteArray(StandardCharsets.UTF_8)
        if (hostBytes.size > 255) {
            throw IOException("Target hostname exceeds 255 bytes")
        }
        // Always send ATYP_DOMAIN so DNS resolution occurs on the SOCKS5 proxy (prevents DNS leaks)
        val packet = ByteArray(7 + hostBytes.size)
        packet[0] = SOCKS_VERSION
        packet[1] = CMD_CONNECT
        packet[2] = 0x00 // RSV
        packet[3] = ATYP_DOMAIN
        packet[4] = hostBytes.size.toByte()
        System.arraycopy(hostBytes, 0, packet, 5, hostBytes.size)
        packet[5 + hostBytes.size] = ((targetPort shr 8) and 0xFF).toByte()
        packet[6 + hostBytes.size] = (targetPort and 0xFF).toByte()

        output.write(packet)
        output.flush()

        val header = ByteArray(4)
        readFully(input, header)
        if (header[0] != SOCKS_VERSION) {
            throw IOException("Unexpected SOCKS5 CONNECT response version")
        }
        val rep = header[1].toInt() and 0xFF
        if (rep != 0x00) {
            throw IOException("SOCKS5 CONNECT failed: ${replyCodeMessage(rep)}")
        }

        // Consume bound address & port
        when (header[3]) {
            ATYP_IPV4 -> readFully(input, ByteArray(6))
            ATYP_IPV6 -> readFully(input, ByteArray(18))
            ATYP_DOMAIN -> {
                val lenBuf = ByteArray(1)
                readFully(input, lenBuf)
                val domainLen = lenBuf[0].toInt() and 0xFF
                readFully(input, ByteArray(domainLen + 2))
            }
            else -> throw IOException("Unknown SOCKS5 ATYP in reply: ${header[3]}")
        }
    }

    private fun replyCodeMessage(code: Int): String = when (code) {
        0x01 -> "General SOCKS server failure"
        0x02 -> "Connection not allowed by ruleset"
        0x03 -> "Network unreachable"
        0x04 -> "Host unreachable"
        0x05 -> "Connection refused"
        0x06 -> "TTL expired"
        0x07 -> "Command not supported"
        0x08 -> "Address type not supported"
        else -> "Error code 0x${code.toString(16)}"
    }

    @Throws(IOException::class)
    private fun readFully(input: InputStream, buffer: ByteArray) {
        var offset = 0
        while (offset < buffer.size) {
            val read = input.read(buffer, offset, buffer.size - offset)
            if (read == -1) throw IOException("Unexpected EOF from SOCKS5 server")
            offset += read
        }
    }

    @Suppress("unused")
    fun isLiteralIp(host: String): Boolean {
        return try {
            val addr = InetAddress.getByName(host)
            addr is Inet4Address || addr is Inet6Address
        } catch (_: Exception) {
            false
        }
    }
}
