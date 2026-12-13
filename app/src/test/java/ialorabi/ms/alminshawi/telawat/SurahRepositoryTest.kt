package ialorabi.ms.alminshawi.telawat

import ialorabi.ms.alminshawi.telawat.data.RevelationType
import ialorabi.ms.alminshawi.telawat.data.SurahRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SurahRepositoryTest {
    private val surahs = SurahRepository.surahs

    private fun surahsInJuz(juz: Int) =
        SurahRepository.surahsInJuz(juz).map { it.id }

    @Test
    fun has114SurahsWithSequentialIds() {
        assertEquals(114, surahs.size)
        assertEquals((1..114).toList(), surahs.map { it.id })
    }

    @Test
    fun revelationTypeCountsMatchMushaf() {
        assertEquals(86, surahs.count { it.revelationType == RevelationType.MAKKI })
        assertEquals(28, surahs.count { it.revelationType == RevelationType.MADANI })
    }

    @Test
    fun startJuzNeverDecreases() {
        surahs.zipWithNext().forEach { (a, b) ->
            assertTrue("Surah ${b.id} starts before surah ${a.id}", b.juz >= a.juz)
        }
    }

    @Test
    fun juzRangeCoversKnownSurahs() {
        assertEquals(1..1, SurahRepository.juzRange(surahs[0]))     // Al-Fatiha
        assertEquals(1..3, SurahRepository.juzRange(surahs[1]))     // Al-Baqarah
        assertEquals(11..11, SurahRepository.juzRange(surahs[9]))   // Yunus
        assertEquals(13..13, SurahRepository.juzRange(surahs[13]))  // Ibrahim, ends where juz 14 starts
        assertEquals(26..27, SurahRepository.juzRange(surahs[50]))  // Adh-Dhariyat
        assertEquals(29..29, SurahRepository.juzRange(surahs[76]))  // Al-Mursalat, ends where juz 30 starts
        assertEquals(30..30, SurahRepository.juzRange(surahs[113])) // An-Nas
    }

    @Test
    fun everyJuzHasAtLeastOneSurah() {
        (1..30).forEach { juz ->
            assertTrue("Juz $juz is empty", surahsInJuz(juz).isNotEmpty())
        }
    }

    @Test
    fun juz30ListsAnNabaThroughAnNas() {
        assertEquals((78..114).toList(), surahsInJuz(30))
    }

    @Test
    fun juzIncludesSurahsThatStartedEarlier() {
        assertEquals(listOf(2), surahsInJuz(2))
        assertEquals(listOf(2, 3), surahsInJuz(3))
    }

    @Test
    fun juzNineDisplaysOnlyTheAyahsInsideItsBoundaries() {
        val alAraf = surahs[6]
        val alAnfal = surahs[7]
        assertEquals(88..206, SurahRepository.ayahRangeInJuz(alAraf, 9))
        assertEquals(1..40, SurahRepository.ayahRangeInJuz(alAnfal, 9))
        assertEquals(1..87, SurahRepository.ayahRangeInJuz(alAraf, 8))
        assertEquals(41..75, SurahRepository.ayahRangeInJuz(alAnfal, 10))
        assertNull(SurahRepository.ayahRangeInJuz(alAnfal, 8))
    }

    @Test
    fun juzAyahRangesAreContiguousAndCoverTheQuran() {
        var ayahCount = 0
        for (surah in surahs) {
            var nextAyah = 1
            for (juz in SurahRepository.juzRange(surah)) {
                val ayahs = checkNotNull(SurahRepository.ayahRangeInJuz(surah, juz))
                assertEquals(nextAyah, ayahs.first)
                assertTrue(!ayahs.isEmpty())
                ayahCount += ayahs.count()
                nextAyah = ayahs.last + 1
            }
        }
        assertEquals(6236, ayahCount)
        assertEquals(142..252, SurahRepository.ayahRangeInJuz(surahs[1], 2))
        assertEquals(1..6, SurahRepository.ayahRangeInJuz(surahs.last(), 30))
    }

    @Test
    fun urlsUsePaddedIdAndAreUnique() {
        val baseUrl = "https://github.com/IslamAlorabI/Al-Minshawi/releases/download/quran-audio-v1/"
        surahs.forEach { surah ->
            val id = surah.id.toString().padStart(3, '0')
            assertEquals("${baseUrl}${id}.mp3", surah.url)
        }
        assertEquals(114, surahs.map { it.url }.toSet().size)
    }

    @Test
    fun cacheKeysUseOriginalArchiveFileNames() {
        val baseUrl = "https://archive.org/download/002_20260220/"
        assertEquals("${baseUrl}001-سورة الفاتحة.mp3", surahs[0].cacheKey)
        assertEquals("${baseUrl}003-سورة ا\u0653ل عمران.mp3", surahs[2].cacheKey)
        assertEquals("${baseUrl}114-سورة الناس.mp3", surahs[113].cacheKey)
    }
}
