package com.aakash.fittrack.data

/** User profile. Stored in SharedPreferences - it is a single row of settings, not a table. */
data class Profile(
    val name: String = "",
    val sex: String = "M",          // "M" or "F" - used for body-fat estimate in v2
    val birthYear: Int = 1995,
    val heightCm: Double = 175.0,
    val goalWeightKg: Double = 70.0,
    val onboarded: Boolean = false,
)

data class WeightEntry(
    val id: Long,
    val dateEpochDay: Long,
    val weightKg: Double,
    /** Nullable on purpose. Feeds the body-shape visual in v2 (US Navy body-fat estimate). */
    val waistCm: Double?,
)

data class Exercise(
    val id: String,
    val name: String,
    val muscle: String,
    val defaultEquipment: String,
)

data class SetEntry(
    val id: Long,
    val sessionId: Long,
    val exerciseId: String,
    val setIndex: Int,
    val reps: Int,
    val weightKg: Double,
    val equipment: String,
    val createdAt: Long,
) {
    val volume: Double get() = reps * weightKg
}

data class Session(
    val id: Long,
    val startedAt: Long,
    val endedAt: Long?,
    val setCount: Int = 0,
    val volume: Double = 0.0,
    val exerciseCount: Int = 0,
)

/** Per-exercise first -> best progress for the strength receipts in History. */
data class StrengthReceipt(
    val exerciseId: String,
    val firstKg: Double,
    val bestKg: Double,
    val totalSets: Int,
    val firstAt: Long,
) {
    val gainPct: Int get() = if (firstKg > 0) ((bestKg - firstKg) / firstKg * 100).toInt() else 0
    val weeksSpan: Int get() {
        val ms = System.currentTimeMillis() - firstAt
        return (ms / (7 * 24 * 3600_000L)).toInt().coerceAtLeast(1)
    }
}

/** What the user did last time on this exercise. Drives the prefill that kills data-entry friction. */
data class LastPerformance(
    val reps: Int,
    val weightKg: Double,
    val equipment: String,
    val whenMillis: Long,
)
