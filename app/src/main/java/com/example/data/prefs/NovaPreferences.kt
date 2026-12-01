package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.novaDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_settings")

enum class SearchEngine(val label: String, val searchUrlTemplate: String) {
    GOOGLE("Google", "https://www.google.com/search?q=%s"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    STARTPAGE("Startpage", "https://www.startpage.com/do/search?q=%s"),
    BRAVE("Brave Search", "https://search.brave.com/search?q=%s")
}

data class BrowserPreferencesState(
    val activeProfileId: Long = 1L,
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val adBlockEnabled: Boolean = true,
    val trackingProtectionEnabled: Boolean = true,
    val stripTrackingParams: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val httpsFirst: Boolean = true,
    val safeBrowsingEnabled: Boolean = true,
    val javaScriptEnabled: Boolean = true,
    val clearOnExit: Boolean = false,
    val proxyRoutingEnabled: Boolean = false,
    val selectedVpnServerId: Long? = null,
    val vpnAutoConnect: Boolean = false,
    val totalBlockedCount: Long = 0L
)

class NovaPreferences(context: Context) {
    private val dataStore = context.applicationContext.novaDataStore

    private object Keys {
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val AD_BLOCK_ENABLED = booleanPreferencesKey("ad_block_enabled")
        val TRACKING_PROTECTION = booleanPreferencesKey("tracking_protection")
        val STRIP_TRACKING_PARAMS = booleanPreferencesKey("strip_tracking_params")
        val BLOCK_THIRD_PARTY_COOKIES = booleanPreferencesKey("block_third_party_cookies")
        val HTTPS_FIRST = booleanPreferencesKey("https_first")
        val SAFE_BROWSING = booleanPreferencesKey("safe_browsing")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
        val CLEAR_ON_EXIT = booleanPreferencesKey("clear_on_exit")
        val PROXY_ROUTING_ENABLED = booleanPreferencesKey("proxy_routing_enabled")
        val SELECTED_VPN_SERVER_ID = longPreferencesKey("selected_vpn_server_id")
        val VPN_AUTO_CONNECT = booleanPreferencesKey("vpn_auto_connect")
        val TOTAL_BLOCKED_COUNT = longPreferencesKey("total_blocked_count")
    }

    val state: Flow<BrowserPreferencesState> = dataStore.data.map { prefs ->
        val engineName = prefs[Keys.SEARCH_ENGINE] ?: SearchEngine.GOOGLE.name
        val engine = SearchEngine.entries.firstOrNull { it.name == engineName } ?: SearchEngine.GOOGLE
        BrowserPreferencesState(
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: 1L,
            searchEngine = engine,
            adBlockEnabled = prefs[Keys.AD_BLOCK_ENABLED] ?: true,
            trackingProtectionEnabled = prefs[Keys.TRACKING_PROTECTION] ?: true,
            stripTrackingParams = prefs[Keys.STRIP_TRACKING_PARAMS] ?: true,
            blockThirdPartyCookies = prefs[Keys.BLOCK_THIRD_PARTY_COOKIES] ?: true,
            httpsFirst = prefs[Keys.HTTPS_FIRST] ?: true,
            safeBrowsingEnabled = prefs[Keys.SAFE_BROWSING] ?: true,
            javaScriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
            clearOnExit = prefs[Keys.CLEAR_ON_EXIT] ?: false,
            proxyRoutingEnabled = prefs[Keys.PROXY_ROUTING_ENABLED] ?: false,
            selectedVpnServerId = prefs[Keys.SELECTED_VPN_SERVER_ID],
            vpnAutoConnect = prefs[Keys.VPN_AUTO_CONNECT] ?: false,
            totalBlockedCount = prefs[Keys.TOTAL_BLOCKED_COUNT] ?: 0L
        )
    }

    suspend fun setActiveProfileId(id: Long) {
        dataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = id }
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        dataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setAdBlockEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AD_BLOCK_ENABLED] = enabled }
    }

    suspend fun setTrackingProtectionEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TRACKING_PROTECTION] = enabled }
    }

    suspend fun setStripTrackingParams(enabled: Boolean) {
        dataStore.edit { it[Keys.STRIP_TRACKING_PARAMS] = enabled }
    }

    suspend fun setBlockThirdPartyCookies(enabled: Boolean) {
        dataStore.edit { it[Keys.BLOCK_THIRD_PARTY_COOKIES] = enabled }
    }

    suspend fun setHttpsFirst(enabled: Boolean) {
        dataStore.edit { it[Keys.HTTPS_FIRST] = enabled }
    }

    suspend fun setSafeBrowsingEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SAFE_BROWSING] = enabled }
    }

    suspend fun setJavaScriptEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.JAVASCRIPT_ENABLED] = enabled }
    }

    suspend fun setClearOnExit(enabled: Boolean) {
        dataStore.edit { it[Keys.CLEAR_ON_EXIT] = enabled }
    }

    suspend fun setProxyRoutingEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.PROXY_ROUTING_ENABLED] = enabled }
    }

    suspend fun setSelectedVpnServerId(id: Long?) {
        dataStore.edit {
            if (id == null) it.remove(Keys.SELECTED_VPN_SERVER_ID)
            else it[Keys.SELECTED_VPN_SERVER_ID] = id
        }
    }

    suspend fun setVpnAutoConnect(enabled: Boolean) {
        dataStore.edit { it[Keys.VPN_AUTO_CONNECT] = enabled }
    }

    suspend fun incrementBlockedCount(delta: Long = 1L) {
        dataStore.edit {
            val current = it[Keys.TOTAL_BLOCKED_COUNT] ?: 0L
            it[Keys.TOTAL_BLOCKED_COUNT] = current + delta
        }
    }
}
