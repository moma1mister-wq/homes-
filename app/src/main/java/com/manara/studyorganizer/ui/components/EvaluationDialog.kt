package com.manara.studyorganizer.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manara.studyorganizer.R
import com.manara.studyorganizer.ui.theme.Emerald600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.Rose500
import com.manara.studyorganizer.ui.theme.White

@Composable
fun EvaluationDialog(
    title: String,
    type: String,
    onDismiss: () -> Unit,
    onSave: (rating: Int, note: String, completed: Boolean) -> Unit
) {
    var rating by remember { mutableIntStateOf(5) }
    var note by remember { mutableStateOf("") }
    var completed by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    when (type) {
                        "exercise" -> stringResource(R.string.eval_exercise)
                        "athkar" -> stringResource(R.string.eval_athkar)
                        else -> stringResource(R.string.eval_study)
                    },
                    fontSize = 13.sp,
                    color = Purple700,
                    fontWeight = FontWeight.Bold
                )
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { st ->
                        Icon(
                            imageVector = if (st <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (st <= rating) Color(0xFFF59E0B) else Color.Gray,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { rating = st }
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (completed) Emerald600 else Purple100,
                        modifier = Modifier.weight(1f).clickable { completed = true }
                    ) {
                        Text(
                            stringResource(R.string.eval_completed),
                            color = if (completed) White else Purple700,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.height(42.dp).fillMaxWidth().let { it },
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (!completed) Rose500 else Purple100,
                        modifier = Modifier.weight(1f).clickable { completed = false }
                    ) {
                        Text(
                            stringResource(R.string.eval_not_completed),
                            color = if (!completed) White else Purple700,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.height(42.dp).fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.eval_note_hint)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(rating, note.trim(), completed) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Purple700)
            ) {
                Text(stringResource(R.string.eval_save), color = White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_later)) }
        }
    )
}
