package com.aakash.fittrack.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Plain SQLiteOpenHelper on purpose - no Room, no KSP, no annotation processing.
 * The schema is small enough that the abstraction would cost more than it saves,
 * and every dependency removed is one less thing that can break a Gradle sync.
 */
class Db(context: Context) : SQLiteOpenHelper(context.applicationContext, NAME, null, VERSION) {

    companion object {
        private const val NAME = "fittrack.db"
        private const val VERSION = 1
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE weight_entry(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                date_epoch_day INTEGER NOT NULL UNIQUE,
                weight_kg REAL NOT NULL,
                waist_cm REAL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE session(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                started_at INTEGER NOT NULL,
                ended_at INTEGER
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE set_entry(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                session_id INTEGER NOT NULL,
                exercise_id TEXT NOT NULL,
                set_index INTEGER NOT NULL,
                reps INTEGER NOT NULL,
                weight_kg REAL NOT NULL,
                equipment TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_set_session ON set_entry(session_id)")
        db.execSQL("CREATE INDEX idx_set_exercise ON set_entry(exercise_id, created_at DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v1 only. Future migrations go here - never drop user data.
    }

    // ---------------------------------------------------------------- weight

    fun upsertWeight(dateEpochDay: Long, weightKg: Double, waistCm: Double?) {
        val cv = ContentValues().apply {
            put("date_epoch_day", dateEpochDay)
            put("weight_kg", weightKg)
            if (waistCm != null) put("waist_cm", waistCm) else putNull("waist_cm")
        }
        writableDatabase.insertWithOnConflict(
            "weight_entry", null, cv, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun weights(limit: Int = 180): List<WeightEntry> {
        val out = mutableListOf<WeightEntry>()
        readableDatabase.rawQuery(
            "SELECT id, date_epoch_day, weight_kg, waist_cm FROM weight_entry ORDER BY date_epoch_day DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    WeightEntry(
                        id = c.getLong(0),
                        dateEpochDay = c.getLong(1),
                        weightKg = c.getDouble(2),
                        waistCm = if (c.isNull(3)) null else c.getDouble(3)
                    )
                )
            }
        }
        return out.reversed() // oldest first, for charting
    }

    fun latestWeight(): WeightEntry? = weights(1).firstOrNull()

    fun deleteWeight(id: Long) {
        writableDatabase.delete("weight_entry", "id = ?", arrayOf(id.toString()))
    }

    // --------------------------------------------------------------- session

    fun activeSession(): Session? {
        readableDatabase.rawQuery(
            "SELECT id, started_at, ended_at FROM session WHERE ended_at IS NULL ORDER BY started_at DESC LIMIT 1",
            null
        ).use { c ->
            if (!c.moveToNext()) return null
            val id = c.getLong(0)
            return hydrate(Session(id, c.getLong(1), null))
        }
    }

    fun startSession(now: Long = System.currentTimeMillis()): Long {
        activeSession()?.let { return it.id }
        val cv = ContentValues().apply { put("started_at", now) }
        return writableDatabase.insert("session", null, cv)
    }

    fun endSession(id: Long, now: Long = System.currentTimeMillis()) {
        // A session with nothing in it is noise, not history. Delete it instead.
        if (setCount(id) == 0) {
            writableDatabase.delete("session", "id = ?", arrayOf(id.toString()))
            return
        }
        val cv = ContentValues().apply { put("ended_at", now) }
        writableDatabase.update("session", cv, "id = ?", arrayOf(id.toString()))
    }

    fun deleteSession(id: Long) {
        writableDatabase.delete("set_entry", "session_id = ?", arrayOf(id.toString()))
        writableDatabase.delete("session", "id = ?", arrayOf(id.toString()))
    }

    fun sessions(limit: Int = 100): List<Session> {
        val out = mutableListOf<Session>()
        readableDatabase.rawQuery(
            "SELECT id, started_at, ended_at FROM session WHERE ended_at IS NOT NULL ORDER BY started_at DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                out.add(Session(c.getLong(0), c.getLong(1), c.getLong(2)))
            }
        }
        return out.map { hydrate(it) }
    }

    private fun hydrate(s: Session): Session {
        readableDatabase.rawQuery(
            "SELECT COUNT(*), IFNULL(SUM(reps * weight_kg), 0), COUNT(DISTINCT exercise_id) FROM set_entry WHERE session_id = ?",
            arrayOf(s.id.toString())
        ).use { c ->
            if (c.moveToNext()) {
                return s.copy(setCount = c.getInt(0), volume = c.getDouble(1), exerciseCount = c.getInt(2))
            }
        }
        return s
    }

    private fun setCount(sessionId: Long): Int {
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM set_entry WHERE session_id = ?", arrayOf(sessionId.toString())
        ).use { c -> return if (c.moveToNext()) c.getInt(0) else 0 }
    }

    // ------------------------------------------------------------------ sets

    fun addSet(
        sessionId: Long,
        exerciseId: String,
        reps: Int,
        weightKg: Double,
        equipment: String,
        now: Long = System.currentTimeMillis()
    ): Long {
        val nextIndex = nextSetIndex(sessionId, exerciseId)
        val cv = ContentValues().apply {
            put("session_id", sessionId)
            put("exercise_id", exerciseId)
            put("set_index", nextIndex)
            put("reps", reps)
            put("weight_kg", weightKg)
            put("equipment", equipment)
            put("created_at", now)
        }
        return writableDatabase.insert("set_entry", null, cv)
    }

    private fun nextSetIndex(sessionId: Long, exerciseId: String): Int {
        readableDatabase.rawQuery(
            "SELECT IFNULL(MAX(set_index), 0) FROM set_entry WHERE session_id = ? AND exercise_id = ?",
            arrayOf(sessionId.toString(), exerciseId)
        ).use { c -> return (if (c.moveToNext()) c.getInt(0) else 0) + 1 }
    }

    fun deleteSet(id: Long) {
        writableDatabase.delete("set_entry", "id = ?", arrayOf(id.toString()))
    }

    fun setsForSession(sessionId: Long): List<SetEntry> {
        val out = mutableListOf<SetEntry>()
        readableDatabase.rawQuery(
            """
            SELECT id, session_id, exercise_id, set_index, reps, weight_kg, equipment, created_at
            FROM set_entry WHERE session_id = ? ORDER BY created_at ASC
            """.trimIndent(),
            arrayOf(sessionId.toString())
        ).use { c -> while (c.moveToNext()) out.add(readSet(c)) }
        return out
    }

    /** The prefill that makes logging one tap instead of three fields of typing. */
    fun lastPerformance(exerciseId: String, excludeSessionId: Long? = null): LastPerformance? {
        val sql = StringBuilder(
            "SELECT reps, weight_kg, equipment, created_at FROM set_entry WHERE exercise_id = ?"
        )
        val args = mutableListOf(exerciseId)
        if (excludeSessionId != null) {
            sql.append(" AND session_id <> ?")
            args.add(excludeSessionId.toString())
        }
        sql.append(" ORDER BY created_at DESC LIMIT 1")
        readableDatabase.rawQuery(sql.toString(), args.toTypedArray()).use { c ->
            if (!c.moveToNext()) return null
            return LastPerformance(c.getInt(0), c.getDouble(1), c.getString(2), c.getLong(3))
        }
    }

    /** Exercise ids ordered by how recently they were used - the picker sorts by this. */
    fun recentExerciseIds(limit: Int = 12): List<String> {
        val out = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT exercise_id, MAX(created_at) m FROM set_entry GROUP BY exercise_id ORDER BY m DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c -> while (c.moveToNext()) out.add(c.getString(0)) }
        return out
    }

