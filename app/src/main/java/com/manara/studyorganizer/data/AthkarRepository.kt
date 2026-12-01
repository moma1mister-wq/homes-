package com.manara.studyorganizer.data

import android.content.Context
import org.json.JSONArray

data class AthkarEntry(
    val id: String,
    val category: String,
    val categoryAr: String,
    val sectionOrder: Int = 0,
    val itemOrder: Int = 0,
    val title: String,
    val text: String,
    val count: Int,
    val countLabel: String = "",
    val period: String = "both",
    val explicitCount: Boolean = true,
    val virtue: String = ""
)

object AthkarRepository {
    private const val SEED_VERSION = "pdf_v1"

    fun ensureSeeded(context: Context, db: StudyDatabaseHelper) {
        val currentVersion = db.getSectionSetting("athkar", "seed_version", "")
        if (currentVersion == SEED_VERSION && db.hasAthkarSeeded()) {
            return
        }
        val entries = loadFromAssets(context)
        db.replaceAllAthkarFromSeed(entries)
        db.ensureDefaultAthkarSchedules()
        db.setSectionSetting("athkar", "seed_version", SEED_VERSION)
    }

    fun getSections(context: Context, db: StudyDatabaseHelper): List<AthkarSectionInfo> {
        ensureSeeded(context, db)
        return db.getAthkarSections()
    }

    fun loadAll(context: Context): List<AthkarEntry> {
        val db = StudyDatabaseHelper(context.applicationContext)
        ensureSeeded(context, db)
        return db.getAllAthkarItems()
    }

    fun getAll(context: Context, db: StudyDatabaseHelper): List<AthkarEntry> {
        ensureSeeded(context, db)
        return db.getAllAthkarItems()
    }

    fun getItemsForSection(context: Context, db: StudyDatabaseHelper, sectionKey: String): List<AthkarEntry> {
        ensureSeeded(context, db)
        return db.getAthkarItemsBySection(sectionKey)
    }

    fun getItemsForSession(context: Context, db: StudyDatabaseHelper, sessionKey: String): List<AthkarEntry> {
        ensureSeeded(context, db)
        return when (sessionKey) {
            "morning" -> db.getAthkarItemsBySection("morning_evening").filter { it.period != "evening" }
            "evening" -> db.getAthkarItemsBySection("morning_evening").filter { it.period != "morning" }
            else -> db.getAthkarItemsBySection(sessionKey)
        }
    }

    fun getSessionTitle(context: Context, db: StudyDatabaseHelper, sessionKey: String): String {
        ensureSeeded(context, db)
        return when (sessionKey) {
            "morning" -> "أذكار الصباح"
            "evening" -> "أذكار المساء"
            else -> db.getAthkarSections().firstOrNull { it.sectionKey == sessionKey }?.titleAr ?: "الأذكار"
        }
    }

    private fun loadFromAssets(context: Context): List<AthkarEntry> {
        val jsonText = context.assets.open("data/athkar.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(jsonText)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val cnt = o.optInt("count", 1).coerceAtLeast(1)
            AthkarEntry(
                id = o.getString("id"),
                category = o.getString("category"),
                categoryAr = o.getString("categoryAr"),
                sectionOrder = o.optInt("sectionOrder", 0),
                itemOrder = o.optInt("itemOrder", i),
                title = o.getString("title"),
                text = o.getString("text"),
                count = cnt,
                countLabel = o.optString("countLabel", if (cnt == 1) "مرة واحدة" else "$cnt مرات"),
                period = o.optString("period", "both"),
                explicitCount = o.optBoolean("explicitCount", true)
            )
        }
    }
}
