package ialorabi.ms.alminshawi.telawat.player

import ialorabi.ms.alminshawi.telawat.data.Surah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

// File sizes on the server, read with HEAD requests before a bulk download
object RemoteSizes {
    private const val MAX_PARALLEL_REQUESTS = 6
    private const val TIMEOUT_MS = 5_000

    private val knownSizes = ConcurrentHashMap<Int, Long>()

    // Null when any size could not be read
    suspend fun totalBytes(surahs: List<Surah>): Long? = withContext(Dispatchers.IO) {
        val semaphore = Semaphore(MAX_PARALLEL_REQUESTS)
        val sizes = coroutineScope {
            surahs.map { surah -> async { semaphore.withPermit { sizeOf(surah) } } }.awaitAll()
        }
        if (sizes.any { it == null }) null else sizes.sumOf { it ?: 0L }
    }

    fun knownSize(surah: Surah): Long? = knownSizes[surah.id]

    private fun sizeOf(surah: Surah): Long? {
        knownSize(surah)?.let { return it }
        val size = readSize(surah, rangeRequest = false) ?: readSize(surah, rangeRequest = true)
        if (size != null) knownSizes[surah.id] = size
        return size
    }

    private fun readSize(surah: Surah, rangeRequest: Boolean): Long? {
        return try {
            val url = URI(surah.url).toURL()
            val connection = url.openConnection() as HttpURLConnection
            try {
                connection.requestMethod = if (rangeRequest) "GET" else "HEAD"
                if (rangeRequest) connection.setRequestProperty("Range", "bytes=0-0")
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                connection.instanceFollowRedirects = true
                when (connection.responseCode) {
                    HttpURLConnection.HTTP_PARTIAL -> connection.getHeaderField("Content-Range")
                        ?.substringAfterLast('/')?.toLongOrNull()?.takeIf { it > 0 }
                    HttpURLConnection.HTTP_OK -> connection.contentLengthLong.takeIf { it > 0 }
                    else -> null
                }
            } finally {
                connection.disconnect()
            }
        } catch (_: Exception) {
            null
        }
    }
}
