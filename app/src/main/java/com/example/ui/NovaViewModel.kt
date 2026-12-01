package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NovaBrowserApp
import com.example.adblock.BlockedRequestEvent
import com.example.browser.BrowserUtils
import com.example.browser.PageErrorInfo
import com.example.browser.PendingDownloadRequest
import com.example.browser.SslErrorInfo
import com.example.browser.WebViewEventListener
import com.example.data.db.BookmarkEntity
import com.example.data.db.DownloadEntity
import com.example.data.db.FilterRuleEntity
import com.example.data.db.HistoryEntity
import com.example.data.db.ProfileEntity
import com.example.data.db.ProxyProfileEntity
import com.example.data.db.VpnServerEntity
import com.example.data.db.WhitelistEntity
import com.example.data.prefs.BrowserPreferencesState
import com.example.data.prefs.SearchEngine
import com.example.proxy.ProxyBridgeState
import com.example.proxy.Socks5Protocol
import com.example.proxy.Socks5TestResult
import com.example.vpn.NovaVpnService
import com.example.vpn.VpnConfigParseResult
import com.example.vpn.VpnConfigParser
import com.example.vpn.VpnStateHolder
import com.example.vpn.VpnTunnelState
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Google",
    val url: String = "https://www.google.com",
    val isIncognito: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val blockedCount: Int = 0,
    val faviconBase64: String? = null,
    val sslError: SslErrorInfo? = null,
    val pageError: PageErrorInfo? = null
)

enum class NovaDestination(val route: String, val label: String) {
    HOME("home", "Home"),
    BROWSER("browser", "Browser"),
    VPN("vpn", "VPN"),
    PROXY("proxy", "Proxy"),
    TOOLS("tools", "Tools"),
    SETTINGS("settings", "Settings")
}

