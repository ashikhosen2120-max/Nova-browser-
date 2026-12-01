package com.example.adblock

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BlockedRequestEvent(
    val id: Int,
    val requestHost: String,
    val pageHost: String,
    val matchedRule: String,
    val category: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class CompiledRule(
    val rawPattern: String,
    val domain: String?,
    val substring: String?,
    val category: String
)

class AdBlockerEngine {
    private val eventIdGen = AtomicInteger(0)
    private val whitelistedDomains = CopyOnWriteArraySet<String>()
    @Volatile
    private var compiledRules: List<CompiledRule> = emptyList()

    @Volatile
    var adBlockEnabled: Boolean = true

    @Volatile
    var trackingProtectionEnabled: Boolean = true

    @Volatile
    var stripTrackingParamsEnabled: Boolean = true

    private val _sessionBlockedCount = MutableStateFlow(0)
    val sessionBlockedCount: StateFlow<Int> = _sessionBlockedCount.asStateFlow()

    private val _recentBlocked = MutableStateFlow<List<BlockedRequestEvent>>(emptyList())
    val recentBlocked: StateFlow<List<BlockedRequestEvent>> = _recentBlocked.asStateFlow()

    fun updateRules(patterns: List<Pair<String, String>>) {
        compiledRules = patterns.mapNotNull { (raw, category) ->
            compilePattern(raw, category)
        }
    }

    fun updateWhitelist(domains: List<String>) {
        whitelistedDomains.clear()
        domains.forEach { d ->
            val norm = d.trim().lowercase().removePrefix("www.")
            if (norm.isNotEmpty()) whitelistedDomains.add(norm)
        }
    }

    fun isPageWhitelisted(pageUrl: String?): Boolean {
        val host = extractHost(pageUrl) ?: return false
        return whitelistedDomains.any { w -> host == w || host.endsWith(".$w") }
    }

    fun shouldBlock(requestUrl: String, pageUrl: String?, isMainFrame: Boolean): CompiledRule? {
        if (!adBlockEnabled || isMainFrame) return null
        val reqHost = extractHost(requestUrl) ?: return null
        val pageHost = extractHost(pageUrl)

        if (pageHost != null && whitelistedDomains.any { w -> pageHost == w || pageHost.endsWith(".$w") }) {
            return null
        }

        val lowerUrl = requestUrl.lowercase()
        for (rule in compiledRules) {
            if (!trackingProtectionEnabled && rule.category.equals("Trackers", ignoreCase = true)) {
                continue
            }
            if (rule.domain != null) {
                if (reqHost == rule.domain || reqHost.endsWith(".${rule.domain}")) {
                    return rule
                }
            } else if (rule.substring != null) {
                if (lowerUrl.contains(rule.substring)) {
                    return rule
                }
            }
        }
        return null
    }

    fun recordBlocked(requestUrl: String, pageUrl: String?, rule: CompiledRule) {
        val reqHost = extractHost(requestUrl) ?: requestUrl.take(64)
        val pageHost = extractHost(pageUrl) ?: "unknown"
        _sessionBlockedCount.update { it + 1 }
        val event = BlockedRequestEvent(
            id = eventIdGen.incrementAndGet(),
            requestHost = reqHost,
            pageHost = pageHost,
            matchedRule = rule.rawPattern,
            category = rule.category
        )
        _recentBlocked.update { list -> (listOf(event) + list).take(120) }
    }

    fun createEmptyBlockedResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            200,
            "Blocked by Nova Shield",
            mapOf("X-Nova-Blocked" to "1"),
            ByteArrayInputStream(ByteArray(0))
        )
    }

    fun stripTrackingParameters(url: String): String {
        if (!stripTrackingParamsEnabled) return url
        return try {
            val uri = Uri.parse(url)
            val scheme = uri.scheme?.lowercase() ?: return url
            if (scheme != "http" && scheme != "https") return url
            val queryNames = uri.queryParameterNames
            if (queryNames.isEmpty()) return url

            val hasTracking = queryNames.any { name ->
                val lower = name.lowercase()
                TRACKING_QUERY_PARAMS.contains(lower) || lower.startsWith("utm_")
            }
            if (!hasTracking) return url

            val builder = uri.buildUpon().clearQuery()
            for (name in queryNames) {
                val lower = name.lowercase()
                if (!TRACKING_QUERY_PARAMS.contains(lower) && !lower.startsWith("utm_")) {
                    for (value in uri.getQueryParameters(name)) {
                        builder.appendQueryParameter(name, value)
                    }
                }
            }
            builder.build().toString()
        } catch (_: Exception) {
            url
        }
    }

    fun clearSessionLog() {
        _recentBlocked.value = emptyList()
        _sessionBlockedCount.value = 0
    }

    companion object {
        private val TRACKING_QUERY_PARAMS = setOf(
            "fbclid", "gclid", "dclid", "gbraid", "wbraid",
            "msclkid", "mc_cid", "mc_eid", "igshid", "igsh",
            "yclid", "_hsenc", "_hsmi", "vero_id", "mkt_tok",
            "ref_src", "s_kwcid", "si"
        )

        fun extractHost(url: String?): String? {
            if (url.isNullOrBlank()) return null
            return try {
                Uri.parse(url).host?.lowercase()?.removePrefix("www.")
            } catch (_: Exception) {
                null
            }
        }

        fun compilePattern(raw: String, category: String): CompiledRule? {
            val trimmed = raw.trim().lowercase()
            if (trimmed.isEmpty() || trimmed.startsWith("!") || trimmed.startsWith("#")) return null

            // Adblock domain syntax: ||example.com^ or ||example.com
            if (trimmed.startsWith("||")) {
                val cleanDomain = trimmed
                    .removePrefix("||")
                    .substringBefore("^")
                    .substringBefore("/")
                    .removePrefix("www.")
                if (cleanDomain.isNotEmpty() && !cleanDomain.contains("*")) {
                    return CompiledRule(raw, domain = cleanDomain, substring = null, category = category)
                }
            }

            // Plain hostname rule (e.g., doubleclick.net)
            if (!trimmed.contains("/") && !trimmed.contains("*") && trimmed.contains(".")) {
                return CompiledRule(
                    rawPattern = raw,
                    domain = trimmed.removePrefix("www."),
                    substring = null,
                    category = category
                )
            }

            // Substring fallback (strip simple adblock anchors)
            val sub = trimmed.replace("^", "").replace("*", "")
            return if (sub.length >= 4) {
                CompiledRule(rawPattern = raw, domain = null, substring = sub, category = category)
            } else null
        }

        val DEFAULT_BUILTIN_RULES: List<Pair<String, String>> = listOf(
            "||doubleclick.net^" to "Ads",
            "||googlesyndication.com^" to "Ads",
            "||googleadservices.com^" to "Ads",
            "||adservice.google.com^" to "Ads",
            "||pagead2.googlesyndication.com^" to "Ads",
            "||adnxs.com^" to "Ads",
            "||criteo.com^" to "Ads",
            "||pubmatic.com^" to "Ads",
            "||rubiconproject.com^" to "Ads",
            "||openx.net^" to "Ads",
            "||taboola.com^" to "Ads",
            "||outbrain.com^" to "Ads",
            "||ads.yahoo.com^" to "Ads",
            "||advertising.com^" to "Ads",
            "||amazon-adsystem.com^" to "Ads",
            "||media.net^" to "Ads",
            "||casalemedia.com^" to "Ads",
            "||bidswitch.net^" to "Ads",
            "||google-analytics.com^" to "Trackers",
            "||googletagmanager.com^" to "Trackers",
            "||analytics.tiktok.com^" to "Trackers",
            "||connect.facebook.net^" to "Trackers",
            "||pixel.facebook.com^" to "Trackers",
            "||scorecardresearch.com^" to "Trackers",
            "||quantserve.com^" to "Trackers",
            "||mixpanel.com^" to "Trackers",
            "||hotjar.com^" to "Trackers",
            "||segment.io^" to "Trackers",
            "||segment.com^" to "Trackers",
            "||amplitude.com^" to "Trackers",
            "||branch.io^" to "Trackers",
            "||appsflyer.com^" to "Trackers",
            "||adjust.com^" to "Trackers",
            "||newrelic.com^" to "Trackers",
            "||clarity.ms^" to "Trackers",
            "||ads-twitter.com^" to "Ads",
            "||bat.bing.com^" to "Trackers"
        )
    }
}
