package com.manara.studyorganizer.ui.screens

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.ClipData
import android.content.ClipboardManager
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.manara.studyorganizer.utils.CrashLogEntry
import com.manara.studyorganizer.utils.CrashLogger
import com.manara.studyorganizer.utils.TimeFormat12h
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

private data class SettingsPermRow(
    val key: String,
    val title: String,
    val description: String,
    val granted: Boolean
)

private data class SettingsPermState(
    val notifications: Boolean = false,
    val exactAlarm: Boolean = false,
    val location: Boolean = false,
    val battery: Boolean = false
)

private data class SettingsLoadedData(
    val evaluations: List<EvaluationRecord> = emptyList(),
    val logs: List<NotificationLogEntry> = emptyList(),
    val crashLogs: List<CrashLogEntry> = emptyList(),
    val permissions: SettingsPermState = SettingsPermState()
)

private tailrec fun Context.unwrapActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.unwrapActivity()
    else -> null
}

private fun queryPermissionsSafe(context: Context): SettingsPermState {
    val appCtx = context.applicationContext
    val notif = try {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }
    val exact = try {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            true
        } else {
            val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            am?.canScheduleExactAlarms() == true
        }
    } catch (_: Throwable) {
        false
    }
    val loc = try {
        ContextCompat.checkSelfPermission(appCtx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }
    val battery = try {
        val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isIgnoringBatteryOptimizations(appCtx.packageName) == true
    } catch (_: Throwable) {
        false
    }
    return SettingsPermState(
        notifications = notif,
        exactAlarm = exact,
        location = loc,
        battery = battery
    )
}

