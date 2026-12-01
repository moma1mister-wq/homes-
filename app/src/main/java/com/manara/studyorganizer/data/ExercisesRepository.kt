package com.manara.studyorganizer.data

import android.content.Context
import org.json.JSONArray

data class ExerciseEntry(
    val id: String,
    val name: String,
    val bodyPart: String,
    val target: String,
    val muscleGroup: String,
    val equipment: String,
    val imageAsset: String,
    val gifAsset: String,
    val steps: List<String>,
    val pose3d: String = "SQUAT",
    val use3d: Boolean = true,
    val isTimed: Boolean = false
)

data class ProgramExerciseSlot(
    val exerciseId: String,
    val reps: Int,
    val durationSec: Int,
    val restSec: Int
)

data class ProgramDay(
    val day: Int,
    val isRest: Boolean,
    val restSeconds: Int,
    val items: List<ProgramExerciseSlot>
)

data class ExerciseProgram(
    val id: String,
    val level: String,
    val name: String,
    val totalDays: Int,
    val days: List<ProgramDay>
)

object ExercisesRepository {
    private var cachedExercises: List<ExerciseEntry>? = null
    private var cachedPrograms: List<ExerciseProgram>? = null

    fun loadAll(context: Context): List<ExerciseEntry> {
        cachedExercises?.let { return it }
        val jsonText = context.assets.open("data/exercises_manara.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(jsonText)
        val list = ArrayList<ExerciseEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val stepsArr = o.optJSONArray("steps")
                ?: o.optJSONObject("steps")?.let { it.optJSONArray("en") ?: it.optJSONArray("ar") }
            val steps = if (stepsArr != null) {
                (0 until stepsArr.length()).map { stepsArr.getString(it) }
            } else emptyList()
            list.add(
                ExerciseEntry(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    bodyPart = o.optString("bodyPart", ""),
                    target = o.optString("target", ""),
                    muscleGroup = o.optString("muscleGroup", ""),
                    equipment = o.optString("equipment", ""),
                    imageAsset = o.optString("image", ""),
                    gifAsset = o.optString("gif", ""),
                    steps = steps,
                    pose3d = o.optString("pose3d", "SQUAT"),
                    use3d = o.optBoolean("use3d", true),
                    isTimed = o.optBoolean("isTimed", false)
                )
            )
        }
        cachedExercises = list
        return list
    }

    fun loadPrograms(context: Context): List<ExerciseProgram> {
        cachedPrograms?.let { return it }
        val jsonText = context.assets.open("data/exercise_programs.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(jsonText)
        val list = ArrayList<ExerciseProgram>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val daysArr = o.getJSONArray("days")
            val days = (0 until daysArr.length()).map { dIdx ->
                val dObj = daysArr.getJSONObject(dIdx)
                val itemsArr = dObj.getJSONArray("items")
                val slots = (0 until itemsArr.length()).map { sIdx ->
                    val sObj = itemsArr.getJSONObject(sIdx)
                    ProgramExerciseSlot(
                        exerciseId = sObj.getString("exerciseId"),
                        reps = sObj.getInt("reps"),
                        durationSec = sObj.getInt("durationSec"),
                        restSec = sObj.getInt("restSec")
                    )
                }
                ProgramDay(
                    day = dObj.getInt("day"),
                    isRest = dObj.getBoolean("isRest"),
                    restSeconds = dObj.getInt("restSeconds"),
                    items = slots
                )
            }
            list.add(
                ExerciseProgram(
                    id = o.getString("id"),
                    level = o.getString("level"),
                    name = o.getString("name"),
                    totalDays = o.getInt("totalDays"),
                    days = days
                )
            )
        }
        cachedPrograms = list
        return list
    }
}
