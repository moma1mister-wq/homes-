package com.manara.studyorganizer.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.manara.studyorganizer.utils.ArabicNormalizer
import org.json.JSONArray
import org.json.JSONObject

class StudyDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "study_organizer.db", null, 5) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        try {
            db.enableWriteAheadLogging()
        } catch (_: Exception) {
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE schedule_items (
                id TEXT PRIMARY KEY,
                day TEXT NOT NULL,
                title TEXT NOT NULL,
                start_hour INTEGER NOT NULL,
                start_minute INTEGER NOT NULL,
                end_hour INTEGER NOT NULL,
                end_minute INTEGER NOT NULL,
                location TEXT NOT NULL,
                type TEXT NOT NULL,
                section INTEGER,
                frequency TEXT NOT NULL,
                custom_sound TEXT,
                enabled INTEGER NOT NULL DEFAULT 1
            )
        """)

        db.execSQL("""
            CREATE TABLE evaluations (
                id TEXT PRIMARY KEY,
                type TEXT NOT NULL,
                title TEXT NOT NULL,
                rating INTEGER NOT NULL,
                note TEXT NOT NULL,
                completed INTEGER NOT NULL,
                timestamp_ms INTEGER NOT NULL,
                date_str TEXT NOT NULL
            )
        """)

        db.execSQL("""
            CREATE TABLE notification_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                event_key TEXT NOT NULL,
                title TEXT NOT NULL,
                target_tab TEXT NOT NULL,
                sound_path TEXT NOT NULL,
                status TEXT NOT NULL,
                reason TEXT NOT NULL,
                timestamp_ms INTEGER NOT NULL
            )
        """)

        db.execSQL("""
            CREATE TABLE triggered_events (
                event_key TEXT PRIMARY KEY,
                triggered_at INTEGER NOT NULL
            )
        """)

        db.execSQL("""
            CREATE TABLE section_settings (
                section_key TEXT NOT NULL,
                setting_key TEXT NOT NULL,
                setting_value TEXT NOT NULL,
                PRIMARY KEY (section_key, setting_key)
            )
        """)

        db.execSQL("""
            CREATE TABLE quran_bookmarks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                surah INTEGER NOT NULL,
                ayah INTEGER NOT NULL,
                page INTEGER NOT NULL,
                label TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
        """)

        db.execSQL("""
            CREATE TABLE book_state (
                book_id TEXT PRIMARY KEY,
                last_page INTEGER NOT NULL DEFAULT 0,
                bookmarks_json TEXT NOT NULL DEFAULT '[]'
            )
        """)

        db.execSQL("""
            CREATE TABLE athkar_counts (
                athkar_id TEXT NOT NULL,
                date_str TEXT NOT NULL,
                current_count INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY (athkar_id, date_str)
            )
        """)

        createReadingTables(db)
        createExerciseTables(db)
        createAthkarTables(db)
        createIndexes(db)
        seedInitialSchedule(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createReadingTables(db)
        }
        if (oldVersion < 3) {
            createExerciseTables(db)
        }
        if (oldVersion < 4) {
            createAthkarTables(db)
        }
        if (oldVersion < 5) {
            createIndexes(db)
        }
    }

    private fun createIndexes(db: SQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sec_settings ON section_settings(section_key, setting_key)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_triggered_key ON triggered_events(event_key)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_eval_ts ON evaluations(timestamp_ms)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notif_id ON notification_logs(id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_athkar_items_sec ON athkar_items(section_key, item_order)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_verified_pages_book ON verified_reading_pages(book_norm, page_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_reading_logs_plan ON reading_daily_logs(plan_id, date_str)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_schedule_day ON schedule_items(day, section)")
    }

    private fun createAthkarTables(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS athkar_sections (
                section_key TEXT PRIMARY KEY,
                title_ar TEXT NOT NULL,
                sort_order INTEGER NOT NULL
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS athkar_items (
                id TEXT PRIMARY KEY,
                section_key TEXT NOT NULL,
                section_title TEXT NOT NULL,
                section_order INTEGER NOT NULL,
                item_order INTEGER NOT NULL,
                title TEXT NOT NULL,
                text TEXT NOT NULL,
                count INTEGER NOT NULL,
                count_label TEXT NOT NULL,
                period TEXT NOT NULL DEFAULT 'both',
                explicit_count INTEGER NOT NULL DEFAULT 1
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS athkar_schedules (
                schedule_key TEXT PRIMARY KEY,
                section_key TEXT NOT NULL,
                label_ar TEXT NOT NULL,
                enabled INTEGER NOT NULL DEFAULT 0,
                time_mode TEXT NOT NULL DEFAULT 'fixed',
                hour24 INTEGER NOT NULL DEFAULT 8,
                minute INTEGER NOT NULL DEFAULT 0,
                offset_minutes INTEGER NOT NULL DEFAULT 0,
                sort_order INTEGER NOT NULL DEFAULT 0
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS athkar_session_state (
                session_key TEXT NOT NULL,
                date_str TEXT NOT NULL,
                title_ar TEXT NOT NULL,
                current_index INTEGER NOT NULL DEFAULT 0,
                current_count INTEGER NOT NULL DEFAULT 0,
                total_items INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL DEFAULT 'جارية',
                updated_at INTEGER NOT NULL,
                PRIMARY KEY (session_key, date_str)
            )
        """)
    }

    private fun createExerciseTables(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS exercise_program_progress (
                program_id TEXT NOT NULL,
                day_number INTEGER NOT NULL,
                completed_date TEXT NOT NULL,
                PRIMARY KEY (program_id, day_number)
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS exercise_workout_logs (
                id TEXT PRIMARY KEY,
                program_id TEXT NOT NULL,
                program_name TEXT NOT NULL,
                level TEXT NOT NULL,
                day_number INTEGER NOT NULL,
                exercises_count INTEGER NOT NULL,
                duration_sec INTEGER NOT NULL,
                calories INTEGER NOT NULL,
                date_str TEXT NOT NULL,
                timestamp_ms INTEGER NOT NULL
            )
        """)
    }

    private fun createReadingTables(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS reading_plans (
                id TEXT PRIMARY KEY,
                book_name TEXT NOT NULL,
                daily_pages INTEGER NOT NULL,
                hour24 INTEGER NOT NULL,
                minute INTEGER NOT NULL,
                recurrence_days TEXT NOT NULL,
                verify_delay_minutes INTEGER NOT NULL DEFAULT 60,
                auto_fail_minutes INTEGER NOT NULL DEFAULT 120,
                ringtone_path TEXT,
                enabled INTEGER NOT NULL DEFAULT 1
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS verified_reading_pages (
                book_norm TEXT NOT NULL,
                book_name TEXT NOT NULL,
                page_id TEXT NOT NULL,
                verified_date TEXT NOT NULL,
                PRIMARY KEY (book_norm, page_id)
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS reading_daily_logs (
                id TEXT PRIMARY KEY,
                plan_id TEXT NOT NULL,
                book_name TEXT NOT NULL,
                date_str TEXT NOT NULL,
                status TEXT NOT NULL,
                new_pages_count INTEGER NOT NULL,
                duplicate_count INTEGER NOT NULL,
                unreadable_count INTEGER NOT NULL,
                required_pages INTEGER NOT NULL,
                timestamp_ms INTEGER NOT NULL
            )
        """)
    }

    private fun seedInitialSchedule(db: SQLiteDatabase) {
        val initial = listOf(
            ScheduleItem("sch_sat_1", "السبت", "Algorithm Analysis", 8, 0, 10, 0, "مدرج 1", "محاضرة", null, "أسبوعي"),
            ScheduleItem("sch_sat_2", "السبت", "Computer Networks", 10, 0, 12, 0, "مدرج 1", "محاضرة", null, "أسبوعي"),
            ScheduleItem("sch_sat_3", "السبت", "English II", 12, 0, 14, 0, "مدرج 1", "محاضرة", null, "أسبوعي"),
            ScheduleItem("sch_sun_1", "الأحد", "Data Structures", 8, 0, 10, 0, "مدرج 1", "محاضرة", null, "أسبوعي"),
            ScheduleItem("sch_sun_2", "الأحد", "Algorithm Analysis", 10, 0, 12, 0, "معمل 1", "سكشن", 1, "أسبوعي"),
            ScheduleItem("sch_sun_3", "الأحد", "Computer Networks", 10, 0, 12, 0, "معمل 2", "سكشن", 2, "أسبوعي"),
            ScheduleItem("sch_sun_4", "الأحد", "Algorithm Analysis", 12, 0, 14, 0, "معمل 1", "سكشن", 2, "أسبوعي"),
            ScheduleItem("sch_sun_5", "الأحد", "Computer Networks", 12, 0, 14, 0, "معمل 2", "سكشن", 1, "أسبوعي"),
            ScheduleItem("sch_sun_6", "الأحد", "Data Structures", 14, 0, 16, 0, "معمل 1", "سكشن", 1, "أسبوعي"),
            ScheduleItem("sch_sun_7", "الأحد", "Data Structures", 14, 0, 16, 0, "معمل 2", "سكشن", 2, "أسبوعي"),
            ScheduleItem("sch_mon_1", "الاثنين", "Linear Algebra", 8, 0, 10, 0, "مدرج 1", "محاضرة", null, "أسبوعي"),
            ScheduleItem("sch_mon_2", "الاثنين", "Linear Algebra Tutorial", 10, 0, 12, 0, "مدرج 1", "محاضرة", null, "أسبوعي"),
            ScheduleItem("sch_wed_1", "الأربعاء", "Biography of Prophet and History of Caliphs", 10, 0, 12, 0, "أونلاين", "أونلاين", null, "أسبوعي"),
            ScheduleItem("sch_wed_2", "الأربعاء", "Human Right", 12, 0, 14, 0, "أونلاين", "أونلاين", null, "أسبوعي")
        )
        initial.forEach { db.insert("schedule_items", null, it.toContentValues()) }
    }

    private fun ScheduleItem.toContentValues(): ContentValues = ContentValues().apply {
        put("id", id); put("day", day); put("title", title)
        put("start_hour", startHour24); put("start_minute", startMinute)
        put("end_hour", endHour24); put("end_minute", endMinute)
        put("location", location); put("type", type)
        if (section == null) putNull("section") else put("section", section)
        put("frequency", frequency)
        if (customSound == null) putNull("custom_sound") else put("custom_sound", customSound)
        put("enabled", if (enabled) 1 else 0)
    }

    fun getAllScheduleItems(): List<ScheduleItem> {
        val list = mutableListOf<ScheduleItem>()
        readableDatabase.rawQuery(
            "SELECT id, day, title, start_hour, start_minute, end_hour, end_minute, location, type, section, frequency, custom_sound, enabled FROM schedule_items ORDER BY start_hour ASC, start_minute ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    ScheduleItem(
                        c.getString(0), c.getString(1), c.getString(2),
                        c.getInt(3), c.getInt(4), c.getInt(5), c.getInt(6),
                        c.getString(7), c.getString(8),
                        if (c.isNull(9)) null else c.getInt(9),
                        c.getString(10),
                        if (c.isNull(11)) null else c.getString(11),
                        c.getInt(12) == 1
                    )
                )
            }
        }
        return list
    }

    fun upsertScheduleItem(item: ScheduleItem) {
        writableDatabase.insertWithOnConflict("schedule_items", null, item.toContentValues(), SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteScheduleItem(id: String) {
        writableDatabase.delete("schedule_items", "id = ?", arrayOf(id))
    }

    // Evaluations
    fun insertEvaluation(record: EvaluationRecord) {
        val cv = ContentValues().apply {
            put("id", record.id); put("type", record.type); put("title", record.title)
            put("rating", record.rating); put("note", record.note)
            put("completed", if (record.completed) 1 else 0)
            put("timestamp_ms", record.timestampMs); put("date_str", record.dateStr)
        }
        writableDatabase.insertWithOnConflict("evaluations", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getEvaluations(): List<EvaluationRecord> {
        val list = mutableListOf<EvaluationRecord>()
        readableDatabase.rawQuery(
            "SELECT id, type, title, rating, note, completed, timestamp_ms, date_str FROM evaluations ORDER BY timestamp_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(EvaluationRecord(c.getString(0), c.getString(1), c.getString(2), c.getInt(3), c.getString(4), c.getInt(5) == 1, c.getLong(6), c.getString(7)))
            }
        }
        return list
    }

    // Strict Anti-Duplication Key Check
    fun markTriggeredIfNew(eventKey: String): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val cursor = db.rawQuery("SELECT 1 FROM triggered_events WHERE event_key = ?", arrayOf(eventKey))
            val exists = cursor.moveToFirst()
            cursor.close()
            if (exists) false else {
                db.insert("triggered_events", null, ContentValues().apply {
                    put("event_key", eventKey)
                    put("triggered_at", System.currentTimeMillis())
                })
                db.setTransactionSuccessful()
                true
            }
        } finally {
            db.endTransaction()
        }
    }

    fun logNotification(entry: NotificationLogEntry) {
        writableDatabase.insert("notification_logs", null, ContentValues().apply {
            put("event_key", entry.eventKey); put("title", entry.title)
            put("target_tab", entry.targetTab); put("sound_path", entry.soundPath)
            put("status", entry.status); put("reason", entry.reason)
            put("timestamp_ms", entry.timestampMs)
        })
    }

    fun getNotificationLogs(limit: Int = 60): List<NotificationLogEntry> {
        val list = mutableListOf<NotificationLogEntry>()
        readableDatabase.rawQuery(
            "SELECT id, event_key, title, target_tab, sound_path, status, reason, timestamp_ms FROM notification_logs ORDER BY id DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list.add(NotificationLogEntry(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getString(6), c.getLong(7)))
            }
        }
        return list
    }

    // Isolated Section Settings
    fun getSectionSetting(sectionKey: String, settingKey: String, defaultVal: String): String {
        readableDatabase.rawQuery(
            "SELECT setting_value FROM section_settings WHERE section_key = ? AND setting_key = ?",
            arrayOf(sectionKey, settingKey)
        ).use { c -> if (c.moveToFirst()) return c.getString(0) }
        return defaultVal
    }

    fun setSectionSetting(sectionKey: String, settingKey: String, value: String) {
        writableDatabase.insertWithOnConflict("section_settings", null, ContentValues().apply {
            put("section_key", sectionKey); put("setting_key", settingKey); put("setting_value", value)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // Quran Bookmarks
    fun addQuranBookmark(surah: Int, ayah: Int, page: Int, label: String) {
        writableDatabase.insert("quran_bookmarks", null, ContentValues().apply {
            put("surah", surah); put("ayah", ayah); put("page", page); put("label", label); put("created_at", System.currentTimeMillis())
        })
    }

    fun getQuranBookmarks(): List<Map<String, Any>> {
        val res = mutableListOf<Map<String, Any>>()
        readableDatabase.rawQuery("SELECT id, surah, ayah, page, label FROM quran_bookmarks ORDER BY created_at DESC", null).use { c ->
            while (c.moveToNext()) {
                res.add(mapOf("id" to c.getLong(0), "surah" to c.getInt(1), "ayah" to c.getInt(2), "page" to c.getInt(3), "label" to c.getString(4)))
            }
        }
        return res
    }

    fun deleteQuranBookmark(id: Long) {
        writableDatabase.delete("quran_bookmarks", "id = ?", arrayOf(id.toString()))
    }

    // Book Last Page & Bookmarks
    fun getBookLastPage(bookId: String): Int {
        readableDatabase.rawQuery("SELECT last_page FROM book_state WHERE book_id = ?", arrayOf(bookId)).use { c ->
            if (c.moveToFirst()) return c.getInt(0)
        }
        return 0
    }

    fun saveBookLastPage(bookId: String, page: Int) {
        val existing = getBookBookmarks(bookId)
        writableDatabase.insertWithOnConflict("book_state", null, ContentValues().apply {
            put("book_id", bookId); put("last_page", page); put("bookmarks_json", JSONArray(existing).toString())
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getBookBookmarks(bookId: String): List<Int> {
        readableDatabase.rawQuery("SELECT bookmarks_json FROM book_state WHERE book_id = ?", arrayOf(bookId)).use { c ->
            if (c.moveToFirst()) {
                val arr = JSONArray(c.getString(0))
                return (0 until arr.length()).map { arr.getInt(it) }
            }
        }
        return emptyList()
    }

    fun toggleBookBookmark(bookId: String, page: Int): List<Int> {
        val current = getBookBookmarks(bookId).toMutableList()
        if (current.contains(page)) current.remove(page) else current.add(page)
        current.sort()
        writableDatabase.insertWithOnConflict("book_state", null, ContentValues().apply {
            put("book_id", bookId); put("last_page", getBookLastPage(bookId)); put("bookmarks_json", JSONArray(current).toString())
        }, SQLiteDatabase.CONFLICT_REPLACE)
        return current
    }

    // Athkar Count & Full Local Storage
    fun hasAthkarSeeded(): Boolean {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM athkar_items", null).use { c ->
            return c.moveToFirst() && c.getInt(0) > 0
        }
    }

    fun replaceAllAthkarFromSeed(entries: List<AthkarEntry>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("athkar_items", null, null)
            db.delete("athkar_sections", null, null)
            db.delete("athkar_counts", null, null)
            db.delete("athkar_session_state", null, null)

            val seenSections = linkedMapOf<String, Pair<String, Int>>()
            entries.forEach { e ->
                seenSections.putIfAbsent(e.category, e.categoryAr to e.sectionOrder)
                db.insertWithOnConflict("athkar_items", null, ContentValues().apply {
                    put("id", e.id)
                    put("section_key", e.category)
                    put("section_title", e.categoryAr)
                    put("section_order", e.sectionOrder)
                    put("item_order", e.itemOrder)
                    put("title", e.title)
                    put("text", e.text)
                    put("count", e.count)
                    put("count_label", e.countLabel)
                    put("period", e.period)
                    put("explicit_count", if (e.explicitCount) 1 else 0)
                }, SQLiteDatabase.CONFLICT_REPLACE)
            }

            seenSections.forEach { (secKey, meta) ->
                db.insertWithOnConflict("athkar_sections", null, ContentValues().apply {
                    put("section_key", secKey)
                    put("title_ar", meta.first)
                    put("sort_order", meta.second)
                }, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAthkarSections(): List<AthkarSectionInfo> {
        val list = mutableListOf<AthkarSectionInfo>()
        readableDatabase.rawQuery(
            """
            SELECT s.section_key, s.title_ar, s.sort_order,
                   (SELECT COUNT(*) FROM athkar_items i WHERE i.section_key = s.section_key)
            FROM athkar_sections s
            ORDER BY s.sort_order ASC
            """.trimIndent(),
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(AthkarSectionInfo(c.getString(0), c.getString(1), c.getInt(2), c.getInt(3)))
            }
        }
        return list
    }

    fun getAllAthkarItems(): List<AthkarEntry> {
        val list = mutableListOf<AthkarEntry>()
        readableDatabase.rawQuery(
            "SELECT id, section_key, section_title, section_order, item_order, title, text, count, count_label, period, explicit_count FROM athkar_items ORDER BY section_order ASC, item_order ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(readAthkarCursor(c))
            }
        }
        return list
    }

    fun getAthkarItemsBySection(sectionKey: String): List<AthkarEntry> {
        val list = mutableListOf<AthkarEntry>()
        readableDatabase.rawQuery(
            "SELECT id, section_key, section_title, section_order, item_order, title, text, count, count_label, period, explicit_count FROM athkar_items WHERE section_key = ? ORDER BY item_order ASC",
            arrayOf(sectionKey)
        ).use { c ->
            while (c.moveToNext()) {
                list.add(readAthkarCursor(c))
            }
        }
        return list
    }

    private fun readAthkarCursor(c: android.database.Cursor): AthkarEntry {
        return AthkarEntry(
            id = c.getString(0),
            category = c.getString(1),
            categoryAr = c.getString(2),
            sectionOrder = c.getInt(3),
            itemOrder = c.getInt(4),
            title = c.getString(5),
            text = c.getString(6),
            count = c.getInt(7),
            countLabel = c.getString(8),
            period = c.getString(9),
            explicitCount = c.getInt(10) == 1
        )
    }

    fun ensureDefaultAthkarSchedules() {
        val existing = getAthkarSchedules().associateBy { it.scheduleKey }
        val morningEn = if (existing["morning"] != null) existing["morning"]!!.enabled else (getSectionSetting("athkar", "notify_morning", "1") == "1")
        val eveningEn = if (existing["evening"] != null) existing["evening"]!!.enabled else (getSectionSetting("athkar", "notify_evening", "1") == "1")
        val sleepEn = if (existing["sleep"] != null) existing["sleep"]!!.enabled else (getSectionSetting("athkar", "notify_sleep", "1") == "1")
        val sleepH = existing["sleep"]?.hour24 ?: (getSectionSetting("athkar", "sleep_hour", "22").toIntOrNull() ?: 22)
        val sleepM = existing["sleep"]?.minute ?: (getSectionSetting("athkar", "sleep_min", "30").toIntOrNull() ?: 30)

        val defaults = mutableListOf(
            AthkarScheduleConfig("morning", "morning_evening", "أذكار الصباح", morningEn, "prayer", 5, 30, 0),
            AthkarScheduleConfig("evening", "morning_evening", "أذكار المساء", eveningEn, "prayer", 15, 30, 0),
            AthkarScheduleConfig("sleep", "sleep", "أذكار النوم", sleepEn, "fixed", sleepH, sleepM, 0)
        )
        getAthkarSections().filter { it.sectionKey != "morning_evening" && it.sectionKey != "sleep" }.forEach { sec ->
            val prev = existing[sec.sectionKey]
            val defHour = when (sec.sectionKey) {
                "wakeup" -> 6
                "wudu_prayer" -> 12
                "food" -> 14
                else -> 10
            }
            defaults.add(
                prev ?: AthkarScheduleConfig(
                    scheduleKey = sec.sectionKey,
                    sectionKey = sec.sectionKey,
                    labelAr = sec.titleAr,
                    enabled = false,
                    timeMode = "fixed",
                    hour24 = defHour,
                    minute = 0,
                    offsetMinutes = 0
                )
            )
        }

        val db = writableDatabase
        defaults.forEachIndexed { idx, cfg ->
            if (!existing.containsKey(cfg.scheduleKey)) {
                db.insertWithOnConflict("athkar_schedules", null, ContentValues().apply {
                    put("schedule_key", cfg.scheduleKey)
                    put("section_key", cfg.sectionKey)
                    put("label_ar", cfg.labelAr)
                    put("enabled", if (cfg.enabled) 1 else 0)
                    put("time_mode", cfg.timeMode)
                    put("hour24", cfg.hour24)
                    put("minute", cfg.minute)
                    put("offset_minutes", cfg.offsetMinutes)
                    put("sort_order", idx)
                }, SQLiteDatabase.CONFLICT_REPLACE)
            }
        }
    }

    fun getAthkarSchedules(): List<AthkarScheduleConfig> {
        val list = mutableListOf<AthkarScheduleConfig>()
        readableDatabase.rawQuery(
            "SELECT schedule_key, section_key, label_ar, enabled, time_mode, hour24, minute, offset_minutes FROM athkar_schedules ORDER BY sort_order ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    AthkarScheduleConfig(
                        scheduleKey = c.getString(0),
                        sectionKey = c.getString(1),
                        labelAr = c.getString(2),
                        enabled = c.getInt(3) == 1,
                        timeMode = c.getString(4),
                        hour24 = c.getInt(5),
                        minute = c.getInt(6),
                        offsetMinutes = c.getInt(7)
                    )
                )
            }
        }
        return list
    }

    fun upsertAthkarSchedule(cfg: AthkarScheduleConfig, sortOrder: Int? = null) {
        val existingOrder = readableDatabase.rawQuery(
            "SELECT sort_order FROM athkar_schedules WHERE schedule_key = ?",
            arrayOf(cfg.scheduleKey)
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 99 }
        writableDatabase.insertWithOnConflict("athkar_schedules", null, ContentValues().apply {
            put("schedule_key", cfg.scheduleKey)
            put("section_key", cfg.sectionKey)
            put("label_ar", cfg.labelAr)
            put("enabled", if (cfg.enabled) 1 else 0)
            put("time_mode", cfg.timeMode)
            put("hour24", cfg.hour24)
            put("minute", cfg.minute)
            put("offset_minutes", cfg.offsetMinutes)
            put("sort_order", sortOrder ?: existingOrder)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAthkarSessionState(sessionKey: String, dateStr: String): AthkarSessionState? {
        readableDatabase.rawQuery(
            "SELECT session_key, date_str, title_ar, current_index, current_count, total_items, status, updated_at FROM athkar_session_state WHERE session_key = ? AND date_str = ?",
            arrayOf(sessionKey, dateStr)
        ).use { c ->
            if (c.moveToFirst()) {
                return AthkarSessionState(
                    sessionKey = c.getString(0),
                    dateStr = c.getString(1),
                    titleAr = c.getString(2),
                    currentIndex = c.getInt(3),
                    currentCount = c.getInt(4),
                    totalItems = c.getInt(5),
                    status = c.getString(6),
                    updatedAt = c.getLong(7)
                )
            }
        }
        return null
    }

    fun upsertAthkarSessionState(state: AthkarSessionState) {
        writableDatabase.insertWithOnConflict("athkar_session_state", null, ContentValues().apply {
            put("session_key", state.sessionKey)
            put("date_str", state.dateStr)
            put("title_ar", state.titleAr)
            put("current_index", state.currentIndex)
            put("current_count", state.currentCount)
            put("total_items", state.totalItems)
            put("status", state.status)
            put("updated_at", state.updatedAt)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun markAthkarMissedIfIncomplete(sessionKey: String, dateStr: String, titleAr: String, totalItems: Int): Boolean {
        val current = getAthkarSessionState(sessionKey, dateStr)
        if (current != null && current.status == "منجز") return false
        upsertAthkarSessionState(
            AthkarSessionState(
                sessionKey = sessionKey,
                dateStr = dateStr,
                titleAr = titleAr,
                currentIndex = current?.currentIndex ?: 0,
                currentCount = current?.currentCount ?: 0,
                totalItems = current?.totalItems ?: totalItems,
                status = "غير منجز",
                updatedAt = System.currentTimeMillis()
            )
        )
        return true
    }

    fun resetAthkarSessionProgress(dateStr: String, sessionKey: String? = null) {
        if (sessionKey != null) {
            writableDatabase.delete("athkar_session_state", "session_key = ? AND date_str = ?", arrayOf(sessionKey, dateStr))
        } else {
            writableDatabase.delete("athkar_session_state", "date_str = ?", arrayOf(dateStr))
            writableDatabase.delete("athkar_counts", "date_str = ?", arrayOf(dateStr))
        }
    }

    fun getAthkarCount(athkarId: String, dateStr: String): Int {
        readableDatabase.rawQuery("SELECT current_count FROM athkar_counts WHERE athkar_id = ? AND date_str = ?", arrayOf(athkarId, dateStr)).use { c ->
            if (c.moveToFirst()) return c.getInt(0)
        }
        return 0
    }

    fun setAthkarCount(athkarId: String, dateStr: String, count: Int) {
        writableDatabase.insertWithOnConflict("athkar_counts", null, ContentValues().apply {
            put("athkar_id", athkarId); put("date_str", dateStr); put("current_count", count)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // ================= READING PLAN & VERIFICATION =================
    fun getReadingPlans(): List<ReadingPlan> {
        val list = mutableListOf<ReadingPlan>()
        readableDatabase.rawQuery(
            "SELECT id, book_name, daily_pages, hour24, minute, recurrence_days, verify_delay_minutes, auto_fail_minutes, ringtone_path, enabled FROM reading_plans ORDER BY rowid DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    ReadingPlan(
                        id = c.getString(0),
                        bookName = c.getString(1),
                        dailyPages = c.getInt(2),
                        hour24 = c.getInt(3),
                        minute = c.getInt(4),
                        recurrenceDays = c.getString(5),
                        verifyDelayMinutes = c.getInt(6),
                        autoFailMinutes = c.getInt(7),
                        ringtonePath = if (c.isNull(8)) null else c.getString(8),
                        enabled = c.getInt(9) == 1
                    )
                )
            }
        }
        return list
    }

    fun upsertReadingPlan(plan: ReadingPlan) {
        writableDatabase.insertWithOnConflict("reading_plans", null, ContentValues().apply {
            put("id", plan.id)
            put("book_name", plan.bookName)
            put("daily_pages", plan.dailyPages.coerceIn(1, 20))
            put("hour24", plan.hour24)
            put("minute", plan.minute)
            put("recurrence_days", plan.recurrenceDays)
            put("verify_delay_minutes", plan.verifyDelayMinutes)
            put("auto_fail_minutes", plan.autoFailMinutes)
            if (plan.ringtonePath == null) putNull("ringtone_path") else put("ringtone_path", plan.ringtonePath)
            put("enabled", if (plan.enabled) 1 else 0)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteReadingPlan(planId: String) {
        writableDatabase.delete("reading_plans", "id = ?", arrayOf(planId))
    }

    fun isPageVerifiedForBook(bookName: String, pageId: String): Boolean {
        val bNorm = ArabicNormalizer.normalize(bookName)
        val pNorm = ArabicNormalizer.normalize(pageId)
        readableDatabase.rawQuery(
            "SELECT 1 FROM verified_reading_pages WHERE book_norm = ? AND page_id = ?",
            arrayOf(bNorm, pNorm)
        ).use { return it.moveToFirst() }
    }

    fun saveVerifiedPagesForBook(bookName: String, pageIds: List<String>, dateStr: String) {
        val bNorm = ArabicNormalizer.normalize(bookName)
        val db = writableDatabase
        db.beginTransaction()
        try {
            pageIds.forEach { rawId ->
                val pNorm = ArabicNormalizer.normalize(rawId)
                if (pNorm.isNotBlank()) {
                    db.insertWithOnConflict("verified_reading_pages", null, ContentValues().apply {
                        put("book_norm", bNorm)
                        put("book_name", bookName)
                        put("page_id", pNorm)
                        put("verified_date", dateStr)
                    }, SQLiteDatabase.CONFLICT_IGNORE)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getVerifiedPagesForBook(bookName: String): List<String> {
        val bNorm = ArabicNormalizer.normalize(bookName)
        val res = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT page_id FROM verified_reading_pages WHERE book_norm = ? ORDER BY rowid ASC",
            arrayOf(bNorm)
        ).use { c ->
            while (c.moveToNext()) res.add(c.getString(0))
        }
        return res
    }

    fun getBooksWithSavedVerifiedPages(): List<String> {
        val res = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT DISTINCT book_name FROM verified_reading_pages ORDER BY book_name ASC",
            null
        ).use { c ->
            while (c.moveToNext()) res.add(c.getString(0))
        }
        return res
    }

    fun clearVerifiedPagesForBook(bookName: String) {
        val bNorm = ArabicNormalizer.normalize(bookName)
        writableDatabase.delete("verified_reading_pages", "book_norm = ?", arrayOf(bNorm))
    }

    fun upsertReadingDailyLog(log: ReadingDailyLog) {
        writableDatabase.insertWithOnConflict("reading_daily_logs", null, ContentValues().apply {
            put("id", log.id)
            put("plan_id", log.planId)
            put("book_name", log.bookName)
            put("date_str", log.dateStr)
            put("status", log.status)
            put("new_pages_count", log.newPagesCount)
            put("duplicate_count", log.duplicateCount)
            put("unreadable_count", log.unreadableCount)
            put("required_pages", log.requiredPages)
            put("timestamp_ms", log.timestampMs)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun hasReadingLogForDate(planId: String, dateStr: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM reading_daily_logs WHERE plan_id = ? AND date_str = ?",
            arrayOf(planId, dateStr)
        ).use { return it.moveToFirst() }
    }

    fun getReadingDailyLogs(): List<ReadingDailyLog> {
        val list = mutableListOf<ReadingDailyLog>()
        readableDatabase.rawQuery(
            "SELECT id, plan_id, book_name, date_str, status, new_pages_count, duplicate_count, unreadable_count, required_pages, timestamp_ms FROM reading_daily_logs ORDER BY timestamp_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    ReadingDailyLog(
                        c.getString(0), c.getString(1), c.getString(2), c.getString(3),
                        c.getString(4), c.getInt(5), c.getInt(6), c.getInt(7),
                        c.getInt(8), c.getLong(9)
                    )
                )
            }
        }
        return list
    }

    fun getReadingStats(): ReadingStats {
        val logs = getReadingDailyLogs()
        val total = logs.size
        val done = logs.count { it.status == "منجز" }
        val pct = if (total == 0) 0 else (done * 100 / total)

        var streak = 0
        for (l in logs) {
            if (l.status == "منجز") streak++ else break
        }

        val mostRead = logs
            .groupBy { it.bookName }
            .maxByOrNull { (_, list) -> list.sumOf { it.newPagesCount } }
            ?.key ?: "-"

        return ReadingStats(
            streakDays = streak,
            achievementRatePercent = pct,
            mostReadBook = mostRead,
            totalDays = total,
            completedDays = done
        )
    }

    // ================= EXERCISE PROGRAMS & PROGRESS =================
    fun markProgramDayCompleted(programId: String, dayNumber: Int, dateStr: String) {
        writableDatabase.insertWithOnConflict("exercise_program_progress", null, ContentValues().apply {
            put("program_id", programId)
            put("day_number", dayNumber)
            put("completed_date", dateStr)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getCompletedDaysForProgram(programId: String): Set<Int> {
        val set = mutableSetOf<Int>()
        readableDatabase.rawQuery(
            "SELECT day_number FROM exercise_program_progress WHERE program_id = ?",
            arrayOf(programId)
        ).use { c ->
            while (c.moveToNext()) set.add(c.getInt(0))
        }
        return set
    }

    fun resetProgramProgress(programId: String) {
        writableDatabase.delete("exercise_program_progress", "program_id = ?", arrayOf(programId))
    }

    fun insertExerciseWorkoutLog(log: ExerciseWorkoutLog) {
        writableDatabase.insertWithOnConflict("exercise_workout_logs", null, ContentValues().apply {
            put("id", log.id)
            put("program_id", log.programId)
            put("program_name", log.programName)
            put("level", log.level)
            put("day_number", log.dayNumber)
            put("exercises_count", log.exercisesCount)
            put("duration_sec", log.durationSec)
            put("calories", log.calories)
            put("date_str", log.dateStr)
            put("timestamp_ms", log.timestampMs)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun hasExerciseWorkoutToday(dateStr: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM exercise_workout_logs WHERE date_str = ?",
            arrayOf(dateStr)
        ).use { return it.moveToFirst() }
    }

    fun getExerciseStats(): ExerciseOverallStats {
        val logs = mutableListOf<ExerciseWorkoutLog>()
        readableDatabase.rawQuery(
            "SELECT id, program_id, program_name, level, day_number, exercises_count, duration_sec, calories, date_str, timestamp_ms FROM exercise_workout_logs ORDER BY timestamp_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                logs.add(
                    ExerciseWorkoutLog(
                        c.getString(0), c.getString(1), c.getString(2), c.getString(3),
                        c.getInt(4), c.getInt(5), c.getInt(6), c.getInt(7),
                        c.getString(8), c.getLong(9)
                    )
                )
            }
        }
        val dates = logs.map { it.dateStr }.toSet()
        // Consecutive days count from distinct sorted descending dates
        val sortedDates = dates.sortedDescending()
        val streak = sortedDates.size.coerceAtMost(logs.size)
        return ExerciseOverallStats(
            streakDays = streak,
            totalWorkouts = logs.size,
            totalExercisesDone = logs.sumOf { it.exercisesCount },
            totalMinutes = logs.sumOf { it.durationSec } / 60,
            totalCalories = logs.sumOf { it.calories },
            completedDates = dates
        )
    }

    // Backup & Restore JSON
    fun exportBackupJson(): String {
        val root = JSONObject()
        val schArr = JSONArray()
        getAllScheduleItems().forEach { s ->
            schArr.put(JSONObject().apply {
                put("id", s.id); put("day", s.day); put("title", s.title)
                put("startHour24", s.startHour24); put("startMinute", s.startMinute)
                put("endHour24", s.endHour24); put("endMinute", s.endMinute)
                put("location", s.location); put("type", s.type)
                put("section", s.section ?: JSONObject.NULL)
                put("frequency", s.frequency)
                put("customSound", s.customSound ?: JSONObject.NULL)
                put("enabled", s.enabled)
            })
        }
        root.put("schedule", schArr)

        val evalArr = JSONArray()
        getEvaluations().forEach { e ->
            evalArr.put(JSONObject().apply {
                put("id", e.id); put("type", e.type); put("title", e.title)
                put("rating", e.rating); put("note", e.note)
                put("completed", e.completed); put("timestampMs", e.timestampMs); put("dateStr", e.dateStr)
            })
        }
        root.put("evaluations", evalArr)

        val setArr = JSONArray()
        readableDatabase.rawQuery("SELECT section_key, setting_key, setting_value FROM section_settings", null).use { c ->
            while (c.moveToNext()) {
                setArr.put(JSONObject().apply {
                    put("sectionKey", c.getString(0)); put("settingKey", c.getString(1)); put("settingValue", c.getString(2))
                })
            }
        }
        root.put("sectionSettings", setArr)
        return root.toString(2)
    }

    fun importBackupJson(jsonStr: String) {
        val root = JSONObject(jsonStr)
        if (root.has("schedule")) {
            val arr = root.getJSONArray("schedule")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                upsertScheduleItem(
                    ScheduleItem(
                        o.getString("id"), o.getString("day"), o.getString("title"),
                        o.getInt("startHour24"), o.getInt("startMinute"),
                        o.getInt("endHour24"), o.getInt("endMinute"),
                        o.getString("location"), o.getString("type"),
                        if (o.isNull("section")) null else o.getInt("section"),
                        o.getString("frequency"),
                        if (o.isNull("customSound")) null else o.getString("customSound"),
                        o.optBoolean("enabled", true)
                    )
                )
            }
        }
        if (root.has("evaluations")) {
            val arr = root.getJSONArray("evaluations")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                insertEvaluation(
                    EvaluationRecord(
                        o.getString("id"), o.getString("type"), o.getString("title"),
                        o.getInt("rating"), o.getString("note"), o.getBoolean("completed"),
                        o.getLong("timestampMs"), o.getString("dateStr")
                    )
                )
            }
        }
        if (root.has("sectionSettings")) {
            val arr = root.getJSONArray("sectionSettings")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                setSectionSetting(o.getString("sectionKey"), o.getString("settingKey"), o.getString("settingValue"))
            }
        }
    }
}