private fun openSystemSettingsSafe(context: Context, intent: Intent) {
    val activity = context.unwrapActivity()
    try {
        if (activity != null && !activity.isFinishing) {
            activity.startActivity(intent)
        } else {
            context.applicationContext.startActivity(
                Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    } catch (_: Throwable) {
        try {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.applicationContext.startActivity(fallback)
        } catch (_: Throwable) {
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
    var loadedData by remember { mutableStateOf(SettingsLoadedData()) }
    var statusBanner by remember { mutableStateOf("") }
    var permRefreshSignal by remember { mutableIntStateOf(0) }
    var showCrashLogScreen by remember { mutableStateOf(false) }

    // Load all SQLite & Binder permission checks strictly off the Main Thread
    LaunchedEffect(Unit) {
        val data = withContext(Dispatchers.IO) {
            val evals = try { db.getEvaluations() } catch (_: Throwable) { emptyList() }
            val logs = try { db.getNotificationLogs() } catch (_: Throwable) { emptyList() }
            val crashes = try { CrashLogger.getLogs(context) } catch (_: Throwable) { emptyList() }
            val perms = queryPermissionsSafe(context)
            SettingsLoadedData(evals, logs, crashes, perms)
        }
        loadedData = data
    }

    LaunchedEffect(permRefreshSignal) {
        if (permRefreshSignal > 0) {
            val freshPerms = withContext(Dispatchers.IO) { queryPermissionsSafe(context) }
            loadedData = loadedData.copy(permissions = freshPerms)
        }
    }

    val lifecycleOwner = remember(context) { context.unwrapActivity() as? LifecycleOwner }
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permRefreshSignal++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permRefreshSignal++
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val success = try {
                    val json = db.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    }
                    true
                } catch (_: Throwable) {
                    false
                }
                if (success) {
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
                val restoredEvals = try {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                        db.importBackupJson(reader.readText())
                    }
                    AlarmScheduler.rescheduleAll(context.applicationContext)
                    db.getEvaluations()
                } catch (_: Throwable) {
                    null
                }
                if (restoredEvals != null) {
                    withContext(Dispatchers.Main) {
                        loadedData = loadedData.copy(evaluations = restoredEvals)
                        statusBanner = context.getString(R.string.settings_restore_done)
                    }
                }
            }
        }
    }

    val nowMs = remember(loadedData.evaluations, statsRange) { System.currentTimeMillis() }
    val rangeMs = when (statsRange) {
        0 -> 24L * 3600_000L
        1 -> 7L * 24L * 3600_000L
        else -> 30L * 24L * 3600_000L
    }
    val rangeEvals = remember(loadedData.evaluations, statsRange, nowMs) {
        loadedData.evaluations.filter { nowMs - it.timestampMs <= rangeMs }
    }
    val doneCount = remember(rangeEvals) { rangeEvals.count { it.completed } }
    val commitmentPct = if (rangeEvals.isEmpty()) 0 else (doneCount * 100 / rangeEvals.size)

    if (showCrashLogScreen) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "crash_header") {
                Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.crash_log_title), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                            TextButton(onClick = { showCrashLogScreen = false }) {
                                Text(stringResource(R.string.action_back), color = Purple700, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val txt = CrashLogger.formatAllForCopy(context)
                                    if (txt.isNotBlank()) {
                                        try {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("CrashLogs", txt))
                                            statusBanner = context.getString(R.string.crash_log_copied)
                                        } catch (_: Throwable) {
                                        }
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.crash_log_copy), color = White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch(Dispatchers.IO) {
                                        CrashLogger.clearLogs(context)
                                        withContext(Dispatchers.Main) {
                                            loadedData = loadedData.copy(crashLogs = emptyList())
                                        }
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.crash_log_clear), color = Rose500, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        if (statusBanner.isNotBlank()) {
                            Text(statusBanner, color = Emerald600, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (loadedData.crashLogs.isEmpty()) {
                item(key = "crash_empty") {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                        Text(
                            text = stringResource(R.string.crash_log_empty),
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            textAlign = TextAlign.Center,
                            color = Emerald600,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = loadedData.crashLogs,
                    key = { idx, c -> "${c.timestampMs}_$idx" }
                ) { _, entry ->
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(entry.formattedTime, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Rose500)
                                Text(stringResource(R.string.crash_log_screen, entry.screen), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Purple700)
                            }
                            Text(entry.message, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = entry.stackTrace,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            )
                        }
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. General Appearance & Language
        item(key = "general_card") {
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
                                        text = modeLabel,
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

        // 2. Section Settings & Ringtones Links
        item(key = "sections_card") {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_sections_links), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Button(
                        onClick = onOpenRingtones,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.settings_ringtones_btn), color = White, fontWeight = FontWeight.Bold)
                    }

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
                                    Text(
                                        text = label,
                                        color = Purple700,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Commitment Stats & Chart
        item(key = "stats_card") {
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
                        ).forEachIndexed { idx, lbl ->
                            val sel = statsRange == idx
                            Surface(
                                shape = CircleShape,
                                color = if (sel) Purple700 else Purple100,
                                modifier = Modifier.weight(1f).clickable { statsRange = idx }
                            ) {
                                Text(
                                    text = lbl,
                                    color = if (sel) White else Purple700,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }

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
                            val h = (count.toFloat() / maxVal) * (size.height - 12f).coerceAtLeast(1f)
                            val x = barW * (idx + 1)
                            drawRoundRect(
                                color = if (idx >= 3) Emerald600 else Purple700,
                                topLeft = Offset(x, (size.height - h).coerceAtLeast(0f)),
                                size = Size(barW * 0.65f, h.coerceAtLeast(6f)),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_evals_summary, rangeEvals.size, doneCount),
                        fontSize = 12.sp,
                        color = Purple600,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 4. Permissions
        item(key = "permissions_card") {
            val perms = loadedData.permissions
            val rows = listOf(
                SettingsPermRow("notif", stringResource(R.string.perm_notifications), stringResource(R.string.perm_notifications_desc), perms.notifications),
                SettingsPermRow("exact", stringResource(R.string.perm_exact_alarms), stringResource(R.string.perm_exact_alarms_desc), perms.exactAlarm),
                SettingsPermRow("loc", stringResource(R.string.perm_location), stringResource(R.string.perm_location_desc), perms.location),
                SettingsPermRow("bat", stringResource(R.string.perm_battery), stringResource(R.string.perm_battery_desc), perms.battery)
            )
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.settings_permissions), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    rows.forEach { pItem ->
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pItem.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(pItem.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                            try { permLauncher.launch(reqs) } catch (_: Throwable) {}
                                        }
                                        "exact" -> {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                openSystemSettingsSafe(
                                                    context,
                                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                        data = Uri.parse("package:${context.packageName}")
                                                    }
                                                )
                                            }
                                        }
                                        "bat" -> {
                                            openSystemSettingsSafe(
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

        // 5. Test Notification, Backup & Logout
        item(key = "actions_card") {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            AlarmScheduler.scheduleTestAlarmIn10Seconds(context.applicationContext)
                            statusBanner = context.getString(R.string.settings_test_alarm_msg)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(stringResource(R.string.settings_test_alarm_btn), color = White, fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                try { exportLauncher.launch("study_organizer_backup.json") } catch (_: Throwable) {}
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.settings_backup), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                try { importLauncher.launch(arrayOf("application/json")) } catch (_: Throwable) {}
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple100),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.settings_restore), color = Purple700, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = { showCrashLogScreen = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Purple100),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${stringResource(R.string.crash_log_open)} (${loadedData.crashLogs.size})",
                            color = Purple700,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = onLogout,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Rose500),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.settings_logout), color = White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 6. Diagnostic Notification Log Header
        item(key = "log_header") {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.settings_notif_log, loadedData.logs.size), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Surface(
                        shape = CircleShape,
                        color = Purple100,
                        modifier = Modifier.clickable {
                            scope.launch(Dispatchers.IO) {
                                val fresh = try { db.getNotificationLogs() } catch (_: Throwable) { emptyList() }
                                withContext(Dispatchers.Main) {
                                    loadedData = loadedData.copy(logs = fresh)
                                }
                            }
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.action_refresh),
                            color = Purple700,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // 7. Diagnostic Notification Log Items
        itemsIndexed(
            items = loadedData.logs.take(50),
            key = { idx, log -> "${log.id}_$idx" }
        ) { _, log ->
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
                        Text(
                            text = "${AppLocale.statusLabel(context, log.status)} • ${log.reason}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(timeStr, fontSize = 12.sp, color = Purple700, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
