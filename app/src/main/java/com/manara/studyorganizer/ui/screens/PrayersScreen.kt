package com.manara.studyorganizer.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.manara.studyorganizer.R
import com.manara.studyorganizer.utils.AppLocale
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.manara.studyorganizer.audio.NativeAudioPlayer
import com.manara.studyorganizer.audio.RingtoneRepository
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.prayer.EgyptianPrayerEngine
import com.manara.studyorganizer.prayer.PrayerAdjustment
import com.manara.studyorganizer.ui.theme.Emerald100
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

fun readOfflineCoordinates(context: Context, db: StudyDatabaseHelper): Pair<Double, Double> {
    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (hasFine || hasCoarse) {
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val loc = lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            if (loc != null) {
                db.setSectionSetting("prayers", "lat", loc.latitude.toString())
                db.setSectionSetting("prayers", "lng", loc.longitude.toString())
                return loc.latitude to loc.longitude
            }
        } catch (_: Exception) {
        }
    }
    val lat = db.getSectionSetting("prayers", "lat", "30.0444").toDoubleOrNull() ?: 30.0444
    val lng = db.getSectionSetting("prayers", "lng", "31.2357").toDoubleOrNull() ?: 31.2357
    return lat to lng
}

@Composable
fun PrayersScreen(
    db: StudyDatabaseHelper,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isArabic = AppLocale.resolveIsArabic(context)
    var coords by remember { mutableStateOf(30.0444 to 31.2357) }
    var adj by remember { mutableStateOf(PrayerAdjustment()) }
    var prayerSound by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            val c = readOfflineCoordinates(context, db)
            val a = PrayerAdjustment(
                fajr = db.getSectionSetting("prayers", "adj_fajr", "0").toIntOrNull() ?: 0,
                sunrise = db.getSectionSetting("prayers", "adj_sunrise", "0").toIntOrNull() ?: 0,
                dhuhr = db.getSectionSetting("prayers", "adj_dhuhr", "0").toIntOrNull() ?: 0,
                asr = db.getSectionSetting("prayers", "adj_asr", "0").toIntOrNull() ?: 0,
                maghrib = db.getSectionSetting("prayers", "adj_maghrib", "0").toIntOrNull() ?: 0,
                isha = db.getSectionSetting("prayers", "adj_isha", "0").toIntOrNull() ?: 0
            )
            val s = RingtoneRepository.getSoundForSection(context, db, "prayers")
            Triple(c, a, s)
        }
        coords = loaded.first
        adj = loaded.second
        prayerSound = loaded.third
    }
    val times = remember(coords, adj, isArabic) {
        EgyptianPrayerEngine.calculate(Calendar.getInstance(), coords.first, coords.second, adj, isArabic = isArabic)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.prayers_title), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                            Text(stringResource(R.string.prayers_method_egyptian), fontSize = 12.sp, color = Emerald600, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { onOpenSettings() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, tint = Emerald600, modifier = Modifier.size(20.dp))
                            }
                            TextButton(onClick = onBack) {
                                Text(stringResource(R.string.action_back), fontWeight = FontWeight.Bold, color = Purple700)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    val updated = readOfflineCoordinates(context, db)
                                    withContext(Dispatchers.Main) { coords = updated }
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple100),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Purple700, modifier = Modifier.size(16.dp))
                            Text(stringResource(R.string.prayers_update_location), color = Purple700, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { NativeAudioPlayer.play(context, prayerSound, loop = false) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = White, modifier = Modifier.size(16.dp))
                            Text(stringResource(R.string.prayers_test_adhan), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        items(times.slots, key = { it.key }) { slot ->
            val isNext = slot.key == times.nextPrayer.key
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (isNext) Purple700 else MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.home_prayer_label, AppLocale.prayerName(context, slot.key, slot.name)),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isNext) White else MaterialTheme.colorScheme.onSurface
                        )
                        if (isNext) {
                            Text(
                                text = stringResource(R.string.home_remaining, EgyptianPrayerEngine.formatCountdown(times.minutesRemaining, context)),
                                fontSize = 12.sp,
                                color = Emerald100
                            )
                        }
                    }
                    Text(
                        text = slot.formatted12h,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isNext) White else Purple700
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.prayer_sunrise), fontWeight = FontWeight.Bold)
                    Text(times.sunrise, fontWeight = FontWeight.Bold, color = Purple700)
                }
            }
        }
    }
}
