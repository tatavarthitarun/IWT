package com.tatav.iwt.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tatav.iwt.R
import com.tatav.iwt.AppSettings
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

    val infiniteTransition = rememberInfiniteTransition(label = "workout")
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
    val progressDesc = stringResource(
        R.string.a11y_workout_progress,
        (currentPhaseIndex + 1).coerceAtLeast(0),
        phases.size,
        nextPhaseName.ifEmpty { "—" }
    )
    val progress = if (phases.isNotEmpty()) {
        val currentPhaseData = phases.getOrNull(currentPhaseIndex)
        if (currentPhaseData != null) {
            val (start, end, _) = currentPhaseData
            val phaseProgress = (currentTime - start).toFloat() / (end - start)
            (currentPhaseIndex + phaseProgress) / phases.size
        } else 0f
    } else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = progressDesc
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Top row: Current Phase (label + icon + name) | Phase time + "Phase Left" (match HTML)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = "CURRENT PHASE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = PhaseConfig.emojiFor(currentPhase).ifEmpty { "⏱️" },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = currentPhase,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = PhaseConfig.colorFor(currentPhase)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${timeInCurrentPhase / 60}:${String.format("%02d", timeInCurrentPhase % 60)}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Phase Left",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Progress bar (HTML: h-3 rounded-full)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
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
                        .clip(RoundedCornerShape(6.dp))
                )
                if (uiState.workoutState == WorkoutState.RUNNING) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        PhaseConfig.colorFor(currentPhase).copy(alpha = glowAnimation * 0.2f),
                                        androidx.compose.ui.graphics.Color.Transparent
                                    )
                                )
                            )
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Next: X | Phase N of M (match HTML)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (nextPhaseName.isNotEmpty()) "Next: $nextPhaseName" else "—",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Phase ${currentPhaseIndex + 1} of ${phases.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}