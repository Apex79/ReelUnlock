package com.reelunlock.app

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier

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


class DiagnosticActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { InstagramWebView(null, Modifier.fillMaxSize()) }
    }
}
