package com.manara.studyorganizer.ui.screens

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.manara.studyorganizer.data.ExerciseEntry
import com.manara.studyorganizer.data.ExerciseProgram
import com.manara.studyorganizer.data.ExerciseWorkoutLog
import com.manara.studyorganizer.data.ProgramDay
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.exercises.Humanoid3DViewport
import com.manara.studyorganizer.ui.theme.Emerald100
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.Rose500
import com.manara.studyorganizer.ui.theme.Slate50
import com.manara.studyorganizer.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PlayerPhase { GET_READY, ACTIVE, REST, SUMMARY }

private fun playRepFeedback(context: Context, toneGen: ToneGenerator?, enableSound: Boolean, enableVib: Boolean) {
    if (enableSound) {
        try {
            toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 80)
        } catch (_: Exception) {
        }
    }
    if (enableVib) {
        val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v?.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            v?.vibrate(30)
        }
    }
}

@Composable
fun WorkoutPlayerScreen(
    program: ExerciseProgram,
    day: ProgramDay,
    exerciseMap: Map<String, ExerciseEntry>,
    db: StudyDatabaseHelper,
    onFinishAndEvaluate: (String) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fallbackSpeed = remember(program.level) {
        when (program.level) {
            "مبتدئ" -> 0.75f
            "متوسط" -> 1.0f
            "متقدم" -> 1.2f
            else -> 1.4f
        }
    }
    var customRestSetting by remember { mutableIntStateOf(0) }
    var soundOnRep by remember { mutableStateOf(true) }
    var vibOnRep by remember { mutableStateOf(true) }
    var isSavingResult by remember { mutableStateOf(false) }

    val toneGen = remember {
        try { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75) } catch (_: Exception) { null }
    }
    DisposableEffect(Unit) {
        onDispose { try { toneGen?.release() } catch (_: Exception) {} }
    }

    var phase by remember { mutableStateOf(PlayerPhase.GET_READY) }
    var readyCountdown by remember { mutableIntStateOf(5) }
    var currentIdx by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var speedMultiplier by remember { mutableFloatStateOf(fallbackSpeed) }
    var showHowToDialog by remember { mutableStateOf(false) }

    LaunchedEffect(program.id) {
        val loaded = withContext(Dispatchers.IO) {
            val sp = when (db.getSectionSetting("exercises", "default_speed", "")) {
                "slow" -> 0.65f
                "fast" -> 1.45f
                "normal" -> 1.0f
                else -> fallbackSpeed
            }
            val rest = db.getSectionSetting("exercises", "rest_seconds", "0").toIntOrNull() ?: 0
            val sound = db.getSectionSetting("exercises", "rep_sound", "1") == "1"
            val vib = db.getSectionSetting("exercises", "rep_vib", "1") == "1"
            listOf(sp, rest, sound, vib)
        }
        speedMultiplier = loaded[0] as Float
        customRestSetting = loaded[1] as Int
        soundOnRep = loaded[2] as Boolean
        vibOnRep = loaded[3] as Boolean
    }

    // Per-exercise state
    val slots = day.items
    val currentSlot = slots.getOrNull(currentIdx)
    val currentExercise = currentSlot?.let { exerciseMap[it.exerciseId] }
    var completedReps by remember(currentIdx) { mutableIntStateOf(0) }
    var remainingSec by remember(currentIdx) { mutableIntStateOf(currentSlot?.durationSec ?: 30) }
    var restRemainingSec by remember(currentIdx) {
        mutableIntStateOf(if (customRestSetting > 0) customRestSetting else (currentSlot?.restSec ?: day.restSeconds))
    }

    // Track total workout time & completed exercises
    var totalElapsedSec by remember { mutableIntStateOf(0) }
    var completedExercisesCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(phase, isPaused) {
        if (phase == PlayerPhase.ACTIVE || phase == PlayerPhase.REST) {
            while (!isPaused) {
                delay(1000L)
                totalElapsedSec++
            }
        }
    }

    // Get Ready 5s Countdown
    LaunchedEffect(phase, isPaused) {
        if (phase == PlayerPhase.GET_READY) {
            while (readyCountdown > 0 && !isPaused) {
                delay(1000L)
                readyCountdown--
                if (readyCountdown in 1..3) playRepFeedback(context, toneGen, soundOnRep, vibOnRep)
            }
            if (readyCountdown == 0) {
                phase = if (slots.isEmpty()) PlayerPhase.SUMMARY else PlayerPhase.ACTIVE
            }
        }
    }

    fun advanceAfterExercise() {
        completedExercisesCount++
        if (currentIdx + 1 < slots.size) {
            val nextRest = if (customRestSetting > 0) customRestSetting else (currentSlot?.restSec ?: day.restSeconds)
            restRemainingSec = nextRest
            phase = PlayerPhase.REST
        } else {
            phase = PlayerPhase.SUMMARY
        }
    }

    // Timed exercise countdown (when slot.durationSec > 0)
    LaunchedEffect(phase, isPaused, currentIdx, speedMultiplier) {
        if (phase == PlayerPhase.ACTIVE && currentSlot != null && currentSlot.durationSec > 0) {
            val tickMs = (1000f / speedMultiplier.coerceIn(0.5f, 2f)).toLong().coerceAtLeast(350L)
            while (remainingSec > 0 && !isPaused && phase == PlayerPhase.ACTIVE) {
                delay(tickMs)
                remainingSec--
                if (remainingSec in 1..3) playRepFeedback(context, toneGen, soundOnRep, vibOnRep)
            }
            if (remainingSec == 0 && phase == PlayerPhase.ACTIVE) {
                advanceAfterExercise()
            }
        }
    }

    // Rest Countdown
    LaunchedEffect(phase, isPaused, currentIdx) {
        if (phase == PlayerPhase.REST) {
            while (restRemainingSec > 0 && !isPaused && phase == PlayerPhase.REST) {
                delay(1000L)
                restRemainingSec--
                if (restRemainingSec in 1..3) playRepFeedback(context, toneGen, soundOnRep, vibOnRep)
            }
            if (restRemainingSec == 0 && phase == PlayerPhase.REST) {
                currentIdx++
                phase = PlayerPhase.ACTIVE
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Progress Header
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${AppLocale.programName(context, program.name)} • ${stringResource(R.string.ex_day_num, day.day)}", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(Rose500.copy(alpha = 0.14f)).clickable { onExit() },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.Close, contentDescription = null, tint = Rose500, modifier = Modifier.size(18.dp)) }
                }
                Spacer(Modifier.height(8.dp))
                val progress = if (slots.isEmpty()) 1f else ((currentIdx + (if (phase == PlayerPhase.SUMMARY) 1 else 0)).toFloat() / slots.size).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    color = Emerald600,
                    trackColor = Purple100,
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape)
                )
            }
        }

        when (phase) {
            PlayerPhase.GET_READY -> {
                val firstEx = slots.firstOrNull()?.let { exerciseMap[it.exerciseId] }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.ex_get_ready), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Purple700)
                    if (firstEx != null) {
                        if (firstEx.use3d) {
                            Humanoid3DViewport(
                                pose3d = firstEx.pose3d,
                                isPlaying = !isPaused,
                                speedMultiplier = speedMultiplier,
                                onRepCompleted = {},
                                modifier = Modifier.fillMaxWidth().height(270.dp)
                            )
                        } else {
                            AssetAnimatedGif(
                                gifAssetPath = firstEx.gifAsset,
                                fallbackImagePath = firstEx.imageAsset,
                                modifier = Modifier.fillMaxWidth().height(270.dp).clip(RoundedCornerShape(22.dp)).background(Slate50)
                            )
                        }
                        Text(firstEx.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Text("$readyCountdown", fontSize = 56.sp, fontWeight = FontWeight.Black, color = Emerald600)
                    Button(
                        onClick = { phase = PlayerPhase.ACTIVE },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text(stringResource(R.string.ex_start_now), color = White, fontWeight = FontWeight.Bold) }
                }
            }

            PlayerPhase.ACTIVE -> {
                if (currentSlot != null && currentExercise != null) {
                    // 3D Viewport or Original GIF Fallback
                    if (currentExercise.use3d) {
                        Humanoid3DViewport(
                            pose3d = currentExercise.pose3d,
                            isPlaying = !isPaused,
                            speedMultiplier = speedMultiplier,
                            onRepCompleted = {
                                if (currentSlot.reps > 0 && !isPaused) {
                                    completedReps++
                                    playRepFeedback(context, toneGen, soundOnRep, vibOnRep)
                                    if (completedReps >= currentSlot.reps) {
                                        advanceAfterExercise()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Slate50),
                            contentAlignment = Alignment.Center
                        ) {
                            AssetAnimatedGif(
                                gifAssetPath = currentExercise.gifAsset,
                                fallbackImagePath = currentExercise.imageAsset,
                                modifier = Modifier.fillMaxSize().padding(12.dp)
                            )
                        }
                    }

                    // Speed & How-To Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                stringResource(R.string.ex_speed_slow) to 0.65f,
                                stringResource(R.string.ex_speed_normal) to 1.0f,
                                stringResource(R.string.ex_speed_fast) to 1.45f
                            ).forEach { (lbl, sp) ->
                                val sel = kotlin.math.abs(speedMultiplier - sp) < 0.12f
                                Surface(
                                    shape = CircleShape,
                                    color = if (sel) Purple700 else Purple100,
                                    modifier = Modifier.clickable { speedMultiplier = sp }
                                ) {
                                    Text(lbl, color = if (sel) White else Purple700, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Emerald100,
                            modifier = Modifier.clickable { showHowToDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = Emerald600, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.ex_how_to), color = Emerald600, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Big Counter & Exercise Name Card
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("${currentIdx + 1} / ${slots.size} • ${currentExercise.name}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1)
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = Purple100,
                                modifier = Modifier.clickable {
                                    if (currentSlot.reps > 0) {
                                        completedReps++
                                        playRepFeedback(context, toneGen, soundOnRep, vibOnRep)
                                        if (completedReps >= currentSlot.reps) advanceAfterExercise()
                                    }
                                }
                            ) {
                                Text(
                                    text = if (currentSlot.reps > 0) "$completedReps / ${currentSlot.reps}" else stringResource(R.string.ex_sec_short, remainingSec),
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Purple700,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Player Controls: Prev | Pause/Resume | Skip | Finish
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (currentIdx > 0) currentIdx--
                            },
                            enabled = currentIdx > 0,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple100),
                            modifier = Modifier.weight(1f)
                        ) { Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = Purple700) }

                        Button(
                            onClick = { isPaused = !isPaused },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            modifier = Modifier.weight(1.5f)
                        ) {
                            Icon(if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null, tint = White)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (isPaused) stringResource(R.string.home_resume) else stringResource(R.string.home_pause),
                                color = White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { advanceAfterExercise() },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                            modifier = Modifier.weight(1f)
                        ) { Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = White) }

                        Button(
                            onClick = { phase = PlayerPhase.SUMMARY },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) { Text(stringResource(R.string.ex_end), color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }

            PlayerPhase.REST -> {
                val nextEx = slots.getOrNull(currentIdx + 1)?.let { exerciseMap[it.exerciseId] }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.ex_rest), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Emerald600)
                    Text(stringResource(R.string.ex_sec_short, restRemainingSec), fontSize = 48.sp, fontWeight = FontWeight.Black, color = Purple700)

                    if (nextEx != null) {
                        Text(stringResource(R.string.ex_next, nextEx.name), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Purple600)
                        if (nextEx.use3d) {
                            Humanoid3DViewport(
                                pose3d = nextEx.pose3d,
                                isPlaying = !isPaused,
                                speedMultiplier = speedMultiplier,
                                onRepCompleted = {},
                                modifier = Modifier.fillMaxWidth().height(230.dp)
                            )
                        } else {
                            AssetAnimatedGif(
                                gifAssetPath = nextEx.gifAsset,
                                fallbackImagePath = nextEx.imageAsset,
                                modifier = Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(22.dp)).background(Slate50)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { restRemainingSec += 20 },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple100),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text(stringResource(R.string.ex_add_20s), color = Purple700, fontWeight = FontWeight.Bold) }

                        Button(
                            onClick = {
                                currentIdx++
                                phase = PlayerPhase.ACTIVE
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text(stringResource(R.string.ex_skip), color = White, fontWeight = FontWeight.Bold) }
                    }
                }
            }

            PlayerPhase.SUMMARY -> {
                val mins = totalElapsedSec / 60
                val secs = totalElapsedSec % 60
                val estCalories = (totalElapsedSec * 0.13 + completedExercisesCount * 8).toInt().coerceAtLeast(15)

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Emerald600, modifier = Modifier.size(56.dp))
                            Text(stringResource(R.string.ex_summary), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("$completedExercisesCount", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Purple700)
                                    Text(stringResource(R.string.ex_stat_exercises), fontSize = 12.sp)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Purple700)
                                    Text(stringResource(R.string.ex_time_label), fontSize = 12.sp)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("$estCalories", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Emerald600)
                                    Text(stringResource(R.string.ex_stat_calories), fontSize = 12.sp)
                                }
                            }

                            Button(
                                enabled = !isSavingResult,
                                onClick = {
                                    isSavingResult = true
                                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                    val title = "${AppLocale.programName(context, program.name)} - ${context.getString(R.string.ex_day_num, day.day)}"
                                    scope.launch(Dispatchers.IO) {
                                        db.markProgramDayCompleted(program.id, day.day, today)
                                        db.insertExerciseWorkoutLog(
                                            ExerciseWorkoutLog(
                                                id = "exlog_${System.currentTimeMillis()}",
                                                programId = program.id,
                                                programName = program.name,
                                                level = program.level,
                                                dayNumber = day.day,
                                                exercisesCount = completedExercisesCount,
                                                durationSec = totalElapsedSec.coerceAtLeast(30),
                                                calories = estCalories,
                                                dateStr = today,
                                                timestampMs = System.currentTimeMillis()
                                            )
                                        )
                                        withContext(Dispatchers.Main) {
                                            onFinishAndEvaluate(title)
                                        }
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text(stringResource(R.string.eval_completed), color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHowToDialog && currentExercise != null) {
        AlertDialog(
            onDismissRequest = { showHowToDialog = false },
            title = {
                Column {
                    Text(currentExercise.name, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Text(
                        "${AppLocale.exercisePartLabel(context, currentExercise.bodyPart)} • ${AppLocale.exercisePartLabel(context, currentExercise.target)}",
                        color = Emerald600,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.ex_speed_fine, String.format(Locale.US, "%.2fx", speedMultiplier)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = speedMultiplier,
                        onValueChange = { speedMultiplier = it },
                        valueRange = 0.5f..2.0f
                    )
                    if (currentExercise.steps.isNotEmpty()) {
                        currentExercise.steps.forEachIndexed { idx, step ->
                            Text("${idx + 1}. $step", fontSize = 13.sp, lineHeight = 19.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHowToDialog = false }) { Text(stringResource(R.string.action_close)) } }
        )
    }
}
