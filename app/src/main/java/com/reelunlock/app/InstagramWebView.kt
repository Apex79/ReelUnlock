package com.reelunlock.app

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun InstagramWebView(url: String, modifier: Modifier) {
    var loading by remember { mutableStateOf(true) }
    var failure by remember { mutableStateOf<String?>(null) }
    var browser by remember { mutableStateOf<WebView?>(null) }
    Column(modifier) {
        if (loading && failure == null) LinearProgressIndicator(Modifier.fillMaxWidth())
        failure?.let {
            Text(it, Modifier.padding(horizontal = 20.dp))
            TextButton(onClick = {
                failure = null
                loading = true
                browser?.loadUrl(url)
            }) { Text("Retry") }
        }
        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val blocked = !InstagramUrl.allowsNavigation(request.url.toString())
                            if (blocked && request.isForMainFrame) {
                                failure = "Instagram requested navigation outside the supported web session."
                            }
                            return blocked
                        }

                        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                            loading = true
                            if (!InstagramUrl.allowsNavigation(url)) {
                                view.stopLoading()
                                failure = "This page is outside the supported Instagram website."
                            }
                        }

                        override fun onPageFinished(view: WebView, url: String) {
                            loading = false
                            CookieManager.getInstance().flush()
                        }

                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame) failure = "Instagram could not load. Check your connection and retry."
                        }

                        override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
                            if (request.isForMainFrame) failure = "Instagram returned HTTP ${errorResponse.statusCode}."
                        }
                    }
                    browser = this
                    loadUrl(url)
                }
            },
            onRelease = {
                it.stopLoading()
                CookieManager.getInstance().flush()
                it.destroy()
                browser = null
            }
        )
    }
}
