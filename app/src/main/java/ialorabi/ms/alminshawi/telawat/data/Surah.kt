package ialorabi.ms.alminshawi.telawat.data

enum class RevelationType { MAKKI, MADANI }

data class Surah(
    val id: Int,
    val name: String,
    val url: String,
    val revelationType: RevelationType,
    val juz: Int,
    val cacheKey: String = url
)

object SurahRepository {
    private const val AUDIO_BASE_URL =
        "https://github.com/IslamAlorabI/Al-Minshawi/releases/download/quran-audio-v1/"
    // The Archive URL was the cache key in earlier versions.
    private const val ARCHIVE_BASE_URL = "https://archive.org/download/002_20260220/"

    private val surahNames = listOf(
        "الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام", "الأعراف", "الأنفال",
        "التوبة", "يونس", "هود", "يوسف", "الرعد", "إبراهيم", "الحجر", "النحل",
        "الإسراء", "الكهف", "مريم", "طه", "الأنبياء", "الحج", "المؤمنون", "النور",
        "الفرقان", "الشعراء", "النمل", "القصص", "العنكبوت", "الروم", "لقمان", "السجدة",
        "الأحزاب", "سبأ", "فاطر", "يس", "الصافات", "ص", "الزمر", "غافر",
        "فصلت", "الشورى", "الزخرف", "الدخان", "الجاثية", "الأحقاف", "محمد", "الفتح",
        "الحجرات", "ق", "الذاريات", "الطور", "النجم", "القمر", "الرحمن", "الواقعة",
        "الحديد", "المجادلة", "الحشر", "الممتحنة", "الصف", "الجمعة", "المنافقون", "التغابن",
        "الطلاق", "التحريم", "الملك", "القلم", "الحاقة", "المعارج", "نوح", "الجن",
        "المزمل", "المدثر", "القيامة", "الإنسان", "المرسلات", "النبأ", "النازعات", "عبس",
        "التكوير", "الانفطار", "المطففين", "الانشقاق", "البروج", "الطارق", "الأعلى", "الغاشية",
        "الفجر", "البلد", "الشمس", "الليل", "الضحى", "الشرح", "التين", "العلق",
        "القدر", "البينة", "الزلزلة", "العاديات", "القارعة", "التكاثر", "العصر", "الهمزة",
        "الفيل", "قريش", "الماعون", "الكوثر", "الكافرون", "النصر", "المسد", "الإخلاص",
        "الفلق", "الناس"
    )

    private val revelationTypes = listOf(
        RevelationType.MAKKI, RevelationType.MADANI, RevelationType.MADANI, RevelationType.MADANI, RevelationType.MADANI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MADANI, RevelationType.MADANI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MADANI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MADANI, RevelationType.MAKKI, RevelationType.MADANI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MADANI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MADANI, RevelationType.MADANI, RevelationType.MADANI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MADANI,
        RevelationType.MAKKI, RevelationType.MADANI, RevelationType.MADANI, RevelationType.MADANI, RevelationType.MADANI,
        RevelationType.MADANI, RevelationType.MADANI, RevelationType.MADANI, RevelationType.MADANI, RevelationType.MADANI,
        RevelationType.MADANI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MADANI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MADANI, RevelationType.MADANI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MADANI,
        RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI, RevelationType.MAKKI
    )

    private data class JuzStart(val surahId: Int, val ayah: Int)

    // Ayah counts and juz starts from Tanzil Quran Metadata 1.0, © 2008–2009 Tanzil.info (CC BY).
    // https://tanzil.net/docs/quran_metadata
    private val ayahCounts = intArrayOf(
        7, 286, 200, 176, 120, 165, 206, 75,
        129, 109, 123, 111, 43, 52, 99, 128,
        111, 110, 98, 135, 112, 78, 118, 64,
        77, 227, 93, 88, 69, 60, 34, 30,
        73, 54, 45, 83, 182, 88, 75, 85,
        54, 53, 89, 59, 37, 35, 38, 29,
        18, 45, 60, 49, 62, 55, 78, 96,
        29, 22, 24, 13, 14, 11, 11, 18,
        12, 12, 30, 52, 52, 44, 28, 28,
        20, 56, 40, 31, 50, 40, 46, 42,
        29, 19, 36, 25, 22, 17, 19, 26,
        30, 20, 15, 21, 11, 8, 8, 19,
        5, 8, 8, 11, 11, 8, 3, 9,
        5, 4, 7, 3, 6, 3, 5, 4,
        5, 6,
    )

