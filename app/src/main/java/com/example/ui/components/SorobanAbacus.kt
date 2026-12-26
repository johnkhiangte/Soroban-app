package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.GuideStep
import com.example.domain.RodState
import com.example.domain.SorobanMath
import com.example.ui.theme.AmberGlowSoft
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.BrassDark
import com.example.ui.theme.BrassLight
import com.example.ui.theme.BrassMid
import com.example.ui.theme.EarthActiveDark
import com.example.ui.theme.EarthActiveLight
import com.example.ui.theme.EarthActiveMain
import com.example.ui.theme.EarthInactiveDark
import com.example.ui.theme.EarthInactiveLight
import com.example.ui.theme.EarthInactiveMain
import com.example.ui.theme.HeavenActiveDark
import com.example.ui.theme.HeavenActiveLight
import com.example.ui.theme.HeavenActiveMain
import com.example.ui.theme.HeavenInactiveDark
import com.example.ui.theme.HeavenInactiveLight
import com.example.ui.theme.HeavenInactiveMain
import com.example.ui.theme.IvoryDot
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WalnutBeam
import com.example.ui.theme.WalnutBeamHighlight
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutFrame
import com.example.ui.theme.WalnutLight
import com.example.ui.theme.WalnutMid
import kotlin.math.abs

/**
 * Fully interactive, custom-drawn Japanese Soroban abacus built entirely with Compose Canvas & gestures.
 * Supports tapping and dragging individual beads (with realistic Soroban group pushing/pulling).
 */
@Composable
fun SorobanAbacus(
    rods: List<RodState>,
    highlightedRodIndex: Int?,
    activeGuideStep: GuideStep?,
    onSetHeavenBead: (rodIndex: Int, active: Boolean) -> Unit,
    onToggleHeavenBead: (rodIndex: Int) -> Unit,
    onSetLowerActiveCount: (rodIndex: Int, activeCount: Int) -> Unit,
    onTapLowerBead: (rodIndex: Int, beadIndex: Int) -> Unit,
    onRodLabelClick: (rodIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
    frameHeight: Dp = 304.dp
) {
    val rodCount = rods.size
    val density = LocalDensity.current
    val pulseTransition = rememberInfiniteTransition(label = "guide_pulse")
    val guidePulse by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("soroban_abacus_container")
    ) {
        val framePaddingH = 14.dp
        val minRodWidth = if (rodCount >= 9) 48.dp else 44.dp
        val availableInnerWidth = maxWidth - framePaddingH * 2
        val naturalRodWidth = availableInnerWidth / rodCount
        val needsHorizontalScroll = naturalRodWidth < minRodWidth
        val rodWidth = if (needsHorizontalScroll) minRodWidth else naturalRodWidth.coerceAtMost(96.dp)
        val totalInnerWidth = rodWidth * rodCount
        val totalFrameWidth = totalInnerWidth + framePaddingH * 2

        val scrollModifier = if (needsHorizontalScroll) {
            Modifier.horizontalScroll(rememberScrollState())
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(scrollModifier),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.width(totalFrameWidth),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Place-value labels directly above each rod
                Row(
                    modifier = Modifier
                        .width(totalInnerWidth)
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    rods.forEachIndexed { index, rod ->
                        val meta = SorobanMath.metadataForRod(index, rodCount)
                        val isHighlighted = index == highlightedRodIndex
                        val bg by animateColorAsState(
                            targetValue = when {
                                isHighlighted -> AmberHighlight.copy(alpha = 0.22f)
                                rod.digit > 0 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else -> Color.Transparent
                            },
                            animationSpec = tween(220),
                            label = "label_bg"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (isHighlighted) AmberHighlight else Color.Transparent,
                            animationSpec = tween(220),
                            label = "label_border"
                        )
                        Column(
                            modifier = Modifier
                                .width(rodWidth)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                                .clickable { onRodLabelClick(index) }
                                .padding(vertical = 3.dp)
                                .testTag("rod_label_$index")
                                .semantics {
                                    contentDescription = "${meta.fullName} rod, current digit ${rod.digit}"
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = meta.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isHighlighted || meta.isUnitMarker) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = if (rodCount >= 9) 9.sp else 10.sp
                                ),
                                color = if (isHighlighted) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = rod.digit.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = when {
                                    isHighlighted -> HeavenActiveMain
                                    rod.digit > 0 -> EarthActiveMain
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                },
                                maxLines = 1
                            )
                        }
                    }
                }

                // Wooden Soroban Frame + Interactive Rod Columns
                Box(
                    modifier = Modifier
                        .width(totalFrameWidth)
                        .height(frameHeight)
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(20.dp),
                            ambientColor = WalnutDark.copy(alpha = 0.45f),
                            spotColor = WalnutDark.copy(alpha = 0.55f)
                        )
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    val frameTopBottom = 14.dp
                    val frameTopBottomPx = with(density) { frameTopBottom.toPx() }
                    val frameSidePx = with(density) { framePaddingH.toPx() }

                    // Static wooden outer frame, inner recess shadow, brass corner plates, and grain
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawWalnutFrame(
                            frameSidePx = frameSidePx,
                            frameTopBottomPx = frameTopBottomPx
                        )
                    }

                    // Interactive Rod Columns layered inside the frame opening
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = framePaddingH, vertical = frameTopBottom)
                    ) {
                        rods.forEachIndexed { index, rod ->
                            val meta = SorobanMath.metadataForRod(index, rodCount)
                            val isHighlighted = index == highlightedRodIndex
                            val guideForRod = activeGuideStep?.takeIf { it.rodIndex == index && !it.isCompleted }

                            SorobanRodColumn(
                                rodIndex = index,
                                rod = rod,
                                placeName = meta.fullName,
                                isUnitMarker = meta.isUnitMarker,
                                isHighlighted = isHighlighted,
                                guideStep = guideForRod,
                                guidePulse = guidePulse,
                                onSetHeavenBead = { active -> onSetHeavenBead(index, active) },
                                onToggleHeavenBead = { onToggleHeavenBead(index) },
                                onSetLowerActiveCount = { count -> onSetLowerActiveCount(index, count) },
                                onTapLowerBead = { beadIdx -> onTapLowerBead(index, beadIdx) },
                                modifier = Modifier
                                    .width(rodWidth)
                                    .fillMaxHeight()
                            )
                        }
                    }

                    // Reckoning bar drawn continuously across the inner opening with crisp unit dots
                    // Wait: we draw each rod's segment of the reckoning bar INSIDE SorobanRodColumn
                    // below the bead travel boundary so beads touch it seamlessly with no Z-order glitch.
                    // Top bevel brass accents on frame corners for tactile craft:
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawBrassCorners(size)
                    }
                }

                // Bottom legend dot key for compact orientation
                Row(
                    modifier = Modifier
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BeadLegendDot(color = HeavenActiveMain, label = "Top bead = 5")
                    BeadLegendDot(color = EarthActiveMain, label = "Bottom bead = 1")
                }
            }
        }
    }
}

