package com.manara.studyorganizer.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Purple700,
    onPrimary = White,
    secondary = Emerald600,
    onSecondary = White,
    background = Slate100,
    onBackground = Slate900,
    surface = White,
    onSurface = Slate900,
    surfaceVariant = Slate50,
    onSurfaceVariant = Slate500,
    outline = Purple100
)

private val DarkColors = darkColorScheme(
    primary = Purple500,
    onPrimary = White,
    secondary = Emerald400,
    onSecondary = Slate900,
    background = Purple950,
    onBackground = White,
    surface = Color(0xFF2E0B4E),
    onSurface = White,
    surfaceVariant = Color(0xFF431370),
    onSurfaceVariant = Purple300,
    outline = Purple800
)

val StudyTypography = Typography(
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun StudyOrganizerTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = StudyTypography,
        content = content
    )
}

@Composable
fun PurpleWaveBackground(
    modifier: Modifier = Modifier,
    isLogin: Boolean = false
) {
    val gradientColors = if (isLogin) {
        listOf(Purple950, Purple900, Indigo950)
    } else {
        listOf(Purple950, Purple900, Purple700)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(colors = gradientColors))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val wave1 = Path().apply {
                moveTo(0f, h * 0.30f)
                cubicTo(w * 0.25f, h * 0.20f, w * 0.55f, h * 0.36f, w, h * 0.24f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = wave1,
                brush = Brush.verticalGradient(
                    colors = listOf(Purple500.copy(alpha = 0.20f), Indigo600.copy(alpha = 0.14f))
                )
            )

            val wave2 = Path().apply {
                moveTo(0f, h * 0.62f)
                cubicTo(w * 0.35f, h * 0.52f, w * 0.70f, h * 0.70f, w, h * 0.58f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = wave2,
                brush = Brush.verticalGradient(
                    colors = listOf(Emerald500.copy(alpha = 0.10f), Purple600.copy(alpha = 0.18f))
                )
            )
        }
    }
}
