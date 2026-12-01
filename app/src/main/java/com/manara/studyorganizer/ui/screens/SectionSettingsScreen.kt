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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.manara.studyorganizer.utils.TimeFormat12h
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
    val title = when (sectionKey) {
        "prayers" -> "إعدادات الصلوات"
        "schedule" -> "إعدادات الجدول"
        "quran" -> "إعدادات المصحف"
        "books" -> "إعدادات الكتب"
        "exercises" -> "إعدادات التمارين"
        "athkar" -> "إعدادات الأذكار"
        else -> "إعدادات القسم"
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
                    TextButton(onClick = onBack) { Text("رجوع", color = Purple700, fontWeight = FontWeight.Bold) }
                }
            }
        }

        when (sectionKey) {
            "prayers" -> {
                item {
                    var method by remember { mutableStateOf(db.getSectionSetting("prayers", "method", "egyptian")) }
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("طريقة الحساب", fontWeight = FontWeight.Bold)
                            listOf("egyptian" to "الهيئة المصرية العامة للمساحة", "makkah" to "أم القرى").forEach { (k, lbl) ->
                                val sel = method == k
                                Surface(
                                    shape = CircleShape,
                                    color = if (sel) Purple700 else Purple100,
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        method = k
                                        db.setSectionSetting("prayers", "method", k)
                                        AlarmScheduler.rescheduleAll(context)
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
                            Text("تعديل الدقائق والإشعارات", fontWeight = FontWeight.Bold)
                            listOf("fajr" to "الفجر", "dhuhr" to "الظهر", "asr" to "العصر", "maghrib" to "المغرب", "isha" to "العشاء").forEach { (pk, pName) ->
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
                                            AlarmScheduler.rescheduleAll(context)
                                        }) { Text("-", color = Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold) }
                                        Text("$adj د", fontWeight = FontWeight.Bold)
                                        Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                            adj += 1
                                            db.setSectionSetting("prayers", "adj_$pk", adj.toString())
                                            AlarmScheduler.rescheduleAll(context)
                                        }) { Text("+", color = Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold) }
                                        Switch(checked = enabled, onCheckedChange = {
                                            enabled = it
                                            db.setSectionSetting("prayers", "notify_$pk", if (it) "1" else "0")
                                            AlarmScheduler.rescheduleAll(context)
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
                            Text("رقم السكشن", fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1, 2).forEach { s ->
                                    val sel = sec == s
                                    Surface(shape = CircleShape, color = if (sel) Purple700 else Purple100, modifier = Modifier.weight(1f).clickable {
                                        sec = s
                                        onSectionChanged(s)
                                        AlarmScheduler.rescheduleAll(context)
                                    }) {
                                        Text("سكشن $s", color = if (sel) White else Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("إشعارات الجدول", fontWeight = FontWeight.Bold)
                                Switch(checked = notify, onCheckedChange = {
                                    notify = it
                                    db.setSectionSetting("schedule", "notify_enabled", if (it) "1" else "0")
                                    AlarmScheduler.rescheduleAll(context)
                                })
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("التنبيه المسبق: $preMin د", fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(0, 5, 10, 15).forEach { m ->
                                        Surface(shape = CircleShape, color = if (preMin == m) Emerald600 else Purple100, modifier = Modifier.clickable {
                                            preMin = m
                                            db.setSectionSetting("schedule", "pre_alert_minutes", m.toString())
                                            AlarmScheduler.rescheduleAll(context)
                                        }) {
                                            Text("$m", color = if (preMin == m) White else Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("التقييم بعد الجلسة", fontWeight = FontWeight.Bold)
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
                    var fontSp by remember { mutableIntStateOf(db.getSectionSetting("quran", "font_size", "20").toIntOrNull() ?: 20) }
                    var night by remember { mutableStateOf(db.getSectionSetting("quran", "night_mode", "0") == "1") }
                    var bms by remember { mutableStateOf(db.getQuranBookmarks()) }
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("حجم الخط: $fontSp", fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                        fontSp = (fontSp - 2).coerceAtLeast(16)
                                        db.setSectionSetting("quran", "font_size", fontSp.toString())
                                    }) { Text("-", color = Purple700, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), fontWeight = FontWeight.Bold) }
                                    Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                        fontSp = (fontSp + 2).coerceAtMost(30)
                                        db.setSectionSetting("quran", "font_size", fontSp.toString())
                                    }) { Text("+", color = Purple700, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), fontWeight = FontWeight.Bold) }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("الوضع الليلي للمصحف", fontWeight = FontWeight.Bold)
                                Switch(checked = night, onCheckedChange = {
                                    night = it
                                    db.setSectionSetting("quran", "night_mode", if (it) "1" else "0")
                                })
                            }
                            Text("العلامات المرجعية (${bms.size})", fontWeight = FontWeight.Bold)
                            bms.forEach { bm ->
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Text(bm["label"].toString(), fontSize = 13.sp)
                                    TextButton(onClick = {
                                        db.deleteQuranBookmark(bm["id"] as Long)
                                        bms = db.getQuranBookmarks()
                                    }) { Text("حذف") }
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
                    val storedMb = remember { String.format("%.2f MB", BooksRepository.calculateStoredBooksMb(context)) }
                    var plans by remember { mutableStateOf(db.getReadingPlans()) }
                    var savedBooks by remember { mutableStateOf(db.getBooksWithSavedVerifiedPages()) }
                    val activePlan = plans.firstOrNull()

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("اتجاه التمرير", fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("horizontal" to "أفقي", "vertical" to "عمودي").forEach { (k, lbl) ->
                                        val sel = scrollDir == k
                                        Surface(shape = CircleShape, color = if (sel) Purple700 else Purple100, modifier = Modifier.weight(1f).clickable {
                                            scrollDir = k
                                            db.setSectionSetting("books", "scroll_direction", k)
                                        }) {
                                            Text(lbl, color = if (sel) White else Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
                                        }
                                    }
                                }
                                Text("حجم العرض الافتراضي", fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("1.0", "1.25", "1.5").forEach { z ->
                                        val sel = zoom == z
                                        Surface(shape = CircleShape, color = if (sel) Emerald600 else Purple100, modifier = Modifier.clickable {
                                            zoom = z
                                            db.setSectionSetting("books", "default_zoom", z)
                                        }) { Text("${z}x", color = if (sel) White else Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
                                    }
                                }
                                Text("حجم الكتب المخزنة على الجهاز: $storedMb", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (activePlan != null) {
                            var verifyDelay by remember(activePlan.id) { mutableIntStateOf(activePlan.verifyDelayMinutes) }
                            var autoFail by remember(activePlan.id) { mutableIntStateOf(activePlan.autoFailMinutes) }
                            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("إعدادات التحقق: ${activePlan.bookName}", fontWeight = FontWeight.ExtraBold)
                                    Text("الصفحات اليومية: ${activePlan.dailyPages} • ${TimeFormat12h.format(activePlan.hour24, activePlan.minute)}", fontSize = 12.sp, color = Purple700, fontWeight = FontWeight.Bold)

                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("مدة إشعار التحقق: $verifyDelay د", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(30, 60, 90).forEach { m ->
                                                Surface(shape = CircleShape, color = if (verifyDelay == m) Emerald600 else Purple100, modifier = Modifier.clickable {
                                                    verifyDelay = m
                                                    db.upsertReadingPlan(activePlan.copy(verifyDelayMinutes = m))
                                                    plans = db.getReadingPlans()
                                                    AlarmScheduler.rescheduleAll(context)
                                                }) { Text("${m}د", color = if (verifyDelay == m) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                                            }
                                        }
                                    }

                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("الإلغاء التلقائي: $autoFail د", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(60, 120, 180).forEach { m ->
                                                Surface(shape = CircleShape, color = if (autoFail == m) Purple700 else Purple100, modifier = Modifier.clickable {
                                                    autoFail = m
                                                    db.upsertReadingPlan(activePlan.copy(autoFailMinutes = m))
                                                    plans = db.getReadingPlans()
                                                    AlarmScheduler.rescheduleAll(context)
                                                }) { Text("${m / 60}س", color = if (autoFail == m) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("مسح الصفحات المحفوظة لكتاب", fontWeight = FontWeight.ExtraBold)
                                if (savedBooks.isEmpty()) {
                                    Text("لا توجد صفحات محفوظة", fontSize = 12.sp)
                                } else {
                                    savedBooks.forEach { bName ->
                                        val pCount = db.getVerifiedPagesForBook(bName).size
                                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                            Text("$bName ($pCount ص)", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            TextButton(onClick = {
                                                db.clearVerifiedPagesForBook(bName)
                                                savedBooks = db.getBooksWithSavedVerifiedPages()
                                            }) { Text("مسح", fontWeight = FontWeight.Bold) }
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
                            Text("المستوى الافتراضي", fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("مبتدئ", "متوسط", "متقدم", "جنوني").forEach { lvl ->
                                    val sel = defaultLvl == lvl
                                    Surface(shape = CircleShape, color = if (sel) Purple700 else Purple100, modifier = Modifier.weight(1f).clickable {
                                        defaultLvl = lvl
                                        db.setSectionSetting("exercises", "default_level", lvl)
                                    }) { Text(lvl, color = if (sel) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)) }
                                }
                            }

                            Text("البرنامج الحالي", fontWeight = FontWeight.Bold)
                            listOf("كامل الجسم", "البطن", "الصدر", "الذراعين", "الأرجل", "الكتف والظهر").chunked(3).forEach { rowProgs ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    rowProgs.forEach { pName ->
                                        val sel = curProgName == pName
                                        Surface(shape = CircleShape, color = if (sel) Emerald600 else Purple100, modifier = Modifier.weight(1f).clickable {
                                            curProgName = pName
                                            db.setSectionSetting("exercises", "current_program", pName)
                                        }) { Text(pName, color = if (sel) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)) }
                                    }
                                }
                            }

                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("إشعار التمرين اليومي", fontWeight = FontWeight.Bold)
                                Switch(checked = notify, onCheckedChange = {
                                    notify = it
                                    db.setSectionSetting("exercises", "notify_enabled", if (it) "1" else "0")
                                    AlarmScheduler.rescheduleAll(context)
                                })
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("تذكير إذا فاتني التمرين", fontWeight = FontWeight.Bold)
                                Switch(checked = missedReminder, onCheckedChange = {
                                    missedReminder = it
                                    db.setSectionSetting("exercises", "missed_reminder", if (it) "1" else "0")
                                    AlarmScheduler.rescheduleAll(context)
                                })
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("وقت التمرين: ${TimeFormat12h.format(alarmH, alarmM)}", fontWeight = FontWeight.Bold, color = Purple700)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                        alarmH = (alarmH + 1) % 24
                                        db.setSectionSetting("exercises", "alarm_hour", alarmH.toString())
                                        AlarmScheduler.rescheduleAll(context)
                                    }) { Text("+ ساعة", color = Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold) }
                                    Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                        alarmM = (alarmM + 15) % 60
                                        db.setSectionSetting("exercises", "alarm_min", alarmM.toString())
                                        AlarmScheduler.rescheduleAll(context)
                                    }) { Text("+15 د", color = Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold) }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("الراحة: $restSec ث", fontWeight = FontWeight.Bold)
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
                                Text("السرعة الافتراضية", fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("slow" to "بطيء", "normal" to "عادي", "fast" to "سريع").forEach { (k, lbl) ->
                                        Surface(shape = CircleShape, color = if (speedKey == k) Purple700 else Purple100, modifier = Modifier.clickable {
                                            speedKey = k
                                            db.setSectionSetting("exercises", "default_speed", k)
                                        }) { Text(lbl, color = if (speedKey == k) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("صوت العدّ", fontWeight = FontWeight.Bold)
                                Switch(checked = repSound, onCheckedChange = {
                                    repSound = it
                                    db.setSectionSetting("exercises", "rep_sound", if (it) "1" else "0")
                                })
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("اهتزاز العدّ", fontWeight = FontWeight.Bold)
                                Switch(checked = repVib, onCheckedChange = {
                                    repVib = it
                                    db.setSectionSetting("exercises", "rep_vib", if (it) "1" else "0")
                                })
                            }
                            Button(
                                onClick = {
                                    db.resetProgramProgress("prog_${defaultLvl}_${curProgName}")
                                    resetDoneMsg = "تمت إعادة ضبط $curProgName ($defaultLvl)"
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Purple100),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("إعادة ضبط تقدّم البرنامج الحالي", color = Purple700, fontWeight = FontWeight.Bold) }
                            if (resetDoneMsg.isNotBlank()) {
                                Text(resetDoneMsg, color = Emerald600, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            "athkar" -> {
                item {
                    AthkarRepository.ensureSeeded(context, db)
                    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
                    var schedules by remember { mutableStateOf(db.getAthkarSchedules()) }
                    var vib by remember { mutableStateOf(db.getSectionSetting("athkar", "vibrate_on_count", "1") == "1") }
                    var resetMsg by remember { mutableStateOf("") }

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
                    val prayers = remember(lat, lng, adj) {
                        EgyptianPrayerEngine.calculate(Calendar.getInstance(), lat, lng, adj)
                    }
                    val fajrMin = prayers.slots.first { it.key == "fajr" }.minutesFromMidnight
                    val sunriseMin = prayers.sunriseMinutes
                    val asrMin = prayers.slots.first { it.key == "asr" }.minutesFromMidnight
                    val maghribMin = prayers.slots.first { it.key == "maghrib" }.minutesFromMidnight

                    fun updateCfg(updated: AthkarScheduleConfig) {
                        db.upsertAthkarSchedule(updated)
                        schedules = db.getAthkarSchedules()
                        AlarmScheduler.rescheduleAll(context)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("إعدادات الجلسة والاهتزاز", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Text("الاهتزاز عند العدّ", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Switch(checked = vib, onCheckedChange = {
                                        vib = it
                                        db.setSectionSetting("athkar", "vibrate_on_count", if (it) "1" else "0")
                                    })
                                }
                                Button(
                                    onClick = {
                                        db.resetAthkarSessionProgress(today)
                                        resetMsg = "تمت إعادة ضبط تقدّم جلسات اليوم"
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = Purple100),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("إعادة ضبط تقدّم الجلسة", color = Purple700, fontWeight = FontWeight.Bold)
                                }
                                if (resetMsg.isNotBlank()) {
                                    Text(resetMsg, color = Emerald600, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("أوقات وإشعارات الأذكار", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)

                                schedules.forEach { cfg ->
                                    val isPrayerLinkedType = cfg.scheduleKey == "morning" || cfg.scheduleKey == "evening"
                                    val prayerRangeText = when (cfg.scheduleKey) {
                                        "morning" -> {
                                            val sMin = if (cfg.timeMode == "prayer") (fajrMin + cfg.offsetMinutes).coerceIn(0, 1439) else cfg.hour24 * 60 + cfg.minute
                                            "${TimeFormat12h.formatTotalMinutes(sMin)} ← ${TimeFormat12h.formatTotalMinutes(sunriseMin)}"
                                        }
                                        "evening" -> {
                                            val sMin = if (cfg.timeMode == "prayer") (asrMin + cfg.offsetMinutes).coerceIn(0, 1439) else cfg.hour24 * 60 + cfg.minute
                                            "${TimeFormat12h.formatTotalMinutes(sMin)} ← ${TimeFormat12h.formatTotalMinutes(maghribMin)}"
                                        }
                                        else -> TimeFormat12h.format(cfg.hour24, cfg.minute)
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
                                                    Text(cfg.labelAr, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
                                                        Text("حسب الصلاة", color = if (pMode) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                                    }
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (!pMode) Purple700 else Purple100,
                                                        modifier = Modifier.clickable { updateCfg(cfg.copy(timeMode = "fixed")) }
                                                    ) {
                                                        Text("وقت مخصص", color = if (!pMode) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                                    }
                                                }
                                                if (cfg.timeMode == "prayer") {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        val baseLabel = if (cfg.scheduleKey == "morning") "بعد الفجر بـ" else "بعد العصر بـ"
                                                        Text("$baseLabel ${cfg.offsetMinutes} د", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                                                updateCfg(cfg.copy(offsetMinutes = (cfg.offsetMinutes - 5).coerceAtLeast(0)))
                                                            }) { Text("-5 د", color = Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                                                            Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                                                updateCfg(cfg.copy(offsetMinutes = (cfg.offsetMinutes + 5).coerceAtMost(60)))
                                                            }) { Text("+5 د", color = Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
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
                                                        }) { Text("+ ساعة", color = Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                                                        Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                                                            updateCfg(cfg.copy(minute = (cfg.minute + 15) % 60))
                                                        }) { Text("+15 د", color = Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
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
                Text("نغمة القسم", color = White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
