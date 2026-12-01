package com.manara.studyorganizer.data

import android.content.Context
import com.manara.studyorganizer.utils.ArabicNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

data class BookEntry(
    val id: String,
    val fileName: String,
    val title: String,
    val normTitle: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sizeMb: Double,
    val source: String // "contents" | "release" | "local"
)

data class BookDownloadProgress(
    val bookId: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val percent: Int
)

enum class BooksSyncStatus {
    IDLE,
    SUCCESS,
    OFFLINE,
    RATE_LIMITED,
    ERROR
}

data class BooksFetchResult(
    val books: List<BookEntry>,
    val status: BooksSyncStatus
)

object BooksRepository {
    const val BOOKS_REPO_NAME = "moma1mister-wq/books"
    const val BOOKS_REPO_URL = "https://github.com/moma1mister-wq/books"
    private const val BOOKS_CONTENTS_API = "https://api.github.com/repos/moma1mister-wq/books/contents"
    private const val BOOKS_RELEASES_API = "https://api.github.com/repos/moma1mister-wq/books/releases"
    private const val CACHE_FILE_NAME = "books_repo_cache.json"

    private val _downloads = MutableStateFlow<Map<String, BookDownloadProgress>>(emptyMap())
    val downloads: StateFlow<Map<String, BookDownloadProgress>> = _downloads

    private val cancelFlags = ConcurrentHashMap<String, AtomicBoolean>()

    fun cleanBookTitle(fileName: String): String {
        val noExt = fileName.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
        return noExt.replace('_', ' ').replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifEmpty { fileName }
    }