@Composable
private fun BeadLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SorobanRodColumn(
    rodIndex: Int,
    rod: RodState,
    placeName: String,
    isUnitMarker: Boolean,
    isHighlighted: Boolean,
    guideStep: GuideStep?,
    guidePulse: Float,
    onSetHeavenBead: (Boolean) -> Unit,
    onToggleHeavenBead: () -> Unit,
    onSetLowerActiveCount: (Int) -> Unit,
    onTapLowerBead: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val currentRod by rememberUpdatedState(rod)
    val latestSetHeaven by rememberUpdatedState(onSetHeavenBead)
    val latestToggleHeaven by rememberUpdatedState(onToggleHeavenBead)
    val latestSetLower by rememberUpdatedState(onSetLowerActiveCount)
    val latestTapLower by rememberUpdatedState(onTapLowerBead)

    // Live drag state (smoothly tracks finger between discrete positions)
    var draggingHeaven by remember { mutableStateOf(false) }
    var heavenDragFraction by remember { mutableFloatStateOf(0f) }

    var draggingLowerIndex by remember { mutableIntStateOf(-1) }
    var dragStartLowerCount by remember { mutableIntStateOf(0) }
    var lowerDragDirection by remember { mutableIntStateOf(0) } // -1 up (activate), +1 down (deactivate)
    var lowerDragFraction by remember { mutableFloatStateOf(0f) }

    val animatedHeavenProgress by animateFloatAsState(
        targetValue = if (draggingHeaven) heavenDragFraction else if (rod.heavenActive) 1f else 0f,
        animationSpec = if (draggingHeaven) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "heaven_pos_$rodIndex"
    )

    // For each of the 4 lower beads (0 top nearest bar, 3 bottom), compute target active progress (0 = down, 1 = up)
    val animatedLowerProgress = List(4) { i ->
        val isLogicalActive = i < rod.activeLowerCount
        val target = when {
            draggingLowerIndex >= 0 && lowerDragDirection == -1 && i <= draggingLowerIndex && i >= dragStartLowerCount -> {
                lowerDragFraction
            }
            draggingLowerIndex >= 0 && lowerDragDirection == 1 && i >= draggingLowerIndex && i < dragStartLowerCount -> {
                1f - lowerDragFraction
            }
            else -> if (isLogicalActive) 1f else 0f
        }
        animateFloatAsState(
            targetValue = target,
            animationSpec = if (draggingLowerIndex >= 0) {
                spring(stiffness = Spring.StiffnessHigh)
            } else {
                spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
            },
            label = "lower_pos_${rodIndex}_$i"
        ).value
    }

    BoxWithConstraints(
        modifier = modifier
            .testTag("soroban_rod_$rodIndex")
            .semantics {
                contentDescription = "$placeName column, value ${rod.digit}"
            }
    ) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }

        // Exact proportional geometry so beads never clip or overlap
        val barHeight = (hPx * 0.068f).coerceIn(18f, 34f)
        val heavenDeckHeight = (hPx - barHeight) * 0.305f
        val barTopY = heavenDeckHeight
        val barBottomY = barTopY + barHeight
        val earthDeckHeight = hPx - barBottomY

        // Bead dimensions sized gracefully relative to column width & deck height
        val beadHeight = minOf(
            heavenDeckHeight * 0.485f,
            earthDeckHeight * 0.195f
        ).coerceAtLeast(16f)
        val heavenTravel = (heavenDeckHeight - beadHeight).coerceAtLeast(6f)
        val earthTravel = (earthDeckHeight - 4f * beadHeight).coerceAtLeast(8f)
        val beadWidth = (wPx * 0.86f).coerceIn(24f, beadHeight * 2.05f)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(rodIndex, wPx, hPx) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startY = down.position.y
                        val isHeavenZone = startY < barTopY + barHeight * 0.5f

                        if (isHeavenZone) {
                            var moved = false
                            val initialActive = currentRod.heavenActive
                            var lastCommitted = initialActive

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                val dy = change.position.y - startY
                                if (abs(dy) > touchSlop) {
                                    moved = true
                                    draggingHeaven = true
                                }
                                if (moved) {
                                    change.consume()
                                    val base = if (initialActive) 1f else 0f
                                    val frac = (base + dy / heavenTravel).coerceIn(0f, 1f)
                                    heavenDragFraction = frac
                                    val shouldBeActive = frac >= 0.5f
                                    if (shouldBeActive != lastCommitted) {
                                        lastCommitted = shouldBeActive
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestSetHeaven(shouldBeActive)
                                    }
                                }
                            }
                            draggingHeaven = false
                            if (!moved) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestToggleHeaven()
                            }
                        } else {
                            // Snapshot logical lower count at gesture start so beads don't jump mid-drag
                            val startLowerCount = currentRod.activeLowerCount
                            var touchedIdx = 0
                            var minDist = Float.MAX_VALUE
                            for (i in 0 until 4) {
                                val isActive = i < startLowerCount
                                val beadTop = if (isActive) {
                                    barBottomY + i * beadHeight
                                } else {
                                    barBottomY + earthTravel + i * beadHeight
                                }
                                val centerY = beadTop + beadHeight * 0.5f
                                val dist = abs(startY - centerY)
                                if (dist < minDist) {
                                    minDist = dist
                                    touchedIdx = i
                                }
                            }

                            var moved = false
                            val wasActive = touchedIdx < startLowerCount
                            val targetDir = if (wasActive) 1 else -1 // 1 = drag down to deactivate, -1 = drag up to activate
                            var committed = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                val dy = change.position.y - startY
                                if (abs(dy) > touchSlop) {
                                    moved = true
                                    dragStartLowerCount = startLowerCount
                                    draggingLowerIndex = touchedIdx
                                    lowerDragDirection = targetDir
                                }
                                if (moved) {
                                    change.consume()
                                    val progress = if (targetDir == -1) {
                                        (-dy / earthTravel).coerceIn(0f, 1f)
                                    } else {
                                        (dy / earthTravel).coerceIn(0f, 1f)
                                    }
                                    lowerDragFraction = progress
                                    if (!committed && progress >= 0.45f) {
                                        committed = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val newCount = if (targetDir == -1) touchedIdx + 1 else touchedIdx
                                        latestSetLower(newCount)
                                    } else if (committed && progress < 0.30f) {
                                        committed = false
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestSetLower(startLowerCount)
                                    }
                                }
                            }

                            draggingLowerIndex = -1
                            lowerDragFraction = 0f
                            if (!moved) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestTapLower(touchedIdx)
                            }
                        }
                    }
                }
        ) {
            val centerX = size.width * 0.5f

            // Highlighted rod spotlight glow in background
            if (isHighlighted || guideStep != null) {
                val glowAlpha = if (guideStep != null) 0.16f + 0.16f * guidePulse else 0.15f
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            AmberHighlight.copy(alpha = glowAlpha),
                            AmberHighlight.copy(alpha = glowAlpha),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = size
                )
            }

            // Brushed bamboo-brass vertical rod shaft
            val rodRadiusWidth = (size.width * 0.12f).coerceIn(6f, 11f)
            val rodLeft = centerX - rodRadiusWidth * 0.5f
            // Subtle shadow beside rod
            drawRect(
                color = WalnutDark.copy(alpha = 0.42f),
                topLeft = Offset(rodLeft + rodRadiusWidth * 0.85f, 0f),
                size = Size(rodRadiusWidth * 0.5f, size.height)
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(BrassDark, BrassLight, BrassMid, BrassDark),
                    startX = rodLeft,
                    endX = rodLeft + rodRadiusWidth
                ),
                topLeft = Offset(rodLeft, 0f),
                size = Size(rodRadiusWidth, size.height)
            )

            // Continuous reckoning bar segment separating heaven and earth beads
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        WalnutBeamHighlight,
                        WalnutBeam,
                        Color(0xFF1A0E09)
                    ),
                    startY = barTopY,
                    endY = barBottomY
                ),
                topLeft = Offset(0f, barTopY),
                size = Size(size.width, barHeight)
            )
            // Thin top & bottom gold/wood catchlight lines on reckoning bar
            drawLine(
                color = Color(0x66F5DEC0),
                start = Offset(0f, barTopY + 1.5f),
                end = Offset(size.width, barTopY + 1.5f),
                strokeWidth = 1.6f
            )
            drawLine(
                color = Color(0x990F0704),
                start = Offset(0f, barBottomY - 1f),
                end = Offset(size.width, barBottomY - 1f),
                strokeWidth = 2f
            )

            // Ivory unit-marker dot inlaid on Ones, Thousands, Millions rods (authentic Soroban!)
            if (isUnitMarker) {
                val dotRadius = (barHeight * 0.20f).coerceIn(3f, 5.5f)
                drawCircle(
                    color = WalnutDark.copy(alpha = 0.55f),
                    radius = dotRadius + 1f,
                    center = Offset(centerX, barTopY + barHeight * 0.5f)
                )
                drawCircle(
                    color = IvoryDot,
                    radius = dotRadius,
                    center = Offset(centerX, barTopY + barHeight * 0.5f)
                )
            }

            // Heaven Bead (value = 5)
            val heavenTopY = animatedHeavenProgress * heavenTravel
            val heavenActiveVisual = animatedHeavenProgress >= 0.85f
            val shouldGuideHeaven = guideStep != null && guideStep.targetHeaven != rod.heavenActive
            drawSorobanBead(
                centerX = centerX,
                topY = heavenTopY,
                width = beadWidth,
                height = beadHeight,
                isHeaven = true,
                isActive = heavenActiveVisual,
                isGuideTarget = shouldGuideHeaven,
                guidePulse = guidePulse
            )

            // 4 Earth Beads (value = 1 each)
            for (i in 0 until 4) {
                val progress = animatedLowerProgress[i]
                val beadTopY = barBottomY + (1f - progress) * earthTravel + i * beadHeight
                val beadActiveVisual = progress >= 0.85f
                val shouldGuideEarth = guideStep != null && (
                    (guideStep.targetLower > rod.activeLowerCount && i in rod.activeLowerCount until guideStep.targetLower) ||
                        (guideStep.targetLower < rod.activeLowerCount && i in guideStep.targetLower until rod.activeLowerCount)
                    )
                drawSorobanBead(
                    centerX = centerX,
                    topY = beadTopY,
                    width = beadWidth,
                    height = beadHeight,
                    isHeaven = false,
                    isActive = beadActiveVisual,
                    isGuideTarget = shouldGuideEarth,
                    guidePulse = guidePulse
                )
            }
        }
    }
}

