package com.tatav.iwt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tatav.iwt.UserStats

@Composable
fun StreakCard(userStats: UserStats, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Your Progress",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Daily Streak
                    StatItem(
                        icon = "🔥",
                        value = userStats.dailyStreak.toString(),
                        label = "Day Streak",
                        color = if (userStats.dailyStreak >= 7) Color(0xFFFF6B35) else MaterialTheme.colorScheme.primary
                    )

                    // Weekly Streak
                    StatItem(
                        icon = "📅",
                        value = userStats.weeklyStreak.toString(),
                        label = "Week Streak",
                        color = if (userStats.weeklyStreak >= 4) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary
                    )

                    // Total Workouts
                    StatItem(
                        icon = "💪",
                        value = userStats.totalWorkouts.toString(),
                        label = "Total",
                        color = if (userStats.totalWorkouts >= 50) Color(0xFF9C27B0) else MaterialTheme.colorScheme.primary
                    )
                }

                // Show recent achievements
                if (userStats.achievements.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Recent Achievements",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val achievementsList = userStats.achievements.toList()
                        val lastAchievements =
                            if (achievementsList.size > 3) achievementsList.takeLast(3) else achievementsList
                        items(lastAchievements) { achievement ->
                            AchievementBadge(achievement = achievement)
                        }
                    }
                }
            }
        }
    }
}


