package com.manara.studyorganizer.data

import android.content.Context
import com.manara.studyorganizer.utils.ArabicNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    val source: String, // "contents" | "release" | "local"
    val remoteVersionTag: String = "",
    val isDownloadedLocally: Boolean = false,
    val hasRemoteUpdate: Boolean = false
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

data class BooksUiState(
    val books: List<BookEntry> = emptyList(),
    val downloadedBooks: List<BookEntry> = emptyList(),
    val syncStatus: BooksSyncStatus = BooksSyncStatus.IDLE,
    val isRefreshing: Boolean = false,
    val contentsCount: Int = 0,
    val releasesCount: Int = 0
)

object BooksRepository {
    const val BOOKS_REPO_NAME = "moma1mister-wq/books"
    const val BOOKS_REPO_URL = "https://github.com/moma1mister-wq/books"
    private const val BOOKS_CONTENTS_API = "https://api.github.com/repos/moma1mister-wq/books/contents"
    private const val BOOKS_RELEASES_API = "https://api.github.com/repos/moma1mister-wq/books/releases?per_page=100"
    private const val CACHE_FILE_NAME = "books_repo_cache.json"
    private const val CONTENTS_CACHE_FILE = "books_contents_cache.json"
    private const val CONTENTS_ETAG_FILE = "books_contents_etag.txt"
    private const val RELEASES_CACHE_FILE = "books_releases_cache.json"
    private const val RELEASES_ETAG_FILE = "books_releases_etag.txt"
    private const val DOWNLOADED_META_FILE = "downloaded_books_meta.json"

    private val _downloads = MutableStateFlow<Map<String, BookDownloadProgress>>(emptyMap())
    val downloads: StateFlow<Map<String, BookDownloadProgress>> = _downloads

    private val _uiState = MutableStateFlow(BooksUiState())
    val uiState: StateFlow<BooksUiState> = _uiState

