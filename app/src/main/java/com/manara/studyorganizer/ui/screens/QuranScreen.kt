package com.manara.studyorganizer.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.manara.studyorganizer.R
import com.manara.studyorganizer.data.QuranMetaBundle
import com.manara.studyorganizer.data.QuranRepository
import com.manara.studyorganizer.data.QuranSearchResult
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.quran.MushafPageRenderer
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.White
import com.manara.studyorganizer.utils.AppLocale
import com.manara.studyorganizer.utils.ArabicNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val IndexTealDark = Color(0xFF0A4D46)
private val IndexActiveHighlightLight = Color(0xFFF5E9C8)
private val IndexActiveHighlightDark = Color(0xFF392B4F)
private val IndexBadgeBgLight = Color(0xFFEAF0F3)

@Composable
fun QuranScreen(
    db: StudyDatabaseHelper,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    var metaState by remember { mutableStateOf<QuranMetaBundle?>(null) }
    var nightMode by remember { mutableStateOf(false) }
    var tajweedEnabled by remember { mutableStateOf(false) }
    var bookmarks by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var settingsLoaded by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 604 })
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            val loadedMeta = QuranRepository.loadMeta(context)
            val savedPg = db.getSectionSetting("quran", "last_page", "1").toIntOrNull()?.coerceIn(1, 604) ?: 1
            val nm = db.getSectionSetting("quran", "night_mode", "0") == "1"
            val tw = db.getSectionSetting("quran", "tajweed", "0") == "1"
            val bms = db.getQuranBookmarks()
            listOf(loadedMeta, savedPg, nm, tw, bms)
        }
        metaState = loaded[0] as QuranMetaBundle
        val targetPg = loaded[1] as Int
        nightMode = loaded[2] as Boolean
        tajweedEnabled = loaded[3] as Boolean
        @Suppress("UNCHECKED_CAST")
        bookmarks = loaded[4] as List<Map<String, Any>>
        if (targetPg > 1) {
            pagerState.scrollToPage(targetPg - 1)
        }
        settingsLoaded = true
    }

    var showIndex by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(pagerState.currentPage, settingsLoaded) {
        if (settingsLoaded) {
            val pageNum = pagerState.currentPage + 1
            withContext(Dispatchers.IO) {
                db.setSectionSetting("quran", "last_page", pageNum.toString())
            }
        }
        zoomScale = 1f
        panX = 0f
        panY = 0f
    }

    val meta = metaState
    if (meta == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Emerald600)
        }
        return
    }

    // Performance Requirement [5]: Pre-load & pre-render ONLY current +/- 1 adjacent pages in background
    LaunchedEffect(pagerState.currentPage, nightMode, tajweedEnabled, meta) {
        val center = pagerState.currentPage + 1
        withContext(Dispatchers.Default) {
            listOf(center, center - 1, center + 1)
                .filter { it in 1..604 }
                .forEach { pg ->
                    val data = QuranRepository.getPageData(context, pg)
                    MushafPageRenderer.renderPage(context, data, meta, nightMode, tajweedEnabled)
                }
        }
    }

    val currentPageNum = pagerState.currentPage + 1
    val isBookmarked = bookmarks.any { (it["page"] as? Int) == currentPageNum }
    val currentSurahId by produceState(initialValue = 1, key1 = currentPageNum, key2 = meta) {
        value = withContext(Dispatchers.IO) {
            QuranRepository.getPageData(context, currentPageNum).primarySurahId
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact Top Toolbar
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = Purple700,
                        modifier = Modifier.clickable { showIndex = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.FormatListBulleted, contentDescription = null, tint = White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.quran_index), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Purple100)
                            .clickable { showSearch = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = Purple700, modifier = Modifier.size(18.dp))
                    }
                }

                Text(
                    text = stringResource(R.string.quran_page_counter, currentPageNum),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Purple700
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Purple100)
                            .clickable {
                                val wasBookmarked = isBookmarked
                                val existingId = bookmarks.firstOrNull { (it["page"] as? Int) == currentPageNum }?.get("id") as? Long
                                scope.launch(Dispatchers.IO) {
                                    if (wasBookmarked && existingId != null) {
                                        db.deleteQuranBookmark(existingId)
                                    } else {
                                        val pData = QuranRepository.getPageData(context, currentPageNum)
                                        val firstTok = pData.lines.values.firstOrNull()?.words?.firstOrNull()
                                        val sName = meta.surahs.firstOrNull { it.id == (firstTok?.surah ?: pData.primarySurahId) }?.name.orEmpty()
                                        db.addQuranBookmark(
                                            firstTok?.surah ?: 1,
                                            firstTok?.ayah ?: 1,
                                            currentPageNum,
                                            context.getString(R.string.quran_bm_label, sName, currentPageNum)
                                        )
                                    }
                                    val fresh = db.getQuranBookmarks()
                                    withContext(Dispatchers.Main) { bookmarks = fresh }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = if (isBookmarked) Emerald600 else Purple700,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Purple100)
                            .clickable {
                                val nextNm = !nightMode
                                nightMode = nextNm
                                scope.launch(Dispatchers.IO) {
                                    db.setSectionSetting("quran", "night_mode", if (nextNm) "1" else "0")
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (nightMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = null,
                            tint = Purple700,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = Emerald600, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Full-Page Aspect-Fitted 604-Page Horizontal Pager (Zero Vertical Scroll!)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    userScrollEnabled = zoomScale <= 1.03f,
                    modifier = Modifier.fillMaxSize()
                ) { pageIdx ->
                    val pageNum = pageIdx + 1
                    MushafSinglePageSlot(
                        pageNum = pageNum,
                        meta = meta,
                        nightMode = nightMode,
                        tajweedEnabled = tajweedEnabled,
                        zoomScale = if (pagerState.currentPage == pageIdx) zoomScale else 1f,
                        panX = if (pagerState.currentPage == pageIdx) panX else 0f,
                    panY = if (pagerState.currentPage == pageIdx) panY else 0f,
                    onTransform = { scaleDelta, panDelta ->
                        val nextScale = (zoomScale * scaleDelta).coerceIn(1f, 2.6f)
                        zoomScale = nextScale
                        if (nextScale <= 1.03f) {
                            zoomScale = 1f
                            panX = 0f
                            panY = 0f
                        } else {
                            panX += panDelta.x
                            panY += panDelta.y
                        }
                    },
                    onDoubleTapReset = {
                        if (zoomScale > 1.03f) {
                            zoomScale = 1f
                            panX = 0f
                            panY = 0f
                        } else {
                            zoomScale = 1.65f
                        }
                    }
                )
            }
            }

            if (zoomScale > 1.03f) {
                Surface(
                    shape = CircleShape,
                    color = Purple700.copy(alpha = 0.92f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .clickable {
                            zoomScale = 1f
                            panX = 0f
                            panY = 0f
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

    if (showIndex) {
        MushafIndexDialog(
            meta = meta,
            activeSurahId = currentSurahId,
            bookmarks = bookmarks,
            onDeleteBookmark = { id ->
                db.deleteQuranBookmark(id)
                bookmarks = db.getQuranBookmarks()
            },
            onSelectPage = { targetPage ->
                scope.launch { pagerState.scrollToPage((targetPage - 1).coerceIn(0, 603)) }
                showIndex = false
            },
            onDismiss = { showIndex = false }
        )
    }

    if (showSearch) {
        var q by remember { mutableStateOf("") }
        var results by remember { mutableStateOf<List<QuranSearchResult>>(emptyList()) }
        var searching by remember { mutableStateOf(false) }

        LaunchedEffect(q) {
            if (q.isBlank()) {
                results = emptyList()
                searching = false
            } else {
                searching = true
                results = withContext(Dispatchers.Default) {
                    QuranRepository.search(context, meta, q)
                }
                searching = false
            }
        }

        AlertDialog(
            onDismissRequest = { showSearch = false },
            title = { Text(stringResource(R.string.quran_search_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.height(400.dp)) {
                    OutlinedTextField(
                        value = q,
                        onValueChange = { q = it },
                        placeholder = { Text(stringResource(R.string.quran_search_hint), fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (searching) {
                        Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), color = Purple700)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(results) { v ->
                                val sName = meta.surahs.firstOrNull { it.id == v.surah }?.name.orEmpty()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            scope.launch { pagerState.scrollToPage((v.page - 1).coerceIn(0, 603)) }
                                            showSearch = false
                                        }
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            if (AppLocale.resolveIsArabic(context)) "سورة $sName (${v.surah}:${v.ayah})"
                                            else "Surah $sName (${v.surah}:${v.ayah})",
                                            color = Purple700,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Text(stringResource(R.string.quran_page_short, v.page), color = Emerald600, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    Text(v.text, fontSize = 13.sp, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSearch = false }) { Text(stringResource(R.string.action_close)) } }
        )
    }
}

@Composable
private fun MushafSinglePageSlot(
    pageNum: Int,
    meta: QuranMetaBundle,
    nightMode: Boolean,
    tajweedEnabled: Boolean,
    zoomScale: Float,
    panX: Float,
    panY: Float,
    onTransform: (scaleDelta: Float, panDelta: androidx.compose.ui.geometry.Offset) -> Unit,
    onDoubleTapReset: () -> Unit
) {
    val context = LocalContext.current
    val initialCached = remember(pageNum, nightMode, tajweedEnabled) {
        MushafPageRenderer.getCachedBitmap(pageNum, nightMode, tajweedEnabled)
    }
    val renderedBitmap by produceState<ImageBitmap?>(
        initialValue = initialCached,
        pageNum, nightMode, tajweedEnabled
    ) {
        if (value == null) {
            value = withContext(Dispatchers.Default) {
                val data = QuranRepository.getPageData(context, pageNum)
                MushafPageRenderer.renderPage(context, data, meta, nightMode, tajweedEnabled)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(pageNum) {
                detectTapGestures(onDoubleTap = { onDoubleTapReset() })
            }
            .pointerInput(pageNum, zoomScale > 1.03f) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2 || zoomScale > 1.03f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            if (zoomChange != 1f || panChange != androidx.compose.ui.geometry.Offset.Zero) {
                                onTransform(zoomChange, panChange)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val bmp = renderedBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = stringResource(R.string.quran_page_badge, pageNum),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .aspectRatio(682f / 1024f, matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(14.dp))
                    .graphicsLayer(
                        scaleX = zoomScale,
                        scaleY = zoomScale,
                        translationX = panX,
                        translationY = panY
                    )
            )
        } else {
            CircularProgressIndicator(color = Purple700, modifier = Modifier.size(32.dp))
        }
    }
}

@Composable
private fun MushafIndexDialog(
    meta: QuranMetaBundle,
    activeSurahId: Int,
    bookmarks: List<Map<String, Any>>,
    onDeleteBookmark: (Long) -> Unit,
    onSelectPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var idxTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.3f
    val headerTitle = when (idxTab) {
        0 -> stringResource(R.string.quran_index_surahs)
        1 -> stringResource(R.string.quran_index_juzs)
        2 -> stringResource(R.string.quran_index_hizbs)
        else -> stringResource(R.string.quran_index_bookmarks)
    }
    val searchPlaceholder = when (idxTab) {
        0 -> stringResource(R.string.quran_index_hint_surah)
        1 -> stringResource(R.string.quran_index_hint_juz)
        2 -> stringResource(R.string.quran_index_hint_hizb)
        else -> stringResource(R.string.quran_index_hint_bm)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Deep Teal Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IndexTealDark)
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.clickable { onDismiss() }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = White,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(headerTitle, color = White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(searchPlaceholder, fontSize = 13.sp, color = Color.Gray) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.Gray) },
                        singleLine = true,
                        shape = CircleShape,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = White,
                            unfocusedContainerColor = White,
                            focusedTextColor = Color(0xFF111827),
                            unfocusedTextColor = Color(0xFF111827),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Count Header Strip
                val filteredSurahs = remember(searchQuery, meta) {
                    val q = searchQuery.trim()
                    if (q.isEmpty()) meta.surahs
                    else meta.surahs.filter {
                        AppLocale.matchesBilingual(
                            q,
                            it.name,
                            AppLocale.surahSearchAliases(it.id),
                            it.id.toString(),
                            it.type,
                            AppLocale.surahTypeLabel(context, it.type)
                        )
                    }
                }
                val filteredJuzs = remember(searchQuery, meta) {
                    val q = searchQuery.trim()
                    if (q.isEmpty()) meta.juzs
                    else meta.juzs.filter { j ->
                        val sMeta = meta.surahs.firstOrNull { it.id == j.surah }
                        AppLocale.matchesBilingual(
                            q,
                            j.id.toString(),
                            "الجزء ${j.id}",
                            "Juz ${j.id}",
                            sMeta?.name.orEmpty(),
                            AppLocale.surahSearchAliases(j.surah)
                        )
                    }
                }
                val filteredHizbs = remember(searchQuery, meta) {
                    val q = searchQuery.trim()
                    if (q.isEmpty()) meta.hizbs
                    else meta.hizbs.filter { h ->
                        val sMeta = meta.surahs.firstOrNull { it.id == h.surah }
                        AppLocale.matchesBilingual(
                            q,
                            h.id.toString(),
                            "الحزب ${h.id}",
                            "Hizb ${h.id}",
                            sMeta?.name.orEmpty(),
                            AppLocale.surahSearchAliases(h.surah)
                        )
                    }
                }
                val filteredBookmarks = remember(searchQuery, bookmarks) {
                    val q = searchQuery.trim()
                    if (q.isEmpty()) bookmarks
                    else bookmarks.filter { AppLocale.matchesBilingual(q, it["label"].toString()) }
                }

                val countLabel = when (idxTab) {
                    0 -> stringResource(R.string.quran_count_surahs, filteredSurahs.size)
                    1 -> stringResource(R.string.quran_count_juzs, filteredJuzs.size)
                    2 -> stringResource(R.string.quran_count_hizbs, filteredHizbs.size)
                    else -> stringResource(R.string.quran_count_bookmarks, filteredBookmarks.size)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        countLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Index Rows matching Reference Image 3
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    when (idxTab) {
                        0 -> items(filteredSurahs, key = { it.id }) { s ->
                            val isActive = s.id == activeSurahId
                            val rowBg = when {
                                isActive && !isDark -> IndexActiveHighlightLight
                                isActive && isDark -> IndexActiveHighlightDark
                                else -> MaterialTheme.colorScheme.surface
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(rowBg)
                                    .clickable { onSelectPage(s.startPage) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (isActive) IndexTealDark.copy(alpha = 0.14f) else IndexBadgeBgLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${s.id}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (isActive) IndexTealDark else Color(0xFF1F2937)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "سُورَةُ ${s.name}",
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 19.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.quran_surah_meta, AppLocale.surahTypeLabel(context, s.type), s.count),
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = if (isActive) Color(0xFFE7D6A8) else IndexBadgeBgLight
                                    ) {
                                        Text(
                                            text = stringResource(R.string.quran_page_badge, s.startPage),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActive) Color(0xFF785513) else Color(0xFF475569),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }

                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }

                        1 -> items(filteredJuzs, key = { it.id }) { j ->
                            val sName = meta.surahs.firstOrNull { it.id == j.surah }?.name.orEmpty()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable { onSelectPage(j.page) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(IndexBadgeBgLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${j.id}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF1F2937))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.quran_juz_item, j.id), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                                        Text(stringResource(R.string.quran_start_surah_ayah, sName, j.ayah), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(shape = CircleShape, color = IndexBadgeBgLight) {
                                        Text(stringResource(R.string.quran_page_badge, j.page), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                }
                                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }

                        2 -> items(filteredHizbs, key = { it.id }) { h ->
                            val sName = meta.surahs.firstOrNull { it.id == h.surah }?.name.orEmpty()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable { onSelectPage(h.page) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(IndexBadgeBgLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${h.id}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF1F2937))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.quran_hizb_item, h.id), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                                        Text(stringResource(R.string.quran_start_surah_ayah, sName, h.ayah), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(shape = CircleShape, color = IndexBadgeBgLight) {
                                        Text(stringResource(R.string.quran_page_badge, h.page), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                }
                                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }

                        else -> items(filteredBookmarks) { bm ->
                            val pg = (bm["page"] as? Int) ?: 1
                            val id = (bm["id"] as? Long) ?: 0L
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable { onSelectPage(pg) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = Emerald600)
                                        Text(bm["label"].toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(shape = CircleShape, color = IndexBadgeBgLight) {
                                            Text(stringResource(R.string.quran_page_badge, pg), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                        }
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = stringResource(R.string.action_delete),
                                            tint = Color.Gray,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clickable { onDeleteBookmark(id) }
                                        )
                                    }
                                }
                                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }
                    }
                }

                // Bottom Tab Bar
                Surface(
                    shadowElevation = 10.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val tabs = listOf(
                            Triple(0, stringResource(R.string.quran_tab_surah), Icons.Rounded.MenuBook),
                            Triple(1, stringResource(R.string.quran_tab_juz), Icons.Rounded.Layers),
                            Triple(2, stringResource(R.string.quran_tab_hizb), Icons.Rounded.DonutLarge),
                            Triple(3, stringResource(R.string.quran_tab_bookmarks), Icons.Rounded.Bookmark)
                        )
                        tabs.forEach { (idx, lbl, icon) ->
                            val selected = idxTab == idx
                            val tint = if (selected) IndexTealDark else MaterialTheme.colorScheme.onSurfaceVariant
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        idxTab = idx
                                        searchQuery = ""
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(icon, contentDescription = lbl, tint = tint, modifier = Modifier.size(22.dp))
                                Text(
                                    text = lbl,
                                    color = tint,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
