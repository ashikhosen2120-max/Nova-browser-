package com.example.vpn

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface VpnTunnelState {
    data object Disconnected : VpnTunnelState
    data class Connecting(
        val serverName: String,
        val protocol: String,
        val endpoint: String
    ) : VpnTunnelState

    data class Connected(
        val serverId: Long,
        val serverName: String,
        val protocol: String,
        val endpoint: String,
        val interfaceAddress: String,
        val dns: String,
        val connectedSinceMs: Long,
        val rxBytes: Long = 0L,
        val txBytes: Long = 0L,
        val latestHandshakeEpochMs: Long = 0L
    ) : VpnTunnelState

    data class Error(
        val message: String,
        val serverName: String? = null
    ) : VpnTunnelState
}

object VpnStateHolder {
    private val _state = MutableStateFlow<VpnTunnelState>(VpnTunnelState.Disconnected)
    val state: StateFlow<VpnTunnelState> = _state.asStateFlow()

    fun update(newState: VpnTunnelState) {
        _state.value = newState
    }

    fun updateStats(rxBytes: Long, txBytes: Long, latestHandshakeEpochMs: Long) {
        val current = _state.value
        if (current is VpnTunnelState.Connected) {
            _state.value = current.copy(
                rxBytes = rxBytes,
                txBytes = txBytes,
                latestHandshakeEpochMs = latestHandshakeEpochMs
            )
        }
    }
}
