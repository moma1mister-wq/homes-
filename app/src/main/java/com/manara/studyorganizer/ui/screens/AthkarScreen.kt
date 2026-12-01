package com.manara.studyorganizer.ui.screens

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manara.studyorganizer.R
import com.manara.studyorganizer.utils.AppLocale
import com.manara.studyorganizer.data.AthkarEntry
import com.manara.studyorganizer.data.AthkarRepository
import com.manara.studyorganizer.data.AthkarSectionInfo
import com.manara.studyorganizer.data.AthkarSessionState
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.prayer.EgyptianPrayerEngine
import com.manara.studyorganizer.prayer.PrayerAdjustment
import com.manara.studyorganizer.ui.theme.Emerald100
import com.manara.studyorganizer.ui.theme.Emerald400
import com.manara.studyorganizer.ui.theme.Emerald500
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple300
import com.manara.studyorganizer.ui.theme.Purple50
import com.manara.studyorganizer.ui.theme.Purple500
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.Purple800
import com.manara.studyorganizer.ui.theme.Purple900
import com.manara.studyorganizer.ui.theme.Purple950
import com.manara.studyorganizer.ui.theme.Rose500
import com.manara.studyorganizer.ui.theme.White
import com.manara.studyorganizer.utils.ArabicNormalizer
import com.manara.studyorganizer.utils.TimeFormat12h
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun lightAthkarHaptic(context: Context) {
    val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        v?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        @Suppress("DEPRECATION")
        v?.vibrate(25)
    }
}

@Composable
fun AthkarCalmBackground() {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.3f
    val grad = if (isDark) {
        listOf(Color(0xFF1F0636), Purple950, Color(0xFF2D0A4E))
    } else {
        listOf(Purple50, Purple100.copy(alpha = 0.85f), Color(0xFFEDE2FF))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(grad))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawCircle(
                color = if (isDark) Purple500.copy(alpha = 0.09f) else Purple600.copy(alpha = 0.06f),
                radius = w * 0.45f,
                center = Offset(w * 0.85f, h * 0.14f)
            )
            drawCircle(
                color = if (isDark) Emerald400.copy(alpha = 0.05f) else Emerald500.copy(alpha = 0.05f),
                radius = w * 0.36f,
                center = Offset(w * 0.12f, h * 0.82f)
            )

            val calmWave = Path().apply {
                moveTo(0f, h * 0.68f)
                cubicTo(w * 0.30f, h * 0.60f, w * 0.68f, h * 0.76f, w, h * 0.64f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = calmWave,
                color = if (isDark) Purple800.copy(alpha = 0.16f) else Purple300.copy(alpha = 0.18f)
            )
        }
    }
}

@Composable
fun AthkarScreen(
    db: StudyDatabaseHelper,
    initialSessionKey: String? = null,
    onConsumeInitialSession: () -> Unit = {},
    onCompleteAthkarSession: (String) -> Unit = {},
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var sections by remember { mutableStateOf<List<AthkarSectionInfo>>(emptyList()) }
    var allItems by remember { mutableStateOf<List<AthkarEntry>>(emptyList()) }
    var vibrateOnTap by remember { mutableStateOf(true) }
    var isLoadingData by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            Triple(
                AthkarRepository.getSections(context, db),
                AthkarRepository.getAll(context, db),
                db.getSectionSetting("athkar", "vibrate_on_count", "1") == "1"
            )
        }
        sections = loaded.first
        allItems = loaded.second
        vibrateOnTap = loaded.third
        isLoadingData = false
    }

    var selectedSectionKey by remember { mutableStateOf<String?>(null) }
    var activeSessionKey by remember { mutableStateOf<String?>(null) }
    var sessionRefreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(initialSessionKey) {
        if (!initialSessionKey.isNullOrBlank()) {
            activeSessionKey = initialSessionKey
            selectedSectionKey = null
            onConsumeInitialSession()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AthkarCalmBackground()

        val curSession = activeSessionKey
        val curSection = selectedSectionKey
        when {
            isLoadingData && curSession == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Emerald600)
                }
            }
            curSession != null -> {
                AthkarExamSessionView(
                    db = db,
                    sessionKey = curSession,
                    today = today,
                    vibrateOnTap = vibrateOnTap,
                    onExit = {
                        sessionRefreshTick++
                        activeSessionKey = null
                    },
                    onOpenEvaluation = { title ->
                        onCompleteAthkarSession(title)
                    }
                )
            }
            curSection != null -> {
                val sectionInfo = sections.firstOrNull { it.sectionKey == curSection }
                val sectionItems by produceState<List<AthkarEntry>>(initialValue = emptyList(), key1 = curSection) {
                    value = withContext(Dispatchers.IO) {
                        AthkarRepository.getItemsForSection(context, db, curSection)
                    }
                }
                AthkarSectionDetailView(
                    section = sectionInfo,
                    items = sectionItems,
                    db = db,
                    today = today,
                    refreshTick = sessionRefreshTick,
                    onBack = { selectedSectionKey = null },
                    onStartSession = { sk -> activeSessionKey = sk }
                )
            }
            else -> {
                AthkarDirectoryView(
                    db = db,
                    today = today,
                    sections = sections,
                    allItems = allItems,
                    refreshTick = sessionRefreshTick,
                    onOpenSettings = onOpenSettings,
                    onOpenSection = { sk -> selectedSectionKey = sk },
                    onStartSession = { sk -> activeSessionKey = sk }
                )
            }
        }
    }
}