private fun DrawScope.drawWalnutFrame(
    frameSidePx: Float,
    frameTopBottomPx: Float
) {
    // Rich recessed interior backdrop
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFDFCEB7),
                Color(0xFFF3E9DB),
                Color(0xFFE7D7C1)
            )
        )
    )

    // Subtle interior depth shadows beneath top frame and sides
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(WalnutDark.copy(alpha = 0.25f), Color.Transparent),
            startY = frameTopBottomPx,
            endY = frameTopBottomPx + 24f
        ),
        topLeft = Offset(frameSidePx, frameTopBottomPx),
        size = Size(size.width - frameSidePx * 2, 24f)
    )
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(WalnutDark.copy(alpha = 0.20f), Color.Transparent),
            startX = frameSidePx,
            endX = frameSidePx + 18f
        ),
        topLeft = Offset(frameSidePx, frameTopBottomPx),
        size = Size(18f, size.height - frameTopBottomPx * 2)
    )

    // Wood border brush
    val woodBrush = Brush.linearGradient(
        colors = listOf(WalnutLight, WalnutMid, WalnutFrame, WalnutDark),
        start = Offset(0f, 0f),
        end = Offset(size.width, size.height)
    )

    // Top bar
    drawRect(brush = woodBrush, topLeft = Offset.Zero, size = Size(size.width, frameTopBottomPx))
    // Bottom bar
    drawRect(brush = woodBrush, topLeft = Offset(0f, size.height - frameTopBottomPx), size = Size(size.width, frameTopBottomPx))
    // Left bar
    drawRect(brush = woodBrush, topLeft = Offset.Zero, size = Size(frameSidePx, size.height))
    // Right bar
    drawRect(brush = woodBrush, topLeft = Offset(size.width - frameSidePx, 0f), size = Size(frameSidePx, size.height))

    // Delicate horizontal wood grain striations on top & bottom rails
    for (i in 0..3) {
        val yOffset = (frameTopBottomPx / 4.5f) * (i + 0.6f)
        drawLine(
            color = Color(0x1EFFFFFF),
            start = Offset(frameSidePx * 0.5f, yOffset),
            end = Offset(size.width - frameSidePx * 0.5f, yOffset),
            strokeWidth = 1.1f
        )
        drawLine(
            color = Color(0x28000000),
            start = Offset(frameSidePx * 0.5f, size.height - yOffset),
            end = Offset(size.width - frameSidePx * 0.5f, size.height - yOffset),
            strokeWidth = 1.1f
        )
    }

    // Inner chamfer highlight
    drawRoundRect(
        color = WalnutDark.copy(alpha = 0.72f),
        topLeft = Offset(frameSidePx - 1f, frameTopBottomPx - 1f),
        size = Size(size.width - frameSidePx * 2 + 2f, size.height - frameTopBottomPx * 2 + 2f),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = 2.5f)
    )

    // Subtle outer rim highlight
    drawRoundRect(
        color = Color(0x45F2D8B8),
        topLeft = Offset(2f, 2f),
        size = Size(size.width - 4f, size.height - 4f),
        cornerRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx()),
        style = Stroke(width = 1.8f)
    )
}

