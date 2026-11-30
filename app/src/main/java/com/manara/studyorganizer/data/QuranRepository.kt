package com.manara.studyorganizer.data

import android.content.Context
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

data class QuranBundle(
    val surahs: List<SurahMeta>,
    val juzs: List<JuzMeta>,
    val hizbs: List<HizbMeta>,
    val verses: List<QuranVerse>,
    val pageMap: Map<Int, List<QuranVerse>>
)

object QuranRepository {
    private var cached: QuranBundle? = null

    fun load(context: Context): QuranBundle {
        cached?.let { return it }
        val raw = context.assets.open("data/quran_madani.json").bufferedReader().use { it.readText() }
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

        val bundle = QuranBundle(
            surahs = surahs,
            juzs = juzs,
            hizbs = hizbs,
            verses = verses,
            pageMap = verses.groupBy { it.page }
        )
        cached = bundle
        return bundle
    }

    fun search(bundle: QuranBundle, rawQuery: String): List<QuranVerse> {
        val q = rawQuery.trim()
        if (q.isEmpty()) return emptyList()

        // 1. Surah:Ayah (e.g. 2:255)
        val colonMatch = Regex("^(\\d{1,3})[:\\-](\\d{1,3})$").matchEntire(q)
        if (colonMatch != null) {
            val s = colonMatch.groupValues[1].toIntOrNull()
            val a = colonMatch.groupValues[2].toIntOrNull()
            if (s != null && a != null) {
                return bundle.verses.filter { it.surah == s && it.ayah == a }
            }
        }

        // 2. Page / Juz / Hizb / Surah Number explicit prefixes or numeric
        val pageMatch = Regex("^(?:صفحة|ص|page)?\\s*(\\d{1,3})$", RegexOption.IGNORE_CASE).matchEntire(q)
        if (pageMatch != null) {
            val n = pageMatch.groupValues[1].toIntOrNull()
            if (n != null && n in 1..604) {
                return bundle.pageMap[n]?.take(1) ?: emptyList()
            }
        }
        val juzMatch = Regex("^(?:جزء|الجزء|juz)\\s*(\\d{1,2})$", RegexOption.IGNORE_CASE).matchEntire(q)
        if (juzMatch != null) {
            val n = juzMatch.groupValues[1].toIntOrNull()
            val jm = bundle.juzs.firstOrNull { it.id == n }
            if (jm != null) return bundle.verses.filter { it.surah == jm.surah && it.ayah == jm.ayah }.take(1)
        }
        val hizbMatch = Regex("^(?:حزب|الحزب|hizb)\\s*(\\d{1,2})$", RegexOption.IGNORE_CASE).matchEntire(q)
        if (hizbMatch != null) {
            val n = hizbMatch.groupValues[1].toIntOrNull()
            val hm = bundle.hizbs.firstOrNull { it.id == n }
            if (hm != null) return bundle.verses.filter { it.surah == hm.surah && it.ayah == hm.ayah }.take(1)
        }

        // 3. Surah name match -> jump to Surah start or return matches
        val nq = ArabicNormalizer.normalize(q)
        val surahHits = bundle.surahs.filter { it.norm.contains(nq) }
        val surahFirstVerses = if (nq.length >= 2 && surahHits.isNotEmpty()) {
            surahHits.mapNotNull { s -> bundle.verses.firstOrNull { it.surah == s.id && it.ayah == 1 } }
        } else emptyList()

        // 4. Word / partial word across all 6236 verses
        val wordHits = bundle.verses.filter { it.norm.contains(nq) }
        return (surahFirstVerses + wordHits).distinctBy { it.surah * 1000 + it.ayah }.take(150)
    }
}