    /** Exercise IDs and their sets from the most recent finished session. */
    fun lastSessionExercises(): List<String> {
        val out = mutableListOf<String>()
        readableDatabase.rawQuery(
            """
            SELECT DISTINCT exercise_id FROM set_entry
            WHERE session_id = (SELECT id FROM session WHERE ended_at IS NOT NULL ORDER BY started_at DESC LIMIT 1)
            ORDER BY created_at ASC
            """.trimIndent(), null
        ).use { c -> while (c.moveToNext()) out.add(c.getString(0)) }
        return out
    }

    /** Per-exercise strength progress: first logged weight vs best logged weight. */
    fun strengthReceipts(): List<StrengthReceipt> {
        val out = mutableListOf<StrengthReceipt>()
        readableDatabase.rawQuery(
            """
            SELECT exercise_id,
                   MIN(created_at) AS first_at,
                   MAX(weight_kg) AS best_kg,
                   COUNT(*) AS total_sets,
                   (SELECT weight_kg FROM set_entry e2 WHERE e2.exercise_id = e1.exercise_id ORDER BY e2.created_at ASC LIMIT 1) AS first_kg
            FROM set_entry e1
            WHERE weight_kg > 0
            GROUP BY exercise_id
            HAVING total_sets >= 3
            ORDER BY total_sets DESC
            """.trimIndent(), null
        ).use { c ->
            while (c.moveToNext()) {
                val firstKg = c.getDouble(4)
                val bestKg = c.getDouble(2)
                if (bestKg > firstKg) {
                    out.add(StrengthReceipt(
                        exerciseId = c.getString(0),
                        firstKg = firstKg,
                        bestKg = bestKg,
                        totalSets = c.getInt(3),
                        firstAt = c.getLong(1),
                    ))
                }
            }
        }
        return out
    }

    /** Dates (epoch millis) of all finished sessions, for building the chain and activity grid. */
    fun sessionDates(): List<Long> {
        val out = mutableListOf<Long>()
        readableDatabase.rawQuery(
            "SELECT started_at FROM session WHERE ended_at IS NOT NULL ORDER BY started_at ASC", null
        ).use { c -> while (c.moveToNext()) out.add(c.getLong(0)) }
        return out
    }

    private fun readSet(c: Cursor) = SetEntry(
        id = c.getLong(0),
        sessionId = c.getLong(1),
        exerciseId = c.getString(2),
        setIndex = c.getInt(3),
        reps = c.getInt(4),
        weightKg = c.getDouble(5),
        equipment = c.getString(6),
        createdAt = c.getLong(7),
    )
}
