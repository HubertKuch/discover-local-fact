package dev.funnynews.widget

import java.net.URI
import java.net.URISyntaxException

/** Cleans up an API address typed by the user. Returns null when the widget could not use it. */
fun parseApiUrl(text: String, httpAllowed: Boolean): String? {
    val uri = try {
        URI(text.trim().trimEnd('/'))
    } catch (_: URISyntaxException) {
        return null
    }
    val scheme = uri.scheme?.lowercase()
    val schemeAllowed = scheme == "https" || (scheme == "http" && httpAllowed)
    val onlyAddress = uri.host != null && uri.userInfo == null && uri.query == null && uri.fragment == null
    return if (schemeAllowed && onlyAddress && uri.port <= 65535) uri.toString() else null
}
