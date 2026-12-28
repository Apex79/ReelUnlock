package com.reelunlock.app

import android.content.Intent
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReelTheme {
                var input by rememberSaveable { mutableStateOf("") }
                var error by rememberSaveable { mutableStateOf(false) }
                var clearing by remember { mutableStateOf(false) }
                var notice by rememberSaveable { mutableStateOf("") }
                Scaffold { padding ->
                    Column(
                        Modifier.padding(padding).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("ReelUnlock", style = MaterialTheme.typography.headlineLarge)
                        Text("Open shared Instagram Reels in a separate web session.")
                        Text("Sign in on Instagram’s website. You control all follows and comments. Android only needs internet access for this prototype.")
                        Button(enabled = !clearing, onClick = {
                            startActivity(Intent(this@MainActivity, ReelActivity::class.java)
                                .setAction(ReelActivity.OPEN_SESSION))
                        }) { Text("Open Instagram sign-in") }
                        OutlinedButton(enabled = !clearing, onClick = {
                            clearing = true
                            CookieManager.getInstance().removeAllCookies {
                                CookieManager.getInstance().flush()
                                WebStorage.getInstance().deleteAllData()
                                WebView(this@MainActivity).apply {
                                    clearCache(true)
                                    destroy()
                                }
                                notice = "Instagram web session cleared."
                                clearing = false
                            }
                        }) { Text("Disconnect web session") }
                        if (notice.isNotEmpty()) Text(notice)
                        HorizontalDivider()
                        OutlinedTextField(
                            value = input, onValueChange = { input = it; error = false },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Paste a Reel or post link") },
                            isError = error, supportingText = {
                                if (error) Text("Enter a valid HTTPS Instagram Reel or post link.")
                            }
                        )
                        Button(enabled = !clearing, onClick = {
                            val url = InstagramUrl.fromText(input)
                            error = url == null
                            if (url != null) startActivity(
                                Intent(this@MainActivity, ReelActivity::class.java)
                                    .setAction(Intent.ACTION_SEND).setType("text/plain")
                                    .putExtra(Intent.EXTRA_TEXT, url)
                            )
                        }) { Text("Open link") }
                        Text("You can also choose ReelUnlock from Instagram’s Android share menu.")
                    }
                }
            }
        }
    }
}

class ReelActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = when (intent.action) {
            OPEN_SESSION -> InstagramUrl.login
            Intent.ACTION_SEND -> if (intent.type == "text/plain") {
                InstagramUrl.fromText(intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString())
            } else null
            else -> null
        }

        setContent {
            ReelTheme {
                var expanded by rememberSaveable { mutableStateOf(false) }
                val height = LocalConfiguration.current.screenHeightDp.dp
                ModalBottomSheet(
                    onDismissRequest = { finish() },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ) {
                    Column(Modifier.fillMaxWidth().height(height * if (expanded) .92f else .74f)) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { expanded = !expanded }) {
                                Text(if (expanded) "Reduce" else "Expand")
                            }
                            TextButton(onClick = { finish() }) { Text("Close") }
                        }
                        Text("Separate Instagram web session", Modifier.padding(horizontal = 20.dp))
                        Text(
                            "Instagram displays the current sign-in state.",
                            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (url == null) {
                            Text("Share an HTTPS Instagram Reel or post link.", Modifier.padding(20.dp))
                        } else {
                            InstagramWebView(url, Modifier.fillMaxWidth().weight(1f))
                        }
                    }
                }
            }
        }
    }

    companion object {
        internal const val OPEN_SESSION = "com.reelunlock.app.OPEN_SESSION"
    }
}

@Composable
private fun ReelTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFFC8B9FF))
    else lightColorScheme(primary = Color(0xFF5037AD))
    MaterialTheme(colorScheme = colors, content = content)
}
