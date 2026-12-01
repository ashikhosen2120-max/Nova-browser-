package com.example.browser

import com.example.data.prefs.SearchEngine
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BrowserUtils {
    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://.*")
    private val DOMAIN_LIKE_REGEX =
        Regex("^[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+(:\\d+)?([/?#].*)?$")
    private val IPV4_REGEX =
        Regex("^(\\d{1,3}\\.){3}\\d{1,3}(:\\d+)?([/?#].*)?$")
    private val LOCALHOST_REGEX =
        Regex("^localhost(:\\d+)?([/?#].*)?$", RegexOption.IGNORE_CASE)

    fun resolveInputToUrl(
        rawInput: String,
        searchEngine: SearchEngine,
        httpsFirst: Boolean = true
    ): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return "about:blank"

        // Block dangerous inline schemes entered directly in the omnibox
        val lower = trimmed.lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("data:")) {
            val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
            return searchEngine.searchUrlTemplate.replace("%s", encoded)
        }

        if (lower == "about:blank") return "about:blank"

        if (SCHEME_REGEX.matches(trimmed)) {
            val scheme = try {
                URI(trimmed).scheme?.lowercase()
            } catch (_: Exception) {
                trimmed.substringBefore("://").lowercase()
            }
            return if (scheme == "http" || scheme == "https") {
                trimmed
            } else {
                val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
                searchEngine.searchUrlTemplate.replace("%s", encoded)
            }
        }

        val noSpaces = !trimmed.contains(' ')
        if (noSpaces && (DOMAIN_LIKE_REGEX.matches(trimmed) || IPV4_REGEX.matches(trimmed) || LOCALHOST_REGEX.matches(trimmed))) {
            val defaultScheme = if (httpsFirst && !IPV4_REGEX.matches(trimmed) && !LOCALHOST_REGEX.matches(trimmed)) {
                "https://"
            } else {
                "http://"
            }
            return "$defaultScheme$trimmed"
        }

        val encodedQuery = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        return searchEngine.searchUrlTemplate.replace("%s", encodedQuery)
    }

    fun isSecureHttps(url: String): Boolean = url.startsWith("https://", ignoreCase = true)

    fun extractDisplayHost(url: String): String {
        if (url.isBlank() || url == "about:blank") return "New Tab"
        return try {
            URI(url).host?.removePrefix("www.") ?: url
        } catch (_: Exception) {
            url
        }
    }

    fun formatVisitTimestamp(millis: Long): String {
        val formatter = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
        return formatter.format(Date(millis))
    }
}
