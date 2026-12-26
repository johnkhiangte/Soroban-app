package com.example.domain

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.pow

/**
 * Single rod on a Soroban (Japanese abacus):
 * - 1 heaven bead (upper, value = 5 when active/down against the reckoning bar)
 * - 4 earth beads (lower, value = 1 each when active/up against the reckoning bar)
 *
 * Rods are stored left-to-right from highest place value to ones (index = rods.lastIndex).
 */
data class RodState(
    val heavenActive: Boolean = false,
    val activeLowerCount: Int = 0 // 0..4
) {
    init {
        require(activeLowerCount in 0..4) { "activeLowerCount must be in 0..4" }
    }

    val digit: Int
        get() = (if (heavenActive) 5 else 0) + activeLowerCount

    val isZero: Boolean
        get() = !heavenActive && activeLowerCount == 0

    companion object {
        fun fromDigit(d: Int): RodState {
            val clamped = d.coerceIn(0, 9)
            return RodState(
                heavenActive = clamped >= 5,
                activeLowerCount = clamped % 5
            )
        }
    }
}

enum class AppMode {
    PLAY,
    LEARN
}

enum class LearnSubMode {
    EXPLORE,
    GUIDE,
    CHALLENGE
}

enum class Difficulty(val label: String, val minValue: Long, val maxValue: Long) {
    BEGINNER("Starter", 1L, 99L),
    INTERMEDIATE("Builder", 100L, 9_999L),
    ADVANCED("Master", 10_000L, 999_999L)
}

data class PlaceValueMetadata(
    val power: Int,
    val multiplier: Long,
    val shortLabel: String,
    val fullName: String,
    val description: String
) {
    val isUnitMarker: Boolean get() = power % 3 == 0
}

data class RodBreakdownItem(
    val rodIndex: Int,
    val metadata: PlaceValueMetadata,
    val digit: Int,
    val heavenActive: Boolean,
    val activeLowerCount: Int,
    val contribution: Long
)

data class GuideStep(
    val rodIndex: Int,
    val power: Int,
    val placeName: String,
    val targetHeaven: Boolean,
    val targetLower: Int,
    val targetDigit: Int,
    val instruction: String,
    val isCompleted: Boolean
)

data class ChallengeState(
    val difficulty: Difficulty = Difficulty.BEGINNER,
    val targetNumber: Long = 42L,
    val streak: Int = 0,
    val solvedCount: Int = 0,
    val isSolved: Boolean = false
)

object SorobanMath {
    private val placeNames = listOf(
        PlaceValueMetadata(0, 1L, "1", "Ones", "Each bottom bead = 1, top bead = 5"),
        PlaceValueMetadata(1, 10L, "10", "Tens", "Groups of ten (10 to 90)"),
        PlaceValueMetadata(2, 100L, "100", "Hundreds", "Groups of one hundred (100 to 900)"),
        PlaceValueMetadata(3, 1_000L, "1K", "Thousands", "Comma marker rod — groups of 1,000"),
        PlaceValueMetadata(4, 10_000L, "10K", "Ten Thousands", "Groups of 10,000"),
        PlaceValueMetadata(5, 100_000L, "100K", "Hundred Thousands", "Groups of 100,000"),
        PlaceValueMetadata(6, 1_000_000L, "1M", "Millions", "Comma marker rod — groups of 1,000,000"),
        PlaceValueMetadata(7, 10_000_000L, "10M", "Ten Millions", "Groups of 10,000,000"),
        PlaceValueMetadata(8, 100_000_000L, "100M", "Hundred Millions", "Groups of 100,000,000")
    )

    fun metadataForPower(power: Int): PlaceValueMetadata {
        return placeNames.getOrElse(power) {
            val mult = 10.0.pow(power).toLong()
            PlaceValueMetadata(power, mult, "10^$power", "10^$power", "Place value × ${formatNumber(mult)}")
        }
    }

    fun metadataForRod(rodIndex: Int, totalRods: Int): PlaceValueMetadata {
        val power = (totalRods - 1) - rodIndex
        return metadataForPower(power)
    }

