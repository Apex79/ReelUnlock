package com.reelunlock.app

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import kotlinx.coroutines.flow.*
import java.net.URI

val Context.settings by preferencesDataStore("beta")
val setupKey = booleanPreferencesKey("onboarded")
val monitorKey = booleanPreferencesKey("monitor")
val themeKey = stringPreferencesKey("theme")
val validationKey = stringPreferencesKey("validation")
val shareKey = stringPreferencesKey("lastShare")
val tabKey = stringPreferencesKey("lastTab")

enum class Stage { NEW, READY_TO_COMMENT, WAITING_FOR_DM, DM_RECEIVED, ACTION_REQUIRED, RESOURCE_SAVED, FAILED, ARCHIVED }

@Entity(indices = [Index(value = ["reel"], unique = true)])
data class Request(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reel: String, val title: String = "", val creator: String = "",
    val keyword: String = "", val candidates: String = "", val notes: String = "",
    val resource: String = "", val conversation: String = "", val favorite: Boolean = false,
    val stage: Stage = Stage.NEW, val created: Long = System.currentTimeMillis(),
    val updated: Long = created, val completed: Long? = null, val preview: String = ""
) {
    fun needsAttention() = stage == Stage.ACTION_REQUIRED || stage == Stage.FAILED ||
        (stage == Stage.WAITING_FOR_DM && preview.isNotBlank())

    fun atStage(next: Stage, now: Long = System.currentTimeMillis()) = copy(stage = next,
        updated = now, completed = if (next == Stage.RESOURCE_SAVED) completed ?: now else completed)
}

@Dao
interface Requests {
    @Query("SELECT * FROM Request ORDER BY created DESC, id DESC") fun observe(): Flow<List<Request>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun add(row: Request): Long
    @Query("SELECT * FROM Request WHERE reel=:url") suspend fun find(url: String): Request
    @Query("SELECT * FROM Request WHERE id=:id") suspend fun byId(id: Long): Request?
    @Update suspend fun update(row: Request)
    @Delete suspend fun delete(row: Request)
    @Query("DELETE FROM Request") suspend fun clear()
    @Query("UPDATE Request SET preview=''") suspend fun clearMessages()
    @Query("SELECT * FROM Request WHERE creator=:sender COLLATE NOCASE AND stage='WAITING_FOR_DM' LIMIT 2")
    suspend fun pending(sender: String): List<Request>
    @Query("UPDATE Request SET preview='' WHERE id=:id AND preview=:seen")
    suspend fun dismiss(id: Long, seen: String)
    @Transaction
    suspend fun suggestForSender(sender: String, preview: String) {
        val match = pending(sender).singleOrNull() ?: return
        suggest(match.id, preview)
    }
    @Query("UPDATE Request SET preview=:preview WHERE id=:id AND stage='WAITING_FOR_DM'")
    suspend fun suggest(id: Long, preview: String)
}

@Database(entities = [Request::class], version = 1, exportSchema = false)
abstract class Library : RoomDatabase() {
    abstract fun requests(): Requests
    companion object {
        @Volatile private var instance: Library? = null
        fun get(context: Context): Library = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, Library::class.java, "library.db")
                .build().also { instance = it }
        }
    }
}

object Helpers {
    private val instruction = Regex("""(?iu)\b(?:comment|drop|type|write)\b[\s\p{So}!?*\p{Sk}\p{M}:,👇-]*(?:the\s+word\s+)?(?:["“'‘]([\p{L}\p{N}_ -]{1,64})["”'’]|([\p{L}\p{N}_-]{1,40}))""")
    private val noise = setOf("a","an","the","your","below","here","this","to","it","on","and","in","section","something")
    private val links = Regex("""(?i)https?://\S+""")
    fun keywords(text: String) = instruction.findAll(links.replace(text.take(12000), " ")).map {
        it.groupValues[1].ifBlank { it.groupValues[2] }.trim()
    }.filter { it.isNotBlank() && it.lowercase() !in noise }.distinctBy { it.lowercase() }.take(12).toList()
    fun https(value: String): Boolean = runCatching {
        val url = URI(value)
        url.scheme.equals("https", true) && url.host != null && url.rawUserInfo == null
    }.getOrDefault(false)
    fun messageLink(text: String) = Regex("""https://[^\s<>"“”]+""").findAll(text)
        .map { it.value.trimEnd('.', ',', ')', ']') }.firstOrNull(::https)
    fun matches(row: Request, query: String, stage: Stage?) =
        (stage == null || row.stage == stage) && (row.title.contains(query, true) || row.creator.contains(query, true))
}

class Repository(private val db: Library) {
    suspend fun quickSave(id: Long, keyword: String? = null, waiting: Boolean = false, handle: String? = null): Request? = db.withTransaction {
        val dao = db.requests()
        val row = dao.byId(id) ?: return@withTransaction null
        val edited = row.copy(keyword = keyword?.trim() ?: row.keyword, creator = handle ?: row.creator,
            preview = if (handle == null || handle.equals(row.creator, true)) row.preview else "",
            updated = System.currentTimeMillis())
        val result = if (waiting) edited.atStage(Stage.WAITING_FOR_DM) else edited
        dao.update(result)
        result
    }

    suspend fun saveEdits(edits: Request): Boolean = db.withTransaction {
        val dao = db.requests()
        val current = dao.byId(edits.id) ?: return@withTransaction false
        val keep = current.creator.equals(edits.creator, true) &&
            (edits.stage == Stage.DM_RECEIVED || (edits.stage == Stage.WAITING_FOR_DM && current.stage == edits.stage))
        dao.update(edits.copy(preview = if (keep) current.preview else ""))
        true
    }

    suspend fun capture(text: String): Request? {
        val url = InstagramUrl.fromText(text) ?: return null
        val words = Helpers.keywords(text)
        return db.withTransaction {
            val dao = db.requests()
            dao.add(Request(reel = url, candidates = words.joinToString("\n"), keyword = words.firstOrNull().orEmpty()))
            val row = dao.find(url)
            if (words.isEmpty()) row else {
                val merged = (row.candidates.lines() + words).filter(String::isNotBlank).distinct().take(24)
                row.copy(candidates = merged.joinToString("\n"), keyword = row.keyword.ifBlank { words.first() })
                    .also { dao.update(it) }
            }
        }
    }
}

class LibraryModel(app: Application) : AndroidViewModel(app) {
    val db = Library.get(app)
    val dao = db.requests()
    val repo = Repository(db)
    val rows = dao.observe().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
}
