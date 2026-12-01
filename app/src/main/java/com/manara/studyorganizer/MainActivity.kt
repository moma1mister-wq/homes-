package com.manara.studyorganizer

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.manara.studyorganizer.utils.AppLocale
import com.manara.studyorganizer.alarm.AlarmPlaybackService
import com.manara.studyorganizer.alarm.AlarmScheduler
import com.manara.studyorganizer.alarm.AlarmStateHolder
import com.manara.studyorganizer.alarm.AppForegroundState
import com.manara.studyorganizer.audio.NativeAudioPlayer
import com.manara.studyorganizer.audio.RingtoneRepository
import com.manara.studyorganizer.data.EvaluationRecord
import com.manara.studyorganizer.data.LocalPrefs
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.ui.components.AlarmBanner
import com.manara.studyorganizer.ui.components.BottomNavBar
import com.manara.studyorganizer.ui.components.EvaluationDialog
import com.manara.studyorganizer.ui.components.TopAppHeader
import com.manara.studyorganizer.ui.navigation.NavTab
import com.manara.studyorganizer.ui.screens.AthkarScreen
import com.manara.studyorganizer.ui.screens.BooksScreen
import com.manara.studyorganizer.ui.screens.ExercisesScreen
import com.manara.studyorganizer.ui.screens.GeneralSettingsScreen
import com.manara.studyorganizer.ui.screens.HomeScreen
import com.manara.studyorganizer.ui.screens.LoginScreen
import com.manara.studyorganizer.ui.screens.PrayersScreen
import com.manara.studyorganizer.ui.screens.QuranScreen
import com.manara.studyorganizer.ui.screens.RingtonesScreen
import com.manara.studyorganizer.ui.screens.ScheduleScreen
import com.manara.studyorganizer.ui.screens.SectionSettingsScreen
import com.manara.studyorganizer.ui.theme.PurpleWaveBackground
import com.manara.studyorganizer.ui.theme.StudyOrganizerTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val pendingNavTab = mutableStateOf<String?>(null)
    private val pendingEvalSubject = mutableStateOf<String?>(null)
    private val pendingVerifyPlanId = mutableStateOf<String?>(null)
    private val pendingAthkarSessionKey = mutableStateOf<String?>(null)

    override fun onResume() {
        super.onResume()
        AppForegroundState.isInForeground = true
    }

    override fun onPause() {
        AppForegroundState.isInForeground = false
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        val prefs = LocalPrefs(applicationContext)
        val db = StudyDatabaseHelper(applicationContext)

        setContent {
            var profile by remember { mutableStateOf(prefs.loadProfile()) }
            var currentTab by remember { mutableStateOf(NavTab.HOME) }
            var subScreen by remember { mutableStateOf<String?>(null) } // "prayers" | "ringtones" | "sec:<key>"
            var studySubject by remember { mutableStateOf("Data Structures") }
            var booksInitialSubTab by remember { mutableStateOf("library") }
            var booksVerifyPlanId by remember { mutableStateOf<String?>(null) }
            var athkarInitialSessionKey by remember { mutableStateOf<String?>(null) }
            var autoLaunchTodayWorkout by remember { mutableStateOf(false) }
            var scheduleList by remember { mutableStateOf(db.getAllScheduleItems()) }
            val ringtones = remember { RingtoneRepository.getEffectiveRingtones(applicationContext, db) }
            val activeAlarm by AlarmStateHolder.activeAlarm.collectAsState()
            val inAppVerifyPlanId by AppForegroundState.pendingVerifyPlanId.collectAsState()

            var evalDialog by remember { mutableStateOf<Pair<String, String>?>(null) } // type to title

            LaunchedEffect(inAppVerifyPlanId) {
                val pid = inAppVerifyPlanId
                if (pid != null) {
                    subScreen = null
                    booksVerifyPlanId = pid
                    booksInitialSubTab = "verify"
                    currentTab = NavTab.BOOKS
                    AppForegroundState.consumeInAppVerify()
                }
            }

            LaunchedEffect(profile.isLoggedIn) {
                if (profile.isLoggedIn) {
                    AlarmScheduler.rescheduleAll(applicationContext)
                }
            }

            val navTarget = pendingNavTab.value
            LaunchedEffect(navTarget) {
                if (navTarget != null) {
                    when (navTarget) {
                        "athkar_or_prayer", "prayers" -> subScreen = "prayers"
                        "schedule" -> { subScreen = null; currentTab = NavTab.SCHEDULE }
                        "athkar" -> { subScreen = null; currentTab = NavTab.ATHKAR }
                        "athkar_session" -> {
                            subScreen = null
                            athkarInitialSessionKey = pendingAthkarSessionKey.value ?: pendingEvalSubject.value
                            currentTab = NavTab.ATHKAR
                        }
                        "exercises" -> { subScreen = null; autoLaunchTodayWorkout = false; currentTab = NavTab.EXERCISES }
                        "exercise_today" -> { subScreen = null; autoLaunchTodayWorkout = true; currentTab = NavTab.EXERCISES }
                        "quran" -> { subScreen = null; currentTab = NavTab.QURAN }
                        "books" -> { subScreen = null; booksInitialSubTab = "library"; currentTab = NavTab.BOOKS }
                        "reading_verify" -> {
                            subScreen = null
                            booksVerifyPlanId = pendingVerifyPlanId.value
                            booksInitialSubTab = "verify"
                            currentTab = NavTab.BOOKS
                        }
                        "books_log" -> { subScreen = null; booksInitialSubTab = "log"; currentTab = NavTab.BOOKS }
                        "settings" -> { subScreen = null; currentTab = NavTab.SETTINGS }
                        "evaluation" -> {
                            evalDialog = "study" to (pendingEvalSubject.value ?: studySubject)
                        }
                        else -> { subScreen = null; currentTab = NavTab.HOME }
                    }
                    pendingNavTab.value = null
                }
            }

            val isArabic = remember(profile.languageMode) { AppLocale.resolveIsArabic(profile.languageMode) }
            val localizedCtx = remember(profile.languageMode) { AppLocale.localizedContext(this@MainActivity, profile.languageMode) }

            CompositionLocalProvider(
                LocalContext provides localizedCtx,
                LocalConfiguration provides localizedCtx.resources.configuration,
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                StudyOrganizerTheme(darkTheme = profile.darkTheme) {
                    if (!profile.isLoggedIn) {
                        LoginScreen(
                            onSubmitAuth = { username, password, _, isRegister ->
                                if (isRegister) prefs.registerAccount(username, password)
                                else prefs.verifyLogin(username, password)
                            },
                            onLoginSuccess = { loggedInProfile ->
                                prefs.saveProfile(loggedInProfile)
                                profile = loggedInProfile
                            }
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            PurpleWaveBackground(isLogin = false)

                            Scaffold(
                                containerColor = Color.Transparent,
                                topBar = {
                                    Column {
                                        AlarmBanner(
                                            alarm = activeAlarm,
                                            onStop = { stopActiveAlarm() },
                                            onNavigateFromBanner = { alarm ->
                                                stopActiveAlarm()
                                                if (alarm.planId != null) pendingVerifyPlanId.value = alarm.planId
                                                if (alarm.targetTab == "athkar_session" && !alarm.subjectTitle.isNullOrBlank()) {
                                                    pendingAthkarSessionKey.value = alarm.subjectTitle
                                                }
                                                pendingNavTab.value = alarm.targetTab
                                                if (alarm.subjectTitle != null && alarm.targetTab != "athkar_session") studySubject = alarm.subjectTitle
                                            }
                                        )
                                        TopAppHeader(
                                            username = profile.username,
                                            section = profile.section,
                                            darkTheme = profile.darkTheme,
                                            onToggleSection = {
                                                val updated = profile.copy(section = if (profile.section == 1) 2 else 1)
                                                prefs.saveProfile(updated)
                                                profile = updated
                                                AlarmScheduler.rescheduleAll(applicationContext)
                                            },
                                            onToggleTheme = {
                                                val updated = profile.copy(darkTheme = !profile.darkTheme)
                                                prefs.saveProfile(updated)
                                                profile = updated
                                            }
                                        )
                                    }
                                },
                                bottomBar = {
                                    BottomNavBar(
                                        currentTab = currentTab,
                                        onSelectTab = {
                                            subScreen = null
                                            currentTab = it
                                        }
                                    )
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    val sub = subScreen
                                    if (sub != null) {
                                        when {
                                            sub == "prayers" -> PrayersScreen(
                                                db = db,
                                                onBack = { subScreen = null },
                                                onOpenSettings = { subScreen = "sec:prayers" }
                                            )
                                            sub == "ringtones" -> RingtonesScreen(
                                                db = db,
                                                onBack = { subScreen = null },
                                                onRingtonesUpdated = { AlarmScheduler.rescheduleAll(applicationContext) }
                                            )
                                            sub.startsWith("sec:") -> {
                                                val key = sub.removePrefix("sec:")
                                                SectionSettingsScreen(
                                                    sectionKey = key,
                                                    db = db,
                                                    prefs = prefs,
                                                    onSectionChanged = { newSec ->
                                                        val updated = profile.copy(section = newSec)
                                                        prefs.saveProfile(updated)
                                                        profile = updated
                                                    },
                                                    onOpenRingtones = { subScreen = "ringtones" },
                                                    onBack = { subScreen = null }
                                                )
                                            }
                                        }
                                    } else {
                                        AnimatedContent(
                                            targetState = currentTab,
                                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                                            label = "tabTransition"
                                        ) { tab ->
                                            when (tab) {
                                                NavTab.HOME -> HomeScreen(
                                                    section = profile.section,
                                                    db = db,
                                                    scheduleItems = scheduleList,
                                                    initialSubject = studySubject,
                                                    onNavigateTab = { currentTab = it },
                                                    onOpenPrayers = { subScreen = "prayers" },
                                                    onCompleteStudy = { subj -> evalDialog = "study" to subj }
                                                )
                                                NavTab.SCHEDULE -> ScheduleScreen(
                                                    scheduleItems = scheduleList,
                                                    selectedSection = profile.section,
                                                    availableRingtones = ringtones,
                                                    onUpsertItem = { item ->
                                                        db.upsertScheduleItem(item)
                                                        scheduleList = db.getAllScheduleItems()
                                                        AlarmScheduler.rescheduleAll(applicationContext)
                                                    },
                                                    onDeleteItem = { id ->
                                                        db.deleteScheduleItem(id)
                                                        scheduleList = db.getAllScheduleItems()
                                                        AlarmScheduler.rescheduleAll(applicationContext)
                                                    },
                                                    onStartStudy = { subj ->
                                                        studySubject = subj
                                                        currentTab = NavTab.HOME
                                                    },
                                                    onOpenSettings = { subScreen = "sec:schedule" }
                                                )
                                                NavTab.QURAN -> QuranScreen(
                                                    db = db,
                                                    onOpenSettings = { subScreen = "sec:quran" }
                                                )
                                                NavTab.BOOKS -> BooksScreen(
                                                    db = db,
                                                    initialSubTab = booksInitialSubTab,
                                                    initialVerifyPlanId = booksVerifyPlanId,
                                                    onOpenSettings = { subScreen = "sec:books" }
                                                )
                                                NavTab.EXERCISES -> ExercisesScreen(
                                                    db = db,
                                                    autoLaunchToday = autoLaunchTodayWorkout,
                                                    onConsumeAutoLaunch = { autoLaunchTodayWorkout = false },
                                                    onCompleteExercise = { exName -> evalDialog = "exercise" to exName },
                                                    onOpenSettings = { subScreen = "sec:exercises" }
                                                )
                                                NavTab.ATHKAR -> AthkarScreen(
                                                    db = db,
                                                    initialSessionKey = athkarInitialSessionKey,
                                                    onConsumeInitialSession = { athkarInitialSessionKey = null },
                                                    onCompleteAthkarSession = { title -> evalDialog = "athkar" to title },
                                                    onOpenSettings = { subScreen = "sec:athkar" }
                                                )
                                                NavTab.SETTINGS -> GeneralSettingsScreen(
                                                    db = db,
                                                    darkTheme = profile.darkTheme,
                                                    languageMode = profile.languageMode,
                                                    onToggleTheme = {
                                                        val updated = profile.copy(darkTheme = !profile.darkTheme)
                                                        prefs.saveProfile(updated)
                                                        profile = updated
                                                    },
                                                    onChangeLanguage = { newMode ->
                                                        val updated = profile.copy(languageMode = newMode)
                                                        prefs.saveProfile(updated)
                                                        profile = updated
                                                        AlarmScheduler.rescheduleAll(applicationContext)
                                                    },
                                                    onOpenSectionSettings = { key -> subScreen = "sec:$key" },
                                                    onOpenRingtones = { subScreen = "ringtones" },
                                                    onLogout = {
                                                        val updated = profile.copy(isLoggedIn = false)
                                                        prefs.saveProfile(updated)
                                                        profile = updated
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val activeEval = evalDialog
                        if (activeEval != null) {
                            EvaluationDialog(
                                title = activeEval.second,
                                type = activeEval.first,
                                onDismiss = { evalDialog = null },
                                onSave = { rating, note, completed ->
                                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                    db.insertEvaluation(
                                        EvaluationRecord(
                                            id = "eval_${System.currentTimeMillis()}",
                                            type = activeEval.first,
                                            title = activeEval.second,
                                            rating = rating,
                                            note = note,
                                            completed = completed,
                                            timestampMs = System.currentTimeMillis(),
                                            dateStr = today
                                        )
                                    )
                                    evalDialog = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra("from_alarm_stop", false)) {
            stopActiveAlarm()
        }
        val tab = intent.getStringExtra("target_tab")
        val subj = intent.getStringExtra("subject_title")
        val planId = intent.getStringExtra("plan_id")
        if (!subj.isNullOrBlank()) {
            if (tab == "athkar_session") pendingAthkarSessionKey.value = subj
            else pendingEvalSubject.value = subj
        }
        if (!planId.isNullOrBlank()) pendingVerifyPlanId.value = planId
        if (!tab.isNullOrBlank()) pendingNavTab.value = tab
    }

    private fun stopActiveAlarm() {
        NativeAudioPlayer.stop()
        AlarmStateHolder.setActive(null)
        try {
            val stopSvc = Intent(this, AlarmPlaybackService::class.java).apply {
                action = AlarmPlaybackService.ACTION_STOP
            }
            startService(stopSvc)
        } catch (_: Exception) {
        }
    }
}
