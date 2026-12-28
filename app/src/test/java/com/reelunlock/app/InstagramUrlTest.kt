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
}
