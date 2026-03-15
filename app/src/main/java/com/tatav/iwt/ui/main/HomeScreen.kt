package com.tatav.iwt.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tatav.iwt.BuildConfig
import com.tatav.iwt.IntegrityManager
import com.tatav.iwt.WorkoutViewModel
import com.tatav.iwt.data.WorkoutDatabaseProvider
import com.tatav.iwt.data.WorkoutHistoryRepository
import com.tatav.iwt.data.WorkoutHistoryViewModel
import com.tatav.iwt.data.WorkoutHistoryViewModelFactory
import com.tatav.iwt.ui.history.WorkoutHistoryScreen
import com.tatav.iwt.ui.info.InfoScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: WorkoutViewModel,
    integrityManager: IntegrityManager,
    onRequestNotificationPermission: (() -> Unit)? = null,
    onShowSettings: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(1) } // 0 = History, 1 = Workout, 2 = Info
    val context = LocalContext.current
    val db = remember { WorkoutDatabaseProvider.getDatabase(context) }
    val repo = remember { WorkoutHistoryRepository(db.workoutSessionDao(), db.userSettingsDao()) }
    val historyViewModel: WorkoutHistoryViewModel = viewModel(factory = WorkoutHistoryViewModelFactory(repo))

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "IWT",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            )
                        }
                        Column {
                            Text(
                                text = "IWT - Interval Walking Training",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onShowSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text("History") },
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 }
                )
                NavigationBarItem(
                    icon = {
                        Icon(
                            Icons.Default.FitnessCenter,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                    },
                    label = {
                        Text(
                            "Workout",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Info, contentDescription = null) },
                    label = { Text("Info") },
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> WorkoutHistoryScreen(
                    viewModel = historyViewModel,
                    onBack = { },
                    embeddedInTabs = true
                )
                1 -> MainScreen(
                    viewModel = viewModel,
                    integrityManager = integrityManager,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onShowInfo = { },
                    onShowSettings = onShowSettings,
                    onShowHistory = { },
                    hideTopBar = true
                )
                2 -> InfoScreen(onBack = { }, embeddedInTabs = true)
            }
        }
    }
}

