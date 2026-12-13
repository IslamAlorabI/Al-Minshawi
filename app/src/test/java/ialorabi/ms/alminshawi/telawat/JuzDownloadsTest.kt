package ialorabi.ms.alminshawi.telawat

import ialorabi.ms.alminshawi.telawat.data.SurahRepository
import ialorabi.ms.alminshawi.telawat.player.JuzDownloadPhase
import ialorabi.ms.alminshawi.telawat.player.JuzDownloads
import ialorabi.ms.alminshawi.telawat.player.juzDownloadStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JuzDownloadsTest {
    @Test
    fun juzNineHasOneRecordingFromThePreviousPartAndOneThatContinuesToTheNext() {
        val spans = SurahRepository.surahsInJuz(9).associate { it.id to SurahRepository.juzRange(it) }
        assertEquals(mapOf(7 to 8..9, 8 to 9..10), spans)
    }

    @Test
    fun sharedRecordingsDoNotShowProgressOnUnrequestedParts() {
        val tracker = JuzDownloads()
        val juz9 = recordingIds(9)
        val downloads = juz9.associateWith { 0.5f }
        tracker.start(9, juz9, juz9)

        val selected = juzDownloadStatus(juz9, emptySet(), downloads, tracker.batches.value[9])
        assertEquals(JuzDownloadPhase.DOWNLOADING, selected.phase)
        assertEquals(0.5f, selected.progress)

        for (juz in listOf(8, 10)) {
            val adjacent = juzDownloadStatus(recordingIds(juz), emptySet(), downloads, tracker.batches.value[juz])
            assertEquals(JuzDownloadPhase.SHARED, adjacent.phase)
            assertEquals(0f, adjacent.progress)
            assertTrue(adjacent.canStart)
        }
    }

    @Test
    fun cancellingOnePartKeepsRecordingsNeededByAnotherPartOrQueuedIndividually() {
        val tracker = JuzDownloads()
        tracker.start(8, setOf(1, 2, 4), newIds = setOf(1, 2))
        tracker.start(9, setOf(2, 3), newIds = setOf(3))

        assertEquals(setOf(1), tracker.cancel(8))
        assertEquals(setOf(2, 3), tracker.batches.value.getValue(9).pendingIds)
        assertEquals(setOf(2, 3), tracker.cancel(9))
        assertTrue(tracker.batches.value.isEmpty())
    }

    @Test
    fun onlyTheRequestedPartShowsRetryAfterARecordingFails() {
        val tracker = JuzDownloads()
        val juz9 = recordingIds(9)
        val failedId = juz9.first { it in recordingIds(8) }
        val savedIds = juz9 - failedId
        tracker.start(9, juz9, juz9)
        savedIds.forEach { tracker.finishRecording(it) }
        tracker.finishRecording(failedId, failed = true)

        val selected = juzDownloadStatus(juz9, savedIds, emptyMap(), tracker.batches.value[9])
        val adjacent = juzDownloadStatus(recordingIds(8), savedIds, emptyMap(), tracker.batches.value[8])
        assertEquals(JuzDownloadPhase.RETRY, selected.phase)
        assertEquals(JuzDownloadPhase.DOWNLOADABLE, adjacent.phase)
        assertTrue(selected.canStart)

        tracker.start(9, setOf(failedId), setOf(failedId))
        val queued = juzDownloadStatus(juz9, savedIds, mapOf(failedId to 0f), tracker.batches.value[9])
        assertEquals(JuzDownloadPhase.QUEUED, queued.phase)
        assertFalse(queued.canStart)

        tracker.finishRecording(failedId)
        assertTrue(tracker.batches.value.isEmpty())
        val finished = juzDownloadStatus(juz9, juz9, emptyMap(), tracker.batches.value[9])
        assertEquals(JuzDownloadPhase.AVAILABLE, finished.phase)
    }

    @Test
    fun progressExcludesPreviouslySavedAraf() {
        val tracker = JuzDownloads()
        tracker.start(9, setOf(8), setOf(8))
        val status = juzDownloadStatus(recordingIds(9), setOf(7), mapOf(8 to 0.25f), tracker.batches.value[9])
        assertEquals(0.25f, status.progress)
    }

    @Test
    fun byteProgressKeepsTheOriginalTotalAfterOneFileFinishes() {
        val tracker = JuzDownloads()
        val ids = recordingIds(9)
        tracker.start(9, ids, ids, mapOf(7 to 90L, 8 to 10L))
        val first = juzDownloadStatus(ids, emptySet(), mapOf(7 to 0.5f, 8 to 0f), tracker.batches.value[9])
        assertEquals(0.45f, first.progress)
        tracker.finishRecording(7)
        val next = juzDownloadStatus(ids, setOf(7), mapOf(8 to 0.5f), tracker.batches.value[9])
        assertEquals(0.95f, next.progress)
    }

    @Test
    fun missingFileSizeUsesEqualWeightsForBothRecordings() {
        val tracker = JuzDownloads()
        val ids = recordingIds(9)
        tracker.start(9, ids, ids, mapOf(7 to 90L, 8 to null))
        val status = juzDownloadStatus(ids, emptySet(), mapOf(7 to 0.5f), tracker.batches.value[9])
        assertEquals(0.25f, status.progress)
    }

    private fun recordingIds(juz: Int): Set<Int> =
        SurahRepository.surahsInJuz(juz).mapTo(mutableSetOf()) { it.id }
}
