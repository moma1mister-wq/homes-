package com.manara.studyorganizer.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manara.studyorganizer.data.QuranRepository
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.White
import kotlinx.coroutines.launch

private val FrameBlue = Color(0xFF1D4ED8)
private val FramePink = Color(0xFFEC4899)
private val FrameGold = Color(0xFFC5A059)
private val MushafPaperLight = Color(0xFFFFFDF5)
private val MushafPaperDark = Color(0xFF1A1625)

private fun toArabicDigits(num: Int): String {
    val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return num.toString().map { map[it - '0'] }.joinToString("")
}

private fun buildTajweedAnnotatedVerse(
    text: String,
    ayahNum: Int,
    tajweedEnabled: Boolean,
    inkColor: Color
) = buildAnnotatedString {
    if (!tajweedEnabled) {
        append(text)
    } else {
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            val next = text.getOrNull(i + 1)
            val color = when {
                // Maddah / Superscript Alef (Madd rules)
                ch == '\u0653' || ch == '\u0670' || next == '\u0653' -> Color(0xFFDC2626)
                // Ghunnah (Noon/Meem Mushaddadah)
                (ch == 'ن' || ch == 'م') && next == '\u0651' -> Color(0xFF059669)
                // Qalqalah letters with Sukun
                (ch in listOf('ق', 'ط', 'ب', 'ج', 'د')) && (next == '\u0652' || next == '\u06E1') -> Color(0xFF2563EB)
                else -> inkColor
            }
            withStyle(SpanStyle(color = color)) {
                append(ch)
            }
            i++
        }
    }
    append(" ")
    withStyle(SpanStyle(color = FrameGold, fontWeight = FontWeight.Bold)) {
        append("﴿${toArabicDigits(ayahNum)}﴾ ")
    }
}