    private fun stableFileKey(fileName: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(fileName.lowercase(Locale.US).toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun booksDir(context: Context): File =
        File(context.filesDir, "downloaded_books").apply { mkdirs() }

    private fun bookFile(context: Context, bookId: String): File =
        File(booksDir(context), "$bookId.pdf")

    private fun partFile(context: Context, bookId: String): File =
        File(booksDir(context), "$bookId.pdf.part")

    fun isBookDownloaded(context: Context, bookId: String): Boolean {
        val f = bookFile(context, bookId)
        return f.exists() && f.length() > 0L
    }

    fun getDownloadedBookFile(context: Context, bookId: String): File? {
        val f = bookFile(context, bookId)
        return if (f.exists() && f.length() > 0L) f else null
    }

    fun deleteDownloadedBook(context: Context, bookId: String): Boolean {
        cancelDownload(bookId)
        partFile(context, bookId).delete()
        return bookFile(context, bookId).delete()
    }

    fun loadAll(context: Context): List<BookEntry> = loadCachedBooks(context)

    fun loadCachedBooks(context: Context): List<BookEntry> {
        val cacheFile = File(context.filesDir, CACHE_FILE_NAME)
        val cached = mutableListOf<BookEntry>()
        if (cacheFile.exists()) {
            try {
                val arr = JSONArray(cacheFile.readText(Charsets.UTF_8))
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val fileName = o.getString("fileName")
                    val title = o.optString("title", cleanBookTitle(fileName))
                    val sizeBytes = o.optLong("sizeBytes", 0L)
                    cached.add(
                        BookEntry(
                            id = o.optString("id", stableFileKey(fileName)),
                            fileName = fileName,
                            title = title,
                            normTitle = ArabicNormalizer.normalize(title) + " " + title.lowercase(Locale.US),
                            downloadUrl = o.optString("downloadUrl", ""),
                            sizeBytes = sizeBytes,
                            sizeMb = sizeBytes / (1024.0 * 1024.0),
                            source = o.optString("source", "contents")
                        )
                    )
                }
            } catch (_: Exception) {
            }
        }
        return cached
    }

    private fun saveCachedBooks(context: Context, books: List<BookEntry>) {
        try {
            val arr = JSONArray()
            books.forEach { b ->
                arr.put(JSONObject().apply {
                    put("id", b.id)
                    put("fileName", b.fileName)
                    put("title", b.title)
                    put("downloadUrl", b.downloadUrl)
                    put("sizeBytes", b.sizeBytes)
                    put("source", b.source)
                })
            }
            File(context.filesDir, CACHE_FILE_NAME).writeText(arr.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    suspend fun syncFromGitHub(context: Context): BooksFetchResult = withContext(Dispatchers.IO) {
        val merged = linkedMapOf<String, BookEntry>()
        var networkFailed = false
        var rateLimited = false
        var hardError = false

        // Source 1: /contents (supports root files and nested directories cleanly)
        try {
            fetchContentsRecursive(BOOKS_CONTENTS_API, merged)
        } catch (e: RateLimitException) {
            rateLimited = true
        } catch (e: EmptyRepoException) {
            // Empty repository has 0 files cleanly
        } catch (_: IOException) {
            networkFailed = true
        } catch (_: Exception) {
            hardError = true
        }

        // Source 2: /releases (all release assets ending with .pdf)
        try {
            val relJson = httpGetJson(BOOKS_RELEASES_API)
            val relArr = JSONArray(relJson)
            for (i in 0 until relArr.length()) {
                val relObj = relArr.getJSONObject(i)
                val assets = relObj.optJSONArray("assets") ?: continue
                for (j in 0 until assets.length()) {
                    val a = assets.getJSONObject(j)
                    val name = a.optString("name", "")
                    if (!name.lowercase(Locale.US).endsWith(".pdf")) continue
                    val url = a.optString("browser_download_url", "")
                    if (url.isBlank()) continue
                    val size = a.optLong("size", 0L)
                    val dedupKey = name.lowercase(Locale.US)
                    if (!merged.containsKey(dedupKey)) {
                        val title = cleanBookTitle(name)
                        merged[dedupKey] = BookEntry(
                            id = stableFileKey(name),
                            fileName = name,
                            title = title,
                            normTitle = ArabicNormalizer.normalize(title) + " " + title.lowercase(Locale.US),
                            downloadUrl = url,
                            sizeBytes = size,
                            sizeMb = size / (1024.0 * 1024.0),
                            source = "release"
                        )
                    }
                }
            }
        } catch (e: RateLimitException) {
            rateLimited = true
        } catch (_: IOException) {
            networkFailed = true
        } catch (_: Exception) {
            hardError = true
        }

        val status = when {
            rateLimited -> BooksSyncStatus.RATE_LIMITED
            networkFailed -> BooksSyncStatus.OFFLINE
            hardError && merged.isEmpty() -> BooksSyncStatus.ERROR
            else -> BooksSyncStatus.SUCCESS
        }

        return@withContext if (status == BooksSyncStatus.SUCCESS) {
            val resultList = merged.values.sortedBy { it.title }
            saveCachedBooks(context, resultList)
            BooksFetchResult(resultList, BooksSyncStatus.SUCCESS)
        } else {
            // Keep existing cached list on offline / rate-limit / error
            BooksFetchResult(loadCachedBooks(context), status)
        }
    }

    private fun fetchContentsRecursive(url: String, out: LinkedHashMap<String, BookEntry>) {
        val raw = httpGetJson(url, treat404AsEmptyRepo = true)
        if (raw.isEmpty()) return
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val type = o.optString("type", "")
            val name = o.optString("name", "")
            if (type == "dir") {
                val subUrl = o.optString("url", "")
                if (subUrl.isNotBlank()) fetchContentsRecursive(subUrl, out)
                continue
            }
            if (type == "file" && name.lowercase(Locale.US).endsWith(".pdf")) {
                val dlUrl = o.optString("download_url", "")
                if (dlUrl.isBlank()) continue
                val size = o.optLong("size", 0L)
                val dedupKey = name.lowercase(Locale.US)
                if (!out.containsKey(dedupKey)) {
                    val title = cleanBookTitle(name)
                    out[dedupKey] = BookEntry(
                        id = stableFileKey(name),
                        fileName = name,
                        title = title,
                        normTitle = ArabicNormalizer.normalize(title) + " " + title.lowercase(Locale.US),
                        downloadUrl = dlUrl,
                        sizeBytes = size,
                        sizeMb = size / (1024.0 * 1024.0),
                        source = "contents"
                    )
                }
            }
        }
    }

    private class RateLimitException : Exception()
    private class EmptyRepoException : Exception()

    private fun httpGetJson(urlStr: String, treat404AsEmptyRepo: Boolean = false): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "StudyOrganizerAndroid/1.0")
        }
        return try {
            val code = conn.responseCode
            when (code) {
                200 -> conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                404 -> if (treat404AsEmptyRepo) "" else throw EmptyRepoException()
                403, 429 -> throw RateLimitException()
                else -> throw IOException("HTTP $code")
            }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadBook(context: Context, book: BookEntry): Boolean = withContext(Dispatchers.IO) {
        if (book.downloadUrl.isBlank()) return@withContext false
        val cancelFlag = AtomicBoolean(false)
        cancelFlags[book.id] = cancelFlag

        val part = partFile(context, book.id)
        val target = bookFile(context, book.id)
        part.delete()

        var conn: HttpURLConnection? = null
        try {
            _downloads.value = _downloads.value + (book.id to BookDownloadProgress(book.id, 0L, book.sizeBytes.coerceAtLeast(1L), 0))
            conn = (URL(book.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 25_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "StudyOrganizerAndroid/1.0")
            }
            if (conn.responseCode !in 200..299) {
                throw IOException("HTTP ${conn.responseCode}")
            }
            val headerLen = conn.contentLengthLong
            val total = if (headerLen > 0L) headerLen else book.sizeBytes

            conn.inputStream.use { input ->
                FileOutputStream(part).use { output ->
                    val buf = ByteArray(32 * 1024)
                    var readTotal = 0L
                    var lastPct = -1
                    while (true) {
                        if (cancelFlag.get()) {
                            throw InterruptedException("Cancelled")
                        }
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        readTotal += n
                        val pct = if (total > 0L) ((readTotal * 100L) / total).toInt().coerceIn(0, 99) else 0
                        if (pct != lastPct || readTotal == total) {
                            lastPct = pct
                            _downloads.value = _downloads.value + (book.id to BookDownloadProgress(book.id, readTotal, total, pct))
                        }
                    }
                    output.flush()
                }
            }
            if (cancelFlag.get()) throw InterruptedException("Cancelled")

            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            true
        } catch (_: Exception) {
            part.delete()
            false
        } finally {
            conn?.disconnect()
            cancelFlags.remove(book.id)
            _downloads.value = _downloads.value - book.id
        }
    }

    fun cancelDownload(bookId: String) {
        cancelFlags[bookId]?.set(true)
    }

    fun search(books: List<BookEntry>, query: String): List<BookEntry> {
        val q = query.trim()
        if (q.isEmpty()) return books
        val nq = ArabicNormalizer.normalize(q)
        val lq = q.lowercase(Locale.US)
        return books.filter {
            it.normTitle.contains(nq) ||
                it.title.lowercase(Locale.US).contains(lq) ||
                it.fileName.lowercase(Locale.US).contains(lq)
        }
    }

    fun calculateStoredBooksMb(context: Context): Double {
        var bytes = 0L
        booksDir(context).walkTopDown().forEach {
            if (it.isFile && it.name.endsWith(".pdf")) bytes += it.length()
        }
        return bytes / (1024.0 * 1024.0)
    }

    fun countDownloadedBooks(context: Context): Int {
        return booksDir(context).listFiles()?.count { it.isFile && it.name.endsWith(".pdf") && it.length() > 0L } ?: 0
    }
}
