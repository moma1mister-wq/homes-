package com.manara.studyorganizer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manara.studyorganizer.R
import com.manara.studyorganizer.alarm.AlarmScheduler
import com.manara.studyorganizer.data.AthkarRepository
import com.manara.studyorganizer.data.AthkarScheduleConfig
import com.manara.studyorganizer.data.BooksRepository
import com.manara.studyorganizer.data.LocalPrefs
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.prayer.EgyptianPrayerEngine
import com.manara.studyorganizer.prayer.PrayerAdjustment
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.White
import com.manara.studyorganizer.utils.AppLocale
import com.manara.studyorganizer.utils.TimeFormat12h
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun SectionSettingsScreen(
    sectionKey: String,
    db: StudyDatabaseHelper,
    prefs: LocalPrefs,
    onSectionChanged: (Int) -> Unit,
    onOpenRingtones: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isArabic = AppLocale.resolveIsArabic(context)
    val title = when (sectionKey) {
        "prayers" -> stringResource(R.string.sec_set_prayers)
        "schedule" -> stringResource(R.string.sec_set_schedule)
        "quran" -> stringResource(R.string.sec_set_quran)
        "books" -> stringResource(R.string.sec_set_books)
        "exercises" -> stringResource(R.string.sec_set_exercises)
        "athkar" -> stringResource(R.string.sec_set_athkar)
        else -> stringResource(R.string.sec_set_default)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    TextButton(onClick = onBack) { Text(stringResource(R.string.action_back), color = Purple700, fontWeight = FontWeight.Bold) }
                }
            }
        }

        when (sectionKey) {
            "prayers" -> {
                item {
                    var method by remember { mutableStateOf(db.getSectionSetting("prayers", "method", "egyptian")) }
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(R.string.prayers_calc_method), fontWeight = FontWeight.Bold)
                            listOf(
                                "egyptian" to stringResource(R.string.prayers_method_egyptian),
                                "makkah" to stringResource(R.string.prayers_method_makkah)
                            ).forEach { (k, lbl) ->
                                val sel = method == k
                                Surface(
                                    shape = CircleShape,
                                    color = if (sel) Purple700 else Purple100,
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        method = k
                                        db.setSectionSetting("prayers", "method", k)
                                        AlarmScheduler.rescheduleAllAsync(context)
                                    }
                                ) {
                                    Text(lbl, color = if (sel) White else Purple700, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
                item {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(R.string.prayers_adj_minutes), fontWeight = FontWeight.Bold)
                            listOf("fajr", "dhuhr", "asr", "maghrib", "isha").forEach { pk ->
                                val pName = AppLocale.prayerName(context, pk)
                                var adj by remember { mutableIntStateOf(db.getSectionSetting("prayers", "adj_$pk", "0").toIntOrNull() ?: 0) }
                                var enabled by remember { mutableStateOf(db.getSectionSetting("prayers", "notify_$pk", "1") == "1") }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(pName, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                            adj -= 1
                                            db.setSectionSetting("prayers", "adj_$pk", adj.toString())
                                            AlarmScheduler.rescheduleAllAsync(context)
                                        }) { Text("-", color = Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold) }
                                        Text(stringResource(R.string.prayers_min_unit, adj), fontWeight = FontWeight.Bold)
                                        Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                            adj += 1
                                            db.setSectionSetting("prayers", "adj_$pk", adj.toString())
                                            AlarmScheduler.rescheduleAllAsync(context)
                                        }) { Text("+", color = Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold) }
                                        Switch(checked = enabled, onCheckedChange = {
                                            enabled = it
                                            db.setSectionSetting("prayers", "notify_$pk", if (it) "1" else "0")
                                            AlarmScheduler.rescheduleAllAsync(context)
                                        })
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "schedule" -> {
                item {
                    var sec by remember { mutableIntStateOf(prefs.loadProfile().section) }
                    var notify by remember { mutableStateOf(db.getSectionSetting("schedule", "notify_enabled", "1") == "1") }
                    var preMin by remember { mutableIntStateOf(db.getSectionSetting("schedule", "pre_alert_minutes", "0").toIntOrNull() ?: 0) }
                    var evalAfter by remember { mutableStateOf(db.getSectionSetting("schedule", "eval_after", "1") == "1") }
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.sch_section_num), fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1, 2).forEach { s ->
                                    val sel = sec == s
                                    Surface(shape = CircleShape, color = if (sel) Purple700 else Purple100, modifier = Modifier.weight(1f).clickable {
                                        sec = s
                                        onSectionChanged(s)
                                        AlarmScheduler.rescheduleAllAsync(context)
                                    }) {
                                        Text(stringResource(R.string.section_num, s), color = if (sel) White else Purple700, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(10.dp))
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(stringResource(R.string.sch_notify_toggle), fontWeight = FontWeight.Bold)
                                Switch(checked = notify, onCheckedChange = {
                                    notify = it
                                    db.setSectionSetting("schedule", "notify_enabled", if (it) "1" else "0")
                                    AlarmScheduler.rescheduleAllAsync(context)
                                })
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(stringResource(R.string.sch_pre_alert, preMin), fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(0, 5, 10, 15).forEach { m ->
                                        Surface(shape = CircleShape, color = if (preMin == m) Emerald600 else Purple100, modifier = Modifier.clickable {
                                            preMin = m
                                            db.setSectionSetting("schedule", "pre_alert_minutes", m.toString())
                                            AlarmScheduler.rescheduleAllAsync(context)
                                        }) {
                                            Text("$m", color = if (preMin == m) White else Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(stringResource(R.string.sch_eval_after), fontWeight = FontWeight.Bold)
                                Switch(checked = evalAfter, onCheckedChange = {
                                    evalAfter = it
                                    db.setSectionSetting("schedule", "eval_after", if (it) "1" else "0")
                                })
                            }
                        }
                    }
                }
            }

            "quran" -> {
                item {
                    var night by remember { mutableStateOf(db.getSectionSetting("quran", "night_mode", "0") == "1") }
                    var tajweed by remember { mutableStateOf(db.getSectionSetting("quran", "tajweed", "0") == "1") }
                    var bms by remember { mutableStateOf(db.getQuranBookmarks()) }
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(stringResource(R.string.quran_night_mode), fontWeight = FontWeight.Bold)
                                Switch(checked = night, onCheckedChange = {
                                    night = it
                                    db.setSectionSetting("quran", "night_mode", if (it) "1" else "0")
                                })
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(stringResource(R.string.quran_tajweed), fontWeight = FontWeight.Bold)
                                Switch(checked = tajweed, onCheckedChange = {
                                    tajweed = it
                                    db.setSectionSetting("quran", "tajweed", if (it) "1" else "0")
                                })
                            }
                            Text(stringResource(R.string.quran_bookmarks_count, bms.size), fontWeight = FontWeight.Bold)
                            bms.forEach { bm ->
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Text(bm["label"].toString(), fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    TextButton(onClick = {
                                        db.deleteQuranBookmark(bm["id"] as Long)
                                        bms = db.getQuranBookmarks()
                                    }) { Text(stringResource(R.string.action_delete)) }
                                }
                            }
                        }
                    }
                }
            }

            "books" -> {
                item {
                    var scrollDir by remember { mutableStateOf(db.getSectionSetting("books", "scroll_direction", "horizontal")) }
                    var zoom by remember { mutableStateOf(db.getSectionSetting("books", "default_zoom", "1.0")) }
                    var storedMb by remember { mutableStateOf("...") }
                    var storedCount by remember { mutableIntStateOf(0) }
                    var plans by remember { mutableStateOf(db.getReadingPlans()) }
                    var savedBooks by remember { mutableStateOf(db.getBooksWithSavedVerifiedPages()) }
                    val activePlan = plans.firstOrNull()
                    LaunchedEffect(Unit) {
                        val (mb, cnt) = withContext(Dispatchers.IO) {
                            String.format(java.util.Locale.US, "%.2f MB", BooksRepository.calculateStoredBooksMb(context)) to
                                BooksRepository.countDownloadedBooks(context)
                        }
                        storedMb = mb
                        storedCount = cnt
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(stringResource(R.string.books_scroll_dir), fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        "horizontal" to stringResource(R.string.books_scroll_h),
                                        "vertical" to stringResource(R.string.books_scroll_v)
                                    ).forEach { (k, lbl) ->
                                        val sel = scrollDir == k
                                        Surface(shape = CircleShape, color = if (sel) Purple700 else Purple100, modifier = Modifier.weight(1f).clickable {
                                            scrollDir = k
                                            db.setSectionSetting("books", "scroll_direction", k)
                                        }) {
                                            Text(lbl, color = if (sel) White else Purple700, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(10.dp))
                                        }
                                    }
                                }
                                Text(stringResource(R.string.books_default_zoom), fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("1.0", "1.25", "1.5").forEach { z ->
                                        val sel = zoom == z
                                        Surface(shape = CircleShape, color = if (sel) Emerald600 else Purple100, modifier = Modifier.clickable {
                                            zoom = z
                                            db.setSectionSetting("books", "default_zoom", z)
                                        }) { Text("${z}x", color = if (sel) White else Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
                                    }
                                }
                                Text(stringResource(R.string.books_stored_summary, storedMb, storedCount), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(stringResource(R.string.books_repo_label, BooksRepository.BOOKS_REPO_NAME), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Purple700)
                                Text(BooksRepository.BOOKS_REPO_URL, fontSize = 11.sp, color = Emerald600)
                            }
                        }

                        if (activePlan != null) {
                            var verifyDelay by remember(activePlan.id) { mutableIntStateOf(activePlan.verifyDelayMinutes) }
                            var autoFail by remember(activePlan.id) { mutableIntStateOf(activePlan.autoFailMinutes) }
                            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(stringResource(R.string.books_verify_plan_title, activePlan.bookName), fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        stringResource(
                                            R.string.reading_plan_meta,
                                            activePlan.dailyPages,
                                            TimeFormat12h.format(activePlan.hour24, activePlan.minute, isArabic),
                                            if (activePlan.recurrenceDays == "يومي") AppLocale.frequencyName(context, "يومي") else activePlan.recurrenceDays
                                        ),
                                        fontSize = 12.sp,
                                        color = Purple700,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text(stringResource(R.string.books_verify_delay, verifyDelay), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(30, 60, 90).forEach { m ->
                                                Surface(shape = CircleShape, color = if (verifyDelay == m) Emerald600 else Purple100, modifier = Modifier.clickable {
                                                    verifyDelay = m
                                                    db.upsertReadingPlan(activePlan.copy(verifyDelayMinutes = m))
                                                    plans = db.getReadingPlans()
                                                    AlarmScheduler.rescheduleAllAsync(context)
                                                }) { Text(stringResource(R.string.books_min_short, m), color = if (verifyDelay == m) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                                            }
                                        }
                                    }

                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text(stringResource(R.string.books_auto_fail, autoFail), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(60, 120, 180).forEach { m ->
                                                Surface(shape = CircleShape, color = if (autoFail == m) Purple700 else Purple100, modifier = Modifier.clickable {
                                                    autoFail = m
                                                    db.upsertReadingPlan(activePlan.copy(autoFailMinutes = m))
                                                    plans = db.getReadingPlans()
                                                    AlarmScheduler.rescheduleAllAsync(context)
                                                }) { Text(stringResource(R.string.books_hour_short, m / 60), color = if (autoFail == m) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.books_clear_verified), fontWeight = FontWeight.ExtraBold)
                                if (savedBooks.isEmpty()) {
                                    Text(stringResource(R.string.books_no_verified), fontSize = 12.sp)
                                } else {
                                    savedBooks.forEach { bName ->
                                        val pCount = db.getVerifiedPagesForBook(bName).size
                                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                            Text(stringResource(R.string.books_verified_count, bName, pCount), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            TextButton(onClick = {
                                                db.clearVerifiedPagesForBook(bName)
                                                savedBooks = db.getBooksWithSavedVerifiedPages()
                                            }) { Text(stringResource(R.string.action_clear), fontWeight = FontWeight.Bold) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "exercises" -> {
                item {
                    var defaultLvl by remember { mutableStateOf(db.getSectionSetting("exercises", "default_level", "مبتدئ")) }
                    var curProgName by remember { mutableStateOf(db.getSectionSetting("exercises", "current_program", "كامل الجسم")) }
                    var notify by remember { mutableStateOf(db.getSectionSetting("exercises", "notify_enabled", "1") == "1") }
                    var missedReminder by remember { mutableStateOf(db.getSectionSetting("exercises", "missed_reminder", "0") == "1") }
                    var alarmH by remember { mutableIntStateOf(db.getSectionSetting("exercises", "alarm_hour", "17").toIntOrNull() ?: 17) }
                    var alarmM by remember { mutableIntStateOf(db.getSectionSetting("exercises", "alarm_min", "0").toIntOrNull() ?: 0) }
                    var restSec by remember { mutableIntStateOf(db.getSectionSetting("exercises", "rest_seconds", "30").toIntOrNull() ?: 30) }
                    var speedKey by remember { mutableStateOf(db.getSectionSetting("exercises", "default_speed", "normal")) }
                    var repSound by remember { mutableStateOf(db.getSectionSetting("exercises", "rep_sound", "1") == "1") }
                    var repVib by remember { mutableStateOf(db.getSectionSetting("exercises", "rep_vib", "1") == "1") }
                    var resetDoneMsg by remember { mutableStateOf("") }

                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.ex_default_level), fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("مبتدئ", "متوسط", "متقدم", "جنوني").forEach { lvl ->
                                    val sel = defaultLvl == lvl
                                    Surface(shape = CircleShape, color = if (sel) Purple700 else Purple100, modifier = Modifier.weight(1f).clickable {
                                        defaultLvl = lvl
                                        db.setSectionSetting("exercises", "default_level", lvl)
                                    }) { Text(AppLocale.programLevel(context, lvl), color = if (sel) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)) }
                                }
                            }

                            Text(stringResource(R.string.ex_current_prog), fontWeight = FontWeight.Bold)
                            listOf("كامل الجسم", "البطن", "الصدر", "الذراعين", "الأرجل", "الكتف والظهر").chunked(3).forEach { rowProgs ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    rowProgs.forEach { pName ->
                                        val sel = curProgName == pName
                                        Surface(shape = CircleShape, color = if (sel) Emerald600 else Purple100, modifier = Modifier.weight(1f).clickable {
                                            curProgName = pName
                                            db.setSectionSetting("exercises", "current_program", pName)
                                        }) { Text(AppLocale.programName(context, pName), color = if (sel) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)) }
                                    }
                                }
                            }

                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(stringResource(R.string.ex_daily_notify), fontWeight = FontWeight.Bold)
                                Switch(checked = notify, onCheckedChange = {
                                    notify = it
                                    db.setSectionSetting("exercises", "notify_enabled", if (it) "1" else "0")
                                    AlarmScheduler.rescheduleAllAsync(context)
                                })
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(stringResource(R.string.ex_missed_notify), fontWeight = FontWeight.Bold)
                                Switch(checked = missedReminder, onCheckedChange = {
                                    missedReminder = it
                                    db.setSectionSetting("exercises", "missed_reminder", if (it) "1" else "0")
                                    AlarmScheduler.rescheduleAllAsync(context)
                                })
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(stringResource(R.string.ex_workout_time, TimeFormat12h.format(alarmH, alarmM, isArabic)), fontWeight = FontWeight.Bold, color = Purple700)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                        alarmH = (alarmH + 1) % 24
                                        db.setSectionSetting("exercises", "alarm_hour", alarmH.toString())
                                        AlarmScheduler.rescheduleAllAsync(context)
                                    }) { Text(stringResource(R.string.time_plus_hour), color = Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold) }
                                    Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                        alarmM = (alarmM + 15) % 60
                                        db.setSectionSetting("exercises", "alarm_min", alarmM.toString())
                                        AlarmScheduler.rescheduleAllAsync(context)
                                    }) { Text(stringResource(R.string.time_plus_15m), color = Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold) }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(stringResource(R.string.ex_rest_sec, restSec), fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(15, 30, 45, 60).forEach { s ->
                                        Surface(shape = CircleShape, color = if (restSec == s) Emerald600 else Purple100, modifier = Modifier.clickable {
                                            restSec = s
                                            db.setSectionSetting("exercises", "rest_seconds", s.toString())
                                        }) { Text("$s", color = if (restSec == s) White else Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold) }
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(stringResource(R.string.ex_default_speed), fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("slow", "normal", "fast").forEach { k ->
                                        Surface(shape = CircleShape, color = if (speedKey == k) Purple700 else Purple100, modifier = Modifier.clickable {
                                            speedKey = k
                                            db.setSectionSetting("exercises", "default_speed", k)
                                        }) { Text(AppLocale.speedLabel(context, k), color = if (speedKey == k) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(stringResource(R.string.ex_rep_sound), fontWeight = FontWeight.Bold)
                                Switch(checked = repSound, onCheckedChange = {
                                    repSound = it
                                    db.setSectionSetting("exercises", "rep_sound", if (it) "1" else "0")
                                })
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(stringResource(R.string.ex_rep_vib), fontWeight = FontWeight.Bold)
                                Switch(checked = repVib, onCheckedChange = {
                                    repVib = it
                                    db.setSectionSetting("exercises", "rep_vib", if (it) "1" else "0")
                                })
                            }
                            Button(
                                onClick = {
                                    db.resetProgramProgress("prog_${defaultLvl}_${curProgName}")
                                    resetDoneMsg = context.getString(
                                        R.string.ex_reset_done,
                                        AppLocale.programName(context, curProgName),
                                        AppLocale.programLevel(context, defaultLvl)
                                    )
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Purple100),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.ex_reset_prog), color = Purple700, fontWeight = FontWeight.Bold) }
                            if (resetDoneMsg.isNotBlank()) {
                                Text(resetDoneMsg, color = Emerald600, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            "athkar" -> {
                item {
                    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
                    var schedules by remember { mutableStateOf(db.getAthkarSchedules()) }
                    var vib by remember { mutableStateOf(db.getSectionSetting("athkar", "vibrate_on_count", "1") == "1") }
                    var resetMsg by remember { mutableStateOf("") }
                    LaunchedEffect(Unit) {
                        val freshSchedules = withContext(Dispatchers.IO) {
                            AthkarRepository.ensureSeeded(context, db)
                            db.getAthkarSchedules()
                        }
                        schedules = freshSchedules
                    }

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
                    val prayers = remember(lat, lng, adj, isArabic) {
                        EgyptianPrayerEngine.calculate(Calendar.getInstance(), lat, lng, adj, isArabic = isArabic)
                    }
                    val fajrMin = prayers.slots.first { it.key == "fajr" }.minutesFromMidnight
                    val sunriseMin = prayers.sunriseMinutes
                    val asrMin = prayers.slots.first { it.key == "asr" }.minutesFromMidnight
                    val maghribMin = prayers.slots.first { it.key == "maghrib" }.minutesFromMidnight

                    fun updateCfg(updated: AthkarScheduleConfig) {
                        db.upsertAthkarSchedule(updated)
                        schedules = db.getAthkarSchedules()
                        AlarmScheduler.rescheduleAllAsync(context)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(stringResource(R.string.athkar_session_vib_card), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Text(stringResource(R.string.athkar_vibrate_count), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Switch(checked = vib, onCheckedChange = {
                                        vib = it
                                        db.setSectionSetting("athkar", "vibrate_on_count", if (it) "1" else "0")
                                    })
                                }
                                Button(
                                    onClick = {
                                        db.resetAthkarSessionProgress(today)
                                        resetMsg = context.getString(R.string.athkar_reset_done)
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = Purple100),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.athkar_reset_today), color = Purple700, fontWeight = FontWeight.Bold)
                                }
                                if (resetMsg.isNotBlank()) {
                                    Text(resetMsg, color = Emerald600, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(stringResource(R.string.athkar_schedules_card), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)

                                schedules.forEach { cfg ->
                                    val isPrayerLinkedType = cfg.scheduleKey == "morning" || cfg.scheduleKey == "evening"
                                    val prayerRangeText = when (cfg.scheduleKey) {
                                        "morning" -> {
                                            val sMin = if (cfg.timeMode == "prayer") (fajrMin + cfg.offsetMinutes).coerceIn(0, 1439) else cfg.hour24 * 60 + cfg.minute
                                            "${TimeFormat12h.formatTotalMinutes(sMin, isArabic)} - ${TimeFormat12h.formatTotalMinutes(sunriseMin, isArabic)}"
                                        }
                                        "evening" -> {
                                            val sMin = if (cfg.timeMode == "prayer") (asrMin + cfg.offsetMinutes).coerceIn(0, 1439) else cfg.hour24 * 60 + cfg.minute
                                            "${TimeFormat12h.formatTotalMinutes(sMin, isArabic)} - ${TimeFormat12h.formatTotalMinutes(maghribMin, isArabic)}"
                                        }
                                        else -> TimeFormat12h.format(cfg.hour24, cfg.minute, isArabic)
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(AppLocale.athkarSectionTitle(context, cfg.scheduleKey, cfg.labelAr), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                    Text(prayerRangeText, fontSize = 12.sp, color = Purple700, fontWeight = FontWeight.SemiBold)
                                                }
                                                Switch(checked = cfg.enabled, onCheckedChange = { on ->
                                                    updateCfg(cfg.copy(enabled = on))
                                                })
                                            }

                                            if (isPrayerLinkedType) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    val pMode = cfg.timeMode == "prayer"
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (pMode) Purple700 else Purple100,
                                                        modifier = Modifier.clickable { updateCfg(cfg.copy(timeMode = "prayer")) }
                                                    ) {
                                                        Text(stringResource(R.string.athkar_mode_prayer), color = if (pMode) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                                    }
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (!pMode) Purple700 else Purple100,
                                                        modifier = Modifier.clickable { updateCfg(cfg.copy(timeMode = "fixed")) }
                                                    ) {
                                                        Text(stringResource(R.string.athkar_mode_fixed), color = if (!pMode) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                                    }
                                                }
                                                if (cfg.timeMode == "prayer") {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        val offsetTxt = stringResource(
                                                            if (cfg.scheduleKey == "morning") R.string.athkar_after_fajr else R.string.athkar_after_asr,
                                                            cfg.offsetMinutes
                                                        )
                                                        Text(offsetTxt, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                                                updateCfg(cfg.copy(offsetMinutes = (cfg.offsetMinutes - 5).coerceAtLeast(0)))
                                                            }) { Text(stringResource(R.string.time_minus_5m), color = Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                                                            Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                                                updateCfg(cfg.copy(offsetMinutes = (cfg.offsetMinutes + 5).coerceAtMost(60)))
                                                            }) { Text(stringResource(R.string.time_plus_5m), color = Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                                                        }
                                                    }
                                                }
                                            }

                                            if (!isPrayerLinkedType || cfg.timeMode == "fixed") {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                                            updateCfg(cfg.copy(hour24 = (cfg.hour24 + 1) % 24))
                                                        }) { Text(stringResource(R.string.time_plus_hour), color = Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                                                        Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                                            updateCfg(cfg.copy(minute = (cfg.minute + 15) % 60))
                                                        }) { Text(stringResource(R.string.time_plus_15m), color = Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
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
            }
        }

        item {
            Button(
                onClick = onOpenRingtones,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(stringResource(R.string.sec_ringtone_btn), color = White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
