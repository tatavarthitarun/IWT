package com.tatav.iwt.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState

@Composable
fun OnboardingScreen(onGetStarted: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()

    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                when (page) {
                    0 -> OnboardingPageIntervalWalking()
                    1 -> OnboardingPageAppFeatures()
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            // Custom page indicator
            Row(
                modifier = Modifier.padding(8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(2) { index ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(8.dp)
                            .background(
                                color = if (pagerState.currentPage == index)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = CircleShape
                            )
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (pagerState.currentPage > 0) {
                    TextButton(onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    }) { Text("Back") }
                } else {
                    Spacer(modifier = Modifier.width(64.dp))
                }
                if (pagerState.currentPage < 1) {
                    Button(onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }) { Text("Next") }
                } else {
                    Button(onClick = onGetStarted) {
                        Text(
                            "Get Started",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingPageIntervalWalking() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "What is IWT? (Interval Walking Training)",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "IWT is a Japanese walking technique that alternates 3 minutes of brisk walking (about 70% effort) with 3 minutes of slow walking (about 40% effort). Repeat this cycle for 30 minutes or more.\n\nBenefits include improved fitness, muscle strength, blood sugar control, and reduced blood pressure. IWT is accessible for all fitness levels and can be adapted to your needs!\n\nHow to get started:\n1. Consult your doctor if you have health conditions.\n2. Start at a comfortable pace.\n3. Be consistent for best results.\n4. Gradually increase intensity as you improve.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text("🚶‍♂️ ➡️ 🏃 ➡️ 🚶‍♂️", fontSize = 32.sp)
    }
}

@Composable
fun OnboardingPageAppFeatures() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "IWT",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Welcome to IWT - Interval Walking Training!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "IWT (Interval Walking Training) is a simple, effective way to boost fitness and health by alternating fast and slow walking. Suitable for all levels!",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        FeatureHighlight(
            icon = "🔥",
            title = "Streaks & Achievements",
            desc = "Stay motivated with daily streaks and unlock badges as you progress!"
        )
        FeatureHighlight(
            icon = "🏃",
            title = "Easy Workouts",
            desc = "Start, pause, and track your interval walks with a single tap."
        )
        FeatureHighlight(
            icon = "📱",
            title = "Home Screen Widget",
            desc = "Control your workout and view progress right from your home screen."
        )
        FeatureHighlight(
            icon = "⚙️",
            title = "Personalized Settings",
            desc = "Customize your workout duration, theme, and more."
        )
    }
}

@Composable
fun FeatureHighlight(icon: String, title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(icon, fontSize = 24.sp, modifier = Modifier.padding(end = 12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
} 