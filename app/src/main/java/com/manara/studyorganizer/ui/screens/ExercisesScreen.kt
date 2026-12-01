package com.manara.studyorganizer.ui.screens

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.manara.studyorganizer.R
import com.manara.studyorganizer.utils.AppLocale
import com.manara.studyorganizer.data.ExerciseEntry
import com.manara.studyorganizer.data.ExerciseProgram
import com.manara.studyorganizer.data.ExercisesRepository
import com.manara.studyorganizer.data.ProgramDay
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.exercises.Humanoid3DViewport
import com.manara.studyorganizer.ui.theme.Emerald100
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.Slate50
import com.manara.studyorganizer.ui.theme.White
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AssetThumbnail(assetPath: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember(assetPath) {
        try {
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        } catch (_: Exception) {
            null
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, contentScale = ContentScale.Fit, modifier = modifier)
    } else {
        Box(modifier = modifier.background(Purple100), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = Purple700)
        }
    }
}

@Composable
fun AssetAnimatedGif(gifAssetPath: String, fallbackImagePath: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        AndroidView(
            modifier = modifier,
            factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
            update = { imgView ->
                try {
                    val src = ImageDecoder.createSource(context.assets, gifAssetPath)
                    val drawable = ImageDecoder.decodeDrawable(src)
                    imgView.setImageDrawable(drawable)
                    if (drawable is AnimatedImageDrawable) drawable.start()
                } catch (_: Exception) {
                    try {
                        context.assets.open(fallbackImagePath).use { imgView.setImageBitmap(BitmapFactory.decodeStream(it)) }
                    } catch (_: Exception) {
                    }
                }
            }
        )
    } else {
        AssetThumbnail(fallbackImagePath, modifier)
    }
}

