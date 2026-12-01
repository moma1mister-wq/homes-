package com.manara.studyorganizer.data

import android.content.Context
import android.util.LruCache
import com.manara.studyorganizer.R
import com.manara.studyorganizer.utils.AppLocale
import com.manara.studyorganizer.utils.ArabicNormalizer
import org.json.JSONObject

data class SurahMeta(
    val id: Int,
    val name: String,
    val norm: String,
    val type: String,
    val count: Int,
    val startPage: Int
)

data class JuzMeta(val id: Int, val surah: Int, val ayah: Int, val page: Int)
data class HizbMeta(val id: Int, val surah: Int, val ayah: Int, val page: Int)

data class QuranVerse(
    val surah: Int,
    val ayah: Int,
    val page: Int,
    val juz: Int,
    val hizb: Int,
    val text: String,
    val norm: String
)

data class MushafWordToken(
    val text: String,
    val isEnd: Boolean,
    val surah: Int,
    val ayah: Int,
    val hizb: Int
)

data class MushafLine(
    val lineNumber: Int,
    val words: List<MushafWordToken>
)

data class MushafSurahHeader(
    val surahId: Int,
    val headerLine: Int,
    val basmalahLine: Int
)

data class MushafHizbStart(
    val hizb: Int,
    val lineNumber: Int,
    val surah: Int,
    val ayah: Int
)

data class MushafPageData(
    val page: Int,
    val juz: Int,
    val hizb: Int,
    val surahHeaders: List<MushafSurahHeader>,
    val hizbStarts: List<MushafHizbStart>,
    val lines: Map<Int, MushafLine>,
    val primarySurahId: Int
)

data class QuranMetaBundle(
    val surahs: List<SurahMeta>,
    val juzs: List<JuzMeta>,
    val hizbs: List<HizbMeta>
)

data class QuranSearchResult(
    val surah: Int,
    val ayah: Int,
    val page: Int,
    val text: String
)

object QuranRepository {
    @Volatile
    private var cachedMeta: QuranMetaBundle? = null

    @Volatile
    private var cachedVerses: List<QuranVerse>? = null

    private val pageCache = LruCache<Int, MushafPageData>(8)

    fun loadMeta(context: Context): QuranMetaBundle {
        cachedMeta?.let { return it }
        synchronized(this) {
            cachedMeta?.let { return it }
            val raw = context.assets.open("data/quran_meta.json").bufferedReader().use { it.readText() }
            val root = JSONObject(raw)

            val surahsArr = root.getJSONArray("surahs")
            val surahs = (0 until surahsArr.length()).map { i ->
                val o = surahsArr.getJSONObject(i)
                SurahMeta(
                    id = o.getInt("id"),
                    name = o.getString("name"),
                    norm = o.getString("norm"),
                    type = o.getString("type"),
                    count = o.getInt("count"),
                    startPage = o.getInt("startPage")
                )
            }

            val juzArr = root.getJSONArray("juzs")
            val juzs = (0 until juzArr.length()).map { i ->
                val o = juzArr.getJSONObject(i)
                JuzMeta(o.getInt("id"), o.getInt("s"), o.getInt("a"), o.getInt("p"))
            }

            val hizbArr = root.getJSONArray("hizbs")
            val hizbs = (0 until hizbArr.length()).map { i ->
                val o = hizbArr.getJSONObject(i)
                HizbMeta(o.getInt("id"), o.getInt("s"), o.getInt("a"), o.getInt("p"))
            }

            val bundle = QuranMetaBundle(surahs = surahs, juzs = juzs, hizbs = hizbs)
            cachedMeta = bundle
            return bundle
        }
    }

