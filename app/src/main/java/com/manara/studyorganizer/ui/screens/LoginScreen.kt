package com.manara.studyorganizer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manara.studyorganizer.R
import com.manara.studyorganizer.data.UserProfile
import com.manara.studyorganizer.ui.theme.Indigo600
import com.manara.studyorganizer.ui.theme.Purple100
import com.manara.studyorganizer.ui.theme.Purple500
import com.manara.studyorganizer.ui.theme.Purple600
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.PurpleWaveBackground
import com.manara.studyorganizer.ui.theme.Rose500
import com.manara.studyorganizer.ui.theme.Slate100
import com.manara.studyorganizer.ui.theme.Slate200
import com.manara.studyorganizer.ui.theme.Slate50
import com.manara.studyorganizer.ui.theme.Slate500
import com.manara.studyorganizer.ui.theme.Slate900
import com.manara.studyorganizer.ui.theme.White

@Composable
fun LoginScreen(
    onSubmitAuth: (username: String, password: String, section: Int, isRegister: Boolean) -> Boolean,
    onLoginSuccess: (UserProfile) -> Unit
) {
    val defaultUser = stringResource(R.string.default_username)
    var isRegister by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf(defaultUser) }
    var password by remember { mutableStateOf("123456") }
    var section by remember { mutableIntStateOf(1) }
    var authError by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        PurpleWaveBackground(isLogin = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = White,
                shadowElevation = 20.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Purple600, Indigo600))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900
                    )
                    Text(
                        text = stringResource(R.string.university_subtitle),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Purple700
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(Slate100)
                            .padding(4.dp)
                    ) {
                        listOf(false to "Log In", true to "Create account").forEach { (reg, label) ->
                            val selected = isRegister == reg
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (selected) Purple700 else Slate100)
                                    .clickable {
                                        isRegister = reg
                                        authError = false
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) White else Slate500,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            authError = false
                        },
                        label = { Text("Username") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = Purple600) },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Purple600,
                            unfocusedBorderColor = Slate200,
                            focusedContainerColor = Slate50,
                            unfocusedContainerColor = Slate50,
                            focusedTextColor = Slate900,
                            unfocusedTextColor = Slate900
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            authError = false
                        },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = Purple600) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Purple600,
                            unfocusedBorderColor = Slate200,
                            focusedContainerColor = Slate50,
                            unfocusedContainerColor = Slate50,
                            focusedTextColor = Slate900,
                            unfocusedTextColor = Slate900
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (authError) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.auth_error),
                            color = Rose500,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        listOf(1, 2).forEach { sec ->
                            val selected = section == sec
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (selected) Purple100 else Slate50)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) Purple500 else Slate200,
                                        shape = CircleShape
                                    )
                                    .clickable { section = sec }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.section_num, sec),
                                    color = if (selected) Purple700 else Slate500,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            val ok = onSubmitAuth(username, password, section, isRegister)
                            if (ok) {
                                onLoginSuccess(
                                    UserProfile(
                                        username = username.ifBlank { defaultUser },
                                        isLoggedIn = true,
                                        section = section,
                                        darkTheme = false
                                    )
                                )
                            } else {
                                authError = true
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Purple700),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = if (isRegister) "Create account" else "Log In",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = White
                        )
                    }
                }
            }
        }
    }
}
