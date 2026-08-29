package com.aakash.fittrack.data

import android.content.Context

/** Single access point for storage. Profile lives in prefs, everything else in SQLite. */
class Repo(context: Context) {

    private val app = context.applicationContext
    val db = Db(app)
    private val prefs = app.getSharedPreferences("fittrack_profile", Context.MODE_PRIVATE)

    fun profile(): Profile = Profile(
        name = prefs.getString("name", "") ?: "",
        sex = prefs.getString("sex", "M") ?: "M",
        birthYear = prefs.getInt("birth_year", 1995),
        heightCm = prefs.getFloat("height_cm", 175f).toDouble(),
        goalWeightKg = prefs.getFloat("goal_weight_kg", 70f).toDouble(),
        onboarded = prefs.getBoolean("onboarded", false),
    )

    fun saveProfile(p: Profile) {
        prefs.edit()
            .putString("name", p.name)
            .putString("sex", p.sex)
            .putInt("birth_year", p.birthYear)
            .putFloat("height_cm", p.heightCm.toFloat())
            .putFloat("goal_weight_kg", p.goalWeightKg.toFloat())
            .putBoolean("onboarded", p.onboarded)
            .apply()
    }

    var restSeconds: Int
        get() = prefs.getInt("rest_seconds", 90)
        set(value) = prefs.edit().putInt("rest_seconds", value).apply()

    companion object {
        @Volatile private var instance: Repo? = null
        fun get(context: Context): Repo =
            instance ?: synchronized(this) {
                instance ?: Repo(context).also { instance = it }
            }
    }
}
