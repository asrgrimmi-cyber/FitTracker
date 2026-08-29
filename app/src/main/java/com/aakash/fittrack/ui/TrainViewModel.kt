package com.aakash.fittrack.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aakash.fittrack.data.Exercises
import com.aakash.fittrack.data.LastPerformance
import com.aakash.fittrack.data.Repo
import com.aakash.fittrack.data.Session
import com.aakash.fittrack.data.SetEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ChainDay(
    val label: String,
    val trained: Boolean,
    val isToday: Boolean,
)

data class PrEntry(
    val exerciseName: String,
    val text: String,
)

data class TrainState(
    val session: Session? = null,
    val sets: List<SetEntry> = emptyList(),
    val currentExerciseId: String? = null,
    val reps: Int = 8,
    val weightKg: Double = 20.0,
    val equipment: String = "Barbell",
    val last: LastPerformance? = null,
    val recentExerciseIds: List<String> = emptyList(),
    val restEndsAt: Long? = null,
    val restSeconds: Int = 90,
    val chainLength: Int = 0,
    val longestChain: Int = 0,
    val chainDays: List<ChainDay> = emptyList(),
    val daysSinceLastSession: Int = -1,
    val lastSessionExerciseIds: List<String> = emptyList(),
    val showSummary: Boolean = false,
    val summaryPrs: List<PrEntry> = emptyList(),
    val summarySetCount: Int = 0,
    val summaryVolume: Double = 0.0,
    val summaryDurationMin: Long = 0,
) {
    val setsForCurrent: List<SetEntry>
        get() = currentExerciseId?.let { id -> sets.filter { it.exerciseId == id } } ?: emptyList()
    val totalVolume: Double get() = sets.sumOf { it.volume }
    val hasLastSession: Boolean get() = lastSessionExerciseIds.isNotEmpty()

    val deltaText: String? get() {
        val l = last ?: return null
        val diff = weightKg - l.weightKg
        return when {
            diff > 0.01 -> "+${fmtKg(diff)} kg on last time"
            diff < -0.01 -> "${fmtKg(diff)} kg from last time"
            else -> "Same as last time"
        }
    }
    val deltaIsPositive: Boolean get() = last != null && weightKg > last!!.weightKg + 0.01
}

class TrainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repo.get(app)
    private val _state = MutableStateFlow(TrainState())
    val state: StateFlow<TrainState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() = viewModelScope.launch {
        val loaded = withContext(Dispatchers.IO) {
            val s = repo.db.activeSession()
            val sets = s?.let { repo.db.setsForSession(it.id) } ?: emptyList()
            val recentIds = repo.db.recentExerciseIds()
            val lastExIds = repo.db.lastSessionExercises()
            val sessionDates = repo.db.sessionDates()
            val chainInfo = computeChain(sessionDates)
            arrayOf<Any?>(s, sets, recentIds, lastExIds, chainInfo)
        }
        @Suppress("UNCHECKED_CAST")
        val chainInfo = loaded[4] as ChainInfo
        @Suppress("UNCHECKED_CAST")
        _state.value = _state.value.copy(
            session = loaded[0] as Session?,
            sets = loaded[1] as List<SetEntry>,
            recentExerciseIds = loaded[2] as List<String>,
            restSeconds = repo.restSeconds,
            lastSessionExerciseIds = loaded[3] as List<String>,
            chainLength = chainInfo.length,
            longestChain = chainInfo.longest,
            chainDays = chainInfo.days,
            daysSinceLastSession = chainInfo.daysSinceLast,
        )
    }

    fun startSession() = viewModelScope.launch {
        withContext(Dispatchers.IO) { repo.db.startSession() }
        refresh()
    }

    fun repeatLastWorkout() = viewModelScope.launch {
        withContext(Dispatchers.IO) { repo.db.startSession() }
        refresh()
        val exIds = _state.value.lastSessionExerciseIds
        if (exIds.isNotEmpty()) selectExercise(exIds.first())
    }

    fun startStarter() = viewModelScope.launch {
        withContext(Dispatchers.IO) { repo.db.startSession() }
        refresh()
        selectExercise("bench_press")
    }

    fun finishSession() = viewModelScope.launch {
        val s = _state.value
        val id = s.session?.id ?: return@launch
        val sets = s.sets

        if (sets.isEmpty()) {
            withContext(Dispatchers.IO) { repo.db.endSession(id) }
            _state.value = _state.value.copy(currentExerciseId = null, restEndsAt = null)
            refresh()
            return@launch
        }

        val prs = withContext(Dispatchers.IO) { computePrs(sets) }
        val durationMin = (System.currentTimeMillis() - s.session.startedAt) / 60_000L

        withContext(Dispatchers.IO) { repo.db.endSession(id) }

        _state.value = _state.value.copy(
            currentExerciseId = null,
            restEndsAt = null,
            showSummary = true,
            summaryPrs = prs,
            summarySetCount = sets.size,
            summaryVolume = sets.sumOf { it.volume },
            summaryDurationMin = durationMin,
        )
        refresh()
    }

    private fun computePrs(sets: List<SetEntry>): List<PrEntry> {
        val prs = mutableListOf<PrEntry>()
        for ((exId, exSets) in sets.groupBy { it.exerciseId }) {
            val bestSet = exSets.maxByOrNull { it.weightKg } ?: continue
            val last = repo.db.lastPerformance(exId, exSets.first().sessionId)
            if (last != null && bestSet.weightKg > last.weightKg + 0.01) {
                val diff = bestSet.weightKg - last.weightKg
                prs.add(PrEntry(Exercises.byId(exId).name, "+${fmtKg(diff)} kg"))
            }
        }
        return prs
    }

    fun dismissSummary() {
        _state.value = _state.value.copy(showSummary = false)
    }

    fun selectExercise(exerciseId: String) = viewModelScope.launch {
        val sessionId = _state.value.session?.id
        val last = withContext(Dispatchers.IO) { repo.db.lastPerformance(exerciseId, sessionId) }
        val catalog = Exercises.byId(exerciseId)
        _state.value = _state.value.copy(
            currentExerciseId = exerciseId,
            last = last,
            reps = last?.reps ?: 8,
            weightKg = last?.weightKg ?: if (catalog.defaultEquipment == "Bodyweight") 0.0 else 20.0,
            equipment = last?.equipment ?: catalog.defaultEquipment,
        )
    }

    fun clearExercise() {
        _state.value = _state.value.copy(currentExerciseId = null, last = null)
    }

    fun adjustReps(delta: Int) {
        _state.value = _state.value.copy(reps = (_state.value.reps + delta).coerceIn(1, 200))
    }

    fun setReps(value: Int) {
        _state.value = _state.value.copy(reps = value.coerceIn(1, 200))
    }

    fun adjustWeight(delta: Double) {
        val next = (_state.value.weightKg + delta).coerceIn(0.0, 500.0)
        _state.value = _state.value.copy(weightKg = Math.round(next * 4.0) / 4.0)
    }

    fun setWeight(value: Double) {
        _state.value = _state.value.copy(weightKg = value.coerceIn(0.0, 500.0))
    }

    fun setEquipment(equipment: String) {
        _state.value = _state.value.copy(equipment = equipment)
    }

    fun setRestSeconds(seconds: Int) {
        repo.restSeconds = seconds
        _state.value = _state.value.copy(restSeconds = seconds)
    }

    fun logSet() = viewModelScope.launch {
        val s = _state.value
        val exerciseId = s.currentExerciseId ?: return@launch
        val sessionId = s.session?.id ?: withContext(Dispatchers.IO) { repo.db.startSession() }
        withContext(Dispatchers.IO) {
            repo.db.addSet(sessionId, exerciseId, s.reps, s.weightKg, s.equipment)
        }
        _state.value = _state.value.copy(
            restEndsAt = System.currentTimeMillis() + s.restSeconds * 1000L
        )
        refresh()
    }

    fun deleteSet(id: Long) = viewModelScope.launch {
        withContext(Dispatchers.IO) { repo.db.deleteSet(id) }
        refresh()
    }

    fun dismissRest() {
        _state.value = _state.value.copy(restEndsAt = null)
    }

    private data class ChainInfo(val length: Int, val longest: Int, val days: List<ChainDay>, val daysSinceLast: Int)

    companion object {
        private val DAY_LABELS = arrayOf("M", "T", "W", "T", "F", "S", "S")

        private fun computeChain(sessionDatesMs: List<Long>): ChainInfo {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now()
            val sessionDays = sessionDatesMs.map {
                Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
            }.toSet()

            val days = (6 downTo 0).map { offset ->
                val d = today.minusDays(offset.toLong())
                ChainDay(
                    label = DAY_LABELS[d.dayOfWeek.value - 1],
                    trained = d in sessionDays,
                    isToday = d == today,
                )
            }

            // Chain: count back from today, allow up to 2 consecutive rest days
            var chain = 0
            var restStreak = 0
            var d = today
            for (i in 0..365) {
                if (d in sessionDays) { chain++; restStreak = 0 }
                else { restStreak++; if (restStreak > 2) break }
                d = d.minusDays(1)
            }

            // Longest chain
            var longest = chain
            val sorted = sessionDatesMs.map { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }.distinct().sorted()
            if (sorted.size >= 2) {
                var cur = 1
                for (i in 1 until sorted.size) {
                    val gap = sorted[i].toEpochDay() - sorted[i - 1].toEpochDay()
                    if (gap <= 3) cur++ else { longest = maxOf(longest, cur); cur = 1 }
                }
                longest = maxOf(longest, cur)
            }

            val daysSinceLast = if (sessionDays.isEmpty()) -1
            else (today.toEpochDay() - sessionDays.maxOf { it.toEpochDay() }).toInt()

            return ChainInfo(chain, longest, days, daysSinceLast)
        }
    }
}
