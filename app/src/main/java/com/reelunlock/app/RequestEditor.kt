package com.reelunlock.app

import android.app.Activity
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable internal fun RequestEditor(row: Request, model: LibraryModel, rows: List<Request>, back: () -> Unit) {
    val activity = requireNotNull(LocalActivity.current)
    val scope = rememberCoroutineScope()
    var title by rememberSaveable(row.id) { mutableStateOf(row.title) }
    var creator by rememberSaveable(row.id) { mutableStateOf(row.creator) }
    var keyword by rememberSaveable(row.id) { mutableStateOf(row.keyword) }
    var notes by rememberSaveable(row.id) { mutableStateOf(row.notes) }
    var resource by rememberSaveable(row.id) { mutableStateOf(row.resource) }
    var conversation by rememberSaveable(row.id) { mutableStateOf(row.conversation) }
    var stage by rememberSaveable(row.id) { mutableStateOf(row.stage.name) }
    var favorite by rememberSaveable(row.id) { mutableStateOf(row.favorite) }
    var caption by rememberSaveable(row.id) { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf(false) }
    val words = (Helpers.keywords(caption) + row.candidates.lines()).filter(String::isNotBlank).distinct()
    val handle = creator.trim().removePrefix("@")
    val validCreator = handle.matches(Regex("[A-Za-z0-9._]{1,30}"))
    val validConversation = InstagramUrl.allowsNavigation(conversation) &&
        Uri.parse(conversation).path.orEmpty().matches(Regex("/direct/t/[A-Za-z0-9_-]+/?"))
    fun save(after: () -> Unit = {}) {
        message = when {
            handle.isNotEmpty() && !validCreator -> "Enter a valid Instagram handle."
            resource.isNotEmpty() && !Helpers.https(resource) -> "Enter an HTTPS resource URL."
            conversation.isNotEmpty() && !validConversation -> "Enter an Instagram /direct/t/ conversation URL."
            else -> ""
        }
        if (message.isNotEmpty()) {
            Toast.makeText(activity, message, Toast.LENGTH_LONG).show()
            return
        }
        scope.launch {
            val saved = model.repo.saveEdits(row.copy(title = title.trim(), creator = handle, keyword = keyword.trim(), notes = notes,
                favorite = favorite, resource = resource.trim(), conversation = conversation.trim(),
                candidates = (words + keyword.trim()).filter(String::isNotBlank).distinct().take(24).joinToString("\n"))
                .atStage(Stage.valueOf(stage)))
            if (!saved) return@launch
            Toast.makeText(activity, "Request saved", Toast.LENGTH_SHORT).show()
            after()
        }
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val image = runCatching { InputImage.fromFilePath(activity, uri) }.getOrNull()
            if (image == null) message = "Could not read the screenshot."
            else {
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                recognizer.process(image).addOnSuccessListener { caption = it.text.take(12000)
                    message = if (caption.isBlank()) "No readable text found." else "Screenshot text loaded."
                }.addOnFailureListener { message = "Could not read screenshot text." }
                    .addOnCompleteListener { recognizer.close() }
            }
        }
    }
    Page("Resource request") {
        Text(row.reel)
        Text("Added " + DateFormat.getDateTimeInstance().format(Date(row.created)), style = MaterialTheme.typography.bodySmall)
        Field("Title", title) { title = it }
        Field("Creator username", creator) { creator = it }
        Text("Comment helper", style = MaterialTheme.typography.titleLarge)
        Field("Paste caption or instruction", caption) {caption = it}
        TextButton({imagePicker.launch("image/*")}) {Text("Read a screenshot on device")}
        if (words.isNotEmpty()) Choice("Choose detected keyword", words) {keyword = it}
        Field("Comment keyword", keyword) { keyword = it }
        val history = rows.map { it.keyword }.filter(String::isNotBlank).distinct().take(40)
        if (history.isNotEmpty()) Choice("Saved keywords", history) {keyword = it}
        Button({ save { activity.copyText("Comment keyword", keyword) } }, enabled = keyword.isNotBlank()) {Text("Save and copy keyword")}
        OutlinedButton({save {activity.openTab(row.reel, row.id)}}) {Text("Open original Reel")}
        Choice("Status · " + stage.replace('_',' '), Stage.entries.map {it.name}) {stage = it}
        Row { Checkbox(favorite, { favorite = it }); Text("Favorite") }
        if (row.preview.isNotBlank()) {
            Text("Possible DM · verify the sender and account", style = MaterialTheme.typography.titleMedium)
            Text(row.preview)
            if (row.stage == Stage.WAITING_FOR_DM)
                TextButton({ stage = Stage.DM_RECEIVED.name; save() }) { Text("Confirm DM received") }
            TextButton({ scope.launch { model.dao.dismiss(row.id, row.preview) } }) { Text("Erase this preview") }
            Helpers.messageLink(row.preview)?.let { TextButton({resource = it}) {Text("Use suggested resource link")} }
        }
        Field("Resource HTTPS URL", resource) {resource = it}
        if (Helpers.https(resource)) Row {
            TextButton({activity.openTab(resource)}) {Text("Open resource")}
            TextButton({activity.copyText("Resource", resource)}) {Text("Copy link")}
        }
        if (!validConversation) Text("Without a thread link, open the inbox and find the creator manually.")
        Field("Exact Instagram conversation URL (optional)", conversation) {conversation = it}
        OutlinedButton({
            activity.openTab(if (validConversation) conversation else "https://www.instagram.com/direct/inbox/")
        }) {Text(if (validConversation) "Open conversation" else "Open inbox")}
        if (validCreator) Row {
            TextButton({activity.openTab("https://www.instagram.com/$handle/")}) {Text("Creator profile")}
            TextButton({activity.copyText("Creator", handle)}) {Text("Copy handle")}
        }
        Field("Notes", notes) {notes = it}
        if (message.isNotBlank()) Text(message)
        Button({save()}) {Text("Save changes")}
        TextButton({deleting = true}) {Text("Delete request")}
    }
    if (deleting) AlertDialog(onDismissRequest = {deleting = false}, title = {Text("Delete this request?")},
        confirmButton = {TextButton({scope.launch { model.dao.delete(row); back() }}) {Text("Delete")}},
        dismissButton = {TextButton({deleting = false}) {Text("Cancel")}})
}
