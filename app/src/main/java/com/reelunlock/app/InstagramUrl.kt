package com.reelunlock.app

import java.net.URI

internal object InstagramUrl {
    const val login = "https://www.instagram.com/accounts/login/"
    private val links = Regex("""https://[^\s<>"“”]+""", RegexOption.IGNORE_CASE)
    private val media = Regex("""/(reel|p|reels)/([A-Za-z0-9_-]{1,100})/?""")
    private val hosts = setOf("instagram.com", "www.instagram.com", "m.instagram.com")

    fun fromText(text: String?): String? = text?.let {
        links.findAll(it).firstNotNullOfOrNull { match ->
            val uri = parse(match.value.trimEnd('.', ',', ')', ']', '!', ';')) ?: return@firstNotNullOfOrNull null
            val path = media.matchEntire(uri.rawPath) ?: return@firstNotNullOfOrNull null
            val kind = if (path.groupValues[1] == "p") "p" else "reel"
            "https://www.instagram.com/$kind/${path.groupValues[2]}/"
        }
    }

    fun allowsNavigation(url: String, mainFrame: Boolean = true): Boolean {
        val uri = secureWebUri(url) ?: return false
        // Embedded HTTPS frames may use other hosts. Top-level content must stay on Instagram.
        return !mainFrame || uri.host.lowercase() in hosts
    }

    fun diagnosticRoute(url: String): String {
        val uri = runCatching { URI(url) }.getOrNull() ?: return "[unparseable route]"
        val scheme = uri.scheme?.lowercase()?.takeIf {
            it in setOf("https", "http", "intent", "instagram", "about", "data", "javascript", "blob", "file")
        } ?: "[other scheme]"
        val host = uri.host?.lowercase() ?: "[no host]"
        val segments = uri.rawPath.orEmpty().split('/').filter { it.isNotEmpty() }
        // Only route names are retained. Profile names, Reel IDs and auth challenge IDs are omitted.
        val route = when (segments.firstOrNull()) {
            null -> "/"
            "accounts" -> when (segments.getOrNull(1)) {
                "login" -> "/accounts/login"
                "onetap" -> "/accounts/onetap"
                else -> "/accounts/[redacted]"
            }
            "challenge", "checkpoint", "reel", "reels", "p", "oauth", "oauth2", "web" ->
                "/${segments.first()}/[redacted]"
            else -> "/[redacted]"
        }
        return "$scheme://$host$route"
    }

    private fun parse(url: String): URI? =
        secureWebUri(url)?.takeIf { it.host.lowercase() in hosts }

    private fun secureWebUri(url: String): URI? = runCatching { URI(url) }.getOrNull()?.takeIf {
        it.scheme.equals("https", ignoreCase = true) && it.host != null &&
            it.rawUserInfo == null && (it.port == -1 || it.port == 443)
    }
}