private fun DrawScope.drawBrassCorners(totalSize: Size) {
    val screwRadius = 3.2.dp.toPx()
    val inset = 7.dp.toPx()
    val points = listOf(
        Offset(inset, inset),
        Offset(totalSize.width - inset, inset),
        Offset(inset, totalSize.height - inset),
        Offset(totalSize.width - inset, totalSize.height - inset)
    )
    points.forEach { pt ->
        drawCircle(color = BrassDark, radius = screwRadius + 0.8f, center = pt)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BrassLight, BrassMid, BrassDark),
                center = Offset(pt.x - 1.5f, pt.y - 1.5f),
                radius = screwRadius * 1.6f
            ),
            radius = screwRadius,
            center = pt
        )
        drawLine(
            color = WalnutDark.copy(alpha = 0.65f),
            start = Offset(pt.x - screwRadius * 0.55f, pt.y),
            end = Offset(pt.x + screwRadius * 0.55f, pt.y),
            strokeWidth = 1.1f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Draws a sculpted biconical Soroban bead with crisp 3D lacquer lighting,
 * subtle shadow, active brass-gold sheen, and optional pulsing guide ring.
 */
private fun DrawScope.drawSorobanBead(
    centerX: Float,
    topY: Float,
    width: Float,
    height: Float,
    isHeaven: Boolean,
    isActive: Boolean,
    isGuideTarget: Boolean,
    guidePulse: Float
) {
    val halfW = width * 0.5f
    val collarHalfW = width * 0.24f
    val midY = topY + height * 0.5f
    val bottomY = topY + height
    val padY = 1.2f

    // Build biconical diamond/trapezoid Soroban profile
    val beadPath = Path().apply {
        moveTo(centerX - collarHalfW, topY + padY)
        lineTo(centerX + collarHalfW, topY + padY)
        lineTo(centerX + halfW, midY - height * 0.08f)
        lineTo(centerX + halfW, midY + height * 0.08f)
        lineTo(centerX + collarHalfW, bottomY - padY)
        lineTo(centerX - collarHalfW, bottomY - padY)
        lineTo(centerX - halfW, midY + height * 0.08f)
        lineTo(centerX - halfW, midY - height * 0.08f)
        close()
    }

    // Soft cast shadow directly beneath the bead
    val shadowPath = Path().apply {
        moveTo(centerX - collarHalfW, topY + padY + 4.5f)
        lineTo(centerX + collarHalfW, topY + padY + 4.5f)
        lineTo(centerX + halfW + 1.5f, midY + 4f)
        lineTo(centerX + collarHalfW, bottomY + 3.5f)
        lineTo(centerX - collarHalfW, bottomY + 3.5f)
        lineTo(centerX - halfW - 1.5f, midY + 4f)
        close()
    }
    drawPath(shadowPath, color = WalnutDark.copy(alpha = 0.22f))

    // Palette selection based on bead type and active/inactive state
    val (cLight, cMain, cDark) = when {
        isHeaven && isActive -> Triple(HeavenActiveLight, HeavenActiveMain, HeavenActiveDark)
        isHeaven && !isActive -> Triple(HeavenInactiveLight, HeavenInactiveMain, HeavenInactiveDark)
        !isHeaven && isActive -> Triple(EarthActiveLight, EarthActiveMain, EarthActiveDark)
        else -> Triple(EarthInactiveLight, EarthInactiveMain, EarthInactiveDark)
    }

    // Primary faceted body fill
    drawPath(
        path = beadPath,
        brush = Brush.verticalGradient(
            colors = listOf(cLight, cMain, cDark),
            startY = topY,
            endY = bottomY
        )
    )

    // Upper bevel highlight facet for genuine 3D feel
    val topFacet = Path().apply {
        moveTo(centerX - collarHalfW, topY + padY)
        lineTo(centerX + collarHalfW, topY + padY)
        lineTo(centerX + halfW * 0.94f, midY)
        lineTo(centerX - halfW * 0.94f, midY)
        close()
    }
    drawPath(
        path = topFacet,
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = if (isActive) 0.36f else 0.18f),
                Color.White.copy(alpha = 0.04f)
            ),
            startX = centerX - halfW,
            endX = centerX + halfW
        )
    )

    // Crisp equatorial ridge line (classic Soroban sharp center seam)
    drawLine(
        color = Color.White.copy(alpha = if (isActive) 0.55f else 0.28f),
        start = Offset(centerX - halfW + 2f, midY),
        end = Offset(centerX + halfW - 2f, midY),
        strokeWidth = 1.4f,
        cap = StrokeCap.Round
    )

    // Crisp specular gleam on top-left shoulder
    drawLine(
        color = Color.White.copy(alpha = if (isActive) 0.62f else 0.30f),
        start = Offset(centerX - collarHalfW * 0.72f, topY + height * 0.18f),
        end = Offset(centerX - halfW * 0.52f, midY - height * 0.12f),
        strokeWidth = 2.1f,
        cap = StrokeCap.Round
    )

    // Outline: golden highlight ring if active or pulsing amber ring if Learning Guide target
    val outlineColor = when {
        isGuideTarget -> AmberHighlight.copy(alpha = guidePulse)
        isActive -> BrassLight.copy(alpha = 0.85f)
        else -> WalnutDark.copy(alpha = 0.38f)
    }
    val outlineWidth = when {
        isGuideTarget -> 3.0f
        isActive -> 2.0f
        else -> 1.1f
    }
    drawPath(
        path = beadPath,
        color = outlineColor,
        style = Stroke(width = outlineWidth)
    )

    // Tiny bright amber badge dot inside target bead during Step-by-Step Guide
    if (isGuideTarget) {
        drawCircle(
            color = AmberGlowSoft.copy(alpha = guidePulse),
            radius = height * 0.22f,
            center = Offset(centerX, midY)
        )
        drawCircle(
            color = IvoryDot.copy(alpha = guidePulse),
            radius = height * 0.11f,
            center = Offset(centerX, midY)
        )
    }
}