    fun getPageData(context: Context, pageNumber: Int): MushafPageData {
        val safePage = pageNumber.coerceIn(1, 604)
        pageCache.get(safePage)?.let { return it }

        val raw = context.assets.open("quran_pages/p$safePage.json").bufferedReader().use { it.readText() }
        val o = JSONObject(raw)

        val shArr = o.getJSONArray("sh")
        val headers = (0 until shArr.length()).map { i ->
            val a = shArr.getJSONArray(i)
            MushafSurahHeader(a.getInt(0), a.getInt(1), a.getInt(2))
        }

        val hsArr = o.getJSONArray("hs")
        val hizbStarts = (0 until hsArr.length()).map { i ->
            val a = hsArr.getJSONArray(i)
            MushafHizbStart(a.getInt(0), a.getInt(1), a.getInt(2), a.getInt(3))
        }

        val linesMap = linkedMapOf<Int, MushafLine>()
        val lArr = o.getJSONArray("l")
        var primarySurah = headers.firstOrNull()?.surahId ?: 1
        for (i in 0 until lArr.length()) {
            val lPair = lArr.getJSONArray(i)
            val lineNum = lPair.getInt(0)
            val wArr = lPair.getJSONArray(1)
            val words = ArrayList<MushafWordToken>(wArr.length())
            for (j in 0 until wArr.length()) {
                val wt = wArr.getJSONArray(j)
                val token = MushafWordToken(
                    text = wt.getString(0),
                    isEnd = wt.getInt(1) == 1,
                    surah = wt.getInt(2),
                    ayah = wt.getInt(3),
                    hizb = wt.getInt(4)
                )
                if (i == 0 && j == 0) {
                    primarySurah = token.surah
                }
                words.add(token)
            }
            linesMap[lineNum] = MushafLine(lineNumber = lineNum, words = words)
        }

        val data = MushafPageData(
            page = safePage,
            juz = o.getInt("j"),
            hizb = o.getInt("h"),
            surahHeaders = headers,
            hizbStarts = hizbStarts,
            lines = linesMap,
            primarySurahId = primarySurah
        )
        pageCache.put(safePage, data)
        return data
    }

    private fun loadAllVersesLazy(context: Context): List<QuranVerse> {
        cachedVerses?.let { return it }
        synchronized(this) {
            cachedVerses?.let { return it }
            val raw = context.assets.open("data/quran_madani.json").bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            val versesArr = root.getJSONArray("verses")
            val verses = ArrayList<QuranVerse>(versesArr.length())
            for (i in 0 until versesArr.length()) {
                val o = versesArr.getJSONObject(i)
                verses.add(
                    QuranVerse(
                        surah = o.getInt("s"),
                        ayah = o.getInt("a"),
                        page = o.getInt("p"),
                        juz = o.getInt("j"),
                        hizb = o.getInt("h"),
                        text = o.getString("t"),
                        norm = o.getString("n")
                    )
                )
            }
            cachedVerses = verses
            return verses
        }
    }

