package com.example.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Offline local persistence backed by SharedPreferences and JSON.
 * Stores only dated entries and the positive whole-minute daily goal.
 * All totals are derived from entries rather than duplicated in storage.
 */
class CampusFitRepository(
  private val prefs: SharedPreferences,
) {

  fun load(): CampusFitData {
    val raw = prefs.getString(KEY_PAYLOAD, null) ?: return CampusFitData()
    return decodeFromJson(raw)
  }

  fun save(data: CampusFitData) {
    prefs.edit().putString(KEY_PAYLOAD, encodeToJson(data)).apply()
  }

  fun clear() {
    prefs.edit().remove(KEY_PAYLOAD).apply()
  }

  companion object {
    const val PREFS_NAME = "campus_fit_prefs"
    const val KEY_PAYLOAD = "campus_fit_data_json"

    private const val FIELD_GOAL = "dailyGoalMinutes"
    private const val FIELD_ACTIVITIES = "activities"
    private const val FIELD_WATER = "waterEntries"

    private const val FIELD_ID = "id"
    private const val FIELD_DATE = "date"
    private const val FIELD_TYPE = "type"
    private const val FIELD_MINUTES = "minutes"
    private const val FIELD_AMOUNT_ML = "amountMl"
    private const val FIELD_CREATED_AT = "createdAtMillis"

    fun create(context: Context): CampusFitRepository {
      val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      return CampusFitRepository(prefs)
    }

    internal fun encodeToJson(data: CampusFitData): String {
      val root = JSONObject()
      root.put(FIELD_GOAL, data.dailyGoalMinutes.coerceIn(MIN_MINUTES, MAX_MINUTES))

      val activitiesArray = JSONArray()
      data.activities.forEach { entry ->
        activitiesArray.put(
          JSONObject().apply {
            put(FIELD_ID, entry.id)
            put(FIELD_DATE, entry.dateIso)
            put(FIELD_TYPE, entry.type.storageId)
            put(FIELD_MINUTES, entry.minutes)
            put(FIELD_CREATED_AT, entry.createdAtMillis)
          },
        )
      }
      root.put(FIELD_ACTIVITIES, activitiesArray)

      val waterArray = JSONArray()
      data.waterEntries.forEach { entry ->
        waterArray.put(
          JSONObject().apply {
            put(FIELD_ID, entry.id)
            put(FIELD_DATE, entry.dateIso)
            put(FIELD_AMOUNT_ML, entry.amountMl)
            put(FIELD_CREATED_AT, entry.createdAtMillis)
          },
        )
      }
      root.put(FIELD_WATER, waterArray)

      return root.toString()
    }

    internal fun decodeFromJson(raw: String): CampusFitData {
      return try {
        val root = JSONObject(raw)
        val rawGoal = root.optInt(FIELD_GOAL, DEFAULT_DAILY_GOAL_MINUTES)
        val goal = if (rawGoal in MIN_MINUTES..MAX_MINUTES) rawGoal else DEFAULT_DAILY_GOAL_MINUTES

        val activities = mutableListOf<ActivityEntry>()
        val activitiesArray = root.optJSONArray(FIELD_ACTIVITIES) ?: JSONArray()
        for (i in 0 until activitiesArray.length()) {
          val obj = activitiesArray.optJSONObject(i) ?: continue
          val id = obj.optString(FIELD_ID)
          val date = obj.optString(FIELD_DATE)
          val minutes = obj.optInt(FIELD_MINUTES, -1)
          if (id.isBlank() || LocalDay.parseIso(date) == null || minutes !in MIN_MINUTES..MAX_MINUTES) {
            continue
          }
          activities.add(
            ActivityEntry(
              id = id,
              dateIso = date,
              type = ActivityType.fromStorageId(obj.optString(FIELD_TYPE)),
              minutes = minutes,
              createdAtMillis = obj.optLong(FIELD_CREATED_AT, 0L),
            ),
          )
        }

        val waterEntries = mutableListOf<WaterEntry>()
        val waterArray = root.optJSONArray(FIELD_WATER) ?: JSONArray()
        for (i in 0 until waterArray.length()) {
          val obj = waterArray.optJSONObject(i) ?: continue
          val id = obj.optString(FIELD_ID)
          val date = obj.optString(FIELD_DATE)
          val amountMl = obj.optInt(FIELD_AMOUNT_ML, WATER_SERVING_ML)
          if (id.isBlank() || LocalDay.parseIso(date) == null || amountMl <= 0) {
            continue
          }
          waterEntries.add(
            WaterEntry(
              id = id,
              dateIso = date,
              amountMl = amountMl,
              createdAtMillis = obj.optLong(FIELD_CREATED_AT, 0L),
            ),
          )
        }

        CampusFitData(
          dailyGoalMinutes = goal,
          activities = activities,
          waterEntries = waterEntries,
        )
      } catch (_: JSONException) {
        CampusFitData()
      }
    }
  }
}
