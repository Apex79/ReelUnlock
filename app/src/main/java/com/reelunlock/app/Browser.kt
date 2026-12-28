package com.reelunlock.app

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.*

data class BrowserInfo(val provider: String?, val major: Int?) {
    // Chrome supports third-party partial tabs from M107. Other providers may ignore the size.
    val partial get() = provider == "com.android.chrome" && (major ?: 0) >= 107
    val description get() = when {
        partial -> "Chrome $major • adjustable tab requested"
        provider != null -> "$provider • partial height unconfirmed"
        else -> "No Custom Tabs provider found"
    }
}

fun Activity.browserInfo(): BrowserInfo {
    val provider = CustomTabsClient.getPackageName(this, listOf("com.android.chrome"), true)
        ?: CustomTabsClient.getPackageName(this, null)
    val major = provider?.let {
        runCatching { packageManager.getPackageInfo(it, 0).versionName?.substringBefore('.')?.toIntOrNull() }.getOrNull()
    }
    return BrowserInfo(provider, major)
}

fun Activity.openTab(url: String, requestId: Long = 0, done: () -> Unit = {}) {
    if (!Helpers.https(url)) { done(); return }
    val browser = browserInfo()
    fun launch(partial: Boolean) {
        try {
            if (browser.provider != null) {
                val builder = CustomTabsIntent.Builder().setShowTitle(true)
                if (partial) builder.setInitialActivityHeightPx((resources.displayMetrics.heightPixels * .78).toInt(),
                    CustomTabsIntent.ACTIVITY_HEIGHT_ADJUSTABLE)
                if (requestId > 0) {
                    val helper = Intent(this, MainActivity::class.java).putExtra("request", requestId)
                    builder.addMenuItem("ReelUnlock keyword helper", PendingIntent.getActivity(this,
                        requestId.hashCode(), helper, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                }
                val tab = builder.build()
                tab.intent.setPackage(browser.provider)
                tab.launchUrl(this, Uri.parse(url))
            } else {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                intent.selector = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER)
                startActivity(intent)
            }
        } catch (_: android.content.ActivityNotFoundException) {
            Toast.makeText(this, "Install or enable a browser to open this link.", Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Android blocked this browser. Check your default browser.", Toast.LENGTH_LONG).show()
        } finally { done() }
    }
    if (browser.partial) launch(true)
    else AlertDialog.Builder(this).setTitle("Open full-screen?")
        .setMessage(browser.description + ". Your library remains available offline.")
        .setPositiveButton("Open browser") { _, _ -> launch(false) }
        .setNegativeButton("Stay here") { _, _ -> done() }.setOnCancelListener { done() }.show()
}
