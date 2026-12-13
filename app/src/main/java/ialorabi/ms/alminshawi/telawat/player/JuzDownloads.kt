package ialorabi.ms.alminshawi.telawat.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class JuzDownloadBatch(
    val pendingIds: Set<Int>,
    val failedIds: Set<Int> = emptySet(),
    val weights: Map<Int, Long> = pendingIds.associateWith { 1L }
) {
    val isPending: Boolean get() = pendingIds.isNotEmpty()
}

// PlaybackService updates the requests on its main thread. Each file has one
// download, even when several parts are waiting for it.
internal class JuzDownloads {
    private val _batches = MutableStateFlow<Map<Int, JuzDownloadBatch>>(emptyMap())
    val batches = _batches.asStateFlow()
    private val juzOwnedIds = mutableSetOf<Int>()

    fun isPending(juz: Int): Boolean = _batches.value[juz]?.isPending == true

    fun start(juz: Int, pendingIds: Set<Int>, newIds: Set<Int>, sizes: Map<Int, Long?> = emptyMap()) {
        juzOwnedIds.addAll(newIds)
        // Keep the original denominator as recordings finish. Fall back to equal
        // weights for the entire request if the server omitted any lengths.
        val known = pendingIds.all { (sizes[it] ?: 0L) > 0L }
        val weights = pendingIds.associateWith { if (known) requireNotNull(sizes[it]) else 1L }
        _batches.value += juz to JuzDownloadBatch(pendingIds, weights = weights)
    }

    fun finishRecording(surahId: Int, failed: Boolean = false) {
        juzOwnedIds.remove(surahId)
        _batches.value = buildMap {
            for ((juz, batch) in _batches.value) {
                val pending = surahId in batch.pendingIds
                val failedIds = if (failed && pending) batch.failedIds + surahId
                    else if (!failed) batch.failedIds - surahId
                    else batch.failedIds
                val remaining = batch.pendingIds - surahId
                if (remaining.isNotEmpty() || failedIds.isNotEmpty()) {
                    put(juz, batch.copy(pendingIds = remaining, failedIds = failedIds))
                }
            }
        }
    }

    fun cancel(juz: Int): Set<Int> {
        val batch = _batches.value[juz] ?: return emptySet()
        val otherBatches = _batches.value - juz
        _batches.value = otherBatches
        return batch.pendingIds.filterTo(mutableSetOf()) { id ->
            id in juzOwnedIds && otherBatches.values.none { id in it.pendingIds }
        }
    }

    fun clear() {
        juzOwnedIds.clear()
        _batches.value = emptyMap()
    }
}

internal enum class JuzDownloadStart { ACCEPTED, STORAGE_LOW, UNAVAILABLE }

internal enum class JuzDownloadPhase { AVAILABLE, DOWNLOADABLE, SHARED, QUEUED, DOWNLOADING, RETRY }

internal data class JuzDownloadStatus(
    val phase: JuzDownloadPhase,
    val canStart: Boolean,
    val progress: Float = 0f
)

internal fun juzDownloadStatus(
    recordingIds: Set<Int>,
    savedIds: Set<Int>,
    progressBySurah: Map<Int, Float>,
    batch: JuzDownloadBatch?
): JuzDownloadStatus {
    val missing = recordingIds - savedIds
    val pending = batch?.pendingIds.orEmpty().intersect(missing)
    val canStart = pending.isEmpty() && missing.any { it !in progressBySurah }
    val phase = when {
        missing.isEmpty() -> JuzDownloadPhase.AVAILABLE
        pending.any { (progressBySurah[it] ?: 0f) > 0f } -> JuzDownloadPhase.DOWNLOADING
        pending.isNotEmpty() -> JuzDownloadPhase.QUEUED
        canStart && batch?.failedIds?.any { it in missing && it !in progressBySurah } == true ->
            JuzDownloadPhase.RETRY
        missing.any { it in progressBySurah } -> JuzDownloadPhase.SHARED
        else -> JuzDownloadPhase.DOWNLOADABLE
    }
    val progress = if (phase == JuzDownloadPhase.DOWNLOADING && batch != null) {
        val done = batch.weights.entries.sumOf { (id, weight) ->
            val fraction = if (id in savedIds) 1f else progressBySurah[id] ?: 0f
            weight * fraction.coerceIn(0f, 1f).toDouble()
        }
        (done / batch.weights.values.sum()).toFloat()
    } else 0f
    return JuzDownloadStatus(phase, canStart, progress)
}
