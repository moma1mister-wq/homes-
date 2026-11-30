package com.manara.studyorganizer.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manara.studyorganizer.data.BookEntry
import com.manara.studyorganizer.data.BooksRepository
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.ui.theme.Emerald100
import com.manara.studyorganizer.ui.theme.Emerald400
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Indigo600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.Purple900
import com.manara.studyorganizer.ui.theme.White
import kotlinx.coroutines.launch

@Composable
fun BooksScreen(
    db: StudyDatabaseHelper,
    initialSubTab: String = "library", // "library" | "plan" | "verify" | "log"
    initialVerifyPlanId: String? = null,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val books = remember { BooksRepository.loadAll(context) }
    val categories = remember(books) { listOf("الأقسام") + books.map { it.category }.distinct() }
    var booksSubTab by remember(initialSubTab) { mutableStateOf(initialSubTab) }
    var verifyPlanId by remember(initialVerifyPlanId) { mutableStateOf(initialVerifyPlanId) }
    var selectedCategory by remember { mutableStateOf("الأقسام") }
    var searchQuery by remember { mutableStateOf("") }

    var openingBook by remember { mutableStateOf<Pair<BookEntry, Int>?>(null) }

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

    val searchHits = remember(books, selectedCategory, searchQuery) {
        if (searchQuery.isNotBlank()) {
            BooksRepository.search(books, searchQuery)
        } else if (selectedCategory == "الأقسام") {
            emptyList()
        } else {
            books.filter { it.category == selectedCategory }.map { com.manara.studyorganizer.data.BookSearchHit(it) }
        }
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
                        Text("الكتب", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${books.size} كتاب", fontSize = 12.sp, color = Emerald600, fontWeight = FontWeight.Bold)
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "library" to "المكتبة",
                        "plan" to "خطة القراءة",
                        "verify" to "التحقق",
                        "log" to "السجل"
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
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("بحث في الأقسام، أسماء الكتب، ونصوص الصفحات...", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Purple600) },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val sel = cat == selectedCategory && searchQuery.isBlank()
                            Surface(
                                shape = CircleShape,
                                color = if (sel) Purple700 else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable {
                                    searchQuery = ""
                                    selectedCategory = cat
                                }
                            ) {
                                Text(
                                    text = cat,
                                    color = if (sel) White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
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

        if (searchQuery.isBlank() && selectedCategory == "الأقسام") {
            val catGroups = remember(books) { books.groupBy { it.category }.entries.toList() }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(catGroups) { (catName, list) ->
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedCategory = catName }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Purple100),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = Purple700)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(catName, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 2)
                            Text("${list.size} كتاب", fontSize = 12.sp, color = Emerald600, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(searchHits, key = { "${it.book.id}_${it.matchedPage}" }) { hit ->
                    val b = hit.book
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val startPg = if (hit.matchedPage > 1) hit.matchedPage else (db.getBookLastPage(b.id) + 1)
                                openingBook = b to startPg
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp, 72.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(Purple900, Indigo600))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = Emerald400)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (b.subcategory.isNotBlank()) "${b.category} • ${b.subcategory}" else b.category,
                                    fontSize = 11.sp,
                                    color = Emerald600,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(b.title, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
                                if (hit.matchedSnippet.isNotBlank()) {
                                    Text(
                                        text = "ص ${hit.matchedPage}: ${hit.matchedSnippet}",
                                        fontSize = 11.sp,
                                        color = Purple700,
                                        maxLines = 2
                                    )
                                } else {
                                    Text("${b.pages} صفحة • ${b.sizeMb} MB", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    val pdfFile = remember(book.id) { BooksRepository.resolveBookFile(context, book.relPath) }
    val scrollDir = remember { db.getSectionSetting("books", "scroll_direction", "horizontal") }
    val defaultZoom = remember { db.getSectionSetting("books", "default_zoom", "1.0").toFloatOrNull() ?: 1f }
    var zoomScale by remember { mutableFloatStateOf(defaultZoom) }
    var bookmarks by remember { mutableStateOf(db.getBookBookmarks(book.id)) }

    if (pdfFile == null) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(book.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(book.relPath, fontSize = 12.sp, color = Purple600)
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(onClick = onClose) { Text("رجوع") }
            }
        }
        return
    }

    val pfd = remember(pdfFile) { ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY) }
    val renderer = remember(pfd) { PdfRenderer(pfd) }
    DisposableEffect(renderer, pfd) {
        onDispose {
            try { renderer.close() } catch (_: Exception) {}
            try { pfd.close() } catch (_: Exception) {}
        }
    }

    val totalPages = renderer.pageCount.coerceAtLeast(1)
    val startIdx = initialPageZeroBased.coerceIn(0, totalPages - 1)
    val hPager = rememberPagerState(initialPage = startIdx, pageCount = { totalPages })
    val vPager = rememberPagerState(initialPage = startIdx, pageCount = { totalPages })
    val activePage = if (scrollDir == "vertical") vPager.currentPage else hPager.currentPage

    LaunchedEffect(activePage) {
        db.saveBookLastPage(book.id, activePage)
    }

    val isBookmarked = bookmarks.contains(activePage + 1)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onClose) { Text("إغلاق", fontWeight = FontWeight.Bold, color = Purple700) }
                Text("${activePage + 1} / $totalPages", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable { zoomScale = (zoomScale + 0.25f).coerceAtMost(3f) }) {
                        Text("+", color = Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable { zoomScale = (zoomScale - 0.25f).coerceAtLeast(1f) }) {
                        Text("-", color = Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Emerald100)
                            .clickable { bookmarks = db.toggleBookBookmark(book.id, activePage + 1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = Emerald600,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (scrollDir == "vertical") {
            VerticalPager(state = vPager, modifier = Modifier.fillMaxSize()) { idx ->
                PdfPageBitmapView(renderer = renderer, pageIndex = idx, zoomScale = zoomScale)
            }
        } else {
            HorizontalPager(state = hPager, modifier = Modifier.fillMaxSize()) { idx ->
                PdfPageBitmapView(renderer = renderer, pageIndex = idx, zoomScale = zoomScale)
            }
        }
    }
}

@Composable
private fun PdfPageBitmapView(renderer: PdfRenderer, pageIndex: Int, zoomScale: Float) {
    val bmp = remember(renderer, pageIndex) {
        val page = renderer.openPage(pageIndex)
        val w = (page.width * 2).coerceAtMost(1800)
        val h = (page.height * 2).coerceAtMost(2600)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        page.close()
        bitmap.asImageBitmap()
    }
    var userScale by remember { mutableFloatStateOf(1f) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, _, zoom, _ ->
                    userScale = (userScale * zoom).coerceIn(1f, 3f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = (zoomScale * userScale).coerceIn(1f, 3.5f),
                    scaleY = (zoomScale * userScale).coerceIn(1f, 3.5f)
                )
        )
    }
}