    fun maxValueForRods(rodCount: Int): Long {
        var max = 0L
        repeat(rodCount) {
            max = max * 10L + 9L
        }
        return max
    }

    fun rodsToNumber(rods: List<RodState>): Long {
        var total = 0L
        for (rod in rods) {
            total = total * 10L + rod.digit.toLong()
        }
        return total
    }

    fun numberToRods(value: Long, rodCount: Int): List<RodState> {
        val clamped = value.coerceIn(0L, maxValueForRods(rodCount))
        val result = MutableList(rodCount) { RodState() }
        var remaining = clamped
        for (i in rodCount - 1 downTo 0) {
            val digit = (remaining % 10L).toInt()
            result[i] = RodState.fromDigit(digit)
            remaining /= 10L
        }
        return result
    }

    fun formatNumber(value: Long): String {
        return NumberFormat.getIntegerInstance(Locale.US).format(value)
    }

    fun buildBreakdown(rods: List<RodState>): List<RodBreakdownItem> {
        val total = rods.size
        return rods.mapIndexed { index, rod ->
            val meta = metadataForRod(index, total)
            RodBreakdownItem(
                rodIndex = index,
                metadata = meta,
                digit = rod.digit,
                heavenActive = rod.heavenActive,
                activeLowerCount = rod.activeLowerCount,
                contribution = rod.digit.toLong() * meta.multiplier
            )
        }
    }

    /**
     * Generates ordered, human-friendly step-by-step instructions from highest non-zero
     * place value down to Ones so learners build the target number naturally left-to-right.
     */
    fun computeGuideSteps(targetNumber: Long, currentRods: List<RodState>): List<GuideStep> {
        val totalRods = currentRods.size
        val targetRods = numberToRods(targetNumber, totalRods)
        val steps = mutableListOf<GuideStep>()

        for (i in 0 until totalRods) {
            val target = targetRods[i]
            val current = currentRods[i]
            val meta = metadataForRod(i, totalRods)
            if (target.digit == 0 && current.digit == 0) continue

            val parts = mutableListOf<String>()
            if (target.digit == 0) {
                parts.add("Clear ${meta.fullName} rod back to 0")
            } else {
                if (target.heavenActive) {
                    parts.add("slide the top bead (5) down")
                }
                if (target.activeLowerCount > 0) {
                    val beadWord = if (target.activeLowerCount == 1) "bead" else "beads"
                    parts.add("push ${target.activeLowerCount} bottom $beadWord up")
                }
            }

            val instruction = if (target.digit == 0) {
                parts.first()
            } else {
                val action = parts.joinToString(" and ")
                "${meta.fullName} (${target.digit}): ${action.replaceFirstChar { it.uppercase() }}"
            }

            steps.add(
                GuideStep(
                    rodIndex = i,
                    power = meta.power,
                    placeName = meta.fullName,
                    targetHeaven = target.heavenActive,
                    targetLower = target.activeLowerCount,
                    targetDigit = target.digit,
                    instruction = instruction,
                    isCompleted = current.heavenActive == target.heavenActive &&
                        current.activeLowerCount == target.activeLowerCount
                )
            )
        }

        if (steps.isEmpty()) {
            val onesIndex = totalRods - 1
            steps.add(
                GuideStep(
                    rodIndex = onesIndex,
                    power = 0,
                    placeName = "Ones",
                    targetHeaven = false,
                    targetLower = 0,
                    targetDigit = 0,
                    instruction = "Target is 0 — make sure no beads touch the reckoning bar.",
                    isCompleted = currentRods.all { it.isZero }
                )
            )
        }
        return steps
    }

    /**
     * Generates a compact preset list suitable for the current rod count.
     */
    fun presetsForRods(rodCount: Int): List<Long> = when (rodCount) {
        5 -> listOf(42L, 365L, 1_337L, 20_260L, 99_999L)
        7 -> listOf(42L, 1_234L, 50_505L, 1_234_567L)
        else -> listOf(365L, 1_234_567L, 42_000_000L, 987_654_321L)
    }
}
