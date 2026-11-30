package com.manara.studyorganizer.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.manara.studyorganizer.alarm.AlarmScheduler
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.ui.theme.Emerald100
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.Rose500
import com.manara.studyorganizer.ui.theme.White
import com.manara.studyorganizer.utils.TimeFormat12h
import java.util.Calendar

@Composable
fun GeneralSettingsScreen(
    db: StudyDatabaseHelper,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSectionSettings: (String) -> Unit,
    onOpenRingtones: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var statsRange by remember { mutableIntStateOf(0) } // 0=يومي, 1=أسبوعي, 2=شهري
    var evals by remember { mutableStateOf(db.getEvaluations()) }
    var logs by remember { mutableStateOf(db.getNotificationLogs()) }
    var statusBanner by remember { mutableStateOf("") }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(db.exportBackupJson().toByteArray(Charsets.UTF_8))
                }
                statusBanner = "تم تصدير النسخة الاحتياطية"
            } catch (_: Exception) {
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    db.importBackupJson(it.readText())
                }
                evals = db.getEvaluations()
                AlarmScheduler.rescheduleAll(context)
                statusBanner = "تم استيراد البيانات"
            } catch (_: Exception) {
            }
        }
    }

    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val hasNotif = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val hasExactAlarm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am?.canScheduleExactAlarms() == true
    val hasLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val hasBatteryExemption = pm?.isIgnoringBatteryOptimizations(context.packageName) == true

    val nowMs = System.currentTimeMillis()
    val rangeMs = when (statsRange) {
        0 -> 24L * 3600_000L
        1 -> 7L * 24L * 3600_000L
        else -> 30L * 24L * 3600_000L
    }
    val rangeEvals = remember(evals, statsRange) { evals.filter { nowMs - it.timestampMs <= rangeMs } }
    val doneCount = rangeEvals.count { it.completed }
    val commitmentPct = if (rangeEvals.isEmpty()) 0 else (doneCount * 100 / rangeEvals.size)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("الإعدادات العامة", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("الوضع الداكن", fontWeight = FontWeight.Bold)
                        Switch(checked = darkTheme, onCheckedChange = { onToggleTheme() })
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("اللغة", fontWeight = FontWeight.Bold)
                        Surface(shape = CircleShape, color = Purple100) {
                            Text("العربية (RTL)", color = Purple700, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                        }
                    }
                    if (statusBanner.isNotBlank()) {
                        Text(statusBanner, color = Emerald600, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Quick Links to Isolated Section Settings & Ringtones
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إعدادات الأقسام المستقلة والنغمات", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Button(
                        onClick = onOpenRingtones,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("النغمات", color = White, fontWeight = FontWeight.Bold) }

                    val links = listOf(
                        "prayers" to "الصلوات",
                        "schedule" to "الجدول",
                        "quran" to "المصحف",
                        "books" to "الكتب",
                        "exercises" to "التمارين",
                        "athkar" to "الأذكار"
                    )
                    links.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (key, label) ->
                                Surface(
                                    shape = CircleShape,
                                    color = Purple100,
                                    modifier = Modifier.weight(1f).clickable { onOpenSectionSettings(key) }
                                ) {
                                    Text(label, color = Purple700, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(10.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Statistics & Commitment Chart
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("إحصائيات الالتزام", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Text("$commitmentPct%", color = Emerald600, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("يومي", "أسبوعي", "شهري").forEachIndexed { i, lbl ->
                            val sel = statsRange == i
                            Surface(
                                shape = CircleShape,
                                color = if (sel) Purple700 else Purple100,
                                modifier = Modifier.weight(1f).clickable { statsRange = i }
                            ) {
                                Text(lbl, color = if (sel) White else Purple700, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                    // Bar Chart Canvas
                    val buckets = remember(rangeEvals) {
                        val arr = IntArray(5)
                        rangeEvals.forEach { e ->
                            val idx = (e.rating - 1).coerceIn(0, 4)
                            arr[idx]++
                        }
                        arr
                    }
                    val maxVal = (buckets.maxOrNull() ?: 1).coerceAtLeast(1)
                    Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                        val barW = size.width / 7f
                        buckets.forEachIndexed { idx, count ->
                            val h = (count.toFloat() / maxVal) * (size.height - 12f)
                            val x = barW * (idx + 1)
                            drawRoundRect(
                                color = if (idx >= 3) Emerald600 else Purple700,
                                topLeft = Offset(x, size.height - h),
                                size = Size(barW * 0.65f, h.coerceAtLeast(6f)),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }
                    Text("إجمالي التقييمات: ${rangeEvals.size} • المنجز: $doneCount", fontSize = 12.sp, color = Purple600, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Permissions List & Explanations
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("الصلاحيات المطلوبة", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    listOf(
                        Triple("الإشعارات", "إطلاق التنبيهات والبانر الصوتي", hasNotif),
                        Triple("المنبهات الدقيقة", "انطلاق الأذان والمذاكرة في نفس اللحظة", hasExactAlarm),
                        Triple("الموقع", "حساب مواقيت الصلاة المصرية أوفلاين", hasLocation),
                        Triple("البطارية", "تجاهل تحسين البطارية للعمل والشاشة مغلقة", hasBatteryExemption)
                    ).forEach { (name, desc, granted) ->
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (granted) Emerald100 else Rose500.copy(alpha = 0.15f),
                                modifier = Modifier.clickable {
                                    when (name) {
                                        "الإشعارات", "الموقع" -> {
                                            val reqs = buildList {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
                                                add(Manifest.permission.ACCESS_FINE_LOCATION)
                                            }.toTypedArray()
                                            permLauncher.launch(reqs)
                                        }
                                        "المنبهات الدقيقة" -> {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                    data = Uri.parse("package:${context.packageName}")
                                                })
                                            }
                                        }
                                        "البطارية" -> {
                                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    text = if (granted) "ممنوح" else "تفعيل",
                                    color = if (granted) Emerald600 else Rose500,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Test Alarm & Backup
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            AlarmScheduler.scheduleTestAlarmIn10Seconds(context)
                            statusBanner = "سيعمل التنبيه التجريبي بعد 10 ثوانٍ"
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("اختبار الإشعارات (10 ثوانٍ)", color = White, fontWeight = FontWeight.Bold) }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { exportLauncher.launch("study_organizer_backup.json") },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                            modifier = Modifier.weight(1f)
                        ) { Text("نسخ احتياطي", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = { importLauncher.launch(arrayOf("application/json")) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple100),
                            modifier = Modifier.weight(1f)
                        ) { Text("استعادة", color = Purple700, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    }

                    Button(
                        onClick = onLogout,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Rose500),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("تسجيل الخروج", color = White, fontWeight = FontWeight.Bold) }
                }
            }
        }

        // Diagnostic Log
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("سجل الإشعارات (${logs.size})", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable { logs = db.getNotificationLogs() }) {
                        Text("تحديث", color = Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }
        }
        items(logs.take(25)) { log ->
            val cal = Calendar.getInstance().apply { timeInMillis = log.timestampMs }
            val timeStr = TimeFormat12h.format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("${log.status} • ${log.reason}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(timeStr, fontSize = 12.sp, color = Purple700, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