@OptIn(ExperimentalCoroutinesApi::class)
class NovaViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NovaBrowserApp
    private val repo = app.repository
    val webViewPool = app.webViewPool
    val adBlocker = app.adBlocker
    private val proxyBridge = app.proxyBridge
    private val downloadManager = app.downloadManager

    private val _currentDestination = MutableStateFlow(NovaDestination.HOME)
    val currentDestination: StateFlow<NovaDestination> = _currentDestination.asStateFlow()

    private val _tabs = MutableStateFlow(
        listOf(
            BrowserTab(
                title = "Google",
                url = "https://www.google.com"
            )
        )
    )
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(_tabs.value.first().id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _pendingExternalLink = MutableStateFlow<String?>(null)
    val pendingExternalLink: StateFlow<String?> = _pendingExternalLink.asStateFlow()

    private val _pendingDownloadPrompt = MutableStateFlow<PendingDownloadRequest?>(null)
    val pendingDownloadPrompt: StateFlow<PendingDownloadRequest?> = _pendingDownloadPrompt.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _testingProxyIds = MutableStateFlow<Set<Long>>(emptySet())
    val testingProxyIds: StateFlow<Set<Long>> = _testingProxyIds.asStateFlow()

    private var lastRecordedHistoryUrl: String? = null
    private var lastRecordedHistoryProfileId: Long? = null

    val preferences: StateFlow<BrowserPreferencesState> = repo.preferences.state
        .stateIn(viewModelScope, SharingStarted.Eagerly, BrowserPreferencesState())

    val profiles: StateFlow<List<ProfileEntity>> = repo.profiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = preferences
        .map { it.activeProfileId }
        .distinctUntilChanged()
        .flatMapLatest { profileId -> repo.bookmarksForProfile(profileId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = preferences
        .map { it.activeProfileId }
        .distinctUntilChanged()
        .flatMapLatest { profileId -> repo.historyForProfile(profileId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = repo.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val proxyProfiles: StateFlow<List<ProxyProfileEntity>> = repo.proxyProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProxy: StateFlow<ProxyProfileEntity?> = repo.activeProxy
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val proxyBridgeState: StateFlow<ProxyBridgeState> = proxyBridge.state
    val isWebViewProxySupported: Boolean = proxyBridge.isWebViewProxyOverrideSupported()

    val vpnServers: StateFlow<List<VpnServerEntity>> = repo.vpnServers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vpnState: StateFlow<VpnTunnelState> = VpnStateHolder.state

    val filterRules: StateFlow<List<FilterRuleEntity>> = repo.filterRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val whitelist: StateFlow<List<WhitelistEntity>> = repo.whitelist
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessionBlockedCount: StateFlow<Int> = adBlocker.sessionBlockedCount
    val recentBlocked: StateFlow<List<BlockedRequestEvent>> = adBlocker.recentBlocked

    val webViewListener = object : WebViewEventListener {
        override fun onPageStarted(tabId: String, url: String, canGoBack: Boolean, canGoForward: Boolean) {
            _tabs.update { list ->
                list.map {
                    if (it.id == tabId) {
                        it.copy(
                            url = url,
                            isLoading = true,
                            progress = 10,
                            canGoBack = canGoBack,
                            canGoForward = canGoForward,
                            faviconBase64 = if (BrowserUtils.extractDisplayHost(it.url) != BrowserUtils.extractDisplayHost(url)) null else it.faviconBase64,
                            sslError = null,
                            pageError = null
                        )
                    } else it
                }
            }
        }

        override fun onPageFinished(
            tabId: String,
            url: String,
            title: String,
            canGoBack: Boolean,
            canGoForward: Boolean,
            isIncognito: Boolean
        ) {
            _tabs.update { list ->
                list.map {
                    if (it.id == tabId) {
                        it.copy(
                            url = url,
                            title = title,
                            isLoading = false,
                            progress = 100,
                            canGoBack = canGoBack,
                            canGoForward = canGoForward
                        )
                    } else it
                }
            }
            if (!isIncognito && url != "about:blank") {
                val activeProfileId = preferences.value.activeProfileId
                if (lastRecordedHistoryUrl != url || lastRecordedHistoryProfileId != activeProfileId) {
                    lastRecordedHistoryUrl = url
                    lastRecordedHistoryProfileId = activeProfileId
                    viewModelScope.launch {
                        repo.recordHistory(activeProfileId, title, url)
                    }
                }
            }
        }

        override fun onNavigationHistoryUpdated(
            tabId: String,
            url: String,
            canGoBack: Boolean,
            canGoForward: Boolean
        ) {
            _tabs.update { list ->
                list.map {
                    if (it.id == tabId) {
                        it.copy(url = url, canGoBack = canGoBack, canGoForward = canGoForward)
                    } else it
                }
            }
        }

        override fun onProgressChanged(tabId: String, progress: Int) {
            _tabs.update { list ->
                list.map {
                    if (it.id == tabId) {
                        it.copy(progress = progress, isLoading = progress < 100)
                    } else it
                }
            }
        }

        override fun onTitleChanged(tabId: String, title: String) {
            _tabs.update { list ->
                list.map {
                    if (it.id == tabId) it.copy(title = title) else it
                }
            }
        }

        override fun onFaviconReceived(tabId: String, faviconBase64: String?) {
            _tabs.update { list ->
                list.map {
                    if (it.id == tabId) it.copy(faviconBase64 = faviconBase64) else it
                }
            }
        }

        override fun onRequestBlocked(tabId: String) {
            _tabs.update { list ->
                list.map {
                    if (it.id == tabId) it.copy(blockedCount = it.blockedCount + 1) else it
                }
            }
            viewModelScope.launch {
                repo.preferences.incrementBlockedCount(1L)
            }
        }

        override fun onSslError(tabId: String, error: SslErrorInfo) {
            _tabs.update { list ->
                list.map {
                    if (it.id == tabId) {
                        it.copy(
                            url = error.failingUrl.ifBlank { it.url },
                            isLoading = false,
                            progress = 100,
                            sslError = error
                        )
                    } else it
                }
            }
            emitToast("Blocked unsafe SSL certificate")
        }

        override fun onMainFrameError(tabId: String, error: PageErrorInfo) {
            _tabs.update { list ->
                list.map {
                    if (it.id == tabId && it.sslError == null) {
                        it.copy(
                            isLoading = false,
                            progress = 100,
                            pageError = error
                        )
                    } else it
                }
            }
        }

        override fun onExternalLinkRequested(tabId: String, uriString: String) {
            _pendingExternalLink.value = uriString
        }

        override fun onOpenNewTabRequested(url: String, isIncognito: Boolean) {
            openNewTab(url = url, isIncognito = isIncognito, switchToBrowser = true)
        }

        override fun onDownloadRequested(request: PendingDownloadRequest) {
            _pendingDownloadPrompt.value = request
        }
    }

    init {
        viewModelScope.launch {
            repo.ensureInitialized()
            val initialPrefs = repo.preferences.state.first()
            val serverId = initialPrefs.selectedVpnServerId
            if (initialPrefs.vpnAutoConnect && serverId != null) {
                val savedServer = repo.getVpnServerById(serverId)
                if (savedServer == null) {
                    repo.preferences.setSelectedVpnServerId(null)
                } else if (VpnConfigParser.validateServerEntity(savedServer) == null &&
                    VpnService.prepare(app) == null &&
                    vpnState.value is VpnTunnelState.Disconnected
                ) {
                    startVpnConnection(savedServer.id)
                }
            }
        }

        viewModelScope.launch {
            filterRules.collect { rules ->
                adBlocker.updateRules(rules.filter { it.isEnabled }.map { it.pattern to it.category })
            }
        }
        viewModelScope.launch {
            whitelist.collect { list ->
                adBlocker.updateWhitelist(list.map { it.domain })
            }
        }
        viewModelScope.launch {
            preferences.collect { prefs ->
                adBlocker.adBlockEnabled = prefs.adBlockEnabled
                adBlocker.trackingProtectionEnabled = prefs.trackingProtectionEnabled
                adBlocker.stripTrackingParamsEnabled = prefs.stripTrackingParams
            }
        }
        viewModelScope.launch {
            preferences.map { it.proxyRoutingEnabled }.distinctUntilChanged().collect { enabled ->
                if (enabled) {
                    val profile = repo.getActiveProxyProfile()
                    if (profile != null) {
                        proxyBridge.start(profile)
                    } else {
                        proxyBridge.stop()
                        repo.preferences.setProxyRoutingEnabled(false)
                    }
                } else {
                    proxyBridge.stop()
                }
            }
        }
    }

    fun navigateTo(destination: NovaDestination) {
        _currentDestination.value = destination
    }

    fun activeTab(): BrowserTab {
        val currentId = _activeTabId.value
        return _tabs.value.firstOrNull { it.id == currentId } ?: _tabs.value.first()
    }

    fun openUrlInActiveTab(rawInput: String, switchToBrowser: Boolean = true) {
        val resolved = BrowserUtils.resolveInputToUrl(
            rawInput = rawInput,
            searchEngine = preferences.value.searchEngine,
            httpsFirst = preferences.value.httpsFirst
        )
        val cleaned = adBlocker.stripTrackingParameters(resolved)
        val tab = activeTab()
        _tabs.update { list ->
            list.map {
                if (it.id == tab.id) {
                    it.copy(url = cleaned, blockedCount = 0, faviconBase64 = null, sslError = null, pageError = null)
                } else it
            }
        }
        webViewPool.getWebView(tab.id)?.loadUrl(cleaned)
        if (switchToBrowser) {
            _currentDestination.value = NovaDestination.BROWSER
        }
    }

    fun openInputOrBrowser(rawInput: String, isIncognito: Boolean) {
        val trimmed = rawInput.trim()
        if (trimmed.isNotEmpty()) {
            val resolved = BrowserUtils.resolveInputToUrl(
                rawInput = trimmed,
                searchEngine = preferences.value.searchEngine,
                httpsFirst = preferences.value.httpsFirst
            )
            val cleaned = adBlocker.stripTrackingParameters(resolved)
            if (isIncognito) {
                openNewTab(url = cleaned, isIncognito = true, switchToBrowser = true)
            } else {
                openUrlInActiveTab(cleaned, switchToBrowser = true)
            }
        } else {
            if (isIncognito) {
                openNewTab(url = "https://www.google.com", isIncognito = true, switchToBrowser = true)
            } else {
                _currentDestination.value = NovaDestination.BROWSER
            }
        }
    }

    fun openNewTab(
        url: String = "https://www.google.com",
        isIncognito: Boolean = false,
        switchToBrowser: Boolean = true
    ) {
        val cleaned = adBlocker.stripTrackingParameters(url)
        val newTab = BrowserTab(
            title = if (isIncognito) "Incognito Tab" else BrowserUtils.extractDisplayHost(cleaned),
            url = cleaned,
            isIncognito = isIncognito
        )
        _tabs.update { it + newTab }
        _activeTabId.value = newTab.id
        if (switchToBrowser) {
            _currentDestination.value = NovaDestination.BROWSER
        }
    }

    fun selectTab(tabId: String) {
        if (_tabs.value.any { it.id == tabId }) {
            _activeTabId.value = tabId
        }
    }

    fun closeTab(tabId: String) {
        val target = _tabs.value.firstOrNull { it.id == tabId } ?: return
        webViewPool.destroyTab(tabId, target.isIncognito)
        val remaining = _tabs.value.filterNot { it.id == tabId }
        if (target.isIncognito && remaining.none { it.isIncognito }) {
            webViewPool.clearIncognitoSessionData()
        }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab(title = "Google", url = "https://www.google.com")
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                _activeTabId.value = remaining.last().id
            }
        }
    }

    fun closeAllIncognitoTabs() {
        val incognitoTabs = _tabs.value.filter { it.isIncognito }
        incognitoTabs.forEach { webViewPool.destroyTab(it.id, isIncognito = true) }
        webViewPool.clearIncognitoSessionData()
        val remaining = _tabs.value.filterNot { it.isIncognito }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab(title = "Google", url = "https://www.google.com")
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            _tabs.value = remaining
            if (remaining.none { it.id == _activeTabId.value }) {
                _activeTabId.value = remaining.last().id
            }
        }
        emitToast("Incognito tabs and temporary data cleared")
    }

    fun goBack() {
        val tab = activeTab()
        if (tab.sslError != null || tab.pageError != null) {
            _tabs.update { list ->
                list.map { if (it.id == tab.id) it.copy(sslError = null, pageError = null) else it }
            }
        }
        webViewPool.getWebView(tab.id)?.let { wv ->
            if (wv.canGoBack()) wv.goBack()
        }
    }

    fun goForward() {
        webViewPool.getWebView(_activeTabId.value)?.let { wv ->
            if (wv.canGoForward()) wv.goForward()
        }
    }

    fun reloadOrStop() {
        val tab = activeTab()
        val wv = webViewPool.getWebView(tab.id) ?: return
        if (tab.isLoading) {
            wv.stopLoading()
        } else {
            _tabs.update { list ->
                list.map { if (it.id == tab.id) it.copy(sslError = null, pageError = null) else it }
            }
            wv.reload()
        }
    }

    fun confirmExternalLink() {
        val rawUri = _pendingExternalLink.value ?: return
        _pendingExternalLink.value = null
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUri))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(intent)
        } catch (_: Exception) {
            emitToast("No installed app can open this link")
        }
    }

    fun dismissExternalLink() {
        _pendingExternalLink.value = null
    }

    fun requestOpenCurrentUrlExternally() {
        val url = activeTab().url
        if (url.startsWith("http://") || url.startsWith("https://")) {
            _pendingExternalLink.value = url
        }
    }

    fun proceedWithPendingDownload() {
        val req = _pendingDownloadPrompt.value ?: return
        _pendingDownloadPrompt.value = null
        val proxy = if (preferences.value.proxyRoutingEnabled) activeProxy.value else null
        downloadManager.startDownload(req.url, req.userAgent, req.contentDisposition, req.mimeType, proxy)
        emitToast("Download started")
    }

    fun toggleDesktopMode() {
        val tab = activeTab()
        val nextDesktop = !tab.isDesktopMode
        _tabs.update { list ->
            list.map { if (it.id == tab.id) it.copy(isDesktopMode = nextDesktop) else it }
        }
        webViewPool.getWebView(tab.id)?.let { wv ->
            webViewPool.applySettings(tab.id, wv, tab.isIncognito, nextDesktop, preferences.value)
            wv.reload()
        }
        emitToast(if (nextDesktop) "Desktop site enabled" else "Mobile site enabled")
    }

    fun findInPage(query: String) {
        val wv = webViewPool.getWebView(_activeTabId.value) ?: return
        if (query.isBlank()) wv.clearMatches() else wv.findAllAsync(query)
    }

    fun findNext(forward: Boolean) {
        webViewPool.getWebView(_activeTabId.value)?.findNext(forward)
    }

    fun clearFindInPage() {
        webViewPool.getWebView(_activeTabId.value)?.clearMatches()
    }

    fun toggleBookmarkForCurrentTab() {
        val tab = activeTab()
        if (tab.url.isBlank() || tab.url == "about:blank") return
        val profileId = preferences.value.activeProfileId
        val currentlyBookmarked = bookmarks.value.any { it.url == tab.url }
        viewModelScope.launch {
            if (currentlyBookmarked) {
                repo.removeBookmark(profileId, tab.url)
                emitToast("Bookmark removed")
            } else {
                repo.addBookmark(profileId, tab.title, tab.url, tab.faviconBase64)
                emitToast("Bookmarked in current profile")
            }
        }
    }

    fun addBookmark(title: String, url: String) {
        viewModelScope.launch {
            repo.addBookmark(preferences.value.activeProfileId, title, url)
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repo.deleteBookmarkById(id) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repo.deleteHistoryItem(id) }
    }

    fun clearCurrentProfileHistory() {
        lastRecordedHistoryUrl = null
        viewModelScope.launch {
            repo.clearHistory(preferences.value.activeProfileId)
            emitToast("Profile browsing history cleared")
        }
    }

    fun openDownload(download: DownloadEntity) {
        downloadManager.openDownload(download).onFailure {
            emitToast(it.message ?: "No app available to open this file")
        }
    }

    fun cancelDownload(id: Long) = downloadManager.cancelDownload(id)

    fun retryDownload(download: DownloadEntity) {
        val proxy = if (preferences.value.proxyRoutingEnabled) activeProxy.value else null
        downloadManager.retryDownload(download, proxy)
    }

    fun deleteDownload(download: DownloadEntity) = downloadManager.deleteDownload(download)

    fun saveProxyProfile(
        existingId: Long,
        name: String,
        host: String,
        portText: String,
        username: String,
        password: String,
        notes: String
    ): String? {
        val validation = Socks5Protocol.validateConfig(name, host, portText, username, password)
        if (!validation.isValid) return validation.errorMessage

        val entity = ProxyProfileEntity(
            id = existingId,
            name = name.trim(),
            host = host.trim(),
            port = portText.trim().toInt(),
            username = username.trim(),
            password = password,
            notes = notes.trim(),
            isActive = existingId != 0L && proxyProfiles.value.firstOrNull { it.id == existingId }?.isActive == true
        )
        viewModelScope.launch {
            val savedId = repo.saveProxyProfile(entity)
            if (proxyProfiles.value.isEmpty() || entity.isActive) {
                repo.setActiveProxyProfile(savedId)
                if (preferences.value.proxyRoutingEnabled) {
                    proxyBridge.start(entity.copy(id = savedId, isActive = true))
                }
            }
            emitToast("SOCKS5 proxy profile saved")
        }
        return null
    }

    fun activateProxyProfile(profile: ProxyProfileEntity) {
        viewModelScope.launch {
            repo.setActiveProxyProfile(profile.id)
            if (preferences.value.proxyRoutingEnabled) {
                proxyBridge.start(profile.copy(isActive = true))
            }
            emitToast("Active proxy set to ${profile.name}")
        }
    }

    fun toggleProxyRouting(enable: Boolean) {
        viewModelScope.launch {
            if (enable) {
                val active = repo.getActiveProxyProfile() ?: proxyProfiles.value.firstOrNull()?.also {
                    repo.setActiveProxyProfile(it.id)
                }
                if (active == null) {
                    emitToast("Create and select a SOCKS5 proxy profile first")
                    return@launch
                }
                repo.preferences.setProxyRoutingEnabled(true)
                proxyBridge.start(active)
                emitToast("WebView SOCKS5 bridge started")
            } else {
                repo.preferences.setProxyRoutingEnabled(false)
                proxyBridge.stop()
                emitToast("WebView SOCKS5 bridge stopped")
            }
        }
    }

    fun testProxyProfile(profile: ProxyProfileEntity) {
        _testingProxyIds.update { it + profile.id }
        viewModelScope.launch(Dispatchers.IO) {
            val result = Socks5Protocol.testConnection(profile)
            when (result) {
                is Socks5TestResult.Success -> {
                    repo.updateProxyTestResult(profile.id, result.latencyMs, result.message)
                    emitToast(result.message)
                }
                is Socks5TestResult.Failure -> {
                    repo.updateProxyTestResult(profile.id, null, result.message)
                    emitToast("Test failed: ${result.message}")
                }
            }
            _testingProxyIds.update { it - profile.id }
        }
    }

    fun deleteProxyProfile(profile: ProxyProfileEntity) {
        viewModelScope.launch {
            if (profile.isActive && preferences.value.proxyRoutingEnabled) {
                repo.preferences.setProxyRoutingEnabled(false)
                proxyBridge.stop()
            }
            repo.deleteProxyProfile(profile.id)
        }
    }

    fun selectVpnServer(serverId: Long) {
        viewModelScope.launch {
            repo.preferences.setSelectedVpnServerId(serverId)
        }
    }

    fun importVpnConfig(name: String, rawText: String): String? {
        return when (val result = VpnConfigParser.parseConfigText(name, rawText)) {
            is VpnConfigParseResult.Error -> result.reason
            is VpnConfigParseResult.Success -> {
                viewModelScope.launch {
                    val id = repo.saveVpnServer(result.server)
                    repo.preferences.setSelectedVpnServerId(id)
                    emitToast("Imported ${result.server.protocol} config: ${result.server.name}")
                }
                null
            }
        }
    }

    fun saveVpnServer(
        existingId: Long,
        name: String,
        protocol: String,
        host: String,
        portText: String,
        interfaceAddr: String,
        dns: String,
        publicKey: String,
        privateKey: String
    ): String? {
        if (name.isBlank()) return "Server name is required."
        if (host.isBlank() || host.any { it.isWhitespace() }) return "Valid endpoint host/IP is required."
        val port = portText.toIntOrNull()
        if (port == null || port !in 1..65535) return "Endpoint port must be between 1 and 65535."

        val cleanProtocol = if (protocol.equals("OPENVPN", ignoreCase = true)) "OPENVPN" else "WIREGUARD"
        val cleanAddr = interfaceAddr.ifBlank {
            if (cleanProtocol == "WIREGUARD") "10.0.0.2/32" else "10.8.0.2/24"
        }.trim()
        val cleanDns = dns.ifBlank { "1.1.1.1" }.trim()

        val draft = VpnServerEntity(
            id = existingId,
            name = name.trim(),
            protocol = cleanProtocol,
            endpointHost = host.trim(),
            endpointPort = port,
            interfaceAddress = cleanAddr,
            dnsServers = cleanDns,
            publicKey = publicKey.trim(),
            privateKey = privateKey.trim()
        )

        val validationError = VpnConfigParser.validateServerEntity(draft)
        if (validationError != null) return validationError

        val finalEntity = if (cleanProtocol == "WIREGUARD") {
            draft.copy(rawConfig = VpnConfigParser.buildWireGuardConfig(draft))
        } else {
            draft
        }

        viewModelScope.launch {
            val savedId = repo.saveVpnServer(finalEntity)
            repo.preferences.setSelectedVpnServerId(savedId)
            val currentVpn = vpnState.value
            if (existingId != 0L && currentVpn is VpnTunnelState.Connected && currentVpn.serverId == existingId) {
                emitToast("VPN profile updated — reconnect to apply changes")
            } else {
                emitToast(if (existingId == 0L) "VPN server saved" else "VPN server updated")
            }
        }
        return null
    }

    fun addManualVpnServer(
        name: String,
        protocol: String,
        host: String,
        portText: String,
        interfaceAddr: String,
        dns: String,
        publicKey: String,
        privateKey: String
    ): String? = saveVpnServer(
        existingId = 0L,
        name = name,
        protocol = protocol,
        host = host,
        portText = portText,
        interfaceAddr = interfaceAddr,
        dns = dns,
        publicKey = publicKey,
        privateKey = privateKey
    )

    fun deleteVpnServer(server: VpnServerEntity) {
        viewModelScope.launch {
            val currentVpn = vpnState.value
            if (currentVpn is VpnTunnelState.Connected && currentVpn.serverId == server.id) {
                stopVpnConnection()
            }
            if (preferences.value.selectedVpnServerId == server.id) {
                repo.preferences.setSelectedVpnServerId(null)
            }
            repo.deleteVpnServer(server.id)
        }
    }

    fun prepareVpnIntent() = VpnService.prepare(app)

    fun startVpnConnection(serverId: Long) {
        NovaVpnService.connect(app, serverId)
    }

    fun stopVpnConnection() {
        NovaVpnService.disconnect(app)
    }

    fun onVpnPermissionDenied() {
        VpnStateHolder.update(VpnTunnelState.Error("VPN permission was denied by the user."))
        emitToast("VPN consent is required to start the tunnel")
    }

    fun setVpnAutoConnect(enabled: Boolean) = viewModelScope.launch {
        repo.preferences.setVpnAutoConnect(enabled)
    }

    fun addCustomFilterRule(pattern: String): String? {
        val clean = pattern.trim()
        if (clean.isEmpty()) return "Enter a domain or filter rule (e.g., ||ads.example.com^)."
        viewModelScope.launch {
            repo.addFilterRule(clean, "Custom")
            emitToast("Filter rule added")
        }
        return null
    }

    fun toggleFilterRule(rule: FilterRuleEntity) {
        viewModelScope.launch {
            repo.toggleFilterRule(rule.id, !rule.isEnabled)
        }
    }

    fun deleteCustomFilterRule(rule: FilterRuleEntity) {
        viewModelScope.launch {
            repo.deleteCustomFilterRule(rule.id)
        }
    }

    fun toggleWhitelistForDomain(domain: String) {
        val clean = domain.trim().lowercase().removePrefix("www.")
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val exists = whitelist.value.any { it.domain == clean }
            if (exists) {
                repo.removeWhitelistDomain(clean)
                emitToast("Removed $clean from whitelist")
            } else {
                repo.addWhitelistDomain(clean)
                emitToast("Whitelisted $clean")
            }
        }
    }

    fun removeWhitelist(entry: WhitelistEntity) {
        viewModelScope.launch { repo.removeWhitelistById(entry.id) }
    }

    fun createProfile(name: String, colorHex: Long): String? {
        if (name.trim().isEmpty()) return "Profile name cannot be empty."
        viewModelScope.launch {
            repo.createProfile(name, colorHex)
            emitToast("Profile '${name.trim()}' created")
        }
        return null
    }

    fun switchProfile(profileId: Long) {
        viewModelScope.launch {
            repo.switchProfile(profileId)
            emitToast("Switched active profile")
        }
    }

    fun clearProfileData(profileId: Long) {
        lastRecordedHistoryUrl = null
        viewModelScope.launch {
            repo.clearProfileData(profileId)
            emitToast("Profile bookmarks & history cleared")
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            repo.deleteProfile(profileId)
        }
    }

    fun setSearchEngine(engine: SearchEngine) = viewModelScope.launch { repo.preferences.setSearchEngine(engine) }
    fun setAdBlockEnabled(enabled: Boolean) = viewModelScope.launch { repo.preferences.setAdBlockEnabled(enabled) }
    fun setTrackingProtection(enabled: Boolean) = viewModelScope.launch { repo.preferences.setTrackingProtectionEnabled(enabled) }
    fun setStripTrackingParams(enabled: Boolean) = viewModelScope.launch { repo.preferences.setStripTrackingParams(enabled) }
    fun setBlockThirdPartyCookies(enabled: Boolean) = viewModelScope.launch { repo.preferences.setBlockThirdPartyCookies(enabled) }
    fun setHttpsFirst(enabled: Boolean) = viewModelScope.launch { repo.preferences.setHttpsFirst(enabled) }
    fun setSafeBrowsing(enabled: Boolean) = viewModelScope.launch { repo.preferences.setSafeBrowsingEnabled(enabled) }
    fun setJavaScriptEnabled(enabled: Boolean) = viewModelScope.launch { repo.preferences.setJavaScriptEnabled(enabled) }
    fun setClearOnExit(enabled: Boolean) = viewModelScope.launch { repo.preferences.setClearOnExit(enabled) }

    fun clearBrowsingData(
        clearCache: Boolean,
        clearCookies: Boolean,
        clearStorage: Boolean,
        clearHistory: Boolean
    ) {
        webViewPool.clearWebData(clearCache, clearCookies, clearStorage)
        if (clearHistory) {
            lastRecordedHistoryUrl = null
            viewModelScope.launch {
                repo.clearHistory(preferences.value.activeProfileId)
            }
        }
        emitToast("Selected browsing data cleared")
    }

    private fun emitToast(msg: String) {
        _toastEvents.tryEmit(msg)
    }

    override fun onCleared() {
        if (preferences.value.clearOnExit) {
            webViewPool.clearWebData(clearCache = true, clearCookies = true, clearStorage = true)
        }
        proxyBridge.stop()
        webViewPool.destroyAll()
        super.onCleared()
    }
}
