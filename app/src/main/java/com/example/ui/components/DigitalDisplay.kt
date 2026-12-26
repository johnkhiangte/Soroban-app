package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.RodBreakdownItem
import com.example.domain.SorobanMath
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.EarthActiveMain
import com.example.ui.theme.HeavenActiveMain
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DigitalDisplay(
    formattedValue: String,
    currentValue: Long,
    rodCount: Int,
    breakdown: List<RodBreakdownItem>,
    showBreakdown: Boolean,
    highlightedRodIndex: Int?,
    onToggleBreakdown: () -> Unit,
    onRodCountChange: (Int) -> Unit,
    onBreakdownRodClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(currentValue) {
        popScale.snapTo(1.045f)
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
        )
    }

    val valueFontSize = when {
        formattedValue.length <= 5 -> 44.sp
        formattedValue.length <= 7 -> 38.sp
        formattedValue.length <= 9 -> 32.sp
        else -> 27.sp
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("digital_display_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top micro-row: caption + rod count toggle (5 / 7 / 9)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CURRENT VALUE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(5, 7, 9).forEach { count ->
                        val selected = rodCount == count
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable { onRodCountChange(count) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("rod_count_$count")
                                .semantics {
                                    contentDescription = "Use $count abacus rods"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${count}R",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Prominent calculated number
            Text(
                text = formattedValue,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = valueFontSize,
                    lineHeight = (valueFontSize.value + 6f).sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (currentValue == 0L) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .scale(popScale.value)
                    .testTag("digital_value_text")
                    .semantics {
                        contentDescription = "Current abacus value is $formattedValue"
                    }
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Toggleable place-value breakdown button
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(
                        if (showBreakdown) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable { onToggleBreakdown() }
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("breakdown_toggle_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Functions,
                    contentDescription = null,
                    tint = if (showBreakdown) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (showBreakdown) "Hide place-value breakdown" else "Show place-value breakdown",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    color = if (showBreakdown) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = if (showBreakdown) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = if (showBreakdown) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = showBreakdown,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val activeItems = breakdown.filter { it.digit > 0 }
                    if (activeItems.isEmpty()) {
                        Text(
                            text = "All beads are resting away from the bar (0 total).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        // Expanded equation line: e.g. 1,000 + 200 + 30 + 4
                        val equation = activeItems.joinToString(" + ") {
                            SorobanMath.formatNumber(it.contribution)
                        }
                        Text(
                            text = equation,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(bottom = 8.dp)
                                .testTag("breakdown_equation_text")
                        )

                        // Interactive place-value chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            activeItems.forEach { item ->
                                val isHighlighted = item.rodIndex == highlightedRodIndex
                                val parts = buildString {
                                    if (item.heavenActive) append("5")
                                    if (item.heavenActive && item.activeLowerCount > 0) append("+")
                                    if (item.activeLowerCount > 0) append("${item.activeLowerCount}")
                                }
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isHighlighted) AmberHighlight.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .border(
                                            1.dp,
                                            if (isHighlighted) AmberHighlight else MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onBreakdownRodClick(item.rodIndex) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("breakdown_chip_${item.rodIndex}"),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = item.metadata.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = SorobanMath.formatNumber(item.contribution),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        ),
                                        color = if (item.heavenActive) HeavenActiveMain else EarthActiveMain
                                    )
                                    Text(
                                        text = "($parts)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