    fun search(context: Context, meta: QuranMetaBundle, rawQuery: String): List<QuranSearchResult> {
        val locCtx = AppLocale.localizedContext(context)
        val isAr = AppLocale.resolveIsArabic(locCtx)
        val q = rawQuery.trim()
        if (q.isEmpty()) return emptyList()

        // 1. Page number (e.g. "312" or "ص 312" or "صفحة 312" or "page 312")
        val pageMatch = Regex("^(?:صفحة|ص|page|p\\.? )\\s*(\\d{1,3})$|^(?:صفحة|ص|page)?\\s*(\\d{1,3})$", RegexOption.IGNORE_CASE).matchEntire(q)
        if (pageMatch != null) {
            val n = (pageMatch.groupValues[1].ifEmpty { pageMatch.groupValues[2] }).toIntOrNull()
            if (n != null && n in 1..604) {
                val pData = getPageData(context, n)
                val firstTok = pData.lines.values.firstOrNull()?.words?.firstOrNull()
                val sName = meta.surahs.firstOrNull { it.id == (firstTok?.surah ?: pData.primarySurahId) }?.name.orEmpty()
                val linePreview = pData.lines.values.firstOrNull()?.words?.joinToString(" ") { it.text }.orEmpty()
                val pageBadge = locCtx.getString(R.string.quran_page_badge, n)
                val prefix = if (isAr) "$pageBadge • سورة $sName — $linePreview" else "$pageBadge • Surah $sName — $linePreview"
                return listOf(
                    QuranSearchResult(
                        surah = firstTok?.surah ?: pData.primarySurahId,
                        ayah = firstTok?.ayah ?: 1,
                        page = n,
                        text = prefix
                    )
                )
            }
        }

        // 2. Juz number
        val juzMatch = Regex("^(?:جزء|الجزء|juz)\\s*(\\d{1,2})$", RegexOption.IGNORE_CASE).matchEntire(q)
        if (juzMatch != null) {
            val n = juzMatch.groupValues[1].toIntOrNull()
            val jm = meta.juzs.firstOrNull { it.id == n }
            if (jm != null) {
                val sName = meta.surahs.firstOrNull { it.id == jm.surah }?.name.orEmpty()
                val juzLbl = locCtx.getString(R.string.quran_juz_item, jm.id)
                val label = if (isAr) "$juzLbl • سورة $sName (${jm.surah}:${jm.ayah})" else "$juzLbl • Surah $sName (${jm.surah}:${jm.ayah})"
                return listOf(
                    QuranSearchResult(jm.surah, jm.ayah, jm.page, label)
                )
            }
        }

        // 3. Hizb number
        val hizbMatch = Regex("^(?:حزب|الحزب|hizb)\\s*(\\d{1,2})$", RegexOption.IGNORE_CASE).matchEntire(q)
        if (hizbMatch != null) {
            val n = hizbMatch.groupValues[1].toIntOrNull()
            val hm = meta.hizbs.firstOrNull { it.id == n }
            if (hm != null) {
                val sName = meta.surahs.firstOrNull { it.id == hm.surah }?.name.orEmpty()
                val hizbLbl = locCtx.getString(R.string.quran_hizb_item, hm.id)
                val label = if (isAr) "$hizbLbl • سورة $sName (${hm.surah}:${hm.ayah})" else "$hizbLbl • Surah $sName (${hm.surah}:${hm.ayah})"
                return listOf(
                    QuranSearchResult(hm.surah, hm.ayah, hm.page, label)
                )
            }
        }

        // 4. Surah:Ayah (e.g. "2:255" or "20:1")
        val colonMatch = Regex("^(\\d{1,3})[:\\-](\\d{1,3})$").matchEntire(q)
        if (colonMatch != null) {
            val s = colonMatch.groupValues[1].toIntOrNull()
            val a = colonMatch.groupValues[2].toIntOrNull()
            if (s != null && a != null) {
                val all = loadAllVersesLazy(context)
                return all.filter { it.surah == s && it.ayah == a }
                    .map { QuranSearchResult(it.surah, it.ayah, it.page, it.text) }
            }
        }

        // 5. Bilingual Surah name (AR/EN) + word search
        val nq = ArabicNormalizer.normalize(q)
        val surahHits = meta.surahs.filter {
            AppLocale.matchesBilingual(q, it.name, AppLocale.surahSearchAliases(it.id), AppLocale.surahTypeLabel(locCtx, it.type))
        }
        val surahResults = if (q.length >= 2) {
            surahHits.map { s ->
                val tLabel = AppLocale.surahTypeLabel(locCtx, s.type)
                val desc = if (isAr) "بداية سورة ${s.name} ($tLabel • ${s.count} آية)"
                else "Start of Surah ${s.name} ($tLabel • ${s.count} Ayahs)"
                QuranSearchResult(s.id, 1, s.startPage, desc)
            }
        } else emptyList()

        val all = loadAllVersesLazy(context)
        val wordResults = if (nq.isNotEmpty()) {
            all.filter { it.norm.contains(nq) }
                .take(120)
                .map { QuranSearchResult(it.surah, it.ayah, it.page, it.text) }
        } else emptyList()

        return (surahResults + wordResults).distinctBy { it.page * 100000 + it.surah * 1000 + it.ayah }.take(150)
    }
}
