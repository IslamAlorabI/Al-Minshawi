package ialorabi.ms.alminshawi.telawat.player

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.edit
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import ialorabi.ms.alminshawi.telawat.data.Surah
import ialorabi.ms.alminshawi.telawat.data.SurahRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.CopyOnWriteArraySet

// Single owner of the downloaded audio. Lives for the whole process so Settings
// can use it even when PlaybackService is not running.
@androidx.media3.common.util.UnstableApi
object AudioCache {
    private const val PREFS_NAME = "player_prefs"
    private const val KEY_DOWNLOADED = "downloaded_surahs"
    private const val CACHE_DIR = "audio_cache"
    private const val FREE_SPACE_MARGIN_BYTES = 100L * 1024 * 1024

    sealed interface Change {
        data class Removed(val surahId: Int) : Change
        data object Cleared : Change
    }

    private lateinit var appContext: Context
    private val prefs by lazy { appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    val cache: SimpleCache by lazy { createCache() }

    private val _downloadedIds = MutableStateFlow<Set<Int>>(emptySet())
    val downloadedIds: StateFlow<Set<Int>> = _downloadedIds.asStateFlow()

    // Called before files are deleted, so the player can let go of them first
    private val listeners = CopyOnWriteArraySet<(Change) -> Unit>()

    fun init(context: Context) {
        appContext = context.applicationContext
        _downloadedIds.value = readDownloadedIds()
    }

    fun addListener(listener: (Change) -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: (Change) -> Unit) {
        listeners.remove(listener)
    }

    fun isSurahCached(surah: Surah): Boolean =
        surah.id in _downloadedIds.value && hasCompleteData(surah)

    fun hasCompleteData(surah: Surah): Boolean {
        val length = cache.getContentMetadata(surah.cacheKey).get(ContentMetadata.KEY_CONTENT_LENGTH, -1L)
        return if (length >= 0L) {
            length > 0L && cache.isCached(surah.cacheKey, 0L, length)
        } else {
            cache.getCachedSpans(surah.cacheKey).isNotEmpty()
        }
    }

    fun getCachedSurahs(): List<Surah> = SurahRepository.surahs.filter { isSurahCached(it) }

    fun getCacheSize(): Long = cache.cacheSpace

    fun availableDownloadBytes(): Long =
        (appContext.filesDir.usableSpace - FREE_SPACE_MARGIN_BYTES).coerceAtLeast(0L)

    fun markDownloaded(surahId: Int) = updateDownloadedIds { it + surahId }

    fun unmarkDownloaded(surahId: Int) = updateDownloadedIds { it - surahId }

    suspend fun remove(surah: Surah) {
        listeners.forEach { it(Change.Removed(surah.id)) }
        withContext(Dispatchers.IO) { cache.removeResource(surah.cacheKey) }
        unmarkDownloaded(surah.id)
    }

    suspend fun clearAll() {
        listeners.forEach { it(Change.Cleared) }
        withContext(Dispatchers.IO) {
            cache.keys.forEach {
                try {
                    cache.removeResource(it)
                } catch (_: Exception) {}
            }
        }
        updateDownloadedIds { emptySet() }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    suspend fun saveToDownloads(surah: Surah, fileName: String): Boolean = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver
        var pendingUri: Uri? = null
        var published = false
        try {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "audio/mpeg")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            pendingUri = uri
            if (!copyToDocument(surah, uri)) return@withContext false
            val ready = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            published = resolver.update(uri, ready, null, null) > 0
            published
        } catch (_: java.io.IOException) {
            false
        } catch (_: RuntimeException) {
            false
        } finally {
            if (!published) pendingUri?.let { runCatching { resolver.delete(it, null, null) } }
        }
    }

    suspend fun saveToDocument(surah: Surah, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        var saved = false
        try {
            saved = copyToDocument(surah, uri)
            saved
        } catch (_: java.io.IOException) {
            false
        } catch (_: RuntimeException) {
            false
        } finally {
            if (!saved) {
                runCatching { android.provider.DocumentsContract.deleteDocument(appContext.contentResolver, uri) }
            }
        }
    }

    private fun copyToDocument(surah: Surah, uri: Uri): Boolean {
        if (!isSurahCached(surah)) return false
        val spans = cache.getCachedSpans(surah.cacheKey)
        val length = cache.getContentMetadata(surah.cacheKey).get(ContentMetadata.KEY_CONTENT_LENGTH, -1L)
        var end = 0L
        for (span in spans) {
            if (span.position != end || span.file == null) return false
            end += span.length
        }
        if (end == 0L || (length >= 0L && end != length)) return false

        val output = appContext.contentResolver.openOutputStream(uri, "w") ?: return false
        output.buffered().use { destination ->
            for (span in spans) {
                val file = checkNotNull(span.file)
                file.inputStream().buffered().use { it.copyTo(destination) }
            }
        }
        return true
    }

    // Makes the downloaded list match what is really in the cache
    suspend fun syncWithCache() = withContext(Dispatchers.IO) {
        val fullyCached = SurahRepository.surahs.filter { surah ->
            val length = cache.getContentMetadata(surah.cacheKey).get(ContentMetadata.KEY_CONTENT_LENGTH, -1L)
            length > 0 && hasCompleteData(surah)
        }.map { it.id }
        updateDownloadedIds { current ->
            (current + fullyCached).filter { id ->
                val surah = SurahRepository.surahs.find { it.id == id }
                surah != null && hasCompleteData(surah)
            }.toSet()
        }
    }

    @Synchronized
    private fun updateDownloadedIds(transform: (Set<Int>) -> Set<Int>) {
        val newIds = _downloadedIds.updateAndGet(transform)
        prefs.edit { putStringSet(KEY_DOWNLOADED, newIds.map { it.toString() }.toSet()) }
    }

    private fun readDownloadedIds(): Set<Int> =
        (prefs.getStringSet(KEY_DOWNLOADED, emptySet()) ?: emptySet())
            .mapNotNull { it.toIntOrNull() }
            .toSet()

    private fun createCache(): SimpleCache {
        val oldCacheDir = File(appContext.cacheDir, CACHE_DIR)
        val newCacheDir = File(appContext.filesDir, CACHE_DIR)
        if (oldCacheDir.exists() && !newCacheDir.exists()) {
            oldCacheDir.renameTo(newCacheDir)
        } else if (oldCacheDir.exists() && newCacheDir.exists()) {
            oldCacheDir.deleteRecursively()
        }
        return SimpleCache(newCacheDir, NoOpCacheEvictor(), StandaloneDatabaseProvider(appContext))
    }
}
