package com.manara.studyorganizer.data

import android.content.Context

data class UserProfile(
    val username: String = "طالب الأزهر",
    val isLoggedIn: Boolean = false,
    val section: Int = 1,
    val darkTheme: Boolean = false,
    val languageMode: String = "system" // "system" | "ar" | "en"
)

class LocalPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("study_organizer_prefs", Context.MODE_PRIVATE)

    fun loadProfile(): UserProfile {
        return UserProfile(
            username = prefs.getString("username", "طالب الأزهر") ?: "طالب الأزهر",
            isLoggedIn = prefs.getBoolean("is_logged_in", false),
            section = prefs.getInt("section", 1),
            darkTheme = prefs.getBoolean("dark_theme", false),
            languageMode = prefs.getString("language_mode", "system") ?: "system"
        )
    }

    fun saveProfile(profile: UserProfile) {
        prefs.edit()
            .putString("username", profile.username)
            .putBoolean("is_logged_in", profile.isLoggedIn)
            .putInt("section", profile.section)
            .putBoolean("dark_theme", profile.darkTheme)
            .putString("language_mode", profile.languageMode)
            .apply()
    }

    fun registerAccount(username: String, password: String): Boolean {
        if (username.isBlank() || password.isBlank()) return false
        prefs.edit().putString("pwd_${username.trim()}", password).apply()
        return true
    }

    fun verifyLogin(username: String, password: String): Boolean {
        val key = "pwd_${username.trim()}"
        if (!prefs.contains(key)) return username.isNotBlank() && password.isNotBlank()
        return prefs.getString(key, null) == password
    }
}
