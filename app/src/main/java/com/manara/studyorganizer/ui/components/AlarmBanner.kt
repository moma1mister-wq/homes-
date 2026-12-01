package com.manara.studyorganizer.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manara.studyorganizer.R
import com.manara.studyorganizer.alarm.ActiveAlarmUi
import com.manara.studyorganizer.ui.theme.Emerald400
import com.manara.studyorganizer.ui.theme.Emerald500
import com.manara.studyorganizer.ui.theme.Indigo950
import com.manara.studyorganizer.ui.theme.Purple900
import com.manara.studyorganizer.ui.theme.Purple950
import com.manara.studyorganizer.ui.theme.White

@Composable
fun AlarmBanner(
    alarm: ActiveAlarmUi?,
    onStop: () -> Unit,
    onNavigateFromBanner: (ActiveAlarmUi) -> Unit
) {
    AnimatedVisibility(
        visible = alarm != null,
        enter = slideInVertically { -it },
        exit = slideOutVertically { -it }
    ) {
        if (alarm != null) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .border(2.dp, Emerald400, RoundedCornerShape(26.dp))
                    .clip(RoundedCornerShape(26.dp))
                    .clickable { onNavigateFromBanner(alarm) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(Purple900, Indigo950, Purple950)))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = alarm.title,
                        color = White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Button(
                        onClick = onStop,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500)
                    ) {
                        Text(stringResource(R.string.action_stop), color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
