package com.manara.studyorganizer.ui.screens

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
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
import com.manara.studyorganizer.data.ExerciseOverallStats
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val exerciseThumbnailCache = LruCache<String, ImageBitmap>(48)

@Composable
fun AssetThumbnail(assetPath: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val cached = remember(assetPath) { exerciseThumbnailCache.get(assetPath) }
    val bitmap by produceState<ImageBitmap?>(initialValue = cached, key1 = assetPath) {
        if (value == null && assetPath.isNotBlank()) {
            value = withContext(Dispatchers.IO) {
                try {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    context.assets.open(assetPath).use {
                        BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap()
                    }?.also { exerciseThumbnailCache.put(assetPath, it) }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap!!, contentDescription = null, contentScale = ContentScale.Fit, modifier = modifier)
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
        val drawable by produceState<Drawable?>(initialValue = null, key1 = gifAssetPath, key2 = fallbackImagePath) {
            value = withContext(Dispatchers.IO) {
                try {
                    val src = ImageDecoder.createSource(context.assets, gifAssetPath)
                    ImageDecoder.decodeDrawable(src)
                } catch (_: Exception) {
                    try {
                        context.assets.open(fallbackImagePath).use {
                            Drawable.createFromStream(it, null)
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        }
        DisposableEffect(drawable) {
            onDispose {
                if (drawable is AnimatedImageDrawable) {
                    try { (drawable as AnimatedImageDrawable).stop() } catch (_: Exception) {}
                }
            }
        }
        AndroidView(
            modifier = modifier,
            factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
            update = { imgView ->
                if (imgView.tag !== drawable) {
                    (imgView.drawable as? AnimatedImageDrawable)?.let {
                        try { it.stop() } catch (_: Exception) {}
                    }
                    imgView.setImageDrawable(drawable)
                    imgView.tag = drawable
                    if (drawable is AnimatedImageDrawable) {
                        try { (drawable as AnimatedImageDrawable).start() } catch (_: Exception) {}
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
    val scope = rememberCoroutineScope()

    var allExercises by remember { mutableStateOf<List<ExerciseEntry>>(emptyList()) }
    val exerciseMap = remember(allExercises) { allExercises.associateBy { it.id } }
    var programs by remember { mutableStateOf<List<ExerciseProgram>>(emptyList()) }
    var isLoadingData by remember { mutableStateOf(true) }

    var defaultLevel by remember { mutableStateOf("مبتدئ") }
    var defaultProgName by remember { mutableStateOf("كامل الجسم") }
    var completedByProg by remember { mutableStateOf<Map<String, Set<Int>>>(emptyMap()) }
    var exerciseStats by remember { mutableStateOf(ExerciseOverallStats(0, 0, 0, 0, 0, emptySet())) }
    var refreshRevision by remember { mutableIntStateOf(0) }

    var subTab by remember { mutableStateOf("programs") } // "programs" | "progress" | "library"
    var selectedLevel by remember { mutableStateOf("مبتدئ") }
    var userPickedLevel by remember { mutableStateOf(false) }
    var selectedProgram by remember { mutableStateOf<ExerciseProgram?>(null) }
    var activeSession by remember { mutableStateOf<Pair<ExerciseProgram, ProgramDay>?>(null) }
    var previewDay by remember { mutableStateOf<Pair<ExerciseProgram, ProgramDay>?>(null) }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            val exList = ExercisesRepository.loadAll(context)
            val progList = ExercisesRepository.loadPrograms(context)
            val defLvl = db.getSectionSetting("exercises", "default_level", "مبتدئ")
            val defProg = db.getSectionSetting("exercises", "current_program", "كامل الجسم")
            val completedMap = progList.associate { p -> p.id to db.getCompletedDaysForProgram(p.id) }
            val stats = db.getExerciseStats()
            listOf(exList, progList, defLvl, defProg, completedMap, stats)
        }
        @Suppress("UNCHECKED_CAST")
        allExercises = loaded[0] as List<ExerciseEntry>
        @Suppress("UNCHECKED_CAST")
        programs = loaded[1] as List<ExerciseProgram>
        defaultLevel = loaded[2] as String
        defaultProgName = loaded[3] as String
        @Suppress("UNCHECKED_CAST")
        completedByProg = loaded[4] as Map<String, Set<Int>>
        exerciseStats = loaded[5] as ExerciseOverallStats
        if (!userPickedLevel) selectedLevel = defaultLevel
        isLoadingData = false
    }

    LaunchedEffect(refreshRevision) {
        if (refreshRevision > 0 && programs.isNotEmpty()) {
            val (completedMap, stats) = withContext(Dispatchers.IO) {
                programs.associate { p -> p.id to db.getCompletedDaysForProgram(p.id) } to db.getExerciseStats()
            }
            completedByProg = completedMap
            exerciseStats = stats
        }
    }

    LaunchedEffect(autoLaunchToday, programs, isLoadingData) {
        if (autoLaunchToday && !isLoadingData && activeSession == null && programs.isNotEmpty()) {
            val targetProg = programs.firstOrNull { it.level == defaultLevel && it.name == defaultProgName }
                ?: programs.firstOrNull()
            if (targetProg != null) {
                val completed = completedByProg[targetProg.id] ?: emptySet()
                val nextDay = targetProg.days.firstOrNull { !it.isRest && !completed.contains(it.day) }
                    ?: targetProg.days.firstOrNull { !it.isRest }
                if (nextDay != null) {
                    activeSession = targetProg to nextDay
                }
            }
            onConsumeAutoLaunch()
        }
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
                refreshRevision++
                onCompleteExercise(title)
            },
            onExit = { activeSession = null }
        )
        return
    }

    if (isLoadingData) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Emerald600)
        }
        return
    }

    // Sub-view: 30-day grid inside a chosen program
    val openedProg = selectedProgram
    if (openedProg != null) {
        val completedDays = completedByProg[openedProg.id] ?: emptySet()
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
                                scope.launch(Dispatchers.IO) {
                                    db.resetProgramProgress(openedProg.id)
                                    withContext(Dispatchers.Main) { refreshRevision++ }
                                }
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
                                scope.launch(Dispatchers.IO) {
                                    db.markProgramDayCompleted(openedProg.id, d.day, today)
                                    withContext(Dispatchers.Main) { refreshRevision++ }
                                }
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
                                modifier = Modifier.weight(1f).clickable { userPickedLevel = true; selectedLevel = lvl }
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
                            val doneDays = completedByProg[prog.id] ?: emptySet()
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
                val stats = exerciseStats
                val cal = remember { Calendar.getInstance() }
                val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val monthPrefix = remember { SimpleDateFormat("yyyy-MM-", Locale.US).format(cal.time) }
                val startedPrograms = remember(programs, completedByProg) {
                    programs.filter { (completedByProg[it.id]?.isNotEmpty()) == true }
                }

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

                    items(startedPrograms, key = { it.id }) { p ->
                        val done = (completedByProg[p.id] ?: emptySet()).size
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
