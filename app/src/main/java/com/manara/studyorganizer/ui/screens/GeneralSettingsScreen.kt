package com.manara.studyorganizer.ui.screens

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.manara.studyorganizer.R
import com.manara.studyorganizer.alarm.AlarmScheduler
import com.manara.studyorganizer.data.EvaluationRecord
import com.manara.studyorganizer.data.NotificationLogEntry
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.ui.theme.Emerald100
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.Rose500
import com.manara.studyorganizer.ui.theme.White
import com.manara.studyorganizer.utils.AppLocale
import com.manara.studyorganizer.utils.TimeFormat12h
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

private data class PermItem(val key: String, val name: String, val desc: String, val granted: Boolean)

private data class PermSnapshot(
    val hasNotif: Boolean,
    val hasExactAlarm: Boolean,
    val hasLocation: Boolean,
    val hasBatteryExemption: Boolean
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun readPermissionSnapshot(context: Context): PermSnapshot {
    val appCtx = context.applicationContext
    val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val hasNotif = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val hasExactAlarm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || try {
        am?.canScheduleExactAlarms() == true
    } catch (_: Exception) {
        false
    }
    val hasLocation = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val hasBattery = try {
        pm?.isIgnoringBatteryOptimizations(appCtx.packageName) == true
    } catch (_: Exception) {
        false
    }
    return PermSnapshot(hasNotif, hasExactAlarm, hasLocation, hasBattery)
}

private fun safeLaunchSettings(context: Context, intent: Intent) {
    val activity = context.findActivity()
    try {
        if (activity != null) {
            activity.startActivity(intent)
        } else {
            context.applicationContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    } catch (_: Exception) {
        try {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            (activity ?: context.applicationContext).startActivity(fallback)
        } catch (_: Exception) {
        }
    }
}

@Composable
fun GeneralSettingsScreen(
    db: StudyDatabaseHelper,
    darkTheme: Boolean,
    languageMode: String = AppLocale.MODE_SYSTEM,
    onToggleTheme: () -> Unit,
    onChangeLanguage: (String) -> Unit = {},
    onOpenSectionSettings: (String) -> Unit,
    onOpenRingtones: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isArabic = AppLocale.resolveIsArabic(languageMode)
    var statsRange by remember { mutableIntStateOf(0) } // 0=daily, 1=weekly, 2=monthly
    var evals by remember { mutableStateOf<List<EvaluationRecord>>(emptyList()) }
    var logs by remember { mutableStateOf<List<NotificationLogEntry>>(emptyList()) }
    var permSnap by remember { mutableStateOf(PermSnapshot(false, false, false, false)) }
    var statusBanner by remember { mutableStateOf("") }
    var permRefreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val (loadedEvals, loadedLogs, snap) = withContext(Dispatchers.IO) {
            Triple(db.getEvaluations(), db.getNotificationLogs(), readPermissionSnapshot(context))
        }
        evals = loadedEvals
        logs = loadedLogs
        permSnap = snap
    }

    LaunchedEffect(permRefreshTick) {
        if (permRefreshTick > 0) {
            permSnap = withContext(Dispatchers.IO) { readPermissionSnapshot(context) }
        }
    }

    val lifecycleOwner = remember(context) { context.findActivity() as? LifecycleOwner }
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permRefreshTick++
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val ok = try {
                    val json = db.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(json.toByteArray(Charsets.UTF_8))
                    }
                    true
                } catch (_: Exception) {
                    false
                }
                if (ok) {
                    withContext(Dispatchers.Main) {
                        statusBanner = context.getString(R.string.settings_backup_done)
                    }
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val newEvals = try {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        db.importBackupJson(it.readText())
                    }
                    AlarmScheduler.rescheduleAll(context.applicationContext)
                    db.getEvaluations()
                } catch (_: Exception) {
                    null
                }
                if (newEvals != null) {
                    withContext(Dispatchers.Main) {
                        evals = newEvals
                        statusBanner = context.getString(R.string.settings_restore_done)
                    }
                }
            }
        }
    }

    val hasNotif = permSnap.hasNotif
    val hasExactAlarm = permSnap.hasExactAlarm
    val hasLocation = permSnap.hasLocation
    val hasBatteryExemption = permSnap.hasBatteryExemption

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
                    Text(stringResource(R.string.settings_general_title), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(stringResource(R.string.settings_dark_mode), fontWeight = FontWeight.Bold)
                        Switch(checked = darkTheme, onCheckedChange = { onToggleTheme() })
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.settings_language), fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                AppLocale.MODE_AR to stringResource(R.string.lang_arabic),
                                AppLocale.MODE_EN to stringResource(R.string.lang_english),
                                AppLocale.MODE_SYSTEM to stringResource(R.string.lang_system)
                            ).forEach { (modeKey, modeLabel) ->
                                val selected = languageMode == modeKey
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) Purple700 else Purple100,
                                    modifier = Modifier.weight(1f).clickable { onChangeLanguage(modeKey) }
                                ) {
                                    Text(
                                        modeLabel,
                                        color = if (selected) White else Purple700,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                                    )
                                }
                            }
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
                    Text(stringResource(R.string.settings_sections_links), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Button(
                        onClick = onOpenRingtones,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.settings_ringtones_btn), color = White, fontWeight = FontWeight.Bold) }

                    val links = listOf(
                        "prayers" to stringResource(R.string.settings_sec_prayers),
                        "schedule" to stringResource(R.string.settings_sec_schedule),
                        "quran" to stringResource(R.string.settings_sec_quran),
                        "books" to stringResource(R.string.settings_sec_books),
                        "exercises" to stringResource(R.string.settings_sec_exercises),
                        "athkar" to stringResource(R.string.settings_sec_athkar)
                    )
                    links.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (key, label) ->
                                Surface(
                                    shape = CircleShape,
                                    color = Purple100,
                                    modifier = Modifier.weight(1f).clickable { onOpenSectionSettings(key) }
                                ) {
                                    Text(label, color = Purple700, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(10.dp))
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
                        Text(stringResource(R.string.settings_commitment_stats), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Text("$commitmentPct%", color = Emerald600, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            stringResource(R.string.freq_daily),
                            stringResource(R.string.freq_weekly),
                            stringResource(R.string.range_monthly)
                        ).forEachIndexed { i, lbl ->
                            val sel = statsRange == i
                            Surface(
                                shape = CircleShape,
                                color = if (sel) Purple700 else Purple100,
                                modifier = Modifier.weight(1f).clickable { statsRange = i }
                            ) {
                                Text(lbl, color = if (sel) White else Purple700, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(8.dp))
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
                    Text(stringResource(R.string.settings_evals_summary, rangeEvals.size, doneCount), fontSize = 12.sp, color = Purple600, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Permissions List & Explanations
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.settings_permissions), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    listOf(
                        PermItem("notif", stringResource(R.string.perm_notifications), stringResource(R.string.perm_notifications_desc), hasNotif),
                        PermItem("exact", stringResource(R.string.perm_exact_alarms), stringResource(R.string.perm_exact_alarms_desc), hasExactAlarm),
                        PermItem("loc", stringResource(R.string.perm_location), stringResource(R.string.perm_location_desc), hasLocation),
                        PermItem("bat", stringResource(R.string.perm_battery), stringResource(R.string.perm_battery_desc), hasBatteryExemption)
                    ).forEach { pItem ->
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pItem.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(pItem.desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (pItem.granted) Emerald100 else Rose500.copy(alpha = 0.15f),
                                modifier = Modifier.clickable {
                                    when (pItem.key) {
                                        "notif", "loc" -> {
                                            val reqs = buildList {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
                                                add(Manifest.permission.ACCESS_FINE_LOCATION)
                                            }.toTypedArray()
                                            try { permLauncher.launch(reqs) } catch (_: Exception) {}
                                        }
                                        "exact" -> {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                safeLaunchSettings(
                                                    context,
                                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                        data = Uri.parse("package:${context.packageName}")
                                                    }
                                                )
                                            }
                                        }
                                        "bat" -> {
                                            safeLaunchSettings(
                                                context,
                                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                            )
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    text = stringResource(if (pItem.granted) R.string.action_granted else R.string.action_grant),
                                    color = if (pItem.granted) Emerald600 else Rose500,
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
                            statusBanner = context.getString(R.string.settings_test_alarm_msg)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text(stringResource(R.string.settings_test_alarm_btn), color = White, fontWeight = FontWeight.Bold) }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { exportLauncher.launch("study_organizer_backup.json") },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(R.string.settings_backup), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = { importLauncher.launch(arrayOf("application/json")) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple100),
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(R.string.settings_restore), color = Purple700, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    }

                    Button(
                        onClick = onLogout,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Rose500),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.settings_logout), color = White, fontWeight = FontWeight.Bold) }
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
                    Text(stringResource(R.string.settings_notif_log, logs.size), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable {
                        scope.launch(Dispatchers.IO) {
                            val fresh = db.getNotificationLogs()
                            withContext(Dispatchers.Main) { logs = fresh }
                        }
                    }) {
                        Text(stringResource(R.string.action_refresh), color = Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }
        }
        items(logs.take(50), key = { it.id }) { log ->
            val cal = Calendar.getInstance().apply { timeInMillis = log.timestampMs }
            val timeStr = TimeFormat12h.format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), isArabic)
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("${AppLocale.statusLabel(context, log.status)} • ${log.reason}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(timeStr, fontSize = 12.sp, color = Purple700, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
