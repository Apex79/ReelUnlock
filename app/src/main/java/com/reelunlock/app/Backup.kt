package com.reelunlock.app

import androidx.room.withTransaction
import org.json.JSONArray
import java.io.InputStream
import java.io.InputStreamReader
import java.net.URI

/** Imports an entire validated batch atomically. Existing requests always win on a URL conflict. */
internal suspend fun Library.restore(input: InputStream): Int {
    val reader = InputStreamReader(input, Charsets.UTF_8)
    val buffer = CharArray(8192)
    val text = StringBuilder()
    while (true) {
        val count = reader.read(buffer)
        if (count < 0) break
        require(text.length + count <= 4_000_000) { "Backup exceeds 4 MB of text" }
        text.append(buffer, 0, count)
    }
    val array = JSONArray(text.toString())
    require(array.length() <= 10000)
    val entries = (0 until array.length()).map { index ->
        val obj = array.getJSONObject(index)
        val url = obj.getString("reel")
        require(InstagramUrl.fromText(url) == url)
        val resource = obj.optString("resource")
        require(resource.isEmpty() || Helpers.https(resource))
        val conversation = obj.optString("conversation")
        require(conversation.isEmpty() || (InstagramUrl.allowsNavigation(conversation) &&
            URI(conversation).path.matches(Regex("/direct/t/[A-Za-z0-9_-]+/?"))))
        val creator = obj.optString("creator")
        require(creator.matches(Regex("[A-Za-z0-9._]{0,30}")))
        Request(reel = url, title = obj.optString("title"), creator = creator, notes = obj.optString("notes"),
            keyword = obj.optString("keyword"), candidates = obj.optString("candidates"),
            stage = Stage.valueOf(obj.getString("status")), resource = resource, conversation = conversation,
            favorite = obj.optBoolean("favorite"), created = obj.getLong("created"), updated = obj.getLong("updated"),
            completed = if (obj.isNull("completed")) null else obj.getLong("completed"))
    }
    return withTransaction { entries.count { requests().add(it) != -1L } }
}
