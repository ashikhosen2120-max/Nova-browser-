package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.adblock.AdBlockerEngine
import com.example.data.prefs.BrowserPreferencesState
import java.util.concurrent.ConcurrentHashMap

data class SslErrorInfo(
    val failingUrl: String,
    val primaryErrorLabel: String,
    val certificateIssuedTo: String?,
    val certificateIssuedBy: String?
)

data class PageErrorInfo(
    val failingUrl: String,
    val errorCode: Int,
    val description: String
)

data class PendingDownloadRequest(
    val url: String,
    val userAgent: String,
    val contentDisposition: String,
    val mimeType: String
)

interface WebViewEventListener {
    fun onPageStarted(tabId: String, url: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onPageFinished(tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean, isIncognito: Boolean)
    fun onNavigationHistoryUpdated(tabId: String, url: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onProgressChanged(tabId: String, progress: Int)
    fun onTitleChanged(tabId: String, title: String)
    fun onFaviconReceived(tabId: String, faviconBase64: String?)
    fun onRequestBlocked(tabId: String)
    fun onSslError(tabId: String, error: SslErrorInfo)
    fun onMainFrameError(tabId: String, error: PageErrorInfo)
    fun onExternalLinkRequested(tabId: String, uriString: String)
    fun onOpenNewTabRequested(url: String, isIncognito: Boolean)
    fun onDownloadRequested(request: PendingDownloadRequest)
}

class WebViewPool(
    private val context: Context,
    private val adBlocker: AdBlockerEngine
) {
    private val views = LinkedHashMap<String, WebView>()
    private val defaultUserAgents = HashMap<String, String>()
    private val lastKnownUrls = ConcurrentHashMap<String, String>()

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreate(
        tabId: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        initialUrl: String,
        prefs: BrowserPreferencesState,
        listener: WebViewEventListener
    ): WebView {
        val existing = views[tabId]
        if (existing != null) {
            applySettings(tabId, existing, isIncognito, isDesktopMode, prefs)
            return existing
        }

        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            defaultUserAgents[tabId] = settings.userAgentString
        }

        applySettings(tabId, webView, isIncognito, isDesktopMode, prefs)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val reqUrl = request?.url?.toString() ?: return null
                val isMainFrame = request.isForMainFrame
                val pageUrl = lastKnownUrls[tabId]
                val matchedRule = adBlocker.shouldBlock(reqUrl, pageUrl, isMainFrame)
                if (matchedRule != null) {
                    adBlocker.recordBlocked(reqUrl, pageUrl, matchedRule)
                    listener.onRequestBlocked(tabId)
                    return adBlocker.createEmptyBlockedResponse()
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return true
                if (scheme == "http" || scheme == "https" || scheme == "about") {
                    val original = uri.toString()
                    val cleaned = adBlocker.stripTrackingParameters(original)
                    if (cleaned != original && request.isForMainFrame) {
                        view?.loadUrl(cleaned)
                        return true
                    }
                    return false
                }
                if (scheme == "javascript" || scheme == "file" || scheme == "data" || scheme == "content") {
                    return true
                }
                // Never auto-launch external apps; ask the user explicitly inside the app UI
                listener.onExternalLinkRequested(tabId, uri.toString())
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val resolvedUrl = url ?: return
                lastKnownUrls[tabId] = resolvedUrl
                listener.onPageStarted(
                    tabId = tabId,
                    url = resolvedUrl,
                    canGoBack = view?.canGoBack() ?: false,
                    canGoForward = view?.canGoForward() ?: false
                )
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val resolvedUrl = url ?: view?.url ?: return
                lastKnownUrls[tabId] = resolvedUrl
                val title = view?.title?.takeIf { it.isNotBlank() } ?: BrowserUtils.extractDisplayHost(resolvedUrl)
                listener.onPageFinished(
                    tabId = tabId,
                    url = resolvedUrl,
                    title = title,
                    canGoBack = view?.canGoBack() ?: false,
                    canGoForward = view?.canGoForward() ?: false,
                    isIncognito = isIncognito
                )
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                val resolvedUrl = url ?: view?.url ?: return
                lastKnownUrls[tabId] = resolvedUrl
                listener.onNavigationHistoryUpdated(
                    tabId = tabId,
                    url = resolvedUrl,
                    canGoBack = view?.canGoBack() ?: false,
                    canGoForward = view?.canGoForward() ?: false
                )
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                // Strict security policy: ALWAYS cancel invalid/untrusted SSL connections; never bypass
                handler?.cancel()
                val label = when (error?.primaryError) {
                    SslError.SSL_EXPIRED -> "SSL certificate has expired"
                    SslError.SSL_IDMISMATCH -> "Hostname does not match the certificate"
                    SslError.SSL_NOTYETVALID -> "SSL certificate is not yet valid"
                    SslError.SSL_UNTRUSTED -> "Certificate authority is not trusted"
                    SslError.SSL_DATE_INVALID -> "SSL certificate date is invalid"
                    else -> "Invalid or untrusted SSL/TLS certificate"
                }
                val cert = error?.certificate
                listener.onSslError(
                    tabId,
                    SslErrorInfo(
                        failingUrl = error?.url ?: lastKnownUrls[tabId].orEmpty(),
                        primaryErrorLabel = label,
                        certificateIssuedTo = cert?.issuedTo?.dName,
                        certificateIssuedBy = cert?.issuedBy?.dName
                    )
                )
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    listener.onMainFrameError(
                        tabId,
                        PageErrorInfo(
                            failingUrl = request.url?.toString().orEmpty(),
                            errorCode = error?.errorCode ?: -1,
                            description = error?.description?.toString()?.ifBlank { "Unable to load page" }
                                ?: "Unable to load page"
                        )
                    )
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                listener.onProgressChanged(tabId, newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    listener.onTitleChanged(tabId, title)
                }
            }

            override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                if (icon != null) {
                    listener.onFaviconReceived(tabId, encodeFaviconBase64(icon))
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                // Keep target="_blank" / window.open inside Nova Browser as a new tab
                val hrefMsg = view?.handler?.obtainMessage()
                if (hrefMsg != null) {
                    view.requestFocusNodeHref(hrefMsg)
                    val targetUrl = hrefMsg.data?.getString("url")
                    if (!targetUrl.isNullOrBlank() &&
                        (targetUrl.startsWith("http://") || targetUrl.startsWith("https://"))
                    ) {
                        listener.onOpenNewTabRequested(targetUrl, isIncognito)
                        return false
                    }
                }
                // Fallback transport WebView to capture URL and open inside our tab system
                val tempWebView = WebView(context)
                tempWebView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(v: WebView?, req: WebResourceRequest?): Boolean {
                        val url = req?.url?.toString()
                        if (!url.isNullOrBlank()) {
                            if (url.startsWith("http://") || url.startsWith("https://")) {
                                listener.onOpenNewTabRequested(url, isIncognito)
                            } else {
                                listener.onExternalLinkRequested(tabId, url)
                            }
                        }
                        tempWebView.destroy()
                        return true
                    }
                }
                val transport = resultMsg?.obj as? WebView.WebViewTransport
                if (transport != null) {
                    transport.webView = tempWebView
                    resultMsg.sendToTarget()
                    return true
                }
                tempWebView.destroy()
                return false
            }
        }