    private val syncMutex = Mutex()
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
        removeLocalDownloadMeta(context, bookId)
        val deleted = bookFile(context, bookId).delete()
        refreshLocalUiSnapshot(context)
        return deleted
    }

    fun loadAll(context: Context): List<BookEntry> = loadCachedBooks(context)

    fun loadCachedBooks(context: Context): List<BookEntry> =
        readBookListFile(File(context.filesDir, CACHE_FILE_NAME))

    suspend fun ensureCacheLoaded(context: Context) = withContext(Dispatchers.IO) {
        if (_uiState.value.books.isEmpty() && _uiState.value.downloadedBooks.isEmpty()) {
            val cachedRemote = loadCachedBooks(context)
            publishUiState(
                context = context,
                remoteBooks = cachedRemote,
                status = _uiState.value.syncStatus,
                isRefreshing = _uiState.value.isRefreshing,
                contentsCount = _uiState.value.contentsCount,
                releasesCount = _uiState.value.releasesCount
            )
        } else {
            refreshLocalUiSnapshot(context)
        }
    }

    suspend fun refreshLocalDownloads(context: Context) = withContext(Dispatchers.IO) {
        refreshLocalUiSnapshot(context)
    }

    private fun refreshLocalUiSnapshot(context: Context) {
        val current = _uiState.value
        val remoteBase = if (current.books.isNotEmpty()) current.books else loadCachedBooks(context)
        publishUiState(
            context = context,
            remoteBooks = remoteBase,
            status = current.syncStatus,
            isRefreshing = current.isRefreshing,
            contentsCount = current.contentsCount,
            releasesCount = current.releasesCount
        )
    }

    private fun publishUiState(
        context: Context,
        remoteBooks: List<BookEntry>,
        status: BooksSyncStatus,
        isRefreshing: Boolean,
        contentsCount: Int,
        releasesCount: Int
    ) {
        val (enrichedRemote, downloadedList) = enrichWithLocalDownloads(context, remoteBooks)
        _uiState.value = BooksUiState(
            books = enrichedRemote,
            downloadedBooks = downloadedList,
            syncStatus = status,
            isRefreshing = isRefreshing,
            contentsCount = contentsCount,
            releasesCount = releasesCount
        )
    }

    private data class LocalDownloadMeta(
        val id: String,
        val fileName: String,
        val title: String,
        val expectedSizeBytes: Long,
        val savedFileLength: Long,
        val remoteVersionTag: String,
        val source: String
    )

    private fun readLocalDownloadMetaMap(context: Context): LinkedHashMap<String, LocalDownloadMeta> {
        val out = linkedMapOf<String, LocalDownloadMeta>()
        val f = File(context.filesDir, DOWNLOADED_META_FILE)
        if (!f.exists()) return out
        try {
            val arr = JSONArray(f.readText(Charsets.UTF_8))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id", "")
                if (id.isBlank()) continue
                out[id] = LocalDownloadMeta(
                    id = id,
                    fileName = o.optString("fileName", "$id.pdf"),
                    title = o.optString("title", cleanBookTitle(id)),
                    expectedSizeBytes = o.optLong("expectedSizeBytes", 0L),
                    savedFileLength = o.optLong("savedFileLength", 0L),
                    remoteVersionTag = o.optString("remoteVersionTag", ""),
                    source = o.optString("source", "local")
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    private fun writeLocalDownloadMetaMap(context: Context, map: Map<String, LocalDownloadMeta>) {
        try {
            val arr = JSONArray()
            map.values.forEach { m ->
                arr.put(JSONObject().apply {
                    put("id", m.id)
                    put("fileName", m.fileName)
                    put("title", m.title)
                    put("expectedSizeBytes", m.expectedSizeBytes)
                    put("savedFileLength", m.savedFileLength)
                    put("remoteVersionTag", m.remoteVersionTag)
                    put("source", m.source)
                })
            }
            File(context.filesDir, DOWNLOADED_META_FILE).writeText(arr.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    private fun saveLocalDownloadMeta(context: Context, book: BookEntry, diskFileLength: Long) {
        synchronized(this) {
            val map = readLocalDownloadMetaMap(context)
            map[book.id] = LocalDownloadMeta(
                id = book.id,
                fileName = book.fileName,
                title = book.title,
                expectedSizeBytes = book.sizeBytes,
                savedFileLength = diskFileLength,
                remoteVersionTag = book.remoteVersionTag,
                source = book.source
            )
            writeLocalDownloadMetaMap(context, map)
        }
    }

    private fun removeLocalDownloadMeta(context: Context, bookId: String) {
        synchronized(this) {
            val map = readLocalDownloadMetaMap(context)
            if (map.remove(bookId) != null) {
                writeLocalDownloadMetaMap(context, map)
            }
        }
    }

    private fun hasRemoteBookChanged(remote: BookEntry, localMeta: LocalDownloadMeta?, diskSize: Long): Boolean {
        if (localMeta == null) {
            return remote.sizeBytes > 0L && diskSize > 0L && remote.sizeBytes != diskSize
        }
        if (remote.remoteVersionTag.isNotBlank() && localMeta.remoteVersionTag.isNotBlank()) {
            if (remote.remoteVersionTag != localMeta.remoteVersionTag) return true
        }
        if (remote.sizeBytes > 0L) {
            if (localMeta.expectedSizeBytes > 0L && remote.sizeBytes != localMeta.expectedSizeBytes) return true
            if (diskSize > 0L && remote.sizeBytes != diskSize && localMeta.expectedSizeBytes <= 0L) return true
        }
        return false
    }

    private fun enrichWithLocalDownloads(
        context: Context,
        remoteBooks: List<BookEntry>
    ): Pair<List<BookEntry>, List<BookEntry>> {
        val metaMap = readLocalDownloadMetaMap(context)
        val filesOnDisk = booksDir(context).listFiles()
            ?.filter { it.isFile && it.name.endsWith(".pdf") && it.length() > 0L }
            .orEmpty()
        val diskById = filesOnDisk.associateBy { it.name.removeSuffix(".pdf") }

        val remoteEnriched = remoteBooks.map { r ->
            val diskFile = diskById[r.id]
            val localMeta = metaMap[r.id]
            val isDown = diskFile != null
            val hasUpd = isDown && hasRemoteBookChanged(r, localMeta, diskFile?.length() ?: 0L)
            r.copy(isDownloadedLocally = isDown, hasRemoteUpdate = hasUpd)
        }
        val remoteById = remoteEnriched.associateBy { it.id }

        val downloadedList = mutableListOf<BookEntry>()
        diskById.forEach { (id, f) ->
            val fromRemote = remoteById[id]
            if (fromRemote != null) {
                downloadedList.add(fromRemote)
            } else {
                val m = metaMap[id]
                val fileName = m?.fileName ?: f.name
                val title = m?.title ?: cleanBookTitle(fileName)
                val bytes = f.length()
                downloadedList.add(
                    BookEntry(
                        id = id,
                        fileName = fileName,
                        title = title,
                        normTitle = ArabicNormalizer.normalize(title) + " " + title.lowercase(Locale.US),
                        downloadUrl = "",
                        sizeBytes = bytes,
                        sizeMb = bytes / (1024.0 * 1024.0),
                        source = "local",
                        remoteVersionTag = m?.remoteVersionTag.orEmpty(),
                        isDownloadedLocally = true,
                        hasRemoteUpdate = false
                    )
                )
            }
        }
        downloadedList.sortBy { it.title }
        return remoteEnriched to downloadedList
    }

    private fun readBookListFile(file: File): List<BookEntry> {
        val list = mutableListOf<BookEntry>()
        if (!file.exists()) return list
        try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val fileName = o.getString("fileName")
                val title = o.optString("title", cleanBookTitle(fileName))
                val sizeBytes = o.optLong("sizeBytes", 0L)
                list.add(
                    BookEntry(
                        id = o.optString("id", stableFileKey(fileName)),
                        fileName = fileName,
                        title = title,
                        normTitle = ArabicNormalizer.normalize(title) + " " + title.lowercase(Locale.US),
                        downloadUrl = o.optString("downloadUrl", ""),
                        sizeBytes = sizeBytes,
                        sizeMb = sizeBytes / (1024.0 * 1024.0),
                        source = o.optString("source", "contents"),
                        remoteVersionTag = o.optString("remoteVersionTag", "")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    private fun writeBookListFile(file: File, books: List<BookEntry>) {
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
                    put("remoteVersionTag", b.remoteVersionTag)
                })
            }
            file.writeText(arr.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    private fun readTextSafe(file: File): String =
        try { if (file.exists()) file.readText(Charsets.UTF_8).trim() else "" } catch (_: Exception) { "" }

    private fun writeTextSafe(file: File, value: String) {
        try { file.writeText(value, Charsets.UTF_8) } catch (_: Exception) {}
    }

    suspend fun syncFromGitHub(context: Context): BooksFetchResult = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val cur = _uiState.value
            val cachedRemoteInitial = if (cur.books.isNotEmpty()) cur.books else loadCachedBooks(context)
            publishUiState(
                context = context,
                remoteBooks = cachedRemoteInitial,
                status = cur.syncStatus,
                isRefreshing = true,
                contentsCount = cur.contentsCount,
                releasesCount = cur.releasesCount
            )

            var networkFailed = false
            var rateLimited = false
            var hardError = false

            // Source 1: /contents (ETag conditional request on root, recursive subdir walk on 200)
            val contentsCacheFile = File(context.filesDir, CONTENTS_CACHE_FILE)
            val contentsEtagFile = File(context.filesDir, CONTENTS_ETAG_FILE)
            val contentsList: List<BookEntry> = try {
                val savedEtag = if (contentsCacheFile.exists()) readTextSafe(contentsEtagFile) else ""
                when (val resp = httpGetWithETag(BOOKS_CONTENTS_API, savedEtag, treat404AsEmptyRepo = true)) {
                    is HttpEtagResult.NotModified -> readBookListFile(contentsCacheFile)
                    is HttpEtagResult.Ok -> {
                        val map = linkedMapOf<String, BookEntry>()
                        parseContentsArrayRecursive(resp.body, map)
                        val list = map.values.toList()
                        writeBookListFile(contentsCacheFile, list)
                        if (resp.etag.isNotBlank()) writeTextSafe(contentsEtagFile, resp.etag)
                        list
                    }
                    is HttpEtagResult.Empty404 -> {
                        writeBookListFile(contentsCacheFile, emptyList())
                        emptyList()
                    }
                }
            } catch (_: RateLimitException) {
                rateLimited = true
                readBookListFile(contentsCacheFile)
            } catch (_: IOException) {
                networkFailed = true
                readBookListFile(contentsCacheFile)
            } catch (_: Exception) {
                hardError = true
                readBookListFile(contentsCacheFile)
            }

            // Source 2: /releases?per_page=100 (ETag conditional request)
            val releasesCacheFile = File(context.filesDir, RELEASES_CACHE_FILE)
            val releasesEtagFile = File(context.filesDir, RELEASES_ETAG_FILE)
            val releasesList: List<BookEntry> = try {
                val savedEtag = if (releasesCacheFile.exists()) readTextSafe(releasesEtagFile) else ""
                when (val resp = httpGetWithETag(BOOKS_RELEASES_API, savedEtag, treat404AsEmptyRepo = true)) {
                    is HttpEtagResult.NotModified -> readBookListFile(releasesCacheFile)
                    is HttpEtagResult.Ok -> {
                        val list = parseReleasesJson(resp.body)
                        writeBookListFile(releasesCacheFile, list)
                        if (resp.etag.isNotBlank()) writeTextSafe(releasesEtagFile, resp.etag)
                        list
                    }
                    is HttpEtagResult.Empty404 -> {
                        writeBookListFile(releasesCacheFile, emptyList())
                        emptyList()
                    }
                }
            } catch (_: RateLimitException) {
                rateLimited = true
                readBookListFile(releasesCacheFile)
            } catch (_: IOException) {
                networkFailed = true
                readBookListFile(releasesCacheFile)
            } catch (_: Exception) {
                hardError = true
                readBookListFile(releasesCacheFile)
            }

            val merged = linkedMapOf<String, BookEntry>()
            contentsList.forEach { b ->
                val k = b.fileName.lowercase(Locale.US)
                if (!merged.containsKey(k)) merged[k] = b
            }
            releasesList.forEach { b ->
                val k = b.fileName.lowercase(Locale.US)
                if (!merged.containsKey(k)) merged[k] = b
            }

            val status = when {
                rateLimited -> BooksSyncStatus.RATE_LIMITED
                networkFailed -> BooksSyncStatus.OFFLINE
                hardError && merged.isEmpty() -> BooksSyncStatus.ERROR
                else -> BooksSyncStatus.SUCCESS
            }

            val finalRemote = if (status == BooksSyncStatus.SUCCESS) {
                val sorted = merged.values.sortedBy { it.title }
                writeBookListFile(File(context.filesDir, CACHE_FILE_NAME), sorted)
                sorted
            } else {
                loadCachedBooks(context)
            }

            publishUiState(
                context = context,
                remoteBooks = finalRemote,
                status = status,
                isRefreshing = false,
                contentsCount = contentsList.size,
                releasesCount = releasesList.size
            )
            BooksFetchResult(_uiState.value.books, status)
        }
    }

    private fun parseContentsArrayRecursive(rawJson: String, out: LinkedHashMap<String, BookEntry>) {
        if (rawJson.isBlank()) return
        val arr = JSONArray(rawJson)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val type = o.optString("type", "")
            val name = o.optString("name", "")
            if (type == "dir") {
                val subUrl = o.optString("url", "")
                if (subUrl.isNotBlank()) {
                    when (val subResp = httpGetWithETag(subUrl, savedETag = "", treat404AsEmptyRepo = true)) {
                        is HttpEtagResult.Ok -> parseContentsArrayRecursive(subResp.body, out)
                        else -> Unit
                    }
                }
                continue
            }
            if (type == "file" && name.lowercase(Locale.US).endsWith(".pdf")) {
                val dlUrl = o.optString("download_url", "")
                if (dlUrl.isBlank()) continue
                val size = o.optLong("size", 0L)
                val sha = o.optString("sha", "")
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
                        source = "contents",
                        remoteVersionTag = sha
                    )
                }
            }
        }
    }

    private fun parseReleasesJson(relJson: String): List<BookEntry> {
        if (relJson.isBlank()) return emptyList()
        val list = mutableListOf<BookEntry>()
        val seen = HashSet<String>()
        val relArr = JSONArray(relJson)
        for (i in 0 until relArr.length()) {
            val relObj = relArr.getJSONObject(i)
            val relTag = relObj.optString("tag_name", "")
            val assets = relObj.optJSONArray("assets") ?: continue
            for (j in 0 until assets.length()) {
                val a = assets.getJSONObject(j)
                val name = a.optString("name", "")
                if (!name.lowercase(Locale.US).endsWith(".pdf")) continue
                val url = a.optString("browser_download_url", "")
                if (url.isBlank()) continue
                val key = name.lowercase(Locale.US)
                if (!seen.add(key)) continue
                val size = a.optLong("size", 0L)
                val verTag = "$relTag#${a.optString("updated_at", a.optString("id", ""))}"
                val title = cleanBookTitle(name)
                list.add(
                    BookEntry(
                        id = stableFileKey(name),
                        fileName = name,
                        title = title,
                        normTitle = ArabicNormalizer.normalize(title) + " " + title.lowercase(Locale.US),
                        downloadUrl = url,
                        sizeBytes = size,
                        sizeMb = size / (1024.0 * 1024.0),
                        source = "release",
                        remoteVersionTag = verTag
                    )
                )
            }
        }
        return list
    }

    private sealed class HttpEtagResult {
        data class Ok(val body: String, val etag: String) : HttpEtagResult()
        data object NotModified : HttpEtagResult()
        data object Empty404 : HttpEtagResult()
    }

    private class RateLimitException : Exception()

    private fun httpGetWithETag(
        urlStr: String,
        savedETag: String,
        treat404AsEmptyRepo: Boolean = false
    ): HttpEtagResult {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            requestMethod = "GET"
            useCaches = false
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "StudyOrganizerAndroid/1.0")
            if (savedETag.isNotBlank()) {
                setRequestProperty("If-None-Match", savedETag)
            }
        }
        return try {
            when (val code = conn.responseCode) {
                200 -> {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val etag = conn.getHeaderField("ETag")?.trim().orEmpty()
                    HttpEtagResult.Ok(body, etag)
                }
                304 -> HttpEtagResult.NotModified
                404 -> if (treat404AsEmptyRepo) HttpEtagResult.Empty404 else throw IOException("HTTP 404")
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
            saveLocalDownloadMeta(context, book, target.length())
            refreshLocalUiSnapshot(context)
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
