package com.manara.studyorganizer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.manara.studyorganizer.R
import com.manara.studyorganizer.utils.AppLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manara.studyorganizer.alarm.ActiveAlarmUi
import com.manara.studyorganizer.alarm.AlarmStateHolder
import com.manara.studyorganizer.audio.NativeAudioPlayer
import com.manara.studyorganizer.audio.RingtoneRepository
import com.manara.studyorganizer.data.ScheduleItem
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.prayer.EgyptianPrayerEngine
import com.manara.studyorganizer.prayer.PrayerAdjustment
import com.manara.studyorganizer.ui.navigation.NavTab
import com.manara.studyorganizer.ui.theme.Emerald100
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.White
import com.manara.studyorganizer.utils.TimeFormat12h
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar

@Composable
fun HomeScreen(
    section: Int,
    db: StudyDatabaseHelper,
    scheduleItems: List<ScheduleItem>,
    initialSubject: String,
    onNavigateTab: (NavTab) -> Unit,
    onOpenPrayers: () -> Unit,
    onCompleteStudy: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedSubject by remember(initialSubject) { mutableStateOf(initialSubject) }
    var timerSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }

    var coords by remember { mutableStateOf(30.0444 to 31.2357) }
    var adj by remember { mutableStateOf(PrayerAdjustment()) }
    val isArabic = AppLocale.resolveIsArabic(context)
    var prayerData by remember(coords, adj, isArabic) {
        mutableStateOf(EgyptianPrayerEngine.calculate(Calendar.getInstance(), coords.first, coords.second, adj, isArabic = isArabic))
    }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            readOfflineCoordinates(context, db) to PrayerAdjustment(
                fajr = db.getSectionSetting("prayers", "adj_fajr", "0").toIntOrNull() ?: 0,
                sunrise = db.getSectionSetting("prayers", "adj_sunrise", "0").toIntOrNull() ?: 0,
                dhuhr = db.getSectionSetting("prayers", "adj_dhuhr", "0").toIntOrNull() ?: 0,
                asr = db.getSectionSetting("prayers", "adj_asr", "0").toIntOrNull() ?: 0,
                maghrib = db.getSectionSetting("prayers", "adj_maghrib", "0").toIntOrNull() ?: 0,
                isha = db.getSectionSetting("prayers", "adj_isha", "0").toIntOrNull() ?: 0
            )
        }
        coords = loaded.first
        adj = loaded.second
    }

    LaunchedEffect(coords, adj, isArabic) {
        while (true) {
            prayerData = EgyptianPrayerEngine.calculate(Calendar.getInstance(), coords.first, coords.second, adj, isArabic = isArabic)
            delay(30_000L)
        }
    }

    LaunchedEffect(isRunning) {
        while (isRunning && timerSeconds > 0) {
            delay(1000L)
            timerSeconds--
            if (timerSeconds == 0) {
                isRunning = false
                val studySound = withContext(Dispatchers.IO) {
                    RingtoneRepository.getSoundForSection(context, db, "schedule")
                }
                NativeAudioPlayer.play(context, studySound, loop = true, asAlarm = true)
                AlarmStateHolder.setActive(
                    ActiveAlarmUi(context.getString(R.string.study_alarm_title, selectedSubject), "home", studySound, selectedSubject)
                )
                onCompleteStudy(selectedSubject)
                timerSeconds = 25 * 60
            }
        }
    }

    val mins = timerSeconds / 60
    val secs = timerSeconds % 60
    val timerText = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"

    val todayName = remember { currentArabicDayName() }
    val todayClasses = remember(scheduleItems, todayName, section) {
        scheduleItems.filter { item ->
            val secOk = item.section == null || item.section == section
            secOk && (item.day == todayName || item.frequency == "يومي")
        }
    }
    val subjectsList = remember(scheduleItems, section) {
        scheduleItems.filter { it.section == null || it.section == section }.map { it.title }.distinct()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Next Prayer Card
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenPrayers() }
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Emerald100),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Emerald600, modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(stringResource(R.string.home_next_prayer), color = Emerald600, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    stringResource(
                                        R.string.home_prayer_label,
                                        AppLocale.prayerName(context, prayerData.nextPrayer.key, prayerData.nextPrayer.name)
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(prayerData.nextPrayer.formatted12h, color = Purple700, fontSize = 19.sp, fontWeight = FontWeight.Black)
                            Text(
                                stringResource(R.string.home_remaining, EgyptianPrayerEngine.formatCountdown(prayerData.minutesRemaining, context)),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        prayerData.slots.forEach { slot ->
                            val isNext = slot.key == prayerData.nextPrayer.key
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isNext) Purple700 else MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(vertical = 8.dp, horizontal = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(slot.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isNext) White else MaterialTheme.colorScheme.onSurface)
                                Text(slot.formatted12h, fontSize = 9.sp, color = if (isNext) White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // 2. Today's Schedule Card
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateTab(NavTab.SCHEDULE) }
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Purple100),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Purple700, modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.home_today_schedule, AppLocale.dayName(context, todayName)),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    stringResource(R.string.home_classes_count, section, todayClasses.size),
                                    color = Purple600,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.nav_schedule),
                            color = Emerald600,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    if (todayClasses.isEmpty()) {
                        Text(stringResource(R.string.home_no_classes), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            todayClasses.take(4).forEach { cls ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cls.title, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${AppLocale.locationLabel(context, cls.location)} • ${AppLocale.scheduleType(context, cls.type)}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${TimeFormat12h.format(cls.startHour24, cls.startMinute, isArabic)} - ${TimeFormat12h.format(cls.endHour24, cls.endMinute, isArabic)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Purple700
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Current Study Session Card
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Emerald100),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = Emerald600, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(stringResource(R.string.home_current_study), color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(selectedSubject, color = Purple600, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjectsList.forEach { subj ->
                            val sel = subj == selectedSubject
                            Surface(
                                shape = CircleShape,
                                color = if (sel) Purple700 else Purple100,
                                modifier = Modifier.clickable { selectedSubject = subj }
                            ) {
                                Text(subj, color = if (sel) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(timerText, fontSize = 38.sp, fontWeight = FontWeight.Black, color = Purple700)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { isRunning = !isRunning },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
                        ) {
                            Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isRunning) stringResource(R.string.home_pause) else stringResource(R.string.action_start), color = White, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                isRunning = false
                                timerSeconds = 25 * 60
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple100)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Purple700)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_reset), color = Purple700, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
