package com.reelunlock.app

import android.os.Bundle
import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import androidx.datastore.preferences.core.booleanPreferencesKey
import android.app.AlertDialog

class MainActivity : ComponentActivity() {
    private val model by viewModels<LibraryModel>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { BetaApp(model, intent.getLongExtra("request", 0)) }
    }
}

internal fun Intent.sharedInstagramText(): String =
    if (action == Intent.ACTION_SEND && type == "text/plain")
        getCharSequenceExtra(Intent.EXTRA_TEXT)?.take(16000)?.toString().orEmpty() else ""

class ReelActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val shared = intent.sharedInstagramText()
        lifecycleScope.launch {
            val row = Repository(Library.get(this@ReelActivity)).capture(shared)
            settings.edit {
                it[shareKey] = if (row == null) "Rejected" else "Request saved or reused"
                it[validationKey] = if (row == null) "Invalid shared link" else "Valid shared link"
            }
            if (row == null) {
                Toast.makeText(this@ReelActivity, "Share an HTTPS Instagram Reel or post.", Toast.LENGTH_LONG).show()
                finish()
            } else {
                val explained = booleanPreferencesKey("explainedBrowserSession")
                val prefs = settings.data.first()
                if (prefs[setupKey] == true || prefs[explained] == true) {
                    openTab(row.reel, row.id) { finish() }
                } else {
                    AlertDialog.Builder(this@ReelActivity).setTitle("Check your Instagram account")
                        .setMessage("This tab uses your browser’s cookies. Check the profile in Instagram before commenting. Your Reel is already saved.")
                        .setPositiveButton("Open Reel") { _, _ -> lifecycleScope.launch {
                            settings.edit { it[explained] = true }
                            openTab(row.reel, row.id) { finish() }
                        } }
                        .setNegativeButton("Save only") { _, _ -> finish() }
                        .setOnCancelListener { finish() }.show()
                }
            }
        }
    }
}

class DiagnosticActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { InstagramWebView(null, Modifier.fillMaxSize()) }
    }
}
