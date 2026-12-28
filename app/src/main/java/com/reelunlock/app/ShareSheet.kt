package com.reelunlock.app

import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.*

@Composable
internal fun ShareSheet(row: Request, shared: List<String>, returned: Boolean, measurement: String,
    save: suspend (String?, Boolean, String?, Boolean) -> Unit, close: () -> Unit) {
    val activity = requireNotNull(LocalActivity.current)
    val scope = rememberCoroutineScope()
    var keyword by rememberSaveable { mutableStateOf(row.keyword) }
    var creator by rememberSaveable { mutableStateOf(row.creator) }
    var caption by rememberSaveable { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val candidates = (Helpers.keywords(caption) + shared + row.candidates.lines()).filter(String::isNotBlank).distinct()
    val handle = creator.trim().removePrefix("@")
    fun submit(waiting: Boolean = false, open: Boolean = false) {
        if (busy) return
        if (waiting && !handle.matches(Regex("[A-Za-z0-9._]{0,30}"))) {
            status = "Check the creator username."
            return
        }
        busy = true
        scope.launch {
            try {
                save(if (returned) null else keyword, waiting, if (waiting) handle else null, open)
            } finally { busy = false }
        }
    }
    fun detect(value: String) {
        caption = value.take(12000)
        val found = Helpers.keywords(caption)
        if (found.size == 1) keyword = found.first()
        status = when (found.size) {
            0 -> "No instruction detected. Enter the keyword below."
            1 -> "Check the detected keyword before copying."
            else -> "Choose the intended keyword below."
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            status = "Reading screenshot…"
            val image = withContext(Dispatchers.IO) { runCatching { InputImage.fromFilePath(activity, uri) }.getOrNull() }
            if (image == null) status = "Could not read that screenshot."
            else {
                val reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                reader.process(image).addOnSuccessListener { detect(it.text) }
                    .addOnFailureListener { status = "Could not read text. Try a cropped screenshot." }
                    .addOnCompleteListener { reader.close() }
            }
        }
    }
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFFC9BAFF))
        else lightColorScheme(primary = Color(0xFF573CAE))) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .45f)).systemBarsPadding().imePadding(),
            contentAlignment = Alignment.BottomCenter) {
            Surface(shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
                key(returned) {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ReelUnlock  ·  Saved in Library", color = MaterialTheme.colorScheme.primary)
                        Text(if (returned) "Did you comment?" else "Prepare your comment",
                            style = MaterialTheme.typography.headlineSmall)
                        Text(row.title.ifBlank { row.reel.substringAfter("instagram.com/") } +
                            "  ·  " + row.stage.name.replace('_', ' '), style = MaterialTheme.typography.bodySmall)
                        if (returned) {
                            Text("Closing the browser leaves your status unchanged.")
                            if (measurement.isNotEmpty()) Text(measurement, style = MaterialTheme.typography.bodySmall)
                            if (row.keyword.isNotBlank()) Text("Keyword · " + row.keyword)
                            Field("Creator for DM matching (optional)", creator) { creator = it }
                            if (status.isNotBlank()) Text(status)
                            if (row.stage in listOf(Stage.NEW, Stage.READY_TO_COMMENT, Stage.FAILED, Stage.WAITING_FOR_DM)) {
                                Button({ submit(waiting = true) }, Modifier.fillMaxWidth(), enabled = !busy) {
                                    Text("I commented · Waiting for DM")
                                }
                            } else Text("Manage this existing request in Library.")
                            OutlinedButton(close, Modifier.fillMaxWidth()) { Text("Save only · Keep status") }
                        } else {
                            Text(if (shared.isEmpty()) "No instruction in the share. Paste a caption, read a screenshot or type a keyword."
                                else "Found in shared text · " + shared.joinToString(" / "))
                            Field("Comment keyword", keyword) { keyword = it.take(100) }
                            if (candidates.isNotEmpty()) Choice("Choose keyword", candidates) { keyword = it }
                            Text("Check the browser account. Paste, follow and send manually. Chrome may open full-screen.",
                                style = MaterialTheme.typography.bodySmall)
                            Button({ submit(open = true) }, Modifier.fillMaxWidth(), enabled = !busy) {
                                Text(if (keyword.isBlank()) "Open Reel" else "Copy keyword & open Reel")
                            }
                            Row {
                                TextButton({ activity.copyText("Comment keyword", keyword.trim())
                                    Toast.makeText(activity, "Keyword copied", Toast.LENGTH_SHORT).show()
                                }, enabled = keyword.isNotBlank()) { Text("Copy only") }
                                TextButton({ submit() }, enabled = !busy) { Text("Save only") }
                            }
                            OutlinedButton({ picker.launch("image/*") }) { Text("Read screenshot on device") }
                            Field("Paste caption or instructions", caption) { detect(it) }
                            if (status.isNotBlank()) Text(status)
                        }
                    }
                }
            }
        }
    }
}
