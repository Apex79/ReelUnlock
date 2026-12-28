package com.reelunlock.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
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
                        Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(24.dp),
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
                        TextButton(onClick = {
                            startActivity(Intent(this@MainActivity, ReelActivity::class.java)
                                .setAction(ReelActivity.TEST_SHEET))
                        }) { Text("Test popup and WebView") }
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

        val diagnostics = intent.action == TEST_SHEET
        setContent {
            ReelTheme {
                val sheet = rememberModalBottomSheetState()
                val scope = rememberCoroutineScope()
                var browserError by remember { mutableStateOf(false) }
                var testWeb by rememberSaveable { mutableStateOf(false) }
                var showBrowserOptions by rememberSaveable { mutableStateOf(false) }
                ModalBottomSheet(
                    onDismissRequest = { finish() },
                    sheetState = sheet
                ) {
                    Column(Modifier.fillMaxWidth().fillMaxHeight(.96f)) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val expanded = sheet.targetValue == SheetValue.Expanded
                            TextButton(onClick = {
                                scope.launch {
                                    if (expanded && sheet.hasPartiallyExpandedState) sheet.partialExpand()
                                    else sheet.expand()
                                }
                            }, enabled = sheet.hasPartiallyExpandedState) {
                                Text(if (expanded) "Collapse" else "Expand")
                            }
                            TextButton(onClick = { finish() }) { Text("Close") }
                        }
                        when {
                            diagnostics -> {
                                Text("Popup test", Modifier.padding(horizontal = 16.dp))
                                TextButton(onClick = { testWeb = !testWeb }) {
                                    Text(if (testWeb) "Show Compose test" else "Show local WebView test")
                                }
                                if (testWeb) InstagramWebView(null, Modifier.fillMaxWidth().weight(1f))
                                else Text("Native Compose content. Try Expand, Collapse, drag and Close.",
                                    Modifier.padding(16.dp))
                            }
                            url == null -> Text("Share an HTTPS Instagram Reel or post link.", Modifier.padding(20.dp))
                            else -> {
                                Text("Separate Instagram web session", Modifier.padding(horizontal = 16.dp))
                                TextButton(onClick = { showBrowserOptions = true }) {
                                    Text("Blank page or sign-in trouble?")
                                }
                                InstagramWebView(url, Modifier.fillMaxWidth().weight(1f))
                            }
                        }
                    }
                }
                if (showBrowserOptions && url != null) {
                    AlertDialog(
                        onDismissRequest = { showBrowserOptions = false },
                        title = { Text("Open Instagram in a browser") },
                        text = {
                            Text(if (browserError) "Android could not find a browser. Install or enable one and try again."
                                else "Update Android System WebView or Chrome and retry the popup. You can also leave the popup and use a browser. The browser uses its own cookies and may already be signed in. Choose a dedicated browser or profile for your secondary account.")
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                    selector = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER)
                                }
                                try {
                                    startActivity(Intent.createChooser(browserIntent, "Choose a browser"))
                                    showBrowserOptions = false
                                } catch (_: ActivityNotFoundException) {
                                    browserError = true
                                }
                            }) { Text("Choose browser") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showBrowserOptions = false }) { Text("Stay in popup") }
                        }
                    )
                }
            }
        }
    }

    companion object {
        internal const val TEST_SHEET = "com.reelunlock.app.TEST_SHEET"
        internal const val OPEN_SESSION = "com.reelunlock.app.OPEN_SESSION"
    }
}

@Composable
private fun ReelTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFFC8B9FF))
    else lightColorScheme(primary = Color(0xFF5037AD))
    MaterialTheme(colorScheme = colors, content = content)
}
