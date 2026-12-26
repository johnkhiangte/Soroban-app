package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.example.audio.AbacusSoundEngine
import com.example.domain.AppMode
import com.example.domain.ChallengeState
import com.example.domain.Difficulty
import com.example.domain.GuideStep
import com.example.domain.LearnSubMode
import com.example.domain.RodBreakdownItem
import com.example.domain.RodState
import com.example.domain.SorobanMath
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

data class AbacusUiState(
    val rodCount: Int = 7,
    val rods: List<RodState> = List(7) { RodState() },
    val currentValue: Long = 0L,
    val formattedValue: String = "0",
    val breakdown: List<RodBreakdownItem> = SorobanMath.buildBreakdown(List(7) { RodState() }),
    val showBreakdown: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val soundEnabled: Boolean = true,
    val appMode: AppMode = AppMode.PLAY,
    val learnSubMode: LearnSubMode = LearnSubMode.EXPLORE,
    val activeRodIndex: Int? = null,
    val selectedExploreRodIndex: Int = 6, // Defaults to Ones
    val guideTargetNumber: Long = 1_235L,
    val guideSteps: List<GuideStep> = SorobanMath.computeGuideSteps(1_235L, List(7) { RodState() }),
    val challenge: ChallengeState = ChallengeState(targetNumber = 42L),
    val showNumberInputDialog: Boolean = false,
    val inputError: String? = null
)

class AbacusViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("soroban_prefs", Context.MODE_PRIVATE)
    private val soundEngine = AbacusSoundEngine()

    private val undoStack = ArrayDeque<List<RodState>>()
    private val redoStack = ArrayDeque<List<RodState>>()
    private val maxHistory = 60

    private val initialSound = prefs.getBoolean("sound_enabled", true)
    private val initialRodCount = prefs.getInt("rod_count", 7).takeIf { it in listOf(5, 7, 9) } ?: 7
    private val initialRods = List(initialRodCount) { RodState() }

    private val _uiState = MutableStateFlow(
        AbacusUiState(
            rodCount = initialRodCount,
            rods = initialRods,
            breakdown = SorobanMath.buildBreakdown(initialRods),
            soundEnabled = initialSound,
            selectedExploreRodIndex = initialRodCount - 1,
            guideSteps = SorobanMath.computeGuideSteps(1_235L, initialRods),
            challenge = ChallengeState(
                difficulty = Difficulty.BEGINNER,
                targetNumber = generateChallengeTarget(Difficulty.BEGINNER, initialRodCount, exclude = -1L)
            )
        )
    )
    val uiState: StateFlow<AbacusUiState> = _uiState.asStateFlow()

    init {
        soundEngine.isEnabled = initialSound
    }

    override fun onCleared() {
        soundEngine.release()
        super.onCleared()
    }

    fun setRodCount(newCount: Int) {
        if (newCount !in listOf(5, 7, 9)) return
        val current = _uiState.value
        if (newCount == current.rodCount) return

        val clampedVal = current.currentValue.coerceAtMost(SorobanMath.maxValueForRods(newCount))
        val newRods = SorobanMath.numberToRods(clampedVal, newCount)
        undoStack.clear()
        redoStack.clear()
        soundEngine.playButtonTick()

        val maxGuide = SorobanMath.maxValueForRods(newCount)
        val guideTarget = current.guideTargetNumber.coerceAtMost(maxGuide).takeIf { it > 0 } ?: 27L
        val diff = if (current.challenge.difficulty.maxValue > maxGuide) {
            Difficulty.BEGINNER
        } else {
            current.challenge.difficulty
        }
        val challengeTarget = if (current.challenge.targetNumber > maxGuide) {
            generateChallengeTarget(diff, newCount, exclude = -1L)
        } else {
            current.challenge.targetNumber
        }

        _uiState.update { state ->
            state.copy(
                rodCount = newCount,
                rods = newRods,
                currentValue = clampedVal,
                formattedValue = SorobanMath.formatNumber(clampedVal),
                breakdown = SorobanMath.buildBreakdown(newRods),
                canUndo = false,
                canRedo = false,
                activeRodIndex = null,
                selectedExploreRodIndex = newCount - 1,
                guideTargetNumber = guideTarget,
                guideSteps = SorobanMath.computeGuideSteps(guideTarget, newRods),
                challenge = state.challenge.copy(
                    difficulty = diff,
                    targetNumber = challengeTarget,
                    isSolved = clampedVal == challengeTarget
                )
            )
        }
        prefs.edit().putInt("rod_count", newCount).apply()
    }

    fun setHeavenBead(rodIndex: Int, active: Boolean) {
        val current = _uiState.value
        val rod = current.rods.getOrNull(rodIndex) ?: return
        if (rod.heavenActive == active) return

        pushUndo(current.rods)
        val updated = current.rods.toMutableList()
        updated[rodIndex] = rod.copy(heavenActive = active)
        soundEngine.playBeadSnap(isActivating = active)
        applyNewRods(updated, highlightedRod = rodIndex)
    }

    fun toggleHeavenBead(rodIndex: Int) {
        val rod = _uiState.value.rods.getOrNull(rodIndex) ?: return
        setHeavenBead(rodIndex, !rod.heavenActive)
    }

    fun setLowerActiveCount(rodIndex: Int, activeCount: Int) {
        val clamped = activeCount.coerceIn(0, 4)
        val current = _uiState.value
        val rod = current.rods.getOrNull(rodIndex) ?: return
        if (rod.activeLowerCount == clamped) return

        val activating = clamped > rod.activeLowerCount
        pushUndo(current.rods)
        val updated = current.rods.toMutableList()
        updated[rodIndex] = rod.copy(activeLowerCount = clamped)
        soundEngine.playBeadSnap(isActivating = activating)
        applyNewRods(updated, highlightedRod = rodIndex)
    }

    fun tapLowerBead(rodIndex: Int, beadIndex: Int) {
        val rod = _uiState.value.rods.getOrNull(rodIndex) ?: return
        // beadIndex 0 is top lower bead nearest the reckoning bar, 3 is bottom
        val targetCount = if (beadIndex < rod.activeLowerCount) {
            beadIndex // pull this active bead and those below it away from bar
        } else {
            beadIndex + 1 // push this inactive bead and those above it up to bar
        }
        setLowerActiveCount(rodIndex, targetCount)
    }

    fun resetAbacus() {
        val current = _uiState.value
        if (current.currentValue == 0L) {
            soundEngine.playButtonTick()
            return
        }
        pushUndo(current.rods)
        val zeroed = List(current.rodCount) { RodState() }
        soundEngine.playSweep()
        applyNewRods(zeroed, highlightedRod = null, checkChallengeWin = false)
    }

    fun randomizeNumber() {
        val current = _uiState.value
        val maxVal = SorobanMath.maxValueForRods(current.rodCount)
        // Produce varied, interesting magnitudes rather than always huge numbers
        val tier = Random.nextInt(3)
        val candidate = when {
            tier == 0 -> Random.nextLong(1L, minOf(999L, maxVal))
            tier == 1 -> Random.nextLong(1_000L, minOf(99_999L, maxVal))
            else -> Random.nextLong(1L, maxVal + 1L)
        }
        val finalNum = if (candidate == current.currentValue && maxVal > 1L) {
            ((candidate + 137L) % maxVal).coerceAtLeast(1L)
        } else {
            candidate
        }
        setNumber(finalNum, playSound = true)
    }

    fun setNumber(value: Long, playSound: Boolean = true) {
        val current = _uiState.value
        val maxVal = SorobanMath.maxValueForRods(current.rodCount)
        val clamped = value.coerceIn(0L, maxVal)
        val newRods = SorobanMath.numberToRods(clamped, current.rodCount)
        if (newRods != current.rods) {
            pushUndo(current.rods)
        }
        if (playSound) {
            soundEngine.playSweep()
        }
        applyNewRods(newRods, highlightedRod = null, checkChallengeWin = true)
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _uiState.value
        redoStack.addLast(current.rods)
        val previous = undoStack.removeLast()
        soundEngine.playBeadSnap(isActivating = false)
        applyNewRods(previous, highlightedRod = findChangedRod(current.rods, previous), checkChallengeWin = false)
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _uiState.value
        undoStack.addLast(current.rods)
        val restored = redoStack.removeLast()
        soundEngine.playBeadSnap(isActivating = true)
        applyNewRods(restored, highlightedRod = findChangedRod(current.rods, restored), checkChallengeWin = true)
    }

    fun toggleSound() {
        val newEnabled = !_uiState.value.soundEnabled
        soundEngine.isEnabled = newEnabled
        prefs.edit().putBoolean("sound_enabled", newEnabled).apply()
        if (newEnabled) {
            soundEngine.playBeadSnap(isActivating = true)
        }
        _uiState.update { it.copy(soundEnabled = newEnabled) }
    }

    fun toggleBreakdown() {
        soundEngine.playButtonTick()
        _uiState.update { it.copy(showBreakdown = !it.showBreakdown) }
    }

    fun openNumberInputDialog() {
        soundEngine.playButtonTick()
        _uiState.update { it.copy(showNumberInputDialog = true, inputError = null) }
    }

    fun dismissNumberInputDialog() {
        _uiState.update { it.copy(showNumberInputDialog = false, inputError = null) }
    }

    fun submitNumberInput(rawText: String) {
        val cleaned = rawText.replace(",", "").replace(" ", "").trim()
        val current = _uiState.value
        val maxVal = SorobanMath.maxValueForRods(current.rodCount)
        if (cleaned.isEmpty()) {
            _uiState.update { it.copy(inputError = "Please enter a whole number.") }
            return
        }
        val parsed = cleaned.toLongOrNull()
        if (parsed == null || parsed < 0L) {
            _uiState.update { it.copy(inputError = "Enter digits only (0 to ${SorobanMath.formatNumber(maxVal)}).") }
            return
        }
        if (parsed > maxVal) {
            _uiState.update {
                it.copy(
                    inputError = "Max for ${current.rodCount} rods is ${SorobanMath.formatNumber(maxVal)}."
                )
            }
            return
        }
        _uiState.update { it.copy(showNumberInputDialog = false, inputError = null) }
        setNumber(parsed, playSound = true)
    }

    fun setAppMode(mode: AppMode) {
        soundEngine.playButtonTick()
        _uiState.update { state ->
            state.copy(
                appMode = mode,
                activeRodIndex = when (mode) {
                    AppMode.PLAY -> state.activeRodIndex
                    AppMode.LEARN -> when (state.learnSubMode) {
                        LearnSubMode.EXPLORE -> state.selectedExploreRodIndex
                        LearnSubMode.GUIDE -> state.guideSteps.firstOrNull { !it.isCompleted }?.rodIndex
                        LearnSubMode.CHALLENGE -> null
                    }
                }
            )
        }
    }

    fun setLearnSubMode(subMode: LearnSubMode) {
        soundEngine.playButtonTick()
        _uiState.update { state ->
            val highlight = when (subMode) {
                LearnSubMode.EXPLORE -> state.selectedExploreRodIndex
                LearnSubMode.GUIDE -> state.guideSteps.firstOrNull { !it.isCompleted }?.rodIndex
                LearnSubMode.CHALLENGE -> null
            }
            state.copy(learnSubMode = subMode, activeRodIndex = highlight)
        }
    }

    fun selectExploreRod(rodIndex: Int) {
        if (rodIndex !in 0 until _uiState.value.rodCount) return
        soundEngine.playButtonTick()
        _uiState.update {
            it.copy(
                selectedExploreRodIndex = rodIndex,
                activeRodIndex = rodIndex
            )
        }
    }

    fun startNewGuideExample(number: Long? = null) {
        val current = _uiState.value
        val maxVal = SorobanMath.maxValueForRods(current.rodCount)
        val presets = listOf(17L, 48L, 265L, 1_235L, 3_749L, 14_508L).filter { it <= maxVal }
        val nextTarget = number?.coerceIn(0L, maxVal) ?: run {
            val idx = presets.indexOf(current.guideTargetNumber)
            presets[(idx + 1) % presets.size]
        }
        val zeroed = List(current.rodCount) { RodState() }
        undoStack.clear()
        redoStack.clear()
        soundEngine.playSweep()
        val steps = SorobanMath.computeGuideSteps(nextTarget, zeroed)
        _uiState.update {
            it.copy(
                rods = zeroed,
                currentValue = 0L,
                formattedValue = "0",
                breakdown = SorobanMath.buildBreakdown(zeroed),
                canUndo = false,
                canRedo = false,
                guideTargetNumber = nextTarget,
                guideSteps = steps,
                activeRodIndex = steps.firstOrNull { s -> !s.isCompleted }?.rodIndex
            )
        }
    }

    fun applyNextGuideStep() {
        val current = _uiState.value
        val nextStep = current.guideSteps.firstOrNull { !it.isCompleted } ?: return
        pushUndo(current.rods)
        val updated = current.rods.toMutableList()
        updated[nextStep.rodIndex] = RodState(
            heavenActive = nextStep.targetHeaven,
            activeLowerCount = nextStep.targetLower
        )
        soundEngine.playBeadSnap(isActivating = true)
        applyNewRods(updated, highlightedRod = nextStep.rodIndex, checkChallengeWin = false)
    }

    fun setChallengeDifficulty(difficulty: Difficulty) {
        val current = _uiState.value
        val target = generateChallengeTarget(difficulty, current.rodCount, exclude = current.challenge.targetNumber)
        val zeroed = List(current.rodCount) { RodState() }
        soundEngine.playButtonTick()
        _uiState.update {
            it.copy(
                rods = zeroed,
                currentValue = 0L,
                formattedValue = "0",
                breakdown = SorobanMath.buildBreakdown(zeroed),
                activeRodIndex = null,
                challenge = it.challenge.copy(
                    difficulty = difficulty,
                    targetNumber = target,
                    isSolved = false
                )
            )
        }
    }

    fun nextChallenge() {
        val current = _uiState.value
        val target = generateChallengeTarget(
            current.challenge.difficulty,
            current.rodCount,
            exclude = current.challenge.targetNumber
        )
        val zeroed = List(current.rodCount) { RodState() }
        soundEngine.playSweep()
        _uiState.update {
            it.copy(
                rods = zeroed,
                currentValue = 0L,
                formattedValue = "0",
                breakdown = SorobanMath.buildBreakdown(zeroed),
                activeRodIndex = null,
                challenge = it.challenge.copy(
                    targetNumber = target,
                    isSolved = false
                )
            )
        }
    }

    private fun pushUndo(snapshot: List<RodState>) {
        if (undoStack.size >= maxHistory) {
            undoStack.removeFirst()
        }
        undoStack.addLast(snapshot)
        redoStack.clear()
    }

    private fun applyNewRods(
        newRods: List<RodState>,
        highlightedRod: Int?,
        checkChallengeWin: Boolean = true
    ) {
        val newValue = SorobanMath.rodsToNumber(newRods)
        val current = _uiState.value
        val updatedGuideSteps = SorobanMath.computeGuideSteps(current.guideTargetNumber, newRods)

        val wasGuideDone = current.guideSteps.isNotEmpty() && current.guideSteps.all { it.isCompleted }
        val isGuideDone = updatedGuideSteps.isNotEmpty() && updatedGuideSteps.all { it.isCompleted }
        if (current.appMode == AppMode.LEARN && current.learnSubMode == LearnSubMode.GUIDE && isGuideDone && !wasGuideDone) {
            soundEngine.playChallengeSuccess()
        }

        val challengeNowSolved = newValue == current.challenge.targetNumber
        var newChallenge = current.challenge
        if (current.appMode == AppMode.LEARN && current.learnSubMode == LearnSubMode.CHALLENGE) {
            if (checkChallengeWin && challengeNowSolved && !current.challenge.isSolved) {
                soundEngine.playChallengeSuccess()
                newChallenge = current.challenge.copy(
                    isSolved = true,
                    streak = current.challenge.streak + 1,
                    solvedCount = current.challenge.solvedCount + 1
                )
            } else if (!challengeNowSolved && current.challenge.isSolved) {
                newChallenge = current.challenge.copy(isSolved = false)
            }
        }

        val nextHighlight = if (current.appMode == AppMode.LEARN && current.learnSubMode == LearnSubMode.GUIDE) {
            updatedGuideSteps.firstOrNull { !it.isCompleted }?.rodIndex ?: highlightedRod
        } else {
            highlightedRod
        }

        _uiState.update { state ->
            state.copy(
                rods = newRods,
                currentValue = newValue,
                formattedValue = SorobanMath.formatNumber(newValue),
                breakdown = SorobanMath.buildBreakdown(newRods),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                activeRodIndex = nextHighlight,
                selectedExploreRodIndex = highlightedRod ?: state.selectedExploreRodIndex,
                guideSteps = updatedGuideSteps,
                challenge = newChallenge
            )
        }
    }

    private fun findChangedRod(oldRods: List<RodState>, newRods: List<RodState>): Int? {
        for (i in oldRods.indices) {
            if (i < newRods.size && oldRods[i] != newRods[i]) return i
        }
        return null
    }

    private fun generateChallengeTarget(difficulty: Difficulty, rodCount: Int, exclude: Long): Long {
        val maxSupported = SorobanMath.maxValueForRods(rodCount)
        val min = difficulty.minValue.coerceAtMost(maxSupported)
        val max = difficulty.maxValue.coerceAtMost(maxSupported)
        if (max <= min) return min
        var candidate = Random.nextLong(min, max + 1L)
        if (candidate == exclude) {
            candidate = if (candidate + 1L <= max) candidate + 1L else min
        }
        return candidate
    }
}
