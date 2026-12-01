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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manara.studyorganizer.R
import com.manara.studyorganizer.data.RingtoneConfig
import com.manara.studyorganizer.data.ScheduleItem
import com.manara.studyorganizer.utils.AppLocale
import com.manara.studyorganizer.ui.theme.Emerald100
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.Rose500
import com.manara.studyorganizer.ui.theme.White
import com.manara.studyorganizer.utils.ArabicNormalizer
import com.manara.studyorganizer.utils.TimeFormat12h
import java.util.Calendar

private val WEEK_DAYS = listOf("السبت", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة")

fun currentArabicDayName(): String {
    return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
        Calendar.SATURDAY -> "السبت"
        Calendar.SUNDAY -> "الأحد"
        Calendar.MONDAY -> "الاثنين"
        Calendar.TUESDAY -> "الثلاثاء"
        Calendar.WEDNESDAY -> "الأربعاء"
        Calendar.THURSDAY -> "الخميس"
        else -> "الجمعة"
    }
}

@Composable
fun ScheduleScreen(
    scheduleItems: List<ScheduleItem>,
    selectedSection: Int,
    availableRingtones: List<RingtoneConfig>,
    onUpsertItem: (ScheduleItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onStartStudy: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val isArabic = AppLocale.resolveIsArabic(context)
    var selectedDay by remember { mutableStateOf(currentArabicDayName()) }
    var searchQuery by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<ScheduleItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val filtered = remember(scheduleItems, selectedDay, selectedSection, searchQuery, isArabic) {
        scheduleItems.filter { item ->
            val secOk = item.section == null || item.section == selectedSection
            if (!secOk) return@filter false
            if (searchQuery.isNotBlank()) {
                AppLocale.matchesBilingual(
                    searchQuery,
                    item.title,
                    item.location,
                    AppLocale.locationLabel(context, item.location),
                    item.day,
                    AppLocale.dayName(context, item.day),
                    item.type,
                    AppLocale.scheduleType(context, item.type)
                )
            } else {
                item.day == selectedDay || item.frequency == "يومي"
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header + Search + Settings Gear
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
                            Text(
                                text = stringResource(R.string.schedule_title),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.schedule_subtitle, selectedSection),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Purple600
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onOpenSettings() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = Emerald600,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.schedule_search_hint), fontSize = 13.sp) },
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
                        WEEK_DAYS.forEach { day ->
                            val isSel = day == selectedDay && searchQuery.isBlank()
                            Surface(
                                shape = CircleShape,
                                color = if (isSel) Purple700 else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable {
                                    searchQuery = ""
                                    selectedDay = day
                                }
                            ) {
                                Text(
                                    text = AppLocale.dayName(context, day),
                                    color = if (isSel) White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(shape = CircleShape, color = Purple100) {
                                        Text(
                                            text = AppLocale.scheduleType(context, item.type),
                                            color = Purple700,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(shape = CircleShape, color = Emerald100) {
                                        Text(
                                            text = AppLocale.frequencyName(context, item.frequency),
                                            color = Emerald600,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${TimeFormat12h.format(item.startHour24, item.startMinute, isArabic)} - ${TimeFormat12h.format(item.endHour24, item.endMinute, isArabic)}",
                                    color = Purple700,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${AppLocale.dayName(context, item.day)} • ${AppLocale.locationLabel(context, item.location)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onStartStudy(item.title) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.type_study), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Purple100)
                                            .clickable {
                                                editingItem = item
                                                showEditor = true
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = Purple700, modifier = Modifier.size(17.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Rose500.copy(alpha = 0.14f))
                                            .clickable { onDeleteItem(item.id) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = Rose500, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingItem = null
                showEditor = true
            },
            shape = CircleShape,
            containerColor = Emerald600,
            contentColor = White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
        }
    }

    if (showEditor) {
        ScheduleEditorDialog(
            initial = editingItem,
            defaultDay = selectedDay,
            availableRingtones = availableRingtones,
            onDismiss = { showEditor = false },
            onSave = { saved ->
                onUpsertItem(saved)
                showEditor = false
            }
        )
    }
}

@Composable
private fun ScheduleEditorDialog(
    initial: ScheduleItem?,
    defaultDay: String,
    availableRingtones: List<RingtoneConfig>,
    onDismiss: () -> Unit,
    onSave: (ScheduleItem) -> Unit
) {
    val context = LocalContext.current
    val isArabic = AppLocale.resolveIsArabic(context)
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var location by remember { mutableStateOf(initial?.location ?: "مذاكرة") }
    var day by remember { mutableStateOf(initial?.day ?: defaultDay) }
    var type by remember { mutableStateOf(initial?.type ?: "مذاكرة") }
    var frequency by remember { mutableStateOf(initial?.frequency ?: "أسبوعي") }
    var sectionScope by remember { mutableStateOf(initial?.section) }
    var customSound by remember { mutableStateOf(initial?.customSound) }

    val initStart = TimeFormat12h.from24Hour(initial?.startHour24 ?: 18)
    var startHour12 by remember { mutableIntStateOf(initStart.first) }
    var startMinute by remember { mutableIntStateOf(initial?.startMinute ?: 0) }
    var startIsPm by remember { mutableStateOf(initStart.second) }

    val initEnd = TimeFormat12h.from24Hour(initial?.endHour24 ?: 20)
    var endHour12 by remember { mutableIntStateOf(initEnd.first) }
    var endMinute by remember { mutableIntStateOf(initial?.endMinute ?: 0) }
    var endIsPm by remember { mutableStateOf(initEnd.second) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(if (initial == null) R.string.schedule_add_title else R.string.schedule_edit_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.schedule_field_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(stringResource(R.string.schedule_field_location)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(stringResource(R.string.schedule_field_day), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WEEK_DAYS.forEach { d ->
                        val sel = d == day
                        Surface(
                            shape = CircleShape,
                            color = if (sel) Purple700 else Purple100,
                            modifier = Modifier.clickable { day = d }
                        ) {
                            Text(AppLocale.dayName(context, d), color = if (sel) White else Purple700, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }

                Text(stringResource(R.string.schedule_field_frequency), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("مرة واحدة", "يومي", "أسبوعي").forEach { f ->
                        val sel = f == frequency
                        Surface(
                            shape = CircleShape,
                            color = if (sel) Emerald600 else Emerald100,
                            modifier = Modifier.clickable { frequency = f }
                        ) {
                            Text(AppLocale.frequencyName(context, f), color = if (sel) White else Emerald600, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }

                Text(stringResource(R.string.schedule_field_type), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("محاضرة", "سكشن", "مذاكرة", "أونلاين").forEach { t ->
                        val sel = t == type
                        Surface(
                            shape = CircleShape,
                            color = if (sel) Purple700 else Purple100,
                            modifier = Modifier.clickable { type = t }
                        ) {
                            Text(AppLocale.scheduleType(context, t), color = if (sel) White else Purple700, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }

                Text(stringResource(R.string.schedule_field_section), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        null to stringResource(R.string.action_all),
                        1 to stringResource(R.string.section_num, 1),
                        2 to stringResource(R.string.section_num, 2)
                    ).forEach { (sec, lbl) ->
                        val sel = sectionScope == sec
                        Surface(
                            shape = CircleShape,
                            color = if (sel) Purple700 else Purple100,
                            modifier = Modifier.clickable { sectionScope = sec }
                        ) {
                            Text(lbl, color = if (sel) White else Purple700, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }

                // 12-hour Start Time Picker
                TimePicker12hRow(
                    label = stringResource(R.string.schedule_start_time),
                    hour12 = startHour12,
                    minute = startMinute,
                    isPm = startIsPm,
                    isArabic = isArabic,
                    onHourChange = { startHour12 = it },
                    onMinuteChange = { startMinute = it },
                    onPmChange = { startIsPm = it }
                )

                // 12-hour End Time Picker
                TimePicker12hRow(
                    label = stringResource(R.string.schedule_end_time),
                    hour12 = endHour12,
                    minute = endMinute,
                    isPm = endIsPm,
                    isArabic = isArabic,
                    onHourChange = { endHour12 = it },
                    onMinuteChange = { endMinute = it },
                    onPmChange = { endIsPm = it }
                )

                Text(stringResource(R.string.schedule_custom_ringtone), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (customSound == null) Purple700 else Purple100,
                        modifier = Modifier.clickable { customSound = null }
                    ) {
                        Text(stringResource(R.string.schedule_section_default), color = if (customSound == null) White else Purple700, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                    availableRingtones.forEach { ring ->
                        val sel = customSound == ring.assetPath
                        Surface(
                            shape = CircleShape,
                            color = if (sel) Purple700 else Purple100,
                            modifier = Modifier.clickable { customSound = ring.assetPath }
                        ) {
                            Text(ring.displayName, color = if (sel) White else Purple700, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            ScheduleItem(
                                id = initial?.id ?: "sch_${System.currentTimeMillis()}",
                                day = day,
                                title = title.trim(),
                                startHour24 = TimeFormat12h.to24Hour(startHour12, startIsPm),
                                startMinute = startMinute,
                                endHour24 = TimeFormat12h.to24Hour(endHour12, endIsPm),
                                endMinute = endMinute,
                                location = location.ifBlank { "مذاكرة" },
                                type = type,
                                section = sectionScope,
                                frequency = frequency,
                                customSound = customSound,
                                enabled = initial?.enabled ?: true
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
            ) {
                Text(stringResource(R.string.action_save), color = White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun TimePicker12hRow(
    label: String,
    hour12: Int,
    minute: Int,
    isPm: Boolean,
    isArabic: Boolean,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    onPmChange: (Boolean) -> Unit
) {
    val amStr = TimeFormat12h.periodLabel(false, isArabic)
    val pmStr = TimeFormat12h.periodLabel(true, isArabic)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "$label: ${hour12.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')} ${TimeFormat12h.periodLabel(isPm, isArabic)}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Purple700
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable { onHourChange(if (hour12 >= 12) 1 else hour12 + 1) }) {
                Text(stringResource(R.string.time_plus_hour), fontSize = 11.sp, color = Purple700, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
            }
            Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable { onMinuteChange((minute + 5) % 60) }) {
                Text(stringResource(R.string.time_plus_5m), fontSize = 11.sp, color = Purple700, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
            }
            Surface(
                shape = CircleShape,
                color = if (!isPm) Emerald600 else Purple100,
                modifier = Modifier.clickable { onPmChange(false) }
            ) {
                Text(amStr, fontSize = 11.sp, color = if (!isPm) White else Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
            }
            Surface(
                shape = CircleShape,
                color = if (isPm) Emerald600 else Purple100,
                modifier = Modifier.clickable { onPmChange(true) }
            ) {
                Text(pmStr, fontSize = 11.sp, color = if (isPm) White else Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
            }
        }
    }
}