@Composable
fun ExercisesScreen(
    db: StudyDatabaseHelper,
    autoLaunchToday: Boolean = false,
    onConsumeAutoLaunch: () -> Unit = {},
    onCompleteExercise: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val allExercises = remember { ExercisesRepository.loadAll(context) }
    val exerciseMap = remember(allExercises) { allExercises.associateBy { it.id } }
    val programs = remember { ExercisesRepository.loadPrograms(context) }

    val defaultLevel = remember { db.getSectionSetting("exercises", "default_level", "مبتدئ") }
    val defaultProgName = remember { db.getSectionSetting("exercises", "current_program", "كامل الجسم") }

    var subTab by remember { mutableStateOf("programs") } // "programs" | "progress" | "library"
    var selectedLevel by remember { mutableStateOf(defaultLevel) }
    var selectedProgram by remember { mutableStateOf<ExerciseProgram?>(null) }
    var activeSession by remember { mutableStateOf<Pair<ExerciseProgram, ProgramDay>?>(null) }
    var previewDay by remember { mutableStateOf<Pair<ExerciseProgram, ProgramDay>?>(null) }

    // Auto-launch today's program directly when tapping "تمرين اليوم" notification
    if (autoLaunchToday && activeSession == null) {
        val targetProg = programs.firstOrNull { it.level == defaultLevel && it.name == defaultProgName }
            ?: programs.firstOrNull()
        if (targetProg != null) {
            val completed = db.getCompletedDaysForProgram(targetProg.id)
            val nextDay = targetProg.days.firstOrNull { !it.isRest && !completed.contains(it.day) }
                ?: targetProg.days.firstOrNull { !it.isRest }
            if (nextDay != null) {
                activeSession = targetProg to nextDay
            }
        }
        onConsumeAutoLaunch()
    }

    val session = activeSession
    if (session != null) {
        WorkoutPlayerScreen(
            program = session.first,
            day = session.second,
            exerciseMap = exerciseMap,
            db = db,
            onFinishAndEvaluate = { title ->
                activeSession = null
                onCompleteExercise(title)
            },
            onExit = { activeSession = null }
        )
        return
    }

    // Sub-view: 30-day grid inside a chosen program
    val openedProg = selectedProgram
    if (openedProg != null) {
        var completedDays by remember(openedProg.id) { mutableStateOf(db.getCompletedDaysForProgram(openedProg.id)) }
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(AppLocale.programName(context, openedProg.name), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "${AppLocale.programLevel(context, openedProg.level)} • ${completedDays.size} / ${openedProg.totalDays} ${stringResource(R.string.ex_days_unit)}",
                            fontSize = 12.sp,
                            color = Emerald600,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = Purple100,
                            modifier = Modifier.clickable {
                                db.resetProgramProgress(openedProg.id)
                                completedDays = emptySet()
                            }
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Purple700, modifier = Modifier.padding(8.dp).size(18.dp))
                        }
                        TextButton(onClick = { selectedProgram = null }) {
                            Text(stringResource(R.string.action_back), color = Purple700, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(openedProg.days, key = { it.day }) { d ->
                    val isDone = completedDays.contains(d.day)
                    val bg = when {
                        isDone -> Emerald100
                        d.isRest -> Purple100.copy(alpha = 0.6f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = bg,
                        shadowElevation = 3.dp,
                        modifier = Modifier.clickable {
                            if (d.isRest) {
                                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                db.markProgramDayCompleted(openedProg.id, d.day, today)
                                completedDays = db.getCompletedDaysForProgram(openedProg.id)
                            } else {
                                previewDay = openedProg to d
                            }
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(stringResource(R.string.ex_day_num, d.day), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = if (isDone) Emerald600 else Purple700)
                            Spacer(Modifier.height(4.dp))
                            if (isDone) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Emerald600, modifier = Modifier.size(18.dp))
                            } else if (d.isRest) {
                                Text(stringResource(R.string.ex_rest_day), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Purple600)
                            } else {
                                Text(stringResource(R.string.ex_items_count, d.items.size), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        val pDay = previewDay
        if (pDay != null) {
            AlertDialog(
                onDismissRequest = { previewDay = null },
                title = { Text("${AppLocale.programName(context, pDay.first.name)} • ${stringResource(R.string.ex_day_num, pDay.second.day)}", fontWeight = FontWeight.ExtraBold) },
                text = {
                    Column(modifier = Modifier.height(300.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pDay.second.items.forEachIndexed { idx, slot ->
                            val ex = exerciseMap[slot.exerciseId]
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${idx + 1}. ${ex?.name ?: slot.exerciseId}", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(
                                    if (slot.reps > 0) stringResource(R.string.ex_reps_count, slot.reps) else stringResource(R.string.ex_sec_short, slot.durationSec),
                                    color = Emerald600,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            db.setSectionSetting("exercises", "default_level", pDay.first.level)
                            db.setSectionSetting("exercises", "current_program", pDay.first.name)
                            previewDay = null
                            activeSession = pDay
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = White)
                        Text(stringResource(R.string.action_start), color = White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = { TextButton(onClick = { previewDay = null }) { Text(stringResource(R.string.action_close)) } }
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header Card with Sub-Tabs & Settings Gear
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(stringResource(R.string.ex_title), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).clickable { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.Settings, contentDescription = null, tint = Emerald600, modifier = Modifier.size(20.dp)) }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "programs" to stringResource(R.string.ex_tab_programs),
                        "progress" to stringResource(R.string.ex_tab_progress),
                        "library" to stringResource(R.string.ex_tab_library)
                    ).forEach { (k, lbl) ->
                        val sel = subTab == k
                        Surface(
                            shape = CircleShape,
                            color = if (sel) Emerald600 else Purple100,
                            modifier = Modifier.weight(1f).clickable { subTab = k }
                        ) {
                            Text(lbl, color = if (sel) White else Purple700, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }
                }
            }
        }

        when (subTab) {
            "programs" -> {
                val levelPrograms = remember(programs, selectedLevel) { programs.filter { it.level == selectedLevel } }
                Column(modifier = Modifier.fillMaxSize()) {
                    // 4 Levels
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("مبتدئ", "متوسط", "متقدم", "جنوني").forEach { lvl ->
                            val sel = lvl == selectedLevel
                            Surface(
                                shape = CircleShape,
                                color = if (sel) Purple700 else MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f).clickable { selectedLevel = lvl }
                            ) {
                                Text(AppLocale.programLevel(context, lvl), color = if (sel) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(levelPrograms, key = { it.id }) { prog ->
                            val doneDays = db.getCompletedDaysForProgram(prog.id)
                            val doneCnt = doneDays.size
                            val remCnt = (prog.totalDays - doneCnt).coerceAtLeast(0)
                            val nextDay = prog.days.firstOrNull { !it.isRest && !doneDays.contains(it.day) } ?: prog.days.first { !it.isRest }

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxWidth().clickable { selectedProgram = prog }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(AppLocale.programName(context, prog.name), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                            Text(stringResource(R.string.ex_prog_progress, doneCnt, remCnt), fontSize = 12.sp, color = Emerald600, fontWeight = FontWeight.Bold)
                                        }
                                        Button(
                                            onClick = { activeSession = prog to nextDay },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text(if (doneCnt > 0) stringResource(R.string.action_continue) else stringResource(R.string.action_start), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { doneCnt.toFloat() / prog.totalDays },
                                        color = Emerald600,
                                        trackColor = Purple100,
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "progress" -> {
                val stats = remember { db.getExerciseStats() }
                val cal = Calendar.getInstance()
                val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val monthPrefix = SimpleDateFormat("yyyy-MM-", Locale.US).format(cal.time)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                stringResource(R.string.reading_stat_streak) to "${stats.streakDays}",
                                stringResource(R.string.ex_stat_exercises) to "${stats.totalExercisesDone}",
                                stringResource(R.string.ex_stat_minutes) to "${stats.totalMinutes}",
                                stringResource(R.string.ex_stat_calories) to "${stats.totalCalories}"
                            ).forEach { (lbl, valTxt) ->
                                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp, modifier = Modifier.weight(1f)) {
                                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(valTxt, fontWeight = FontWeight.Black, fontSize = 16.sp, color = Purple700)
                                        Text(lbl, fontSize = 10.sp, color = Emerald600, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    // Monthly Calendar Grid
                    item {
                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.ex_calendar_month), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                val allDays = (1..daysInMonth).toList()
                                allDays.chunked(7).forEach { week ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        week.forEach { dayNum ->
                                            val dateKey = "$monthPrefix${dayNum.toString().padStart(2, '0')}"
                                            val completed = stats.completedDates.contains(dateKey)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(34.dp)
                                                    .clip(CircleShape)
                                                    .background(if (completed) Emerald600 else Purple100),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("$dayNum", color = if (completed) White else Purple700, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                        repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }

                    items(programs.filter { db.getCompletedDaysForProgram(it.id).isNotEmpty() }, key = { it.id }) { p ->
                        val done = db.getCompletedDaysForProgram(p.id).size
                        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                    Text("${AppLocale.programName(context, p.name)} (${AppLocale.programLevel(context, p.level)})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("$done / ${p.totalDays}", color = Emerald600, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(progress = { done.toFloat() / p.totalDays }, color = Emerald600, trackColor = Purple100, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape))
                            }
                        }
                    }
                }
            }

            else -> {
                ExerciseLibraryBrowser(allExercises = allExercises)
            }
        }
    }
}

@Composable
private fun ExerciseLibraryBrowser(allExercises: List<ExerciseEntry>) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedPart by remember { mutableStateOf("ALL") }
    var viewingEx by remember { mutableStateOf<ExerciseEntry?>(null) }

    val parts = remember(allExercises) { listOf("ALL") + allExercises.map { it.bodyPart }.filter { it.isNotBlank() }.distinct().sorted() }
    val filtered = remember(allExercises, searchQuery, selectedPart) {
        allExercises.filter { ex ->
            (selectedPart == "ALL" || ex.bodyPart == selectedPart) &&
                AppLocale.matchesBilingual(
                    searchQuery,
                    ex.name,
                    ex.target,
                    ex.bodyPart,
                    AppLocale.exercisePartLabel(context, ex.target),
                    AppLocale.exercisePartLabel(context, ex.bodyPart)
                )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.ex_search_hint), fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Purple600) },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                parts.forEach { p ->
                    val sel = p == selectedPart
                    val pLabel = if (p == "ALL") stringResource(R.string.action_all) else AppLocale.exercisePartLabel(context, p)
                    Surface(shape = CircleShape, color = if (sel) Purple700 else MaterialTheme.colorScheme.surface, modifier = Modifier.clickable { selectedPart = p }) {
                        Text(pLabel, color = if (sel) White else MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered.take(150), key = { it.id }) { ex ->
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth().clickable { viewingEx = ex }) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AssetThumbnail(ex.imageAsset, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(Slate50))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${AppLocale.exercisePartLabel(context, ex.bodyPart)} • ${if (ex.use3d) "3D" else "GIF"}", fontSize = 10.sp, color = Emerald600, fontWeight = FontWeight.Bold)
                            Text(ex.name, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
                            Text(AppLocale.exercisePartLabel(context, ex.target), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    val ex = viewingEx
    if (ex != null) {
        AlertDialog(
            onDismissRequest = { viewingEx = null },
            title = { Text(ex.name, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (ex.use3d) {
                        Humanoid3DViewport(ex.pose3d, isPlaying = true, speedMultiplier = 1.0f, onRepCompleted = {}, modifier = Modifier.fillMaxWidth().height(220.dp))
                    } else {
                        AssetAnimatedGif(ex.gifAsset, ex.imageAsset, modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp)).background(Slate50))
                    }
                    ex.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", fontSize = 12.sp) }
                }
            },
            confirmButton = { TextButton(onClick = { viewingEx = null }) { Text(stringResource(R.string.action_close)) } }
        )
    }
}
