package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ChallengeState
import com.example.domain.Difficulty
import com.example.domain.GuideStep
import com.example.domain.LearnSubMode
import com.example.domain.RodState
import com.example.domain.SorobanMath
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.EarthActiveMain
import com.example.ui.theme.HeavenActiveMain
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.SuccessJadeBg
import com.example.ui.theme.WarningCoral
import com.example.ui.theme.WarningCoralBg

@Composable
fun LearningPanel(
    learnSubMode: LearnSubMode,
    rods: List<RodState>,
    currentValue: Long,
    selectedExploreRodIndex: Int,
    guideTargetNumber: Long,
    guideSteps: List<GuideStep>,
    challenge: ChallengeState,
    onSelectLearnSubMode: (LearnSubMode) -> Unit,
    onSelectExploreRod: (Int) -> Unit,
    onNextGuideExample: () -> Unit,
    onApplyNextGuideStep: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onNextChallenge: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("learning_panel"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sub-mode pill bar: Explore | Guide | Challenge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    Triple(LearnSubMode.EXPLORE, "Explore", Icons.Rounded.TouchApp),
                    Triple(LearnSubMode.GUIDE, "Guide", Icons.Rounded.School),
                    Triple(LearnSubMode.CHALLENGE, "Challenge", Icons.Rounded.EmojiEvents)
                ).forEach { (mode, label, icon) ->
                    val selected = learnSubMode == mode
                    val bg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        label = "submode_bg"
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .clickable { onSelectLearnSubMode(mode) }
                            .padding(horizontal = 8.dp)
                            .testTag("learn_tab_${mode.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = if (selected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = learnSubMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "learn_content"
            ) { subMode ->
                when (subMode) {
                    LearnSubMode.EXPLORE -> ExploreContent(
                        rods = rods,
                        selectedRodIndex = selectedExploreRodIndex.coerceIn(0, rods.lastIndex),
                        onSelectRod = onSelectExploreRod
                    )
                    LearnSubMode.GUIDE -> GuideContent(
                        targetNumber = guideTargetNumber,
                        steps = guideSteps,
                        onNextExample = onNextGuideExample,
                        onApplyNextStep = onApplyNextGuideStep
                    )
                    LearnSubMode.CHALLENGE -> ChallengeContent(
                        challenge = challenge,
                        currentValue = currentValue,
                        onSelectDifficulty = onSelectDifficulty,
                        onNextChallenge = onNextChallenge
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreContent(
    rods: List<RodState>,
    selectedRodIndex: Int,
    onSelectRod: (Int) -> Unit
) {
    val rod = rods[selectedRodIndex]
    val meta = SorobanMath.metadataForRod(selectedRodIndex, rods.size)
    val contribution = rod.digit.toLong() * meta.multiplier

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Tap a place value to highlight its rod on the abacus:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            rods.forEachIndexed { idx, _ ->
                val itemMeta = SorobanMath.metadataForRod(idx, rods.size)
                val selected = idx == selectedRodIndex
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (selected) AmberHighlight.copy(alpha = 0.24f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (selected) AmberHighlight else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .clickable { onSelectRod(idx) }
                        .testTag("explore_rod_chip_$idx")
                ) {
                    Text(
                        text = itemMeta.fullName,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Visual rod explanation card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${meta.fullName} (×${SorobanMath.formatNumber(meta.multiplier)})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "= ${SorobanMath.formatNumber(contribution)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = EarthActiveMain
                    )
                }
                Text(
                    text = meta.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Visual formula pills: Top (5) + Bottom (1s)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    FormulaPill(
                        label = "Top bead",
                        value = if (rod.heavenActive) "5" else "0",
                        accent = HeavenActiveMain
                    )
                    Text("+", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FormulaPill(
                        label = "Bottom beads",
                        value = "${rod.activeLowerCount}",
                        accent = EarthActiveMain
                    )
                    Text("=", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FormulaPill(
                        label = "Digit",
                        value = "${rod.digit}",
                        accent = AmberHighlight
                    )
                }
            }
        }
    }
}

@Composable
private fun FormulaPill(label: String, value: String, accent: Color) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            ),
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GuideContent(
    targetNumber: Long,
    steps: List<GuideStep>,
    onNextExample: () -> Unit,
    onApplyNextStep: () -> Unit
) {
    val allDone = steps.isNotEmpty() && steps.all { it.isCompleted }
    val nextStepIndex = steps.indexOfFirst { !it.isCompleted }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "BUILD THIS NUMBER",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = SorobanMath.formatNumber(targetNumber),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!allDone) {
                    FilledTonalButton(
                        onClick = onApplyNextStep,
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("guide_show_me_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Show me", maxLines = 1, softWrap = false)
                    }
                }
                FilledTonalButton(
                    onClick = onNextExample,
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("guide_next_example_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New", maxLines = 1, softWrap = false)
                }
            }
        }

        AnimatedVisibility(visible = allDone) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = SuccessJadeBg,
                border = BorderStroke(1.dp, SuccessJade.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = SuccessJade
                    )
                    Text(
                        text = "Awesome! Every rod matches ${SorobanMath.formatNumber(targetNumber)}.",
                        style = MaterialTheme.typography.titleSmall,
                        color = SuccessJade
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            steps.forEachIndexed { idx, step ->
                val isCurrent = idx == nextStepIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                step.isCompleted -> SuccessJadeBg.copy(alpha = 0.55f)
                                isCurrent -> AmberHighlight.copy(alpha = 0.16f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .border(
                            1.dp,
                            if (isCurrent) AmberHighlight else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (step.isCompleted) Icons.Rounded.CheckCircle
                        else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = when {
                            step.isCompleted -> SuccessJade
                            isCurrent -> AmberHighlight
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = step.instruction,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChallengeContent(
    challenge: ChallengeState,
    currentValue: Long,
    onSelectDifficulty: (Difficulty) -> Unit,
    onNextChallenge: () -> Unit
) {
    val diffFromTarget = challenge.targetNumber - currentValue
    val isSolved = challenge.isSolved || diffFromTarget == 0L

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Difficulty selector & streak pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Difficulty.entries.forEach { diff ->
                    val selected = challenge.difficulty == diff
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clickable { onSelectDifficulty(diff) }
                            .testTag("difficulty_${diff.name.lowercase()}")
                    ) {
                        Text(
                            text = diff.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Streak badge
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(AmberHighlight.copy(alpha = 0.2f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(AmberHighlight)
                )
                Text(
                    text = "Streak ${challenge.streak}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Target number prompt
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = if (isSolved) SuccessJadeBg else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
                1.dp,
                if (isSolved) SuccessJade else MaterialTheme.colorScheme.outline
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isSolved) "EXACT MATCH!" else "MAKE THIS NUMBER",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = if (isSolved) SuccessJade else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = SorobanMath.formatNumber(challenge.targetNumber),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isSolved) SuccessJade else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("challenge_target_text")
                    )
                }

                if (isSolved) {
                    Button(
                        onClick = onNextChallenge,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessJade),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("next_challenge_button")
                    ) {
                        Text("Next")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onNextChallenge,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("skip_challenge_button")
                    ) {
                        Text("Skip")
                    }
                }
            }
        }

        // Instant directional feedback
        val feedbackText = when {
            isSolved -> "You built ${SorobanMath.formatNumber(challenge.targetNumber)}! Total solved: ${challenge.solvedCount}."
            currentValue == 0L -> "Slide beads toward the reckoning bar to match the target number."
            diffFromTarget > 0 -> "Almost there — add ${SorobanMath.formatNumber(diffFromTarget)} more."
            else -> "Too high — remove ${SorobanMath.formatNumber(-diffFromTarget)}."
        }
        val feedbackBg = when {
            isSolved -> SuccessJadeBg.copy(alpha = 0.7f)
            currentValue == 0L -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            else -> WarningCoralBg.copy(alpha = 0.65f)
        }
        val feedbackColor = when {
            isSolved -> SuccessJade
            currentValue == 0L -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> WarningCoral
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(feedbackBg)
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text(
                text = feedbackText,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = feedbackColor,
                modifier = Modifier.testTag("challenge_feedback_text")
            )
        }
    }
}