        webView.setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
            if (!url.isNullOrBlank() && (url.startsWith("http://") || url.startsWith("https://"))) {
                listener.onDownloadRequested(
                    PendingDownloadRequest(
                        url = url,
                        userAgent = userAgent.orEmpty(),
                        contentDisposition = contentDisposition.orEmpty(),
                        mimeType = mimetype.orEmpty()
                    )
                )
            }
        })

        views[tabId] = webView
        if (initialUrl.isNotBlank() && initialUrl != "about:blank") {
            lastKnownUrls[tabId] = initialUrl
            webView.loadUrl(adBlocker.stripTrackingParameters(initialUrl))
        }
        return webView
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun applySettings(
        tabId: String,
        webView: WebView,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        prefs: BrowserPreferencesState
    ) {
        val settings = webView.settings
        settings.javaScriptEnabled = prefs.javaScriptEnabled
        settings.domStorageEnabled = true
        settings.databaseEnabled = !isIncognito
        settings.setGeolocationEnabled(!isIncognito)
        settings.setSupportMultipleWindows(true)
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.safeBrowsingEnabled = prefs.safeBrowsingEnabled
        settings.mixedContentMode = if (isIncognito) {
            WebSettings.MIXED_CONTENT_NEVER_ALLOW
        } else {
            WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }
        settings.cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT

        val baseUa = defaultUserAgents[tabId] ?: settings.userAgentString
        val desiredUa = if (isDesktopMode) BrowserUtils.DESKTOP_USER_AGENT else baseUa
        if (settings.userAgentString != desiredUa) {
            settings.userAgentString = desiredUa
        }
        settings.useWideViewPort = isDesktopMode
        settings.loadWithOverviewMode = isDesktopMode

        try {
            val cm = CookieManager.getInstance()
            cm.setAcceptCookie(true)
            cm.setAcceptThirdPartyCookies(webView, !prefs.blockThirdPartyCookies && !isIncognito)
        } catch (_: Throwable) {
        }
    }

    fun getWebView(tabId: String): WebView? = views[tabId]

    fun destroyTab(tabId: String, isIncognito: Boolean) {
        lastKnownUrls.remove(tabId)
        defaultUserAgents.remove(tabId)
        val wv = views.remove(tabId) ?: return
        try {
            (wv.parent as? ViewGroup)?.removeView(wv)
            if (isIncognito) {
                wv.clearHistory()
                wv.clearCache(true)
                wv.clearFormData()
                wv.clearSslPreferences()
            }
            wv.stopLoading()
            wv.destroy()
        } catch (_: Exception) {
        }
    }

    fun clearIncognitoSessionData() {
        try {
            CookieManager.getInstance().removeSessionCookies(null)
            CookieManager.getInstance().flush()
        } catch (_: Exception) {
        }
        try {
            WebStorage.getInstance().deleteAllData()
        } catch (_: Exception) {
        }
        views.values.forEach { wv ->
            try {
                wv.clearCache(true)
                wv.clearFormData()
            } catch (_: Exception) {
            }
        }
    }

    fun clearWebData(clearCache: Boolean, clearCookies: Boolean, clearStorage: Boolean) {
        if (clearCache) {
            views.values.forEach { wv ->
                try { wv.clearCache(true) } catch (_: Exception) {}
            }
        }
        if (clearCookies) {
            try {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
            } catch (_: Exception) {}
        }
        if (clearStorage) {
            try {
                WebStorage.getInstance().deleteAllData()
            } catch (_: Exception) {}
            views.values.forEach { wv ->
                try {
                    wv.clearHistory()
                    wv.clearFormData()
                    wv.clearSslPreferences()
                } catch (_: Exception) {}
            }
        }
    }

    private fun encodeFaviconBase64(bitmap: Bitmap): String? {
        return try {
            val scaled = if (bitmap.width > 48 || bitmap.height > 48) {
                Bitmap.createScaledBitmap(bitmap, 48, 48, true)
            } else bitmap
            val out = java.io.ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 90, out)
            android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun destroyAll() {
        val keys = views.keys.toList()
        keys.forEach { destroyTab(it, isIncognito = false) }
    }
}
