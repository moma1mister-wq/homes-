package com.manara.studyorganizer.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.ui.graphics.vector.ImageVector

enum class NavTab(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    HOME("home", "الرئيسية", Icons.Rounded.Home),
    SCHEDULE("schedule", "الجدول", Icons.Rounded.CalendarMonth),
    QURAN("quran", "المصحف", Icons.Rounded.AutoStories),
    BOOKS("books", "الكتب", Icons.Rounded.MenuBook),
    EXERCISES("exercises", "التمارين", Icons.Rounded.FitnessCenter),
    ATHKAR("athkar", "الأذكار", Icons.Rounded.Spa),
    SETTINGS("settings", "الإعدادات", Icons.Rounded.Settings)
}