@Composable
fun QuranScreen(
    db: StudyDatabaseHelper,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val bundle = remember { QuranRepository.load(context) }
    val savedPage = remember { db.getSectionSetting("quran", "last_page", "1").toIntOrNull()?.coerceIn(1, 604) ?: 1 }
    var nightMode by remember { mutableStateOf(db.getSectionSetting("quran", "night_mode", "0") == "1") }
    val fontSizeSp = remember { db.getSectionSetting("quran", "font_size", "20").toIntOrNull()?.coerceIn(15, 32) ?: 20 }

    val pagerState = rememberPagerState(initialPage = savedPage - 1, pageCount = { 604 })
    val scope = rememberCoroutineScope()

    var showIndex by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var bookmarks by remember { mutableStateOf(db.getQuranBookmarks()) }

    LaunchedEffect(pagerState.currentPage) {
        db.setSectionSetting("quran", "last_page", (pagerState.currentPage + 1).toString())
    }

    val currentPageNum = pagerState.currentPage + 1
    val isBookmarked = bookmarks.any { (it["page"] as? Int) == currentPageNum }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Toolbar
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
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
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.FormatListBulleted, contentDescription = null, tint = White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("الفهرس", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                    text = "صفحة $currentPageNum / 604",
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
                                if (isBookmarked) {
                                    bookmarks.firstOrNull { (it["page"] as? Int) == currentPageNum }?.let {
                                        db.deleteQuranBookmark(it["id"] as Long)
                                    }
                                } else {
                                    val firstV = bundle.pageMap[currentPageNum]?.firstOrNull()
                                    val sName = bundle.surahs.firstOrNull { it.id == firstV?.surah }?.name ?: ""
                                    db.addQuranBookmark(firstV?.surah ?: 1, firstV?.ayah ?: 1, currentPageNum, "سورة $sName • ص $currentPageNum")
                                }
                                bookmarks = db.getQuranBookmarks()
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
                                nightMode = !nightMode
                                db.setSectionSetting("quran", "night_mode", if (nightMode) "1" else "0")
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

        // 604-Page Horizontal Pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) { pageIdx ->
            val pageNumber = pageIdx + 1
            val pageVerses = bundle.pageMap[pageNumber].orEmpty()
            val primarySurahId = pageVerses.firstOrNull()?.surah ?: 1
            val primarySurah = bundle.surahs.firstOrNull { it.id == primarySurahId }
            val juzNum = pageVerses.firstOrNull()?.juz ?: 1
            val hizbNum = pageVerses.firstOrNull()?.hizb ?: 1

            val paperColor = if (nightMode) MushafPaperDark else MushafPaperLight
            val inkColor = if (nightMode) Color(0xFFE9E2F8) else Color(0xFF1F1633)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(paperColor)
            ) {
                // Blue & Pink Madani Ornamental Frame
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val m1 = 8.dp.toPx()
                    val m2 = 14.dp.toPx()
                    drawRoundRect(
                        color = FrameBlue,
                        topLeft = Offset(m1, m1),
                        size = Size(size.width - 2 * m1, size.height - 2 * m1),
                        cornerRadius = CornerRadius(18.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = FramePink,
                        topLeft = Offset(m2, m2),
                        size = Size(size.width - 2 * m2, size.height - 2 * m2),
                        cornerRadius = CornerRadius(14.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    // Corner Rosettes
                    listOf(
                        Offset(m2 + 6.dp.toPx(), m2 + 6.dp.toPx()),
                        Offset(size.width - m2 - 6.dp.toPx(), m2 + 6.dp.toPx()),
                        Offset(m2 + 6.dp.toPx(), size.height - m2 - 6.dp.toPx()),
                        Offset(size.width - m2 - 6.dp.toPx(), size.height - m2 - 6.dp.toPx())
                    ).forEach { center ->
                        drawCircle(color = FrameBlue, radius = 5.dp.toPx(), center = center)
                        drawCircle(color = FramePink, radius = 2.5.dp.toPx(), center = center)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                ) {
                    // Top Surah & Juz Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "سورة ${primarySurah?.name.orEmpty()}",
                            color = FrameBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(shape = CircleShape, color = FramePink.copy(alpha = 0.14f)) {
                            Text(
                                text = "الحزب ${toArabicDigits(hizbNum)}",
                                color = FramePink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "الجزء ${toArabicDigits(juzNum)}",
                            color = FrameBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Verses Flow
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val groupedBySurah = pageVerses.groupBy { it.surah }
                        groupedBySurah.forEach { (sId, sVerses) ->
                            val sMeta = bundle.surahs.firstOrNull { it.id == sId }
                            if (sVerses.firstOrNull()?.ayah == 1) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = FrameBlue.copy(alpha = 0.10f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "سورة ${sMeta?.name.orEmpty()}",
                                        color = FrameBlue,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                                if (sId != 1 && sId != 9) {
                                    Text(
                                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                        color = FramePink,
                                        fontSize = (fontSizeSp - 1).sp,
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            val annotated = buildAnnotatedString {
                                sVerses.forEach { v ->
                                    append(buildTajweedAnnotatedVerse(v.text, v.ayah, true, inkColor))
                                }
                            }
                            Text(
                                text = annotated,
                                color = inkColor,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.75f).sp,
                                fontFamily = FontFamily.Serif,
                                textAlign = TextAlign.Justify
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    // Bottom Page Number Medallion
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape,
                            color = FrameBlue.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = toArabicDigits(pageNumber),
                                color = FrameBlue,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showIndex) {
        var idxTab by remember { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { showIndex = false },
            title = { Text("فهرس المصحف", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.height(400.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("السور", "الأجزاء", "الأحزاب", "العلامات").forEachIndexed { idx, lbl ->
                            val sel = idxTab == idx
                            Surface(
                                shape = CircleShape,
                                color = if (sel) Purple700 else Purple100,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { idxTab = idx }
                            ) {
                                Text(lbl, color = if (sel) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        when (idxTab) {
                            0 -> items(bundle.surahs) { s ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            scope.launch { pagerState.scrollToPage(s.startPage - 1) }
                                            showIndex = false
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${s.id}. ${s.name} (${s.type})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("ص ${s.startPage}", color = Purple700, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            1 -> items(bundle.juzs) { j ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            scope.launch { pagerState.scrollToPage(j.page - 1) }
                                            showIndex = false
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("الجزء ${j.id}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("ص ${j.page}", color = Purple700, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            2 -> items(bundle.hizbs) { h ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            scope.launch { pagerState.scrollToPage(h.page - 1) }
                                            showIndex = false
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("الحزب ${h.id}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("ص ${h.page}", color = Purple700, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            else -> items(bookmarks) { bm ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            val pg = (bm["page"] as? Int) ?: 1
                                            scope.launch { pagerState.scrollToPage(pg - 1) }
                                            showIndex = false
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(bm["label"].toString(), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("فتح", color = Emerald600, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showIndex = false }) { Text("إغلاق") } }
        )
    }

    if (showSearch) {
        var q by remember { mutableStateOf("") }
        val results = remember(q) { QuranRepository.search(bundle, q) }
        AlertDialog(
            onDismissRequest = { showSearch = false },
            title = { Text("بحث في المصحف", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.height(400.dp)) {
                    OutlinedTextField(
                        value = q,
                        onValueChange = { q = it },
                        placeholder = { Text("كلمة، سورة، 2:255، ص 50، جزء 3، حزب 5", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(results) { v ->
                            val sName = bundle.surahs.firstOrNull { it.id == v.surah }?.name.orEmpty()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable {
                                        scope.launch { pagerState.scrollToPage(v.page - 1) }
                                        showSearch = false
                                    }
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("سورة $sName (${v.surah}:${v.ayah})", color = Purple700, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("ص ${v.page}", color = Emerald600, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Text(v.text, fontSize = 13.sp, maxLines = 2)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSearch = false }) { Text("إغلاق") } }
        )
    }
}
