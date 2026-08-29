package com.aakash.fittrack.data

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Every number this object produces is an ESTIMATE and the UI must say so.
 *
 * Reps do not convert to kilograms at a fixed exchange rate. Fat loss is
 * overwhelmingly driven by energy balance, which is dominated by diet, not by
 * how many times you moved a dumbbell. The projection below is an energy-balance
 * approximation, presented as a range, and it is deliberately conservative.
 */
object BodyMath {

    /** ~7700 kcal per kg of body fat. Widely used approximation, not a law of physics. */
    private const val KCAL_PER_KG_FAT = 7700.0

    fun bmi(weightKg: Double, heightCm: Double): Double {
        if (heightCm <= 0) return 0.0
        val m = heightCm / 100.0
        return weightKg / (m * m)
    }

    fun bmiCategory(bmi: Double): String = when {
        bmi <= 0.0 -> "-"
        bmi < 18.5 -> "Underweight"
        bmi < 25.0 -> "Healthy"
        bmi < 30.0 -> "Overweight"
        else -> "Obese"
    }

    /** Weight range that puts BMI between 18.5 and 24.9 for this height. */
    fun healthyWeightRange(heightCm: Double): Pair<Double, Double> {
        val m = heightCm / 100.0
        return Pair(18.5 * m * m, 24.9 * m * m)
    }

    /**
     * A sensible default goal weight: the midpoint of the healthy BMI range,
     * nudged toward BMI 22 which sits comfortably in the middle.
     */
    fun suggestedGoalWeight(heightCm: Double): Double {
        val m = heightCm / 100.0
        return 22.0 * m * m
    }

    /**
     * Weeks to goal at a given daily calorie deficit, returned as a
     * conservative-to-optimistic range. Null when there is nothing to project.
     */
    fun weeksToGoal(currentKg: Double, goalKg: Double, dailyDeficitKcal: Double = 400.0): IntRange? {
        val delta = abs(currentKg - goalKg)
        if (delta < 0.5) return null
        val kgPerWeek = (dailyDeficitKcal * 7.0) / KCAL_PER_KG_FAT
        if (kgPerWeek <= 0.0) return null
        val optimistic = (delta / kgPerWeek).roundToInt()
        val realistic = (delta / (kgPerWeek * 0.7)).roundToInt() // real adherence is never 100%
        return optimistic.coerceAtLeast(1)..realistic.coerceAtLeast(2)
    }

    /**
     * Rough calorie cost of a logged strength set. Used only to give the user a
     * sense of scale - it is NOT accurate enough to drive a weight prediction,
     * and the UI never presents it as one.
     */
    fun estimatedKcalForVolume(volumeKg: Double): Double = volumeKg * 0.06

    /** Trend over the last N entries: kg per week. Null if there is not enough data. */
    fun weeklyTrend(entries: List<WeightEntry>): Double? {
        if (entries.size < 2) return null
        val first = entries.first()
        val last = entries.last()
        val days = (last.dateEpochDay - first.dateEpochDay).toDouble()
        if (days < 3) return null
        return (last.weightKg - first.weightKg) / days * 7.0
    }
}
