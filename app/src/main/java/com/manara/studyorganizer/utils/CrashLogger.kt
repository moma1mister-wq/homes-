package com.manara.studyorganizer.utils

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CrashLogEntry(
    val timestampMs: Long,
    val formattedTime: String,
    val screen: String,
    val threadName: String,
    val message: String,
    val stackTrace: String
)

object CrashLogger {
    private const val FILE_NAME = "crash_logs.json"
    private const val MAX_ENTRIES = 30
    private val lock = Any()

    @Volatile
    var currentScreen: String = "HOME"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(lock) {
            if (installed) return
            val appCtx = context.applicationContext
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    saveCrashSync(
                        context = appCtx,
                        screen = currentScreen,
                        threadName = thread.name,
                        throwable = throwable
                    )
                } catch (_: Throwable) {
                }
                previous?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    fun recordCaught(context: Context, tag: String, throwable: Throwable, screen: String = currentScreen) {
        try {
            saveCrashSync(
                context = context.applicationContext,
                screen = "$screen [$tag]",
                threadName = Thread.currentThread().name,
                throwable = throwable
            )
        } catch (_: Throwable) {
        }
    }

    private fun saveCrashSync(
        context: Context,
        screen: String,
        threadName: String,
        throwable: Throwable
    ) {
        synchronized(lock) {
            val file = File(context.filesDir, FILE_NAME)
            val existing = readLogsLocked(file)
            val now = System.currentTimeMillis()
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(now))
            val trace = Log.getStackTraceString(throwable).ifBlank { throwable.toString() }
            val msg = "${throwable::class.java.simpleName}: ${throwable.message.orEmpty()}"
            val newEntry = CrashLogEntry(
                timestampMs = now,
                formattedTime = fmt,
                screen = screen,
                threadName = threadName,
                message = msg,
                stackTrace = trace
            )
            val updated = (listOf(newEntry) + existing).take(MAX_ENTRIES)
            val arr = JSONArray()
            updated.forEach { e ->
                arr.put(JSONObject().apply {
                    put("timestampMs", e.timestampMs)
                    put("formattedTime", e.formattedTime)
                    put("screen", e.screen)
                    put("threadName", e.threadName)
                    put("message", e.message)
                    put("stackTrace", e.stackTrace)
                })
            }
            file.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    fun getLogs(context: Context): List<CrashLogEntry> {
        synchronized(lock) {
            return readLogsLocked(File(context.applicationContext.filesDir, FILE_NAME))
        }
    }

    fun clearLogs(context: Context) {
        synchronized(lock) {
            try {
                File(context.applicationContext.filesDir, FILE_NAME).delete()
            } catch (_: Throwable) {
            }
        }
    }

    fun formatAllForCopy(context: Context): String {
        val logs = getLogs(context)
        if (logs.isEmpty()) return ""
        return logs.joinToString("\n\n==============================\n\n") { e ->
            "[${e.formattedTime}] Screen: ${e.screen} (Thread: ${e.threadName})\n${e.message}\n${e.stackTrace}"
        }
    }

    private fun readLogsLocked(file: File): List<CrashLogEntry> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val list = ArrayList<CrashLogEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    CrashLogEntry(
                        timestampMs = o.optLong("timestampMs", 0L),
                        formattedTime = o.optString("formattedTime", ""),
                        screen = o.optString("screen", "UNKNOWN"),
                        threadName = o.optString("threadName", ""),
                        message = o.optString("message", ""),
                        stackTrace = o.optString("stackTrace", "")
                    )
                )
            }
            list
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
