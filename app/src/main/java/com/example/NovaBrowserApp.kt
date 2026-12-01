package com.example

import android.app.Application
import com.example.adblock.AdBlockerEngine
import com.example.browser.WebViewPool
import com.example.data.NovaRepository
import com.example.data.db.NovaDatabase
import com.example.data.prefs.NovaPreferences
import com.example.downloads.NovaDownloadManager
import com.example.proxy.LocalSocks5ProxyBridge

class NovaBrowserApp : Application() {
    lateinit var database: NovaDatabase
        private set
    lateinit var preferences: NovaPreferences
        private set
    lateinit var repository: NovaRepository
        private set
    lateinit var adBlocker: AdBlockerEngine
        private set
    lateinit var proxyBridge: LocalSocks5ProxyBridge
        private set
    lateinit var downloadManager: NovaDownloadManager
        private set
    lateinit var webViewPool: WebViewPool
        private set

    override fun onCreate() {
        super.onCreate()
        database = NovaDatabase.getInstance(this)
        preferences = NovaPreferences(this)
        repository = NovaRepository(database, preferences)
        adBlocker = AdBlockerEngine()
        proxyBridge = LocalSocks5ProxyBridge()
        downloadManager = NovaDownloadManager(this, database.downloadDao())
        webViewPool = WebViewPool(this, adBlocker)
    }
}
