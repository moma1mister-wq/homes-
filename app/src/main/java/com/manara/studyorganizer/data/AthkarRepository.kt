package com.manara.studyorganizer.data

import android.content.Context
import org.json.JSONArray

data class AthkarEntry(
    val id: String,
    val category: String,
    val categoryAr: String,
    val title: String,
    val text: String,
    val count: Int,
    val virtue: String = ""
)

object AthkarRepository {
    private var cached: List<AthkarEntry>? = null

    fun loadAll(context: Context): List<AthkarEntry> {
        cached?.let { return it }
        val jsonText = context.assets.open("data/athkar.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(jsonText)
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            AthkarEntry(
                id = o.getString("id"),
                category = o.getString("category"),
                categoryAr = o.getString("categoryAr"),
                title = o.getString("title"),
                text = o.getString("text"),
                count = o.getInt("count"),
                virtue = o.optString("virtue", "")
            )
        }
        cached = list
        return list
    }
}
