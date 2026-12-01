package com.example.data

import com.example.adblock.AdBlockerEngine
import com.example.data.db.BookmarkEntity
import com.example.data.db.FilterRuleEntity
import com.example.data.db.HistoryEntity
import com.example.data.db.NovaDatabase
import com.example.data.db.ProfileEntity
import com.example.data.db.ProxyProfileEntity
import com.example.data.db.VpnServerEntity
import com.example.data.db.WhitelistEntity
import com.example.data.prefs.NovaPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class NovaRepository(
    private val db: NovaDatabase,
    val preferences: NovaPreferences
) {
    val profiles: Flow<List<ProfileEntity>> = db.profileDao().observeAll()
    val downloads = db.downloadDao().observeAll()
    val proxyProfiles: Flow<List<ProxyProfileEntity>> = db.proxyProfileDao().observeAll()
    val activeProxy: Flow<ProxyProfileEntity?> = db.proxyProfileDao().observeActive()
    val vpnServers: Flow<List<VpnServerEntity>> = db.vpnServerDao().observeAll()
    val filterRules: Flow<List<FilterRuleEntity>> = db.filterRuleDao().observeAll()
    val whitelist: Flow<List<WhitelistEntity>> = db.whitelistDao().observeAll()

    fun bookmarksForProfile(profileId: Long): Flow<List<BookmarkEntity>> =
        db.bookmarkDao().observeForProfile(profileId)

    fun isBookmarked(profileId: Long, url: String): Flow<Boolean> =
        db.bookmarkDao().observeIsBookmarked(profileId, url)

    fun historyForProfile(profileId: Long): Flow<List<HistoryEntity>> =
        db.historyDao().observeForProfile(profileId)

    suspend fun ensureInitialized() {
        val existingProfiles = db.profileDao().getAll()
        if (existingProfiles.isEmpty()) {
            val defaultId = db.profileDao().insert(
                ProfileEntity(name = "Personal", colorHex = 0xFF3B82F6)
            )
            preferences.setActiveProfileId(defaultId)
        } else {
            val currentActive = preferences.state.first().activeProfileId
            if (existingProfiles.none { it.id == currentActive }) {
                preferences.setActiveProfileId(existingProfiles.first().id)
            }
        }

        val builtInRules = AdBlockerEngine.DEFAULT_BUILTIN_RULES.map { (pattern, category) ->
            FilterRuleEntity(
                pattern = pattern,
                category = category,
                isEnabled = true,
                isBuiltIn = true
            )
        }
        db.filterRuleDao().insertAll(builtInRules)
    }

    suspend fun createProfile(name: String, colorHex: Long): Long {
        val id = db.profileDao().insert(ProfileEntity(name = name.trim(), colorHex = colorHex))
        preferences.setActiveProfileId(id)
        return id
    }

    suspend fun switchProfile(profileId: Long) {
        preferences.setActiveProfileId(profileId)
    }

    suspend fun clearProfileData(profileId: Long) {
        db.historyDao().clearForProfile(profileId)
        db.bookmarkDao().clearForProfile(profileId)
    }

    suspend fun deleteProfile(profileId: Long) {
        val all = db.profileDao().getAll()
        if (all.size <= 1) return
        db.profileDao().deleteById(profileId)
        val remaining = db.profileDao().getAll()
        if (remaining.isNotEmpty()) {
            preferences.setActiveProfileId(remaining.first().id)
        }
    }

    suspend fun addBookmark(
        profileId: Long,
        title: String,
        url: String,
        faviconBase64: String? = null
    ) {
        db.bookmarkDao().insert(
            BookmarkEntity(
                profileId = profileId,
                title = title.ifBlank { url },
                url = url,
                faviconBase64 = faviconBase64
            )
        )
    }

    suspend fun removeBookmark(profileId: Long, url: String) {
        db.bookmarkDao().deleteByUrl(profileId, url)
    }

    suspend fun deleteBookmarkById(id: Long) {
        db.bookmarkDao().deleteById(id)
    }

    suspend fun recordHistory(profileId: Long, title: String, url: String) {
        if (url.isBlank() || url == "about:blank") return
        db.historyDao().insert(
            HistoryEntity(
                profileId = profileId,
                title = title.ifBlank { url },
                url = url
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) {
        db.historyDao().deleteById(id)
    }

    suspend fun clearHistory(profileId: Long) {
        db.historyDao().clearForProfile(profileId)
    }

    suspend fun saveProxyProfile(profile: ProxyProfileEntity): Long {
        val id = if (profile.id == 0L) {
            db.proxyProfileDao().insert(profile)
        } else {
            db.proxyProfileDao().update(profile)
            profile.id
        }
        return id
    }

    suspend fun setActiveProxyProfile(id: Long) {
        db.proxyProfileDao().clearActive()
        db.proxyProfileDao().setActive(id)
    }

    suspend fun updateProxyTestResult(id: Long, latencyMs: Long?, message: String) {
        db.proxyProfileDao().updateTestResult(id, latencyMs, message, System.currentTimeMillis())
    }

    suspend fun deleteProxyProfile(id: Long) {
        db.proxyProfileDao().deleteById(id)
    }

    suspend fun getActiveProxyProfile(): ProxyProfileEntity? = db.proxyProfileDao().getActive()

    suspend fun getVpnServerById(id: Long): VpnServerEntity? = db.vpnServerDao().getById(id)

    suspend fun saveVpnServer(server: VpnServerEntity): Long {
        return if (server.id == 0L) {
            db.vpnServerDao().insert(server)
        } else {
            db.vpnServerDao().update(server)
            server.id
        }
    }

    suspend fun deleteVpnServer(id: Long) = db.vpnServerDao().deleteById(id)

    suspend fun addFilterRule(pattern: String, category: String = "Custom"): Long =
        db.filterRuleDao().insert(
            FilterRuleEntity(
                pattern = pattern.trim(),
                category = category,
                isEnabled = true,
                isBuiltIn = false
            )
        )

    suspend fun toggleFilterRule(id: Long, enabled: Boolean) =
        db.filterRuleDao().setEnabled(id, enabled)

    suspend fun deleteCustomFilterRule(id: Long) =
        db.filterRuleDao().deleteCustomRule(id)

    suspend fun addWhitelistDomain(domain: String) {
        val clean = domain.trim().lowercase().removePrefix("www.")
        if (clean.isNotEmpty()) {
            db.whitelistDao().insert(WhitelistEntity(domain = clean))
        }
    }

    suspend fun removeWhitelistDomain(domain: String) {
        db.whitelistDao().deleteByDomain(domain)
    }

    suspend fun removeWhitelistById(id: Long) {
        db.whitelistDao().deleteById(id)
    }
}
