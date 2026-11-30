package com.manara.studyorganizer.data

import android.content.Context
import com.manara.studyorganizer.utils.ArabicNormalizer
import org.json.JSONArray
import java.io.File

data class BookTextSnippet(val page: Int, val norm: String, val preview: String)

data class BookEntry(
    val id: String,
    val title: String,
    val normTitle: String,
    val category: String,
    val subcategory: String,
    val relPath: String,
    val ext: String,
    val sizeMb: Double,
    val pages: Int,
    val hasText: Boolean,
    val textPages: List<BookTextSnippet>
)

data class BookSearchHit(
    val book: BookEntry,
    val matchedPage: Int = 1,
    val matchedSnippet: String = ""
)

object BooksRepository {
    private var cached: List<BookEntry>? = null

    fun loadAll(context: Context): List<BookEntry> {
        cached?.let { return it }
        val raw = context.assets.open("data/books_catalog.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(raw)
        val list = ArrayList<BookEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val tpArr = o.optJSONArray("textPages")
            val snippets = if (tpArr != null) {
                (0 until tpArr.length()).map { j ->
                    val tp = tpArr.getJSONObject(j)
                    BookTextSnippet(
                        page = tp.getInt("p"),
                        norm = tp.getString("n"),
                        preview = tp.optString("s", "")
                    )
                }
            } else emptyList()

            list.add(
                BookEntry(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    normTitle = o.getString("normTitle"),
                    category = o.getString("category"),
                    subcategory = o.optString("subcategory", ""),
                    relPath = o.getString("relPath"),
                    ext = o.getString("ext"),
                    sizeMb = o.getDouble("sizeMb"),
                    pages = o.optInt("pages", 0),
                    hasText = o.optBoolean("hasText", false),
                    textPages = snippets
                )
            )
        }
        cached = list
        return list
    }

    fun search(books: List<BookEntry>, query: String): List<BookSearchHit> {
        val nq = ArabicNormalizer.normalize(query)
        if (nq.isEmpty()) return books.map { BookSearchHit(it) }

        val hits = mutableListOf<BookSearchHit>()
        books.forEach { b ->
            val titleOrCatMatch = b.normTitle.contains(nq) ||
                ArabicNormalizer.matches(b.category, query) ||
                ArabicNormalizer.matches(b.subcategory, query)
            val pageHit = b.textPages.firstOrNull { it.norm.contains(nq) }
            if (pageHit != null) {
                hits.add(BookSearchHit(b, pageHit.page, pageHit.preview))
            } else if (titleOrCatMatch) {
                hits.add(BookSearchHit(b, 1, ""))
            }
        }
        return hits
    }

    fun resolveBookFile(context: Context, relPath: String): File? {
        // 1. Check local copied books directory on device
        val localFile = File(context.filesDir, "books/$relPath")
        if (localFile.exists() && localFile.length() > 0) return localFile

        // 2. Check external app storage (Android/data/<pkg>/files/books)
        val extBase = context.getExternalFilesDir(null)
        if (extBase != null) {
            val extFile = File(extBase, "books/$relPath")
            if (extFile.exists() && extFile.length() > 0) return extFile
        }

        // 3. Extract from APK assets/books/ to cacheDir on demand if bundled
        val cacheTarget = File(context.cacheDir, "books_cache/${relPath.hashCode()}.pdf")
        if (cacheTarget.exists() && cacheTarget.length() > 0) return cacheTarget

        return try {
            cacheTarget.parentFile?.mkdirs()
            context.assets.open("books/$relPath").use { input ->
                cacheTarget.outputStream().use { output -> input.copyTo(output) }
            }
            cacheTarget
        } catch (_: Exception) {
            null
        }
    }

    fun calculateStoredBooksMb(context: Context): Double {
        var bytes = 0L
        listOfNotNull(
            File(context.filesDir, "books"),
            File(context.cacheDir, "books_cache"),
            context.getExternalFilesDir(null)?.let { File(it, "books") }
        ).forEach { dir ->
            if (dir.exists()) {
                dir.walkTopDown().forEach { if (it.isFile) bytes += it.length() }
            }
        }
        return bytes / (1024.0 * 1024.0)
    }
}
