package com.reelunlock.app

import android.content.Intent
import androidx.room.Room
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

class BetaTest {
    @Test fun keywords() {
        assertEquals(listOf("PDF","Full Stack","SOURCE CODE","DSA","GUIDE","NOTES","START"),
            Helpers.keywords("""Comment PDF, type “Full Stack”! comment 'SOURCE CODE'. Drop👇DSA. Comment the word GUIDE. Write NOTES. Comment START below."""))
        assertTrue(Helpers.keywords("Comment below or write your name").isEmpty())
    }
    @Test fun messages() {
        assertEquals("https://example.org/a", Helpers.messageLink("Get it https://example.org/a."))
        assertNull(Helpers.messageLink("http://example.org"))
        assertFalse(Helpers.https("https://me@example.org"))
    }
    @Test fun compatibility() {
        assertTrue(BrowserInfo("com.android.chrome",120).partial)
        assertFalse(BrowserInfo(null,null).partial)
        assertFalse(BrowserInfo("other",120).partial)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class LibraryTest {
    @Test fun androidShareInput() {
        val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Comment! ‘Data Science’ https://instagram.com/reel/comment/?type=foo")
        val text = intent.sharedInstagramText()
        assertEquals(listOf("Data Science"), Helpers.keywords(text))
        assertEquals("https://www.instagram.com/reel/comment/", InstagramUrl.fromText(text))
        assertEquals("", intent.setType("image/png").sharedInstagramText())
        intent.action = Intent.ACTION_VIEW
        assertEquals("", intent.setType("text/plain").sharedInstagramText())
    }

    @Test fun notificationReview() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), Library::class.java).build()
        try {
            val dao = db.requests()
            val repo = Repository(db)
            val a = repo.capture("https://instagram.com/p/abc/")!!.copy(creator = "coach", stage = Stage.WAITING_FOR_DM)
            val b = a.copy(id = 0, reel = "https://www.instagram.com/p/xyz/")
            dao.update(a)
            dao.add(b)
            dao.suggestForSender("Coach", "Ambiguous")
            assertEquals("", dao.find(a.reel).preview)
            dao.delete(dao.find(b.reel))
            dao.suggestForSender("Coach", "First")
            dao.suggestForSender("Coach", "Second")
            dao.dismiss(a.id, "First")
            assertTrue(dao.find(a.reel).needsAttention())
            repo.saveEdits(a.atStage(Stage.DM_RECEIVED))
            assertEquals("Second", dao.find(a.reel).preview)
            assertFalse(dao.find(a.reel).needsAttention())
            repo.saveEdits(a.copy(creator = "other"))
            assertEquals("", dao.find(a.reel).preview)
        } finally { db.close() }
    }

    @Test fun shareEditFindAndDelete() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), Library::class.java).build()
        try {
            val repo = Repository(db)
            val first = repo.capture("https://instagram.com/reel/abc?igsh=x")!!
            val second = repo.capture("Comment PDF https://www.instagram.com/reel/abc/")!!
            assertEquals(first.id, second.id)
            assertEquals("PDF", second.keyword)
            val dao = db.requests()
            val edited = second.copy(title = "Roadmap", creator = "coach").atStage(Stage.WAITING_FOR_DM)
            dao.update(edited)
            assertEquals(first.id, dao.pending("COACH").single().id)
            assertTrue(Helpers.matches(edited,"road",Stage.WAITING_FOR_DM))
            assertFalse(Helpers.matches(edited,"road",Stage.ARCHIVED))
            dao.suggest(first.id, "Check your inbox")
            assertEquals(Stage.WAITING_FOR_DM, dao.find(first.reel).stage)
            assertEquals(42L, edited.atStage(Stage.RESOURCE_SAVED,42).completed)
            dao.clearMessages()
            assertEquals("",dao.find(first.reel).preview)
            val item = """{"reel":"https://www.instagram.com/reel/backup/","title":"Saved","status":"RESOURCE_SAVED","created":1,"updated":2}"""
            assertEquals(1, db.restore("[$item]".byteInputStream()))
            assertEquals(0, db.restore("[$item]".byteInputStream()))
            val invalid = item.replace("https://www.instagram.com/reel/backup/", "file:///unknown")
            assertTrue(runCatching { db.restore("[$invalid]".byteInputStream()) }.isFailure)
            dao.delete(dao.find("https://www.instagram.com/reel/backup/"))
            dao.delete(edited)
            assertTrue(dao.observe().first().isEmpty())
        } finally { db.close() }
    }
}
