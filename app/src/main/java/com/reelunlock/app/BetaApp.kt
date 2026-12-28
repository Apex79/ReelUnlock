package com.reelunlock.app

import android.app.Activity
import android.app.NotificationManager
import android.content.*
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.*
import androidx.navigation.compose.*
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

internal fun Context.copyText(label: String, text: String) {
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable internal fun Field(label: String, value: String, change: (String) -> Unit) {
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) })
}

@Composable internal fun Choice(label: String, options: List<String>, choose: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text(label) }
        DropdownMenu(open, { open = false }) {
            options.forEach { DropdownMenuItem(text = { Text(it.replace('_',' ')) }, onClick = { choose(it); open = false }) }
        }
    }
}

@Composable private fun RowCard(row: Request, select: () -> Unit) {
    ElevatedCard(onClick = select, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (row.needsAttention()) Text("Needs review", color = MaterialTheme.colorScheme.primary)
            if (row.keyword.isNotBlank()) Text("Keyword · " + row.keyword, maxLines = 1)
            Text(row.title.ifBlank { row.reel.substringAfter("instagram.com/").trimEnd('/') },
                style = MaterialTheme.typography.titleMedium)
            Text(listOf(row.creator.takeIf(String::isNotBlank)?.let { "@$it" },
                row.stage.name.replace('_',' '), if (row.favorite) "★" else null).filterNotNull().joinToString(" · "),
                style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable fun BetaApp(model: LibraryModel, initialRequest: Long) {
    val activity = requireNotNull(LocalActivity.current)
    val prefs by activity.settings.data.collectAsState(initial = null)
    val rows by model.rows.collectAsState()
    val scope = rememberCoroutineScope()
    val nav = rememberNavController()
    val dark = when (prefs?.get(themeKey)) { "Light" -> false; "Dark" -> true; else -> isSystemInDarkTheme() }
    val colors = if (dark) darkColorScheme(primary = Color(0xFFC9BAFF)) else lightColorScheme(primary = Color(0xFF573CAE))
    MaterialTheme(colorScheme = colors) {
        if (prefs == null) { LinearProgressIndicator(); return@MaterialTheme }
        // The tab helper has no Home destination beneath it.
        if (initialRequest > 0) {
            Scaffold(modifier = Modifier.imePadding()) { padding ->
                Box(Modifier.padding(padding)) {
                    val row = rows.find { it.id == initialRequest }
                    if (row != null) RequestEditor(row, model, rows) { activity.finish() }
                    else TextButton({ activity.finish() }) { Text("Return to browser") }
                }
            }
            return@MaterialTheme
        }
        val first = remember { if (prefs?.get(setupKey) == true) "Home" else "Setup" }
        val entry by nav.currentBackStackEntryAsState()
        val current = entry?.destination?.route
        Scaffold(modifier = Modifier.imePadding(), bottomBar = {
            if (current in listOf("Home","Library","Settings")) NavigationBar {
                listOf("Home" to "⌂","Library" to "▤","Settings" to "⚙").forEach { (name, icon) ->
                    NavigationBarItem(current == name, {
                        nav.navigate(name) { popUpTo("Home"); launchSingleTop = true }
                    }, icon = { Text(icon) }, label = { Text(name) })
                }
            }
        }) { pad ->
            NavHost(nav, startDestination = first, modifier = Modifier.padding(pad)) {
                composable("Setup") {
                    var step by rememberSaveable { mutableIntStateOf(0) }
                    Page(listOf("Welcome to ReelUnlock","Choose your Instagram account","Browser compatibility","Message suggestions")[step]) {
                        Text(listOf("Save a shared Reel, keep its comment keyword and collect the resource in your library.",
                            "Instagram in a browser tab shares your browser cookies. Open Instagram and check your profile before following or commenting. Your native Instagram app can keep its main account. ReelUnlock cannot create a separate browser profile.",
                            activity.browserInfo().description + ". Height and return behavior depend on the browser and device.",
                            "Optional notification access can suggest messages for pending requests. You can enable it later in Settings.")[step])
                        if (step == 1) Button({ activity.openTab(InstagramUrl.login) }) { Text("Open Instagram sign-in") }
                        Button({ if (step < 3) step++ else scope.launch {
                            activity.settings.edit { it[setupKey] = true }
                            nav.navigate("Home") { popUpTo("Setup") { inclusive = true }; launchSingleTop = true }
                        } }) { Text(if (step == 3) "Finish setup" else "Continue") }
                        if (step > 0) TextButton({step--}) { Text("Previous") }
                    }
                }
                composable("Home") {
                    var link by rememberSaveable { mutableStateOf("") }
                    var error by remember { mutableStateOf("") }
                    Page("ReelUnlock") {
                        val pending = rows.filter { it.stage !in listOf(Stage.RESOURCE_SAVED, Stage.ARCHIVED) }
                        Text("${rows.size} requests   ·   ${pending.size} pending   ·   ${rows.count { it.stage == Stage.RESOURCE_SAVED }} saved")
                        Text("${rows.count { it.needsAttention() }} need attention")
                        Text(activity.browserInfo().description, style = MaterialTheme.typography.labelMedium)
                        TextButton({ activity.openTab(InstagramUrl.login) }) { Text("Check account in browser · session private") }
                        Field("Paste a Reel or post link", link) { link = it; error = "" }
                        Button({ scope.launch {
                            val row = model.repo.capture(link)
                            activity.settings.edit { it[validationKey] = if (row == null) "Invalid pasted link" else "Valid pasted link" }
                            if (row == null) error = "Enter a valid Instagram Reel or post URL."
                            else { link = ""; nav.navigate("request/${row.id}") }
                        } }) { Text("Add request") }
                        if (error.isNotEmpty()) Text(error)
                        listOf("Needs attention" to rows.filter { it.needsAttention() }.take(3), "Recently added" to rows.take(3), "Pending" to pending.take(3),
                            "Recently collected" to rows.filter { it.stage == Stage.RESOURCE_SAVED }.sortedByDescending { it.completed }.take(3))
                            .forEach { (label, items) ->
                                Text(label, style = MaterialTheme.typography.titleMedium)
                                if (items.isEmpty()) Text("Nothing here yet", style = MaterialTheme.typography.bodySmall)
                                items.forEach { RowCard(it) { nav.navigate("request/${it.id}") } }
                            }
                    }
                }
                composable("Library") {
                    var query by rememberSaveable { mutableStateOf("") }
                    var status by rememberSaveable { mutableStateOf("All") }
                    var newest by rememberSaveable { mutableStateOf(true) }
                    var stars by rememberSaveable { mutableStateOf(false) }
                    val selected = Stage.entries.find { it.name == status }
                    val results = rows.filter { Helpers.matches(it, query, selected) && (!stars || it.favorite) }
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Text("Resource library", style = MaterialTheme.typography.headlineMedium)
                            Field("Search title or creator", query) { query = it }
                            Choice(status, listOf("All") + Stage.entries.map { it.name }) { status = it }
                            Row {
                                TextButton({newest = !newest}) { Text(if (newest) "Newest first" else "Oldest first") }
                                FilterChip(stars, {stars = !stars}, label = { Text("Favorites") })
                            }
                        }
                        if (results.isEmpty()) item { Text("No matching requests") }
                        items(if (newest) results else results.asReversed(), key = { it.id }) { row ->
                            RowCard(row) { nav.navigate("request/${row.id}") }
                        }
                    }
                }
                composable("request/{id}") { back ->
                    val id = back.arguments?.getString("id")?.toLongOrNull()
                    rows.find { it.id == id }?.let { row ->
                        RequestEditor(row, model, rows) { nav.popBackStack() }
                    } ?: Page("Request unavailable") { TextButton({nav.popBackStack()}) { Text("Back") } }
                }
                composable("Settings") { PreferencesPage(model, prefs ?: emptyPreferences(), rows,
                    {nav.navigate("Setup")}, {nav.navigate("Diagnostics")}) }
                composable("Diagnostics") {
                    Page("Diagnostics") {
                        val info = "ReelUnlock 0.3.0-beta · Android ${Build.VERSION.RELEASE}\n${activity.browserInfo().description}\nProvider: ${activity.browserInfo().provider ?: "none"}\nNotification access: ${activity.hasListener()}\nShare tab: ${prefs?.get(tabKey) ?: "No measurement"}\nLast share: ${prefs?.get(shareKey) ?: "No record"}\nLast URL validation: ${prefs?.get(validationKey) ?: "No record"}"
                        Text(info)
                        Button({activity.copyText("Diagnostics", info)}) { Text("Copy diagnostics") }
                        TextButton({scope.launch { activity.settings.edit { it.remove(shareKey); it.remove(tabKey); it.remove(validationKey) } }}) { Text("Clear local diagnostics") }
                        Text("Update your browser if tab sizing is unavailable. Check the Instagram profile inside the tab before commenting.")
                        TextButton({activity.startActivity(Intent(activity, DiagnosticActivity::class.java))}) { Text("Experimental local WebView test") }
                    }
                }
            }
        }
    }
}

@Composable internal fun Page(title: String, body: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        body()
    }
}

