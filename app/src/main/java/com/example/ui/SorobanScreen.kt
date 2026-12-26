package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.AppMode
import com.example.domain.LearnSubMode
import com.example.ui.components.ControlPanel
import com.example.ui.components.DigitalDisplay
import com.example.ui.components.LearningPanel
import com.example.ui.components.NumberInputDialog
import com.example.ui.components.SorobanAbacus
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.EarthActiveMain
import com.example.ui.theme.HeavenActiveMain
import com.example.viewmodel.AbacusViewModel

@Composable
fun SorobanScreen(viewModel: AbacusViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Pressing back from Learn mode returns neatly to Play mode
    BackHandler(enabled = state.appMode == AppMode.LEARN) {
        viewModel.setAppMode(AppMode.PLAY)
    }

    val canvasBase = MaterialTheme.colorScheme.background
    val glowColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    val warmGlow = AmberHighlight.copy(alpha = 0.08f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBase)
            .drawBehind {
                // Soft sunlit studio radial washes for atmosphere & depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(warmGlow, Color.Transparent),
                        center = Offset(size.width * 0.2f, size.height * 0.12f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.78f),
                        radius = size.maxDimension * 0.5f
                    )
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 760.dp
            val activeGuideStep = if (state.appMode == AppMode.LEARN && state.learnSubMode == LearnSubMode.GUIDE) {
                state.guideSteps.firstOrNull { !it.isCompleted }
            } else {
                null
            }

            if (isWideScreen) {
                // Tablet / Landscape split layout: Header + Abacus left/top, Controls + Learning right
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TopStudioHeader(
                        appMode = state.appMode,
                        onSelectMode = viewModel::setAppMode,
                        modifier = Modifier.widthIn(max = 1040.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.35f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            DigitalDisplay(
                                formattedValue = state.formattedValue,
                                currentValue = state.currentValue,
                                rodCount = state.rodCount,
                                breakdown = state.breakdown,
                                showBreakdown = state.showBreakdown,
                                highlightedRodIndex = state.activeRodIndex,
                                onToggleBreakdown = viewModel::toggleBreakdown,
                                onRodCountChange = viewModel::setRodCount,
                                onBreakdownRodClick = viewModel::selectExploreRod
                            )

                            SorobanAbacus(
                                rods = state.rods,
                                highlightedRodIndex = state.activeRodIndex,
                                activeGuideStep = activeGuideStep,
                                onSetHeavenBead = viewModel::setHeavenBead,
                                onToggleHeavenBead = viewModel::toggleHeavenBead,
                                onSetLowerActiveCount = viewModel::setLowerActiveCount,
                                onTapLowerBead = viewModel::tapLowerBead,
                                onRodLabelClick = viewModel::selectExploreRod,
                                frameHeight = 324.dp
                            )
                        }

                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ControlPanel(
                                canUndo = state.canUndo,
                                canRedo = state.canRedo,
                                soundEnabled = state.soundEnabled,
                                onReset = viewModel::resetAbacus,
                                onRandom = viewModel::randomizeNumber,
                                onUndo = viewModel::undo,
                                onRedo = viewModel::redo,
                                onOpenNumberInput = viewModel::openNumberInputDialog,
                                onToggleSound = viewModel::toggleSound
                            )

                            AnimatedVisibility(
                                visible = state.appMode == AppMode.LEARN,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                LearningPanel(
                                    learnSubMode = state.learnSubMode,
                                    rods = state.rods,
                                    currentValue = state.currentValue,
                                    selectedExploreRodIndex = state.selectedExploreRodIndex,
                                    guideTargetNumber = state.guideTargetNumber,
                                    guideSteps = state.guideSteps,
                                    challenge = state.challenge,
                                    onSelectLearnSubMode = viewModel::setLearnSubMode,
                                    onSelectExploreRod = viewModel::selectExploreRod,
                                    onNextGuideExample = { viewModel.startNewGuideExample() },
                                    onApplyNextGuideStep = viewModel::applyNextGuideStep,
                                    onSelectDifficulty = viewModel::setChallengeDifficulty,
                                    onNextChallenge = viewModel::nextChallenge
                                )
                            }
                        }
                    }
                }
            } else {
                // Compact phone portrait layout: Centered vertical stack with generous breathing room
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TopStudioHeader(
                        appMode = state.appMode,
                        onSelectMode = viewModel::setAppMode,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )

                    DigitalDisplay(
                        formattedValue = state.formattedValue,
                        currentValue = state.currentValue,
                        rodCount = state.rodCount,
                        breakdown = state.breakdown,
                        showBreakdown = state.showBreakdown,
                        highlightedRodIndex = state.activeRodIndex,
                        onToggleBreakdown = viewModel::toggleBreakdown,
                        onRodCountChange = viewModel::setRodCount,
                        onBreakdownRodClick = viewModel::selectExploreRod,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )

                    SorobanAbacus(
                        rods = state.rods,
                        highlightedRodIndex = state.activeRodIndex,
                        activeGuideStep = activeGuideStep,
                        onSetHeavenBead = viewModel::setHeavenBead,
                        onToggleHeavenBead = viewModel::toggleHeavenBead,
                        onSetLowerActiveCount = viewModel::setLowerActiveCount,
                        onTapLowerBead = viewModel::tapLowerBead,
                        onRodLabelClick = viewModel::selectExploreRod,
                        frameHeight = 296.dp,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )

                    ControlPanel(
                        canUndo = state.canUndo,
                        canRedo = state.canRedo,
                        soundEnabled = state.soundEnabled,
                        onReset = viewModel::resetAbacus,
                        onRandom = viewModel::randomizeNumber,
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onOpenNumberInput = viewModel::openNumberInputDialog,
                        onToggleSound = viewModel::toggleSound,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )

                    AnimatedVisibility(
                        visible = state.appMode == AppMode.LEARN,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        LearningPanel(
                            learnSubMode = state.learnSubMode,
                            rods = state.rods,
                            currentValue = state.currentValue,
                            selectedExploreRodIndex = state.selectedExploreRodIndex,
                            guideTargetNumber = state.guideTargetNumber,
                            guideSteps = state.guideSteps,
                            challenge = state.challenge,
                            onSelectLearnSubMode = viewModel::setLearnSubMode,
                            onSelectExploreRod = viewModel::selectExploreRod,
                            onNextGuideExample = { viewModel.startNewGuideExample() },
                            onApplyNextGuideStep = viewModel::applyNextGuideStep,
                            onSelectDifficulty = viewModel::setChallengeDifficulty,
                            onNextChallenge = viewModel::nextChallenge,
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }

    if (state.showNumberInputDialog) {
        NumberInputDialog(
            currentValue = state.currentValue,
            rodCount = state.rodCount,
            errorText = state.inputError,
            onDismiss = viewModel::dismissNumberInputDialog,
            onSubmit = viewModel::submitNumberInput
        )
    }
}

@Composable
private fun TopStudioHeader(
    appMode: AppMode,
    onSelectMode: (AppMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Miniature custom-drawn brand emblem (2 beads motif)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF42281C)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(HeavenActiveMain)
                    )
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(AmberHighlight)
                    )
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(EarthActiveMain)
                    )
                }
            }

            Column {
                Text(
                    text = "Soroban Lab",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (appMode == AppMode.PLAY) "Interactive Abacus" else "Guided Learning Mode",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Play / Learn segmented mode toggle
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModePill(
                label = "Play",
                icon = Icons.Rounded.Calculate,
                selected = appMode == AppMode.PLAY,
                onClick = { onSelectMode(AppMode.PLAY) },
                testTag = "mode_play_button"
            )
            ModePill(
                label = "Learn",
                icon = Icons.Rounded.School,
                selected = appMode == AppMode.LEARN,
                onClick = { onSelectMode(AppMode.LEARN) },
                testTag = "mode_learn_button"
            )
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "mode_pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "mode_pill_fg"
    )

    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}
