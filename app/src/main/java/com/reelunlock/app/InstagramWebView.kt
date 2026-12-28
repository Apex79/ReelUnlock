package com.reelunlock.app

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.net.http.SslError
import android.util.Log
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun InstagramWebView(url: String?, modifier: Modifier) {
    var attempt by remember { mutableIntStateOf(0) }
    key(attempt) {
        var loading by remember { mutableStateOf(true) }
        var failure by remember { mutableStateOf<String?>(null) }
        var rendererGone by remember { mutableStateOf(false) }
        var navigation by remember { mutableIntStateOf(0) }
        val provider = remember {
            WebView.getCurrentWebViewPackage()?.let { "${it.packageName} ${it.versionName}" }
                ?: "Provider unavailable"
        }
        fun fail(message: String) {
            if (failure != null) return
            loading = false
            failure = message
            Log.w("ReelUnlockWebView", message)
        }

        LaunchedEffect(loading, navigation) {
            if (loading) {
                delay(15_000)
                fail("The page did not display within 15 seconds.")
            }
        }

        Column(modifier) {
            if (loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Waiting for page content…", Modifier.padding(horizontal = 16.dp))
            }
            failure?.let { message ->
                Text(message, Modifier.padding(horizontal = 16.dp))
                Text(provider, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { attempt++ }, modifier = Modifier.padding(horizontal = 8.dp)) {
                Text("Retry page")
            }
            if (!rendererGone && failure == null) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    factory = { context ->
                        WebView(context).apply {
                            setBackgroundColor(Color.WHITE)
                            settings.javaScriptEnabled = url != null
                            settings.domStorageEnabled = url != null
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                    val blocked = !InstagramUrl.allowsNavigation(request.url.toString())
                                    if (blocked && request.isForMainFrame) {
                                        fail("Instagram requested navigation outside the supported web session.")
                                    }
                                    return blocked
                                }

                                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                                    navigation++
                                    loading = failure == null
                                    if (url != "about:blank" && !InstagramUrl.allowsNavigation(url)) {
                                        view.stopLoading()
                                        fail("The page is outside the supported Instagram website.")
                                    }
                                }

                                override fun onPageCommitVisible(view: WebView, url: String) {
                                    // A committed frame can still contain a blank or broken site.
                                    loading = false
                                }

                                override fun onPageFinished(view: WebView, url: String) {
                                    CookieManager.getInstance().flush()
                                }

                                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                                    if (request.isForMainFrame) fail("Page load failed (WebView code ${error.errorCode}).")
                                }

                                override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
                                    if (request.isForMainFrame) fail("The website returned HTTP ${errorResponse.statusCode}.")
                                }

                                override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                                    handler.cancel()
                                    if (error.url == view.url || loading) fail("WebView rejected a website certificate.")
                                }

                                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                                    rendererGone = true
                                    fail("The WebView renderer stopped. Retry or update your WebView provider.")
                                    return true
                                }
                            }
                            if (url == null) {
                                loadDataWithBaseURL(null, """
                                    <!doctype html><meta name="viewport" content="width=device-width, initial-scale=1">
                                    <body style="background:white;color:#222;font:18px sans-serif;padding:16px">
                                    <h2>Local WebView test</h2><p>If you can read this, WebView rendered a local page.</p>
                                    </body>
                                """.trimIndent(), "text/html", "UTF-8", null)
                            } else loadUrl(url)
                        }
                    },
                    onRelease = {
                        if (!rendererGone) it.stopLoading()
                        CookieManager.getInstance().flush()
                        it.destroy()
                    }
                )
            }
        }
    }
}
