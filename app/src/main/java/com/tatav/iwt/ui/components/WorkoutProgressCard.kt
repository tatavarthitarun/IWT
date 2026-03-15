package com.tatav.iwt.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tatav.iwt.AppSettings
import com.tatav.iwt.ui.theme.IWTShapes
import com.tatav.iwt.ui.theme.PhaseConfig
import com.tatav.iwt.WorkoutState
import com.tatav.iwt.WorkoutUiState

@Composable
fun WorkoutProgressCard(uiState: WorkoutUiState, settings: AppSettings) {
    val totalDuration = settings.workoutDuration * 60
    val currentTime = totalDuration - uiState.timeRemaining
    val includeWarmUp = settings.includeWarmUp
    val includeCoolDown = settings.includeCoolDown

    // Build phases list dynamically
    val phases = buildList {
        var start = 0
        if (includeWarmUp) {
            add(Triple(start, start + 3 * 60, "Warm Up"))
            start += 3 * 60
        }
        val interval = 3 * 60 // 3 minutes in seconds
        val maxIntervals = (settings.workoutDuration * 60 -
                (if (includeWarmUp) 3 * 60 else 0) -
                (if (includeCoolDown) 3 * 60 else 0)) / interval
        repeat(maxIntervals.toInt()) { index ->
            val phaseName = if (index % 2 == 0) "Slow Walk" else "Fast Walk"
            add(Triple(start, start + interval, phaseName))
            start += interval
        }
        if (includeCoolDown) {
            add(Triple(start, start + 3 * 60, "Cool Down"))
        }
    }

    val currentPhaseIndex = phases.indexOfFirst { (start, end, _) -> currentTime in start until end }
    val currentPhase = phases.getOrNull(currentPhaseIndex)?.third ?: ""
    val currentPhaseData = phases.getOrNull(currentPhaseIndex)

    // Calculate time remaining in current phase
    val timeInCurrentPhase = if (currentPhaseData != null) {
        val (start, end, _) = currentPhaseData
        end - currentTime
    } else 0

    // Animated values
    val infiniteTransition = rememberInfiniteTransition(label = "workout")
    val pulseAnimation by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val glowAnimation by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    val nextPhaseName = phases.getOrNull(currentPhaseIndex + 1)?.third ?: ""

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = IWTShapes.cardMedium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                        )
                    )
                )
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Current Phase Display
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .scale(if (uiState.workoutState == WorkoutState.RUNNING) pulseAnimation else 1f)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        PhaseConfig.colorFor(currentPhase).copy(alpha = 0.3f),
                                        PhaseConfig.colorFor(currentPhase).copy(alpha = 0.1f)
                                    )
                                ),
                                shape = IWTShapes.cardLarge
                            )
                            .border(
                                width = 3.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        PhaseConfig.colorFor(currentPhase),
                                        PhaseConfig.colorFor(currentPhase).copy(alpha = 0.6f)
                                    )
                                ),
                                shape = IWTShapes.cardLarge
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = PhaseConfig.emojiFor(currentPhase).ifEmpty { "⏱️" },
                            style = MaterialTheme.typography.headlineLarge
                        )
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    Column {
                        Text(
                            text = "Current Phase",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = currentPhase,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = PhaseConfig.colorFor(currentPhase)
                        )
                        // Time left in phase: big X:XX + "Phase Left"
                        if (uiState.workoutState == WorkoutState.RUNNING && timeInCurrentPhase > 0) {
                            Text(
                                text = "${timeInCurrentPhase / 60}:${String.format("%02d", timeInCurrentPhase % 60)}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PhaseConfig.colorFor(currentPhase),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Phase Left",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        // Phase description
                        Text(
                            text = PhaseConfig.descriptionFor(currentPhase).ifEmpty { "Stay focused" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Next: [next phase name] and Step N of M
                if (nextPhaseName.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Next: $nextPhaseName",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Phase ${currentPhaseIndex + 1} of ${phases.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Overall Progress Section (horizontal bar + Phase N of M is above with Next)
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Workout Progress",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Enhanced Progress Bar with glow effect
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                    )
                                )
                            )
                    ) {
                        // Progress fill with gradient
                        val progress = if (phases.isNotEmpty()) {
                            val currentPhaseData = phases.getOrNull(currentPhaseIndex)
                            if (currentPhaseData != null) {
                                val (start, end, _) = currentPhaseData
                                val phaseProgress = (currentTime - start).toFloat() / (end - start)
                                (currentPhaseIndex + phaseProgress) / phases.size
                            } else 0f
                        } else 0f

                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            PhaseConfig.colorFor(currentPhase),
                                            PhaseConfig.colorFor(currentPhase).copy(alpha = 0.7f)
                                        )
                                    )
                                )
                                .clip(RoundedCornerShape(8.dp))
                        )

                        // Glow effect for active workouts
                        if (uiState.workoutState == WorkoutState.RUNNING) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progress)
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                PhaseConfig.colorFor(currentPhase).copy(alpha = glowAnimation * 0.3f),
                                                androidx.compose.ui.graphics.Color.Transparent
                                            )
                                        )
                                    )
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Progress percentage
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "0%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${((currentTime * 100) / totalDuration)}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PhaseConfig.colorFor(currentPhase),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "100%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}