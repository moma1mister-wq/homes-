package com.manara.studyorganizer.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.ui.graphics.vector.ImageVector
import com.manara.studyorganizer.R

enum class NavTab(
    val route: String,
    @StringRes val titleRes: Int,
    val icon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home),
    SCHEDULE("schedule", R.string.nav_schedule, Icons.Rounded.CalendarMonth),
    QURAN("quran", R.string.nav_quran, Icons.Rounded.AutoStories),
    BOOKS("books", R.string.nav_books, Icons.Rounded.MenuBook),
    EXERCISES("exercises", R.string.nav_exercises, Icons.Rounded.FitnessCenter),
    ATHKAR("athkar", R.string.nav_athkar, Icons.Rounded.Spa),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings)
}
