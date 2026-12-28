package com.reelunlock.app

import android.content.ComponentName
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.browser.customtabs.*
import androidx.compose.runtime.*
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class ReelActivity : ComponentActivity() {
    private val model by viewModels<LibraryModel>()
    private var id by mutableLongStateOf(0L)
    private var returned by mutableStateOf(false)
    private var session: CustomTabsSession? = null
    private var bound = false
    private var measurement by mutableStateOf("")
    private val browserResult = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // A return says nothing about the user's engagement on Instagram.
        returned = true
    }

    private val connection = object : CustomTabsServiceConnection() {
        override fun onServiceDisconnected(name: ComponentName) { session = null }
        override fun onCustomTabsServiceConnected(name: ComponentName, client: CustomTabsClient) {
            if (isDestroyed || isFinishing) return
            client.warmup(0)
            session = client.newSession(object : CustomTabsCallback() {
                override fun onActivityResized(height: Int, width: Int, extras: Bundle) {
                    if (isDestroyed || measurement.isEmpty()) return
                    report("Browser reported " + width + " × " + height + " px · window height " + windowHeight() + " px")
                }
            })
        }
    }

    private fun report(summary: String) {
        measurement = summary
        lifecycleScope.launch { settings.edit { it[tabKey] = summary } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        id = savedInstanceState?.getLong("row") ?: 0L
        returned = savedInstanceState?.getBoolean("returned") ?: false
        measurement = savedInstanceState?.getString("size").orEmpty()
        val text = intent.sharedInstagramText()
        val provider = browserInfo()
        if (provider.partial) bound = runCatching {
            CustomTabsClient.bindCustomTabsService(this, provider.provider!!, connection)
        }.getOrDefault(false)
        lifecycleScope.launch {
            val row = if (id == 0L) model.repo.capture(text) else model.dao.byId(id)
            settings.edit {
                it[shareKey] = if (row == null) "Rejected or missing" else "Request saved or reused"
                it[validationKey] = if (row == null) "Unavailable shared link" else "Valid shared link"
            }
            if (row == null) {
                Toast.makeText(this@ReelActivity, "Share an HTTPS Instagram Reel or post.", Toast.LENGTH_LONG).show()
                finish()
            } else id = row.id
        }
        setContent {
            val rows by model.rows.collectAsState()
            val row = rows.find { it.id == id }
            if (row != null) ShareSheet(row, Helpers.keywords(text), returned, measurement,
                save = { keyword, waiting, creator, open ->
                    val saved = model.repo.quickSave(id, keyword, waiting, creator)
                    if (saved == null) {
                        Toast.makeText(this, "Request no longer available", Toast.LENGTH_LONG).show()
                        finish()
                    } else if (open) {
                        if (saved.keyword.isNotEmpty()) copyText("Comment keyword", saved.keyword)
                        openTab(saved.reel, id, session) {
                            browserResult.launch(it)
                            report(if (browserInfo().partial) "78% requested · actual size unknown"
                                else "Full-screen fallback selected")
                        }
                    } else finish()
                },
                close = { finish() })
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("row", id)
        outState.putBoolean("returned", returned)
        outState.putString("size", measurement)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        if (bound) unbindService(connection)
        super.onDestroy()
    }
}
