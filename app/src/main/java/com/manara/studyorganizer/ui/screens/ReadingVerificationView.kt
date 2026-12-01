package com.manara.studyorganizer.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.manara.studyorganizer.R
import com.manara.studyorganizer.alarm.AlarmScheduler
import com.manara.studyorganizer.data.BookEntry
import com.manara.studyorganizer.data.ReadingPlan
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.reading.BatchVerificationSummary
import com.manara.studyorganizer.reading.PageCheckStatus
import com.manara.studyorganizer.reading.ReadingImageVerifier
import com.manara.studyorganizer.reading.ScannedImageItem
import com.manara.studyorganizer.ui.theme.Emerald100
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.Rose500
import com.manara.studyorganizer.ui.theme.White
import com.manara.studyorganizer.utils.AppLocale
import com.manara.studyorganizer.utils.TimeFormat12h
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DAYS_AR = listOf("السبت", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة")

@Composable
fun ReadingPlanTab(
    db: StudyDatabaseHelper,
    catalogBooks: List<BookEntry>,
    onStartVerifyForPlan: (ReadingPlan) -> Unit
) {
    val context = LocalContext.current
    val isArabic = AppLocale.resolveIsArabic(context)
    var plans by remember { mutableStateOf(db.getReadingPlans()) }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ReadingPlan?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    onClick = {
                        editing = null
                        showDialog = true
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = White)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.reading_add_plan), color = White, fontWeight = FontWeight.Bold)
                }
            }

            items(plans, key = { it.id }) { plan ->
                val recLabel = if (plan.recurrenceDays == "يومي" || plan.recurrenceDays.isBlank()) {
                    AppLocale.frequencyName(context, "يومي")
                } else {
                    plan.recurrenceDays.split(",").filter { it.isNotBlank() }
                        .joinToString(", ") { AppLocale.dayName(context, it.trim()) }
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.bookName, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    text = stringResource(
                                        R.string.reading_plan_meta,
                                        plan.dailyPages,
                                        TimeFormat12h.format(plan.hour24, plan.minute, isArabic),
                                        recLabel
                                    ),
                                    fontSize = 12.sp,
                                    color = Purple600,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Switch(
                                checked = plan.enabled,
                                onCheckedChange = { en ->
                                    db.upsertReadingPlan(plan.copy(enabled = en))
                                    plans = db.getReadingPlans()
                                    AlarmScheduler.rescheduleAllAsync(context)
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onStartVerifyForPlan(plan) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(stringResource(R.string.reading_verify_now), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier.size(34.dp).clip(CircleShape).background(Purple100).clickable {
                                        editing = plan
                                        showDialog = true
                                    },
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Rounded.Edit, contentDescription = null, tint = Purple700, modifier = Modifier.size(17.dp)) }
                                Box(
                                    modifier = Modifier.size(34.dp).clip(CircleShape).background(Rose500.copy(alpha = 0.15f)).clickable {
                                        db.deleteReadingPlan(plan.id)
                                        plans = db.getReadingPlans()
                                        AlarmScheduler.rescheduleAllAsync(context)
                                    },
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Rounded.Delete, contentDescription = null, tint = Rose500, modifier = Modifier.size(17.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        ReadingPlanEditorDialog(
            initial = editing,
            catalogBooks = catalogBooks,
            onDismiss = { showDialog = false },
            onSave = { saved ->
                db.upsertReadingPlan(saved)
                plans = db.getReadingPlans()
                AlarmScheduler.rescheduleAllAsync(context)
                showDialog = false
            }
        )
    }
}

@Composable
private fun ReadingPlanEditorDialog(
    initial: ReadingPlan?,
    catalogBooks: List<BookEntry>,
    onDismiss: () -> Unit,
    onSave: (ReadingPlan) -> Unit
) {
    val context = LocalContext.current
    val isArabic = AppLocale.resolveIsArabic(context)
    val defaultBookName = stringResource(R.string.reading_default_book)
    var bookName by remember { mutableStateOf(initial?.bookName ?: catalogBooks.firstOrNull()?.title ?: defaultBookName) }
    var dailyPages by remember { mutableIntStateOf(initial?.dailyPages ?: 5) }
    val initTime = TimeFormat12h.from24Hour(initial?.hour24 ?: 20)
    var hour12 by remember { mutableIntStateOf(initTime.first) }
    var minute by remember { mutableIntStateOf(initial?.minute ?: 0) }
    var isPm by remember { mutableStateOf(initTime.second) }
    var isDaily by remember { mutableStateOf(initial == null || initial.recurrenceDays == "يومي") }
    var selectedDays by remember {
        mutableStateOf(
            if (initial == null || initial.recurrenceDays == "يومي") setOf("السبت", "الاثنين", "الأربعاء")
            else initial.recurrenceDays.split(",").map { it.trim() }.toSet()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(if (initial == null) R.string.reading_plan_new else R.string.reading_plan_edit),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = bookName,
                    onValueChange = { bookName = it },
                    label = { Text(stringResource(R.string.reading_book_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    catalogBooks.forEach { b ->
                        Surface(
                            shape = CircleShape,
                            color = if (bookName == b.title) Purple700 else Purple100,
                            modifier = Modifier.clickable { bookName = b.title }
                        ) {
                            Text(b.title, color = if (bookName == b.title) White else Purple700, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), maxLines = 1)
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(stringResource(R.string.reading_daily_pages, dailyPages), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable { dailyPages = (dailyPages - 1).coerceAtLeast(1) }) {
                            Text("-", color = Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                        Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable { dailyPages = (dailyPages + 1).coerceAtMost(20) }) {
                            Text("+", color = Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                    }
                }

                val fmtTime = "${hour12.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')} ${TimeFormat12h.periodLabel(isPm, isArabic)}"
                Text(
                    stringResource(R.string.reading_time_label, fmtTime),
                    fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Purple700
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable { hour12 = if (hour12 >= 12) 1 else hour12 + 1 }) {
                        Text(stringResource(R.string.time_plus_hour), fontSize = 11.sp, color = Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                    Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable { minute = (minute + 10) % 60 }) {
                        Text(stringResource(R.string.time_plus_10m), fontSize = 11.sp, color = Purple700, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                    Surface(shape = CircleShape, color = if (!isPm) Emerald600 else Purple100, modifier = Modifier.clickable { isPm = false }) {
                        Text(TimeFormat12h.periodLabel(false, isArabic), fontSize = 11.sp, color = if (!isPm) White else Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                    Surface(shape = CircleShape, color = if (isPm) Emerald600 else Purple100, modifier = Modifier.clickable { isPm = true }) {
                        Text(TimeFormat12h.periodLabel(true, isArabic), fontSize = 11.sp, color = if (isPm) White else Purple700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }

                Text(stringResource(R.string.reading_recurrence), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = CircleShape, color = if (isDaily) Purple700 else Purple100, modifier = Modifier.clickable { isDaily = true }) {
                        Text(stringResource(R.string.freq_daily), color = if (isDaily) White else Purple700, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                    Surface(shape = CircleShape, color = if (!isDaily) Purple700 else Purple100, modifier = Modifier.clickable { isDaily = false }) {
                        Text(stringResource(R.string.reading_specific_days), color = if (!isDaily) White else Purple700, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }

                if (!isDaily) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DAYS_AR.forEach { d ->
                            val sel = selectedDays.contains(d)
                            Surface(
                                shape = CircleShape,
                                color = if (sel) Emerald600 else Purple100,
                                modifier = Modifier.clickable {
                                    selectedDays = if (sel && selectedDays.size > 1) selectedDays - d else selectedDays + d
                                }
                            ) {
                                Text(AppLocale.dayName(context, d), color = if (sel) White else Purple700, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (bookName.isNotBlank()) {
                        onSave(
                            ReadingPlan(
                                id = initial?.id ?: "plan_${System.currentTimeMillis()}",
                                bookName = bookName.trim(),
                                dailyPages = dailyPages.coerceIn(1, 20),
                                hour24 = TimeFormat12h.to24Hour(hour12, isPm),
                                minute = minute,
                                recurrenceDays = if (isDaily) "يومي" else selectedDays.joinToString(","),
                                verifyDelayMinutes = initial?.verifyDelayMinutes ?: 60,
                                autoFailMinutes = initial?.autoFailMinutes ?: 120,
                                ringtonePath = initial?.ringtonePath,
                                enabled = initial?.enabled ?: true
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
            ) { Text(stringResource(R.string.action_save), color = White, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
fun ReadingVerificationTab(
    db: StudyDatabaseHelper,
    initialPlanId: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val plans = remember { db.getReadingPlans() }
    var selectedPlan by remember(initialPlanId, plans) {
        mutableStateOf(plans.firstOrNull { it.id == initialPlanId } ?: plans.firstOrNull())
    }
    var scannedItems by remember { mutableStateOf<List<ScannedImageItem>>(emptyList()) }
    var isScanning by remember { mutableStateOf(false) }
    var summary by remember { mutableStateOf<BatchVerificationSummary?>(null) }
    var manualEntryIndex by remember { mutableStateOf<Int?>(null) }
    var replaceIndex by remember { mutableStateOf<Int?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val plan = selectedPlan
    val bookName = plan?.bookName ?: stringResource(R.string.reading_default_book)
    val requiredPages = plan?.dailyPages ?: 5

    fun processUris(uris: List<Uri>, replaceAt: Int? = null) {
        if (uris.isEmpty()) return
        scope.launch {
            isScanning = true
            summary = null
            if (replaceAt != null && replaceAt in scannedItems.indices) {
                val analyzed = ReadingImageVerifier.analyzeImageOffline(context, uris.first(), bookName)
                val updated = scannedItems.toMutableList().apply { set(replaceAt, analyzed) }
                scannedItems = ReadingImageVerifier.recomputeBatchStatuses(context, updated, bookName, db)
            } else {
                val roomLeft = (ReadingImageVerifier.MAX_IMAGES_PER_BATCH - scannedItems.size).coerceAtLeast(0)
                val toProcess = uris.take(roomLeft)
                val analyzedList = toProcess.map { ReadingImageVerifier.analyzeImageOffline(context, it, bookName) }
                scannedItems = ReadingImageVerifier.recomputeBatchStatuses(context, scannedItems + analyzedList, bookName, db)
            }
            isScanning = false
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(ReadingImageVerifier.MAX_IMAGES_PER_BATCH)
    ) { uris ->
        processUris(uris, replaceIndex)
        replaceIndex = null
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            processUris(listOf(uri), replaceIndex)
        }
        replaceIndex = null
        pendingCameraUri = null
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val tmpFile = File(context.cacheDir, "reading_tmp_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tmpFile)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }
    }

    fun launchCamera(forReplaceIdx: Int? = null) {
        replaceIndex = forReplaceIdx
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            val tmpFile = File(context.cacheDir, "reading_tmp_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tmpFile)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (plans.isNotEmpty()) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    plans.forEach { p ->
                        val sel = p.id == selectedPlan?.id
                        Surface(
                            shape = CircleShape,
                            color = if (sel) Purple700 else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.clickable {
                                selectedPlan = p
                                scannedItems = ReadingImageVerifier.recomputeBatchStatuses(context, scannedItems, p.bookName, db)
                            }
                        ) {
                            Text(
                                "${p.bookName} (${stringResource(R.string.books_short_page, p.dailyPages)})",
                                color = if (sel) White else MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.reading_verify_title, bookName), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Text(stringResource(R.string.reading_verify_req, requiredPages, scannedItems.size), fontSize = 12.sp, color = Purple600, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                replaceIndex = null
                                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = scannedItems.size < ReadingImageVerifier.MAX_IMAGES_PER_BATCH && !isScanning,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.reading_gallery), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { launchCamera(null) },
                            enabled = scannedItems.size < ReadingImageVerifier.MAX_IMAGES_PER_BATCH && !isScanning,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.reading_camera), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (isScanning) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(stringResource(R.string.reading_scanning), fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        itemsIndexed(scannedItems) { idx, item ->
            val badgeBg = when (item.status) {
                PageCheckStatus.NEW -> Emerald100
                PageCheckStatus.DUPLICATE -> Purple100
                PageCheckStatus.UNREADABLE -> Rose500.copy(alpha = 0.16f)
            }
            val badgeFg = when (item.status) {
                PageCheckStatus.NEW -> Emerald600
                PageCheckStatus.DUPLICATE -> Purple700
                PageCheckStatus.UNREADABLE -> Rose500
            }

            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(stringResource(R.string.reading_image_num, idx + 1), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Surface(shape = CircleShape, color = badgeBg) {
                            Text(item.statusReason, color = badgeFg, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }

                    if (item.status == PageCheckStatus.UNREADABLE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = CircleShape, color = Purple100, modifier = Modifier.clickable { launchCamera(idx) }) {
                                Text(stringResource(R.string.reading_retake), color = Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                            Surface(shape = CircleShape, color = Emerald100, modifier = Modifier.clickable { manualEntryIndex = idx }) {
                                Text(stringResource(R.string.reading_manual_entry), color = Emerald600, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
            }
        }

        if (scannedItems.isNotEmpty()) {
            item {
                Button(
                    onClick = {
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        val pid = plan?.id ?: "manual_reading"
                        val res = ReadingImageVerifier.finalizeAndWipeTempImages(
                            context, pid, bookName, requiredPages, today, scannedItems, db
                        )
                        AlarmScheduler.cancelReadingAutoFailForPlan(context, pid)
                        summary = res
                        scannedItems = emptyList()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(stringResource(R.string.reading_confirm_wipe), color = White, fontWeight = FontWeight.Bold)
                }
            }
        }

        val res = summary
        if (res != null) {
            item {
                val achieved = res.statusText == "منجز"
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (achieved) Emerald100 else Rose500.copy(alpha = 0.14f)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = AppLocale.statusLabel(context, res.statusText),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (achieved) Emerald600 else Rose500
                        )
                        Text(stringResource(R.string.reading_summary_new, res.newCount, res.requiredPages), fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.reading_summary_dup, res.duplicateCount), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.reading_summary_unread, res.unreadableCount), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    val mIdx = manualEntryIndex
    if (mIdx != null && mIdx in scannedItems.indices) {
        var manualPage by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { manualEntryIndex = null },
            title = { Text(stringResource(R.string.reading_manual_title), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = manualPage,
                    onValueChange = { manualPage = it },
                    label = { Text(stringResource(R.string.reading_manual_field)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (manualPage.isNotBlank()) {
                            val updated = scannedItems.toMutableList()
                            updated[mIdx] = updated[mIdx].copy(
                                detectedPageId = manualPage.trim(),
                                isManualOverride = true,
                                statusReason = context.getString(R.string.reading_manual_reason, manualPage.trim())
                            )
                            scannedItems = ReadingImageVerifier.recomputeBatchStatuses(context, updated, bookName, db)
                        }
                        manualEntryIndex = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
                ) { Text(stringResource(R.string.action_save), color = White) }
            },
            dismissButton = { TextButton(onClick = { manualEntryIndex = null }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
fun ReadingLogTab(db: StudyDatabaseHelper) {
    val context = LocalContext.current
    val logs = remember { db.getReadingDailyLogs() }
    val stats = remember { db.getReadingStats() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    stringResource(R.string.reading_stat_streak) to "${stats.streakDays}",
                    stringResource(R.string.reading_stat_rate) to "${stats.achievementRatePercent}%",
                    stringResource(R.string.reading_stat_top_book) to stats.mostReadBook
                ).forEach { (lbl, valTxt) ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(valTxt, fontWeight = FontWeight.Black, fontSize = 15.sp, color = Purple700, maxLines = 1)
                            Text(lbl, fontSize = 11.sp, color = Emerald600, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        items(logs, key = { it.id }) { log ->
            val ok = log.status == "منجز"
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.bookName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            stringResource(R.string.reading_log_meta, log.dateStr, log.newPagesCount, log.requiredPages),
                            fontSize = 11.sp,
                            color = Purple600
                        )
                    }
                    Surface(shape = CircleShape, color = if (ok) Emerald100 else Rose500.copy(alpha = 0.15f)) {
                        Text(
                            AppLocale.statusLabel(context, log.status),
                            color = if (ok) Emerald600 else Rose500,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
