package com.example.vpn

import com.example.data.db.VpnServerEntity
import java.util.Base64

sealed interface VpnConfigParseResult {
    data class Success(val server: VpnServerEntity) : VpnConfigParseResult
    data class Error(val reason: String) : VpnConfigParseResult
}

object VpnConfigParser {
    fun parseConfigText(defaultName: String, rawText: String): VpnConfigParseResult {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return VpnConfigParseResult.Error("Configuration file is empty.")
        }

        return if (trimmed.contains("[Interface]", ignoreCase = true) ||
            trimmed.contains("[Peer]", ignoreCase = true)
        ) {
            parseWireGuard(defaultName, trimmed)
        } else if (trimmed.lines().any { it.trim().startsWith("remote ", ignoreCase = true) } ||
            trimmed.contains("<ca>", ignoreCase = true) ||
            trimmed.lines().any { it.trim().equals("client", ignoreCase = true) }
        ) {
            parseOpenVpn(defaultName, trimmed)
        } else {
            VpnConfigParseResult.Error("Unrecognized configuration format. Expected a WireGuard (.conf) or OpenVPN (.ovpn) config.")
        }
    }

    private fun parseWireGuard(defaultName: String, raw: String): VpnConfigParseResult {
        var section = ""
        var privateKey = ""
        var address = "10.0.0.2/32"
        var dns = "1.1.1.1"
        var publicKey = ""
        var endpoint = ""
        var allowedIps = "0.0.0.0/0, ::/0"

        for (rawLine in raw.lines()) {
            val line = rawLine.substringBefore("#").substringBefore(";").trim()
            if (line.isEmpty()) continue
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.lowercase()
                continue
            }
            val eqIdx = line.indexOf('=')
            if (eqIdx <= 0) continue
            val key = line.substring(0, eqIdx).trim().lowercase()
            val value = line.substring(eqIdx + 1).trim()
            when (section) {
                "[interface]" -> when (key) {
                    "privatekey" -> privateKey = value
                    "address" -> address = value.split(",")
                        .map { it.trim() }
                        .firstOrNull { it.isNotEmpty() } ?: address
                    "dns" -> dns = value
                }
                "[peer]" -> when (key) {
                    "publickey" -> publicKey = value
                    "endpoint" -> endpoint = value
                    "allowedips" -> allowedIps = value
                }
            }
        }

        if (privateKey.isBlank() || !isValidWireGuardKey(privateKey)) {
            return VpnConfigParseResult.Error("WireGuard config has missing or invalid [Interface] PrivateKey (expected 32-byte Base64 key).")
        }
        if (publicKey.isBlank() || !isValidWireGuardKey(publicKey)) {
            return VpnConfigParseResult.Error("WireGuard config has missing or invalid [Peer] PublicKey (expected 32-byte Base64 key).")
        }
        if (!isValidCidr(address)) {
            return VpnConfigParseResult.Error("WireGuard config has invalid [Interface] Address CIDR ($address).")
        }
        val (host, port) = parseHostPort(endpoint)
            ?: return VpnConfigParseResult.Error("WireGuard config has missing or invalid [Peer] Endpoint (expected host:port).")

        return VpnConfigParseResult.Success(
            VpnServerEntity(
                name = defaultName.ifBlank { "WireGuard ($host)" },
                protocol = "WIREGUARD",
                endpointHost = host,
                endpointPort = port,
                interfaceAddress = address,
                dnsServers = dns,
                publicKey = publicKey,
                privateKey = privateKey,
                allowedIps = allowedIps,
                rawConfig = raw
            )
        )
    }

    private fun parseOpenVpn(defaultName: String, raw: String): VpnConfigParseResult {
        var host = ""
        var port = 1194
        var proto = "udp"
        var hasRemote = false

        for (rawLine in raw.lines()) {
            val line = rawLine.substringBefore("#").substringBefore(";").trim()
            if (line.isEmpty()) continue
            val tokens = line.split(Regex("\\s+"))
            when (tokens[0].lowercase()) {
                "remote" -> {
                    if (tokens.size >= 2) {
                        host = tokens[1]
                        port = tokens.getOrNull(2)?.toIntOrNull() ?: port
                        tokens.getOrNull(3)?.let { proto = it.lowercase() }
                        hasRemote = true
                    }
                }
                "port" -> port = tokens.getOrNull(1)?.toIntOrNull() ?: port
                "proto" -> proto = tokens.getOrNull(1)?.lowercase() ?: proto
            }
        }

        if (!hasRemote || host.isBlank() || port !in 1..65535) {
            return VpnConfigParseResult.Error("OpenVPN config is missing a valid 'remote <host> <port>' directive.")
        }

        val normalizedProto = when {
            proto.startsWith("tcp") -> "TCP"
            else -> "UDP"
        }

        return VpnConfigParseResult.Success(
            VpnServerEntity(
                name = defaultName.ifBlank { "OpenVPN ($host)" },
                protocol = "OPENVPN",
                endpointHost = host,
                endpointPort = port,
                interfaceAddress = "10.8.0.2/24",
                dnsServers = "1.1.1.1",
                publicKey = normalizedProto,
                privateKey = "",
                allowedIps = "0.0.0.0/0",
                rawConfig = raw
            )
        )
    }

    fun buildWireGuardConfig(server: VpnServerEntity): String {
        val existingRaw = server.rawConfig.trim()
        if (existingRaw.isNotEmpty() &&
            existingRaw.contains("[Interface]", ignoreCase = true) &&
            existingRaw.contains("[Peer]", ignoreCase = true)
        ) {
            return existingRaw
        }
        val cleanDns = server.dnsServers.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ")
            .ifBlank { "1.1.1.1" }
        val cleanAllowedIps = server.allowedIps.ifBlank { "0.0.0.0/0, ::/0" }
        val endpoint = if (server.endpointHost.contains(":")) {
            "[${server.endpointHost}]:${server.endpointPort}"
        } else {
            "${server.endpointHost}:${server.endpointPort}"
        }
        return buildString {
            appendLine("[Interface]")
            appendLine("PrivateKey = ${server.privateKey.trim()}")
            appendLine("Address = ${server.interfaceAddress.trim().ifBlank { "10.0.0.2/32" }}")
            appendLine("DNS = $cleanDns")
            appendLine()
            appendLine("[Peer]")
            appendLine("PublicKey = ${server.publicKey.trim()}")
            appendLine("AllowedIPs = $cleanAllowedIps")
            appendLine("Endpoint = $endpoint")
        }.trim()
    }

    fun validateServerEntity(server: VpnServerEntity): String? {
        if (server.name.isBlank()) return "Server name is required."
        if (server.endpointHost.isBlank() || server.endpointHost.any { it.isWhitespace() }) {
            return "Valid endpoint host/IP is required."
        }
        if (server.endpointPort !in 1..65535) return "Endpoint port must be between 1 and 65535."
        if (!isValidCidr(server.interfaceAddress)) {
            return "Interface address must be valid CIDR notation (e.g. 10.0.0.2/32)."
        }
        if (server.protocol.equals("WIREGUARD", ignoreCase = true)) {
            if (!isValidWireGuardKey(server.privateKey)) {
                return "WireGuard PrivateKey must be a valid 32-byte Base64 key."
            }
            if (!isValidWireGuardKey(server.publicKey)) {
                return "WireGuard PublicKey must be a valid 32-byte Base64 key."
            }
        }
        return null
    }

    fun isValidWireGuardKey(key: String): Boolean {
        val clean = key.trim()
        if (clean.length != 44 || !clean.endsWith("=")) return false
        return try {
            Base64.getDecoder().decode(clean).size == 32
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    fun isValidCidr(cidr: String): Boolean {
        val first = cidr.substringBefore(",").trim()
        val slashIdx = first.indexOf('/')
        if (slashIdx <= 0 || slashIdx == first.lastIndex) return false
        val ip = first.substring(0, slashIdx).trim()
        val prefix = first.substring(slashIdx + 1).trim().toIntOrNull() ?: return false
        val isIpv6 = ip.contains(':')
        return if (isIpv6) {
            prefix in 0..128 && ip.isNotEmpty()
        } else {
            val parts = ip.split('.')
            prefix in 0..32 &&
                parts.size == 4 &&
                parts.all { part -> part.toIntOrNull()?.let { it in 0..255 } == true }
        }
    }

    fun parseHostPort(endpoint: String): Pair<String, Int>? {
        val clean = endpoint.trim()
        if (clean.isEmpty()) return null
        val colonIdx = clean.lastIndexOf(':')
        if (colonIdx <= 0 || colonIdx == clean.lastIndex) return null
        val host = clean.substring(0, colonIdx).removeSurrounding("[", "]").trim()
        val port = clean.substring(colonIdx + 1).trim().toIntOrNull() ?: return null
        if (host.isEmpty() || port !in 1..65535) return null
        return host to port
    }
}
