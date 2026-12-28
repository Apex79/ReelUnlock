package com.reelunlock.app

import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp")
class ShareFlowTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun shareStartsInNativeHelperAndSurvivesRecreation() {
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, ReelActivity::class.java).setAction(Intent.ACTION_SEND)
            .setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Comment PDF https://instagram.com/reel/flow123/")
        ActivityScenario.launch<ReelActivity>(intent).use { scenario ->
            fun awaitSheet() {
                compose.waitUntil(15000) {
                    compose.onAllNodesWithText("Prepare your comment").fetchSemanticsNodes().isNotEmpty()
                }
            }
            awaitSheet()
            compose.onNodeWithText("Copy keyword & open Reel").assertIsDisplayed()
            compose.onNodeWithText("PDF").performTextReplacement("NOTES")
            scenario.recreate()
            awaitSheet()
            compose.onNodeWithText("NOTES").assertExists()
            scenario.onActivity { activity ->
                val url = "https://www.instagram.com/reel/flow123/"
                val tab = activity.browserIntent(url, 123, BrowserInfo("com.android.chrome", 161))
                assertEquals("com.android.chrome", tab.`package`)
                assertEquals(url, tab.dataString)
                assertEquals((activity.windowHeight() * .78).toInt(),
                    tab.getIntExtra("androidx.browser.customtabs.extra.INITIAL_ACTIVITY_HEIGHT_PX", -1))
                assertTrue(tab.hasExtra("android.support.customtabs.extra.ACTION_BUTTON_BUNDLE"))
                val fallback = activity.browserIntent(url, 123, BrowserInfo(null, null))
                assertTrue(fallback.selector!!.hasCategory(Intent.CATEGORY_APP_BROWSER))
            }
        }
    }

    @Test fun browserReturnRequiresConfirmationAndKeepsEditorChanges() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), Library::class.java).build()
        try {
            val repo = Repository(db)
            val row = repo.capture("https://instagram.com/reel/abc/")!!
            val prepared = repo.quickSave(row.id, "PDF")!!
            assertEquals(Stage.NEW, prepared.stage)
            repo.saveEdits(prepared.copy(keyword = "GUIDE", notes = "from toolbar"))
            val waiting = repo.quickSave(row.id, waiting = true, handle = "teacher")!!
            assertEquals(Stage.WAITING_FOR_DM, waiting.stage)
            assertEquals("GUIDE", waiting.keyword)
            assertEquals("from toolbar", waiting.notes)
            assertEquals(waiting, db.requests().pending("teacher").single())
            assertEquals(waiting, repo.capture(row.reel))
            db.requests().delete(waiting)
            assertNull(repo.quickSave(row.id, waiting = true))
        } finally { db.close() }
    }
}