internal fun Context.hasListener() = getSystemService(NotificationManager::class.java)
    .isNotificationListenerAccessGranted(ComponentName(this, InstagramMessages::class.java))

@Composable private fun PreferencesPage(model: LibraryModel, prefs: Preferences, rows: List<Request>,
    setup: () -> Unit, diagnostics: () -> Unit) {
    val ctx = requireNotNull(LocalActivity.current)
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf(false) }
    var allowed by remember { mutableStateOf(ctx.hasListener()) }
    val grant = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { allowed = ctx.hasListener() }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching {
                val array = JSONArray()
                for (r in rows) array.put(JSONObject(mapOf("reel" to r.reel,"title" to r.title,"creator" to r.creator,
                    "keyword" to r.keyword,"candidates" to r.candidates,"status" to r.stage.name,"notes" to r.notes,"resource" to r.resource,
                    "conversation" to r.conversation,"favorite" to r.favorite,"created" to r.created,"updated" to r.updated,"completed" to r.completed)))
                requireNotNull(ctx.contentResolver.openOutputStream(uri)).bufferedWriter().use { it.write(array.toString(2)) }
            }.isSuccess }
            Toast.makeText(ctx, if (ok) "Export saved" else "Export failed", Toast.LENGTH_SHORT).show()
        }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching {
                requireNotNull(ctx.contentResolver.openInputStream(uri)).use { model.db.restore(it) }
            } }
            val summary = result.fold({ "Imported $it new requests. Existing requests were kept." },
                { "Could not import this ReelUnlock backup." })
            Toast.makeText(ctx, summary, Toast.LENGTH_LONG).show()
        }
    }
    Page("Settings") {
        Text(ctx.browserInfo().description)
        OutlinedButton(setup) { Text("Revisit account setup") }
        Choice("Theme · ${prefs[themeKey] ?: "System"}", listOf("System","Light","Dark")) { value ->
            scope.launch { ctx.settings.edit { it[themeKey] = value } }
        }
        Text("Message suggestions", style = MaterialTheme.typography.titleMedium)
        Text("Android grants access to notifications from all apps. With monitoring enabled, ReelUnlock checks native Instagram message alerts for one waiting request with a matching creator handle. Matching previews stay on this device for your review. Browser DMs may produce no alert.")
        Row { Checkbox(prefs[monitorKey] == true, { enabled -> scope.launch { ctx.settings.edit { it[monitorKey] = enabled } } }); Text("Monitor matching alerts") }
        TextButton({grant.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))}) { Text("Android notification access · ${if (allowed) "granted" else "off"}") }
        TextButton({scope.launch { model.dao.clearMessages() }}) { Text("Erase message previews") }
        OutlinedButton({export.launch("ReelUnlock-requests.json")}) { Text("Export requests without message previews") }
        OutlinedButton({importBackup.launch(arrayOf("application/json", "text/plain"))}) { Text("Import missing requests") }
        TextButton({confirm = true}) { Text("Clear request history") }
        TextButton(diagnostics) { Text("Diagnostics and troubleshooting") }
        Text("ReelUnlock 0.3.0-beta · Independent Instagram companion. Your library is local. Clearing it leaves browser cookies in your browser.")
    }
    if (confirm) AlertDialog(onDismissRequest = {confirm = false}, title = {Text("Delete all local requests?")},
        confirmButton = {TextButton({scope.launch {model.dao.clear()}; confirm = false}) {Text("Delete all")}},
        dismissButton = {TextButton({confirm = false}) {Text("Cancel")}})
}
