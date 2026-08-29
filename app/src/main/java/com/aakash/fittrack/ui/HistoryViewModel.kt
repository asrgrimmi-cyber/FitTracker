package com.aakash.fittrack.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aakash.fittrack.data.Repo
import com.aakash.fittrack.data.Session
import com.aakash.fittrack.data.SetEntry
import com.aakash.fittrack.data.StrengthReceipt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ActivityDay(val trained: Boolean)

data class GapMarker(val daysOff: Int, val label: String)

data class HistoryState(
    val sessions: List<Session> = emptyList(),
    val expandedId: Long? = null,
    val expandedSets: List<SetEntry> = emptyList(),
    val receipts: List<StrengthReceipt> = emptyList(),
    val activityGrid: List<ActivityDay> = emptyList(),
    val gridTrainedCount: Int = 0,
    val gaps: List<GapMarker> = emptyList(),
)

class HistoryViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repo.get(app)
    private val _state = MutableStateFlow(HistoryState())
    val state: StateFlow<HistoryState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() = viewModelScope.launch {
        val sessions = withContext(Dispatchers.IO) { repo.db.sessions() }
        val receipts = withContext(Dispatchers.IO) { repo.db.strengthReceipts() }
        val sessionDates = withContext(Dispatchers.IO) { repo.db.sessionDates() }
        val grid = buildGrid(sessionDates)
        val gaps = findGaps(sessionDates)
        _state.value = _state.value.copy(
            sessions = sessions, receipts = receipts,
            activityGrid = grid.first, gridTrainedCount = grid.second,
            gaps = gaps,
        )
    }

    fun toggle(sessionId: Long) = viewModelScope.launch {
        if (_state.value.expandedId == sessionId) {
            _state.value = _state.value.copy(expandedId = null, expandedSets = emptyList())
            return@launch
        }
        val sets = withContext(Dispatchers.IO) { repo.db.setsForSession(sessionId) }
        _state.value = _state.value.copy(expandedId = sessionId, expandedSets = sets)
    }

    fun deleteSession(id: Long) = viewModelScope.launch {
        withContext(Dispatchers.IO) { repo.db.deleteSession(id) }
        _state.value = _state.value.copy(expandedId = null, expandedSets = emptyList())
        refresh()
    }

    companion object {
        private fun buildGrid(sessionDatesMs: List<Long>): Pair<List<ActivityDay>, Int> {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now()
            val sessionDays = sessionDatesMs.map {
                Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
            }.toSet()
            val days = (55 downTo 0).map { offset ->
                ActivityDay(trained = today.minusDays(offset.toLong()) in sessionDays)
            }
            return Pair(days, days.count { it.trained })
        }

        private fun findGaps(sessionDatesMs: List<Long>): List<GapMarker> {
            if (sessionDatesMs.size < 2) return emptyList()
            val zone = ZoneId.systemDefault()
            val sorted = sessionDatesMs.map {
                Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
            }.distinct().sorted()
            val gaps = mutableListOf<GapMarker>()
            val fmt = java.time.format.DateTimeFormatter.ofPattern("d\u2013")
            for (i in 1 until sorted.size) {
                val gapDays = (sorted[i].toEpochDay() - sorted[i - 1].toEpochDay()).toInt()
                if (gapDays >= 7) {
                    val fmtFull = java.time.format.DateTimeFormatter.ofPattern("d MMM")
                    gaps.add(GapMarker(gapDays, "${sorted[i-1].format(fmtFull)} \u2013 ${sorted[i].format(fmtFull)}"))
                }
            }
            return gaps
        }
    }
}
