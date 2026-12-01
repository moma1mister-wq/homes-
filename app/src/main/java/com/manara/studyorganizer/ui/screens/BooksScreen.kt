package com.manara.studyorganizer.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.manara.studyorganizer.R
import com.manara.studyorganizer.data.BookEntry
import com.manara.studyorganizer.data.BooksRepository
import com.manara.studyorganizer.data.BooksSyncStatus
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.ui.theme.Emerald100
import com.manara.studyorganizer.ui.theme.Emerald400
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Indigo600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.Purple900
import com.manara.studyorganizer.ui.theme.Rose500
import com.manara.studyorganizer.ui.theme.Slate500
import com.manara.studyorganizer.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale

private tailrec fun Context.findBooksActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findBooksActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BooksScreen(
    db: StudyDatabaseHelper,
    initialSubTab: String = "library", // "library" | "plan" | "verify" | "log"
    initialVerifyPlanId: String? = null,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val booksUi by BooksRepository.uiState.collectAsState()
    val books = booksUi.books
    val downloadedBooks = booksUi.downloadedBooks
    val syncStatus = booksUi.syncStatus
    val isRefreshing = booksUi.isRefreshing

    var booksSubTab by remember(initialSubTab) { mutableStateOf(initialSubTab) }
    var libraryFilterTab by remember { mutableStateOf("all") } // "all" | "downloads"
    var verifyPlanId by remember(initialVerifyPlanId) { mutableStateOf(initialVerifyPlanId) }
    var searchQuery by remember { mutableStateOf("") }
    var manualSyncError by remember { mutableStateOf(false) }
    val activeDownloads by BooksRepository.downloads.collectAsState()

    var openingBook by remember { mutableStateOf<Pair<BookEntry, Int>?>(null) }

    fun triggerSync() {
        scope.launch {
            manualSyncError = false
            BooksRepository.syncFromGitHub(context)
        }
    }

    LaunchedEffect(Unit) {
        BooksRepository.ensureCacheLoaded(context)
        BooksRepository.syncFromGitHub(context)
    }

    val lifecycleOwner = remember(context) { context.findBooksActivity() as? LifecycleOwner }
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose {}
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { BooksRepository.syncFromGitHub(context) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val activeBook = openingBook
    if (activeBook != null) {
        NativePdfReaderView(
            book = activeBook.first,
            initialPageZeroBased = (activeBook.second - 1).coerceAtLeast(0),
            db = db,
            onClose = { openingBook = null }
        )
        return
    }

    val visibleBase = remember(books, downloadedBooks, libraryFilterTab) {
        if (libraryFilterTab == "downloads") downloadedBooks else books
    }
    val filteredBooks = remember(visibleBase, searchQuery) {
        BooksRepository.search(visibleBase, searchQuery)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(stringResource(R.string.books_title), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            text = "${books.size} ${stringResource(R.string.books_unit)} • ${downloadedBooks.size} ${stringResource(R.string.books_downloaded_unit)}",
                            fontSize = 12.sp,
                            color = Emerald600,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Purple100)
                                .clickable { triggerSync() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Purple700, modifier = Modifier.size(19.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onOpenSettings() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = Emerald600, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "library" to stringResource(R.string.books_tab_library),
                        "plan" to stringResource(R.string.books_tab_plan),
                        "verify" to stringResource(R.string.books_tab_verify),
                        "log" to stringResource(R.string.books_tab_log)
                    ).forEach { (key, lbl) ->
                        val sel = booksSubTab == key
                        Surface(
                            shape = CircleShape,
                            color = if (sel) Emerald600 else Purple100,
                            modifier = Modifier.clickable { booksSubTab = key }
                        ) {
                            Text(
                                text = lbl,
                                color = if (sel) White else Purple700,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (booksSubTab == "library") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "all" to "${stringResource(R.string.books_sub_all)} (${books.size})",
                            "downloads" to "${stringResource(R.string.books_sub_downloads)} (${downloadedBooks.size})"
                        ).forEach { (key, lbl) ->
                            val sel = libraryFilterTab == key
                            Surface(
                                shape = CircleShape,
                                color = if (sel) Purple700 else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { libraryFilterTab = key }
                            ) {
                                Text(
                                    text = lbl,
                                    color = if (sel) White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.books_search_hint), fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Purple600) },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val bannerMsg = when {
                        syncStatus == BooksSyncStatus.OFFLINE -> stringResource(R.string.books_status_offline)
                        syncStatus == BooksSyncStatus.RATE_LIMITED -> stringResource(R.string.books_status_rate_limited)
                        syncStatus == BooksSyncStatus.ERROR -> stringResource(R.string.books_status_error)
                        manualSyncError -> stringResource(R.string.books_status_offline)
                        else -> ""
                    }
                    if (bannerMsg.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Purple100.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = bannerMsg,
                                color = Purple700,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (booksSubTab == "plan") {
            ReadingPlanTab(
                db = db,
                catalogBooks = books,
                onStartVerifyForPlan = { plan ->
                    verifyPlanId = plan.id
                    booksSubTab = "verify"
                }
            )
            return
        }
        if (booksSubTab == "verify") {
            ReadingVerificationTab(db = db, initialPlanId = verifyPlanId)
            return
        }
        if (booksSubTab == "log") {
            ReadingLogTab(db = db)
            return
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { triggerSync() },
            modifier = Modifier.fillMaxSize()
        ) {
            if (filteredBooks.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = Purple600, modifier = Modifier.size(38.dp))
                                Text(
                                    text = if (libraryFilterTab == "downloads") {
                                        stringResource(R.string.books_empty_downloads)
                                    } else {
                                        stringResource(R.string.books_empty_repo, BooksRepository.BOOKS_REPO_NAME)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredBooks, key = { it.id }) { book ->
                        val dlProgress = activeDownloads[book.id]
                        val isDownloaded = book.isDownloadedLocally
                        val hasUpdate = isDownloaded && book.hasRemoteUpdate && book.downloadUrl.isNotBlank()
                        val statusLabel = when {
                            dlProgress != null -> stringResource(R.string.books_state_downloading)
                            hasUpdate -> stringResource(R.string.books_badge_update)
                            isDownloaded -> stringResource(R.string.books_state_saved)
                            else -> stringResource(R.string.books_state_not_downloaded)
                        }
                        val statusColor = when {
                            dlProgress != null -> Purple700
                            hasUpdate -> Purple600
                            isDownloaded -> Emerald600
                            else -> Slate500
                        }
                        val sizeText = String.format(Locale.US, "%.2f MB", book.sizeMb)

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp, 62.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Brush.linearGradient(listOf(Purple900, Indigo600))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.MenuBook,
                                            contentDescription = null,
                                            tint = Emerald400
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(book.title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(sizeText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                                            Surface(shape = CircleShape, color = statusColor.copy(alpha = 0.14f)) {
                                                Text(
                                                    text = statusLabel,
                                                    color = statusColor,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (dlProgress != null) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${dlProgress.percent}%",
                                                color = Purple700,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp
                                            )
                                            OutlinedButton(
                                                onClick = { BooksRepository.cancelDownload(book.id) },
                                                shape = CircleShape,
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = null, tint = Rose500, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(stringResource(R.string.action_cancel), color = Rose500, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { (dlProgress.percent / 100f).coerceIn(0f, 1f) },
                                            color = Emerald600,
                                            trackColor = Purple100,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(CircleShape)
                                        )
                                    }
                                } else if (isDownloaded) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                scope.launch(Dispatchers.IO) {
                                                    val startPg = db.getBookLastPage(book.id) + 1
                                                    withContext(Dispatchers.Main) { openingBook = book to startPg }
                                                }
                                            },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(stringResource(R.string.books_action_open), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        if (hasUpdate) {
                                            Button(
                                                onClick = {
                                                    scope.launch {
                                                        val ok = BooksRepository.downloadBook(context, book)
                                                        if (!ok) manualSyncError = true
                                                    }
                                                },
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(containerColor = Purple700)
                                            ) {
                                                Text(stringResource(R.string.books_action_update), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch(Dispatchers.IO) {
                                                    BooksRepository.deleteDownloadedBook(context, book.id)
                                                }
                                            },
                                            shape = CircleShape
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = Rose500, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.books_action_delete_device), color = Rose500, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val ok = BooksRepository.downloadBook(context, book)
                                                if (!ok) manualSyncError = true
                                            }
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.books_action_download), color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NativePdfReaderView(
    book: BookEntry,
    initialPageZeroBased: Int,
    db: StudyDatabaseHelper,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scrollDir by remember { mutableStateOf("horizontal") }
    var defaultZoom by remember { mutableFloatStateOf(1f) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var bookmarks by remember { mutableStateOf<List<Int>>(emptyList()) }
    var showBookmarksBar by remember { mutableStateOf(false) }

    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var missingFile by remember { mutableStateOf(false) }

    LaunchedEffect(book.id) {
        val loaded = withContext(Dispatchers.IO) {
            val file = BooksRepository.getDownloadedBookFile(context, book.id)
            val sd = db.getSectionSetting("books", "scroll_direction", "horizontal")
            val dz = db.getSectionSetting("books", "default_zoom", "1.0").toFloatOrNull() ?: 1f
            val bms = db.getBookBookmarks(book.id)
            val openedPfd = file?.let {
                try { ParcelFileDescriptor.open(it, ParcelFileDescriptor.MODE_READ_ONLY) } catch (_: Exception) { null }
            }
            val openedRenderer = openedPfd?.let {
                try { PdfRenderer(it) } catch (_: Exception) { try { it.close() } catch (_: Exception) {}; null }
            }
            listOf(sd, dz, bms, openedPfd, openedRenderer)
        }
        scrollDir = loaded[0] as String
        defaultZoom = loaded[1] as Float
        zoomScale = defaultZoom
        @Suppress("UNCHECKED_CAST")
        bookmarks = loaded[2] as List<Int>
        pfd = loaded[3] as ParcelFileDescriptor?
        renderer = loaded[4] as PdfRenderer?
        missingFile = renderer == null
    }

    val curRenderer = renderer
    val curPfd = pfd
    DisposableEffect(curRenderer, curPfd) {
        onDispose {
            try { curRenderer?.close() } catch (_: Exception) {}
            try { curPfd?.close() } catch (_: Exception) {}
        }
    }

    if (missingFile) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(book.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(stringResource(R.string.books_not_saved_on_device), fontSize = 13.sp, color = Purple600)
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(onClick = onClose) { Text(stringResource(R.string.action_back)) }
            }
        }
        return
    }
    if (curRenderer == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Emerald600)
        }
        return
    }

    val renderMutex = remember(curRenderer) { Mutex() }
    val pageBitmapCache = remember(book.id) { LruCache<Int, ImageBitmap>(5) }

    val totalPages = curRenderer.pageCount.coerceAtLeast(1)
    val startIdx = initialPageZeroBased.coerceIn(0, totalPages - 1)
    val hPager = rememberPagerState(initialPage = startIdx, pageCount = { totalPages })
    val vPager = rememberPagerState(initialPage = startIdx, pageCount = { totalPages })
    val activePage = if (scrollDir == "vertical") vPager.currentPage else hPager.currentPage

    LaunchedEffect(activePage) {
        withContext(Dispatchers.IO) {
            db.saveBookLastPage(book.id, activePage)
        }
        zoomScale = defaultZoom
        panOffset = Offset.Zero
    }

    val isBookmarked = bookmarks.contains(activePage + 1)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Purple700, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_back), fontWeight = FontWeight.Bold, color = Purple700)
                    }

                    Text(
                        stringResource(R.string.books_page_of, activePage + 1, totalPages),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable { zoomScale = (zoomScale + 0.25f).coerceAtMost(3f) }) {
                            Text("+", color = Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                            zoomScale = (zoomScale - 0.25f).coerceAtLeast(1f)
                            if (zoomScale <= 1.03f) panOffset = Offset.Zero
                        }) {
                            Text("-", color = Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Emerald100)
                                .clickable {
                                    val targetPg = activePage + 1
                                    scope.launch(Dispatchers.IO) {
                                        val updated = db.toggleBookBookmark(book.id, targetPg)
                                        withContext(Dispatchers.Main) { bookmarks = updated }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                tint = Emerald600,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (bookmarks.isNotEmpty()) {
                            Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable { showBookmarksBar = !showBookmarksBar }) {
                                Text("${bookmarks.size}", color = Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }

                if (showBookmarksBar && bookmarks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        bookmarks.forEach { pg ->
                            Surface(
                                shape = CircleShape,
                                color = Emerald100,
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        val target = (pg - 1).coerceIn(0, totalPages - 1)
                                        if (scrollDir == "vertical") vPager.scrollToPage(target)
                                        else hPager.scrollToPage(target)
                                    }
                                    showBookmarksBar = false
                                }
                            ) {
                                Text(
                                    text = stringResource(R.string.books_short_page, pg),
                                    color = Emerald600,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (scrollDir == "vertical") {
                VerticalPager(
                    state = vPager,
                    beyondViewportPageCount = 1,
                    userScrollEnabled = zoomScale <= 1.03f,
                    modifier = Modifier.fillMaxSize()
                ) { idx ->
                    PdfPageBitmapView(
                        renderer = curRenderer,
                        mutex = renderMutex,
                        cache = pageBitmapCache,
                        pageIndex = idx,
                        zoomScale = if (vPager.currentPage == idx) zoomScale else 1f,
                        panOffset = if (vPager.currentPage == idx) panOffset else Offset.Zero,
                        onTransform = { z, p ->
                            zoomScale = (zoomScale * z).coerceIn(1f, 3f)
                            panOffset = if (zoomScale <= 1.03f) Offset.Zero else panOffset + p
                        },
                        onDoubleTap = {
                            if (zoomScale > 1.03f) {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            } else zoomScale = 1.75f
                        }
                    )
                }
            } else {
                HorizontalPager(
                    state = hPager,
                    beyondViewportPageCount = 1,
                    userScrollEnabled = zoomScale <= 1.03f,
                    modifier = Modifier.fillMaxSize()
                ) { idx ->
                    PdfPageBitmapView(
                        renderer = curRenderer,
                        mutex = renderMutex,
                        cache = pageBitmapCache,
                        pageIndex = idx,
                        zoomScale = if (hPager.currentPage == idx) zoomScale else 1f,
                        panOffset = if (hPager.currentPage == idx) panOffset else Offset.Zero,
                        onTransform = { z, p ->
                            zoomScale = (zoomScale * z).coerceIn(1f, 3f)
                            panOffset = if (zoomScale <= 1.03f) Offset.Zero else panOffset + p
                        },
                        onDoubleTap = {
                            if (zoomScale > 1.03f) {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            } else zoomScale = 1.75f
                        }
                    )
                }
            }

            if (zoomScale > 1.03f) {
                Surface(
                    shape = CircleShape,
                    color = Purple700.copy(alpha = 0.9f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clickable {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.ZoomOutMap, contentDescription = null, tint = White, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.action_reset_zoom), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageBitmapView(
    renderer: PdfRenderer,
    mutex: Mutex,
    cache: LruCache<Int, ImageBitmap>,
    pageIndex: Int,
    zoomScale: Float,
    panOffset: Offset,
    onTransform: (Float, Offset) -> Unit,
    onDoubleTap: () -> Unit
) {
    val bmp by produceState<ImageBitmap?>(initialValue = cache.get(pageIndex), renderer, pageIndex) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.Default) {
            cache.get(pageIndex)?.let { return@withContext it }
            mutex.withLock {
                cache.get(pageIndex)?.let { return@withLock it }
                val page = renderer.openPage(pageIndex)
                val targetW = (page.width * 2).coerceIn(720, 1600)
                val ratio = page.height.toFloat() / page.width.coerceAtLeast(1)
                val targetH = (targetW * ratio).toInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                bitmap.asImageBitmap().also { cache.put(pageIndex, it) }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(pageIndex) {
                detectTapGestures(onDoubleTap = { onDoubleTap() })
            }
            .pointerInput(pageIndex, zoomScale > 1.03f) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed >= 2 || zoomScale > 1.03f) {
                            val z = event.calculateZoom()
                            val p = event.calculatePan()
                            if (z != 1f || p != Offset.Zero) {
                                onTransform(z, p)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val image = bmp
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = zoomScale,
                        scaleY = zoomScale,
                        translationX = panOffset.x,
                        translationY = panOffset.y
                    )
            )
        } else {
            CircularProgressIndicator(color = Purple700, modifier = Modifier.size(32.dp))
        }
    }
}
