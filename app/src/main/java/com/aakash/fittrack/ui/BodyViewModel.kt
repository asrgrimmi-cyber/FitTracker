package com.aakash.fittrack.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aakash.fittrack.data.Profile
import com.aakash.fittrack.data.Repo
import com.aakash.fittrack.data.WeightEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class BodyState(
    val profile: Profile = Profile(),
    val entries: List<WeightEntry> = emptyList(),
) {
    val currentWeight: Double? get() = entries.lastOrNull()?.weightKg
}

class BodyViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repo.get(app)
    private val _state = MutableStateFlow(BodyState())
    val state: StateFlow<BodyState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        val entries = withContext(Dispatchers.IO) { repo.db.weights() }
        _state.value = BodyState(profile = repo.profile(), entries = entries)
    }

    fun logWeight(kg: Double, waistCm: Double?) = viewModelScope.launch {
        if (kg <= 0.0) return@launch
        val day = LocalDate.now().toEpochDay()
        withContext(Dispatchers.IO) { repo.db.upsertWeight(day, kg, waistCm) }
        refresh()
    }

    fun deleteEntry(id: Long) = viewModelScope.launch {
        withContext(Dispatchers.IO) { repo.db.deleteWeight(id) }
        refresh()
    }

    fun saveProfile(p: Profile) {
        repo.saveProfile(p.copy(onboarded = true))
        _state.value = _state.value.copy(profile = repo.profile())
    }
}
