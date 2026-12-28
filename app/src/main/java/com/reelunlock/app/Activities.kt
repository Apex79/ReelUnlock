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

class MainActivity : ComponentActivity() {
    private val model by viewModels<LibraryModel>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { BetaApp(model, intent.getLongExtra("request", 0)) }
    }
}

class ReelActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val shared = if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain")
            intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.take(16000)?.toString().orEmpty() else ""
        lifecycleScope.launch {
            val row = Repository(Library.get(this@ReelActivity)).capture(shared)
            settings.edit { it[shareKey] = if (row == null) "Invalid link" else "Valid link saved or reused" }
            if (row == null) {
                Toast.makeText(this@ReelActivity, "Share an HTTPS Instagram Reel or post.", Toast.LENGTH_LONG).show()
                finish()
            } else openTab(row.reel, row.id) { finish() }
        }
    }
}

class DiagnosticActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { InstagramWebView(null, Modifier.fillMaxSize()) }
    }
}
