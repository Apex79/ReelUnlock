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
        partial -> "Chrome $major • partial height eligible, size unverified"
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

internal fun Activity.windowHeight(): Int =
    if (android.os.Build.VERSION.SDK_INT >= 30) windowManager.currentWindowMetrics.bounds.height()
    else resources.displayMetrics.heightPixels

internal fun Activity.browserIntent(
    url: String, requestId: Long, browser: BrowserInfo, session: CustomTabsSession? = null
): Intent {
    require(Helpers.https(url))
    if (browser.provider == null) return Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        selector = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER)
    }
    val builder = CustomTabsIntent.Builder(session).setShowTitle(true)
    if (browser.partial) builder.setInitialActivityHeightPx((windowHeight() * .78).toInt().coerceAtLeast(1),
        CustomTabsIntent.ACTIVITY_HEIGHT_ADJUSTABLE)
    if (requestId > 0) {
        val helper = Intent(this, MainActivity::class.java).putExtra("request", requestId)
        val action = PendingIntent.getActivity(this, requestId.hashCode(), helper,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val size = (24 * resources.displayMetrics.density).toInt()
        val icon = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        getDrawable(android.R.drawable.ic_menu_edit)?.apply {
            setBounds(0, 0, size, size)
            draw(android.graphics.Canvas(icon))
        }
        builder.setActionButton(icon, "ReelUnlock keyword helper", action, true)
            .addMenuItem("ReelUnlock keyword helper", action)
    }
    return builder.build().intent.setPackage(browser.provider).setData(Uri.parse(url))
}

fun Activity.openTab(url: String, requestId: Long = 0, session: CustomTabsSession? = null,
                     launch: (Intent) -> Unit = { startActivity(it) }) {
    if (!Helpers.https(url)) return
    val browser = browserInfo()
    fun open() {
        try {
            launch(browserIntent(url, requestId, browser, session))
        } catch (_: android.content.ActivityNotFoundException) {
            Toast.makeText(this, "Install or enable a browser to open this link.", Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Android blocked this browser. Check your default browser.", Toast.LENGTH_LONG).show()
        }
    }
    if (browser.partial) open()
    else AlertDialog.Builder(this).setTitle("Open full-screen?")
        .setMessage(browser.description + ". Your library remains available offline.")
        .setPositiveButton("Open browser") { _, _ -> open() }
        .setNegativeButton("Stay here", null).show()
}