    private val juzStarts = listOf(
        JuzStart(1, 1), JuzStart(2, 142), JuzStart(2, 253),
        JuzStart(3, 93), JuzStart(4, 24), JuzStart(4, 148),
        JuzStart(5, 82), JuzStart(6, 111), JuzStart(7, 88),
        JuzStart(8, 41), JuzStart(9, 93), JuzStart(11, 6),
        JuzStart(12, 53), JuzStart(15, 1), JuzStart(17, 1),
        JuzStart(18, 75), JuzStart(21, 1), JuzStart(23, 1),
        JuzStart(25, 21), JuzStart(27, 56), JuzStart(29, 46),
        JuzStart(33, 31), JuzStart(36, 28), JuzStart(39, 32),
        JuzStart(41, 47), JuzStart(46, 1), JuzStart(51, 31),
        JuzStart(58, 1), JuzStart(67, 1), JuzStart(78, 1),
    )

    private val juzRanges = surahNames.indices.map { index ->
        val surahId = index + 1
        val first = juzStarts.indexOfLast {
            it.surahId < surahId || (it.surahId == surahId && it.ayah == 1)
        } + 1
        val last = juzStarts.indexOfLast { it.surahId <= surahId } + 1
        first..last
    }

    fun juzRange(surah: Surah): IntRange = juzRanges[surah.id - 1]

    fun surahsInJuz(juz: Int): List<Surah> = surahs.filter { juz in juzRange(it) }

    fun ayahRangeInJuz(surah: Surah, juz: Int): IntRange? {
        if (juz !in juzRange(surah)) return null
        val start = juzStarts[juz - 1]
        val next = juzStarts.getOrNull(juz)
        val first = if (start.surahId == surah.id) start.ayah else 1
        val last = if (next?.surahId == surah.id) next.ayah - 1 else ayahCounts[surah.id - 1]
        return first..last
    }

    private val archiveFileNames = mapOf(
        3 to "\u0627\u0653\u0644 \u0639\u0645\u0631\u0627\u0646",
        5 to "\u0627\u0644\u0645\u0627\u064A\u0654\u062F\u0629",
        6 to "\u0627\u0644\u0627\u0646\u0639\u0627\u0645",
        7 to "\u0627\u0644\u0627\u0654\u0639\u0631\u0627\u0641",
        8 to "\u0627\u0644\u0627\u0654\u0646\u0641\u0627\u0644",
        14 to "\u0627\u0628\u0631\u0627\u0647\u064A\u0645",
        17 to "\u0627\u0644\u0627\u0633\u0631\u0627\u0621",
        21 to "\u0627\u0644\u0627\u0646\u0628\u064A\u0627\u0621",
        23 to "\u0627\u0644\u0645\u0648\u0654\u0645\u0646\u0648\u0646",
        33 to "\u0627\u0644\u0627\u062D\u0632\u0627\u0628",
        34 to "\u0633\u0628\u0627\u0654",
        46 to "\u0627\u0644\u0627\u062D\u0642\u0627\u0641",
        76 to "\u0627\u0644\u0627\u0655\u0646\u0633\u0627\u0646",
        78 to "\u0627\u0644\u0646\u0628\u0627\u0654",
        82 to "\u0627\u0644\u0627\u0655\u0646\u0641\u0637\u0627\u0631",
        87 to "\u0627\u0644\u0627\u0654\u0639\u0644\u0649",
        112 to "\u0627\u0644\u0627\u0655\u062E\u0644\u0627\u0635"
    )

    val surahs: List<Surah> = surahNames.mapIndexed { index, name ->
        val id = index + 1
        val formattedId = id.toString().padStart(3, '0')
        val archiveFileName = archiveFileNames[id] ?: name
        Surah(
            id = id,
            name = name,
            url = "${AUDIO_BASE_URL}${formattedId}.mp3",
            revelationType = revelationTypes[index],
            juz = juzRanges[index].first,
            cacheKey = "${ARCHIVE_BASE_URL}${formattedId}-\u0633\u0648\u0631\u0629 ${archiveFileName}.mp3"
        )
    }
}