@Composable
private fun AthkarDirectoryView(
    db: StudyDatabaseHelper,
    today: String,
    sections: List<AthkarSectionInfo>,
    allItems: List<AthkarEntry>,
    refreshTick: Int,
    onOpenSettings: () -> Unit,
    onOpenSection: (String) -> Unit,
    onStartSession: (String) -> Unit
) {
    val context = LocalContext.current
    val isArabic = AppLocale.resolveIsArabic(context)
    var searchQuery by remember { mutableStateOf("") }

    val lat = remember { db.getSectionSetting("prayers", "lat", "30.0444").toDoubleOrNull() ?: 30.0444 }
    val lng = remember { db.getSectionSetting("prayers", "lng", "31.2357").toDoubleOrNull() ?: 31.2357 }
    val adj = remember {
        PrayerAdjustment(
            fajr = db.getSectionSetting("prayers", "adj_fajr", "0").toIntOrNull() ?: 0,
            sunrise = db.getSectionSetting("prayers", "adj_sunrise", "0").toIntOrNull() ?: 0,
            dhuhr = db.getSectionSetting("prayers", "adj_dhuhr", "0").toIntOrNull() ?: 0,
            asr = db.getSectionSetting("prayers", "adj_asr", "0").toIntOrNull() ?: 0,
            maghrib = db.getSectionSetting("prayers", "adj_maghrib", "0").toIntOrNull() ?: 0,
            isha = db.getSectionSetting("prayers", "adj_isha", "0").toIntOrNull() ?: 0
        )
    }
    val prayerData = remember(lat, lng, adj, isArabic) {
        EgyptianPrayerEngine.calculate(Calendar.getInstance(), lat, lng, adj, isArabic = isArabic)
    }
    val fajrMin = prayerData.slots.first { it.key == "fajr" }.minutesFromMidnight
    val sunriseMin = prayerData.sunriseMinutes
    val asrMin = prayerData.slots.first { it.key == "asr" }.minutesFromMidnight
    val maghribMin = prayerData.slots.first { it.key == "maghrib" }.minutesFromMidnight

    val schedules = remember(refreshTick) { db.getAthkarSchedules().associateBy { it.scheduleKey } }
    val morningState = remember(today, refreshTick) { db.getAthkarSessionState("morning", today) }
    val eveningState = remember(today, refreshTick) { db.getAthkarSessionState("evening", today) }

    val searchResults = remember(searchQuery, allItems, isArabic) {
        if (searchQuery.isBlank()) emptyList()
        else allItems.filter { item ->
            AppLocale.matchesBilingual(
                searchQuery,
                item.text,
                item.title,
                item.categoryAr,
                AppLocale.athkarSectionTitle(context, item.category, item.categoryAr)
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Purple100),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Spa, contentDescription = null, tint = Purple700, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text(stringResource(R.string.athkar_title), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                Text(stringResource(R.string.athkar_header_meta, sections.size, allItems.size), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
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

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.athkar_search_hint), fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Purple600) },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (searchQuery.isNotBlank()) {
            item {
                Text(
                    stringResource(R.string.athkar_search_results, searchResults.size),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            items(searchResults, key = { it.id }) { item ->
                BrowseZikrCard(item = item)
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val mStartMin = schedules["morning"]?.let {
                        if (it.timeMode == "fixed") it.hour24 * 60 + it.minute else (fajrMin + it.offsetMinutes).coerceIn(0, 1439)
                    } ?: fajrMin
                    val eStartMin = schedules["evening"]?.let {
                        if (it.timeMode == "fixed") it.hour24 * 60 + it.minute else (asrMin + it.offsetMinutes).coerceIn(0, 1439)
                    } ?: asrMin

                    WindowQuickCard(
                        title = stringResource(R.string.athkar_morning),
                        windowText = "${TimeFormat12h.formatTotalMinutes(mStartMin, isArabic)} - ${TimeFormat12h.formatTotalMinutes(sunriseMin, isArabic)}",
                        state = morningState,
                        modifier = Modifier.weight(1f),
                        onClick = { onStartSession("morning") }
                    )
                    WindowQuickCard(
                        title = stringResource(R.string.athkar_evening),
                        windowText = "${TimeFormat12h.formatTotalMinutes(eStartMin, isArabic)} - ${TimeFormat12h.formatTotalMinutes(maghribMin, isArabic)}",
                        state = eveningState,
                        modifier = Modifier.weight(1f),
                        onClick = { onStartSession("evening") }
                    )
                }
            }

            itemsIndexed(sections, key = { _, s -> s.sectionKey }) { index, sec ->
                val secState = remember(today, refreshTick, sec.sectionKey) {
                    if (sec.sectionKey == "morning_evening") null else db.getAthkarSessionState(sec.sectionKey, today)
                }
                val secSchedule = schedules[sec.sectionKey]

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSection(sec.sectionKey) }
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Purple100),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${index + 1}", color = Purple700, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                                Column {
                                    Text(AppLocale.athkarSectionTitle(context, sec.sectionKey, sec.titleAr), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                    val timeInfo = if (secSchedule != null && secSchedule.enabled) {
                                        stringResource(R.string.athkar_alert_suffix, TimeFormat12h.format(secSchedule.hour24, secSchedule.minute, isArabic))
                                    } else ""
                                    Text(
                                        stringResource(R.string.athkar_items_unit, sec.itemsCount, timeInfo),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (secState != null) {
                                SessionStatusChip(secState)
                            }
                        }

                        if (sec.sectionKey == "morning_evening") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onStartSession("morning") },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp), tint = White)
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.athkar_start_morning), color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                Button(
                                    onClick = { onStartSession("evening") },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp), tint = White)
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.athkar_start_evening), color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onOpenSection(sec.sectionKey) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(stringResource(R.string.athkar_browse), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onStartSession(sec.sectionKey) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp), tint = White)
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.athkar_start_session), color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onOpenSection(sec.sectionKey) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(stringResource(R.string.athkar_view_azkar), fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
private fun WindowQuickCard(
    title: String,
    windowText: String,
    state: AthkarSessionState?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor = when (state?.status) {
        "منجز" -> Emerald100.copy(alpha = 0.85f)
        "غير منجز" -> Rose500.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = bgColor,
        shadowElevation = 4.dp,
        modifier = modifier.clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (state?.status == "منجز") Emerald600 else MaterialTheme.colorScheme.onSurface)
                if (state != null) {
                    SessionStatusChip(state)
                }
            }
            Text(windowText, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
            Surface(shape = CircleShape, color = if (state?.status == "منجز") Emerald600 else Purple700) {
                Text(
                    text = if (state?.status == "جارية" && state.currentIndex > 0) {
                        stringResource(R.string.athkar_resume_progress, state.currentIndex + 1, state.totalItems)
                    } else stringResource(R.string.athkar_begin_session),
                    color = White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun SessionStatusChip(state: AthkarSessionState) {
    val (bg, fg, txt) = when (state.status) {
        "منجز" -> Triple(Emerald600, White, stringResource(R.string.status_completed))
        "غير منجز" -> Triple(Rose500, White, stringResource(R.string.status_missed))
        else -> Triple(Purple100, Purple700, "${state.currentIndex + 1}/${state.totalItems.coerceAtLeast(1)}")
    }
    Surface(shape = CircleShape, color = bg) {
        Text(txt, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}

@Composable
private fun AthkarSectionDetailView(
    section: AthkarSectionInfo?,
    items: List<AthkarEntry>,
    db: StudyDatabaseHelper,
    today: String,
    refreshTick: Int,
    onBack: () -> Unit,
    onStartSession: (String) -> Unit
) {
    val context = LocalContext.current
    val secKey = section?.sectionKey ?: ""
    val secTitle = AppLocale.athkarSectionTitle(context, secKey, section?.titleAr ?: stringResource(R.string.athkar_title))
    var query by remember { mutableStateOf("") }
    val filtered = remember(items, query) {
        if (query.isBlank()) items
        else items.filter {
            AppLocale.matchesBilingual(query, it.text, it.title)
        }
    }
    val sessionState = remember(secKey, today, refreshTick) {
        if (secKey == "morning_evening") null else db.getAthkarSessionState(secKey, today)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(secTitle, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                            Text(stringResource(R.string.athkar_items_unit, items.size, ""), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Purple700, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.athkar_sections_back), color = Purple700, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (secKey == "morning_evening") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onStartSession("morning") },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text(stringResource(R.string.athkar_start_morning_full), color = White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }
                            Button(
                                onClick = { onStartSession("evening") },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text(stringResource(R.string.athkar_start_evening_full), color = White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    } else {
                        Button(
                            onClick = { onStartSession(secKey) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = White)
                            Spacer(Modifier.width(6.dp))
                            val btnText = if (sessionState?.status == "جارية" && sessionState.currentIndex > 0) {
                                stringResource(R.string.athkar_continue_azkar, sessionState.currentIndex + 1, items.size)
                            } else stringResource(R.string.athkar_start_session)
                            Text(btnText, color = White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.athkar_search_section), fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Purple600) },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        itemsIndexed(filtered, key = { _, it -> it.id }) { idx, item ->
            BrowseZikrCard(item = item, number = idx + 1)
        }
    }
}

@Composable
private fun BrowseZikrCard(item: AthkarEntry, number: Int? = null) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (number != null) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Purple100),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$number", color = Purple700, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                    }
                    Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Purple700)
                }

                Surface(shape = CircleShape, color = Emerald600) {
                    Text(
                        text = AppLocale.countLabel(context, item.count, item.countLabel),
                        color = White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = item.text,
                fontSize = 19.sp,
                lineHeight = 33.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Start
            )

            Surface(shape = CircleShape, color = Purple100) {
                Text(
                    text = AppLocale.athkarSectionTitle(context, item.category, item.categoryAr),
                    color = Purple700,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun AthkarExamSessionView(
    db: StudyDatabaseHelper,
    sessionKey: String,
    today: String,
    vibrateOnTap: Boolean,
    onExit: () -> Unit,
    onOpenEvaluation: (String) -> Unit
) {
    val context = LocalContext.current
    val items = remember(sessionKey) { AthkarRepository.getItemsForSession(context, db, sessionKey) }
    val rawSessionTitle = remember(sessionKey) { AthkarRepository.getSessionTitle(context, db, sessionKey) }
    val sessionTitle = AppLocale.athkarSectionTitle(context, sessionKey, rawSessionTitle)

    val initialState = remember(sessionKey, today) { db.getAthkarSessionState(sessionKey, today) }
    var currentIndex by remember(sessionKey, today) {
        val savedIdx = initialState?.currentIndex ?: 0
        mutableIntStateOf(if (initialState?.status == "منجز" || items.isEmpty()) 0 else savedIdx.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
    }
    var currentCount by remember(sessionKey, today) {
        val savedCnt = initialState?.currentCount ?: 0
        val maxCnt = items.getOrNull(currentIndex)?.count ?: 1
        mutableIntStateOf(if (initialState?.status == "منجز") 0 else savedCnt.coerceIn(0, (maxCnt - 1).coerceAtLeast(0)))
    }
    var isCompletedScreen by remember(sessionKey, today) {
        mutableStateOf(initialState?.status == "منجز")
    }
    var lastAdvanceMs by remember { mutableLongStateOf(0L) }

    fun persistProgress(idx: Int, cnt: Int, status: String) {
        db.upsertAthkarSessionState(
            AthkarSessionState(
                sessionKey = sessionKey,
                dateStr = today,
                titleAr = rawSessionTitle,
                currentIndex = idx,
                currentCount = cnt,
                totalItems = items.size,
                status = status,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    if (items.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.athkar_empty_section), fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onExit, shape = CircleShape) { Text(stringResource(R.string.action_back)) }
        }
        return
    }

    if (isCompletedScreen) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Emerald100),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Emerald600, modifier = Modifier.size(44.dp))
                    }
                    Text(sessionTitle, fontSize = 15.sp, color = Purple700, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.athkar_completed_title), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                    Surface(shape = CircleShape, color = Emerald600) {
                        Text(
                            stringResource(R.string.athkar_completed_badge, items.size, items.size),
                            color = White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { onOpenEvaluation(sessionTitle) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text(stringResource(R.string.athkar_rate_session), color = White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                currentIndex = 0
                                currentCount = 0
                                isCompletedScreen = false
                                persistProgress(0, 0, "جارية")
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.athkar_restart_session), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onExit,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.action_back), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        return
    }

    val currentItem = items[currentIndex]
    val remaining = (currentItem.count - currentCount).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Session Progress Header (NO Skip / NO Next preview)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shadowElevation = 5.dp
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onExit, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Purple700, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_exit), color = Purple700, fontWeight = FontWeight.Bold)
                    }
                    Text(sessionTitle, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Surface(shape = CircleShape, color = Purple700) {
                        Text(
                            "${currentIndex + 1}/${items.size}",
                            color = White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { (currentIndex.toFloat() + (currentCount.toFloat() / currentItem.count.coerceAtLeast(1))) / items.size.toFloat() },
                    color = Emerald600,
                    trackColor = Purple100,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                )
            }
        }

        // Single Active Zikr Display (Zero visibility of next item)
        AnimatedContent(
            targetState = currentIndex,
            transitionSpec = {
                (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
            },
            label = "zikrExamStep",
            modifier = Modifier.weight(1f)
        ) { stepIndex ->
            val stepItem = items[stepIndex]
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = Purple100) {
                            Text(
                                stepItem.title,
                                color = Purple700,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Surface(shape = CircleShape, color = Emerald100) {
                            Text(
                                AppLocale.countLabel(context, stepItem.count, stepItem.countLabel),
                                color = Emerald600,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = stepItem.text,
                        fontSize = 21.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Large Interactive Tap Counter Button
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Purple700,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    val nowMs = SystemClock.elapsedRealtime()
                    if (nowMs - lastAdvanceMs < 240L) return@clickable
                    if (vibrateOnTap) lightAthkarHaptic(context)

                    val nextCnt = currentCount + 1
                    if (nextCnt >= currentItem.count) {
                        if (currentIndex + 1 < items.size) {
                            val nextIdx = currentIndex + 1
                            lastAdvanceMs = nowMs
                            currentIndex = nextIdx
                            currentCount = 0
                            persistProgress(nextIdx, 0, "جارية")
                        } else {
                            persistProgress(currentIndex, currentItem.count, "منجز")
                            isCompletedScreen = true
                        }
                    } else {
                        currentCount = nextCnt
                        persistProgress(currentIndex, nextCnt, "جارية")
                    }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = White, modifier = Modifier.size(30.dp))
                    Column {
                        Text(stringResource(R.string.athkar_tap_to_count), color = White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "$currentCount / ${currentItem.count}",
                            color = Purple100,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(74.dp)) {
                    CircularProgressIndicator(
                        progress = { currentCount.toFloat() / currentItem.count.coerceAtLeast(1).toFloat() },
                        color = Emerald400,
                        trackColor = White.copy(alpha = 0.25f),
                        strokeWidth = 6.dp,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        text = "$remaining",
                        color = White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}
