package com.manara.studyorganizer.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manara.studyorganizer.R
import com.manara.studyorganizer.utils.AppLocale
import com.manara.studyorganizer.audio.NativeAudioPlayer
import com.manara.studyorganizer.audio.RingtoneRepository
import com.manara.studyorganizer.data.RingtoneConfig
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun RingtonesScreen(
    db: StudyDatabaseHelper,
    onBack: () -> Unit,
    onRingtonesUpdated: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isArabic = AppLocale.resolveIsArabic(context)
    var configs by remember(isArabic) { mutableStateOf<List<RingtoneConfig>>(emptyList()) }
    var allAssets by remember { mutableStateOf<List<com.manara.studyorganizer.audio.DiscoveredAudio>>(emptyList()) }
    val unmapped = remember(allAssets) { allAssets.filter { it.matchedSectionKey == null } }

    LaunchedEffect(isArabic) {
        val (loadedConfigs, loadedAssets) = withContext(Dispatchers.IO) {
            RingtoneRepository.getEffectiveRingtones(context, db) to
                RingtoneRepository.discoverAudioAssets(context)
        }
        configs = loadedConfigs
        allAssets = loadedAssets
    }

    var pickingForSection by remember { mutableStateOf<RingtoneConfig?>(null) }
    var playingKey by remember { mutableStateOf<String?>(null) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val sec = pickingForSection
        if (uri != null && sec != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            scope.launch(Dispatchers.IO) {
                RingtoneRepository.saveSectionRingtone(db, sec.sectionKey, uri.toString(), true)
                val updated = RingtoneRepository.getEffectiveRingtones(context, db)
                withContext(Dispatchers.Main) {
                    configs = updated
                    onRingtonesUpdated()
                }
            }
        }
        pickingForSection = null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.ringtones_title), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    TextButton(onClick = {
                        NativeAudioPlayer.stop()
                        onBack()
                    }) {
                        Text(stringResource(R.string.action_back), fontWeight = FontWeight.Bold, color = Purple700)
                    }
                }
            }
        }

        items(configs, key = { it.sectionKey }) { cfg ->
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cfg.sectionLabel, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(cfg.displayName, fontSize = 12.sp, color = Purple600)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val isPlaying = playingKey == cfg.sectionKey
                        Button(
                            onClick = {
                                if (isPlaying) {
                                    NativeAudioPlayer.stop()
                                    playingKey = null
                                } else {
                                    NativeAudioPlayer.play(context, cfg.assetPath, loop = false)
                                    playingKey = cfg.sectionKey
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = if (isPlaying) Emerald600 else Purple100),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                if (isPlaying) stringResource(R.string.action_stop) else stringResource(R.string.ringtones_test),
                                color = if (isPlaying) White else Purple700,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = { pickingForSection = cfg },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(stringResource(R.string.ringtones_change), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (unmapped.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.ringtones_unmapped), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        unmapped.forEach { audio ->
                            Text(audio.filename, fontSize = 13.sp, color = Purple600)
                        }
                    }
                }
            }
        }
    }

    val target = pickingForSection
    if (target != null) {
        AlertDialog(
            onDismissRequest = { pickingForSection = null },
            title = { Text(stringResource(R.string.ringtones_pick_title, target.sectionLabel), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allAssets.forEach { audio ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    RingtoneRepository.saveSectionRingtone(db, target.sectionKey, audio.assetPath, false)
                                    configs = RingtoneRepository.getEffectiveRingtones(context, db)
                                    onRingtonesUpdated()
                                    pickingForSection = null
                                }
                        ) {
                            Text(audio.filename, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.ringtones_pick_device), color = White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingForSection = null }) { Text(stringResource(R.string.action_close)) }
            }
        )
    }
}
