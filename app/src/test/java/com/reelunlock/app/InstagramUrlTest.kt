package com.reelunlock.app

import org.junit.Assert.*
import org.junit.Test

class InstagramUrlTest {
    @Test fun normalizesShareText() {
        assertEquals("https://www.instagram.com/reel/Ab_-1/",
            InstagramUrl.fromText("Watch https://instagram.com/reel/Ab_-1/?igsh=abc#share"))
        assertEquals("https://www.instagram.com/p/XYZ/",
            InstagramUrl.fromText("(https://m.instagram.com/p/XYZ)."))
        assertEquals("https://www.instagram.com/reel/XYZ/",
            InstagramUrl.fromText("https://instagram.com/reels/XYZ"))
    }

    @Test fun rejectsUnsupportedLinks() {
        listOf(null, "", "http://instagram.com/reel/a", "https://instagram.com.evil.test/reel/a",
            "https://evil.test@instagram.com/reel/a", "https://instagram.com:444/reel/a",
            "https://instagram.com/reel/a/extra", "https://instagram.com/reel/a%2Fb",
            "https://instagram.com/direct/inbox").forEach { assertNull(InstagramUrl.fromText(it)) }
    }

    @Test fun restrictsWebNavigation() {
        assertTrue(InstagramUrl.allowsNavigation(InstagramUrl.login))
        assertFalse(InstagramUrl.allowsNavigation("intent://instagram.com/"))
        assertFalse(InstagramUrl.allowsNavigation("https://lookalike.example/accounts/login/"))
    }

    @Test fun permitsSecureFramesWithoutAllowingTheirHostsAsTopLevelPages() {
        val frame = "https://frame.example/widget"
        assertTrue(InstagramUrl.allowsNavigation(frame, mainFrame = false))
        assertFalse(InstagramUrl.allowsNavigation(frame))
        assertFalse(InstagramUrl.allowsNavigation("http://frame.example/widget", mainFrame = false))
        assertFalse(InstagramUrl.allowsNavigation("instagram://media", mainFrame = false))
    }

    @Test fun redactsPrivateNavigationComponents() {
        assertEquals("https://www.instagram.com/accounts/login",
            InstagramUrl.diagnosticRoute("https://user:pass@www.instagram.com/accounts/login/?token=secret#fragment"))
        assertEquals("https://www.instagram.com/challenge/[redacted]",
            InstagramUrl.diagnosticRoute("https://www.instagram.com/challenge/session-id/"))
        assertEquals("https://www.instagram.com/[redacted]",
            InstagramUrl.diagnosticRoute("https://www.instagram.com/private_username/"))
        assertEquals("intent://instagram.com/reel/[redacted]",
            InstagramUrl.diagnosticRoute("intent://instagram.com/reel/id#Intent;S.browser_fallback_url=secret;end"))
    }
}
