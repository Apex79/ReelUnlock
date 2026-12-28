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

    fun allowsNavigation(url: String): Boolean = parse(url) != null

    private fun parse(url: String): URI? = runCatching { URI(url) }.getOrNull()?.takeIf {
        it.scheme.equals("https", ignoreCase = true) && it.host?.lowercase() in hosts &&
            it.rawUserInfo == null && it.port in listOf(-1, 443)
    }
}
