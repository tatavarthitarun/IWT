package com.tatav.iwt.ui.info

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.BuildConfig
import com.tatav.iwt.ui.components.ExpandableInfoCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About & Info", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Scrollable content area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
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
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Info Cards
                ExpandableInfoCard(
                    icon = Icons.Default.Info,
                    title = "What is IWT?",
                    content = """Interval Walking Training (IWT), often called the "Japanese Walking Method," is a structured fitness technique that alternates between 3 minutes of brisk walking (high intensity) and 3 minutes of slow walking (low intensity).

How to Perform the IWT Technique
The standard protocol developed by Dr. Hiroshi Nose at Shinshu University involves these steps:

• Warm-up: Start with 3–5 minutes of slow walking to loosen joints and prepare your muscles.

• Brisk Interval (3 minutes): Walk at roughly 70% of your maximum effort. Use the "Talk Test"—you should be breathing heavily enough that holding a full conversation is difficult, but you can still speak in brief sentences. Maintain a tall posture, swing your arms vigorously from the shoulders, and take longer strides than usual.

• Slow Interval (3 minutes): Slow down to about 40% of your maximum effort—a relaxed, comfortable stroll.

• Repeat: Complete 5 cycles for a total of 30 minutes of interval training.

• Cool-down: Finish with 3–5 minutes of slow walking and light stretching.

Core Principles for Best Results
• Frequency: Aim for 4 or more days per week to see significant improvements in aerobic capacity and muscle strength.

• Intensity over Steps: Unlike the traditional 10,000-step goal, IWT focuses on the intensity of the walk. Research shows it can be more effective for heart health and blood sugar control than walking at a steady moderate pace.

• Sustainability: If 30 minutes is too much initially, you can break it into three 10-minute sessions throughout the day.

Key Benefits
• Heart & Metabolic Health: Proven to lower blood pressure, improve insulin sensitivity, and boost VO2 max (aerobic fitness).

• Physical Strength: Specifically targets lower body strength, including the glutes, hamstrings, and quads.

• Mental Well-being: Shown to reduce depression scores and improve sleep quality and mood.

Getting Started
Consult your doctor before starting any new exercise routine, especially if you have pre-existing health conditions. Find a comfortable pace, be consistent, and adjust intensity as your fitness improves."""
                )
                ExpandableInfoCard(
                    icon = Icons.Default.Lock,
                    title = "Privacy Policy",
                    content = "Our app respects your privacy. We do not collect, store, or share any personal information. All data is kept locally on your device."
                )
                ExpandableInfoCard(
                    icon = Icons.Default.Build,
                    title = "Terms and Conditions",
                    content = "By using this app, you agree to use it at your own risk. We are not responsible for any injuries or health issues that may occur during your workout. Always consult with a healthcare professional before starting any new exercise program."
                )
                ExpandableInfoCard(
                    icon = Icons.Default.Vibration,
                    title = "Haptic Feedback",
                    content = "The app uses haptic feedback (vibrations) to guide your workout. Single vibration indicates workout start/end, while double vibration indicates activity transitions (slow to fast walking or vice versa)."
                )
                ExpandableInfoCard(
                    icon = Icons.Default.Info,
                    title = "Disclaimer",
                    content = "This app provides interval walking training guidance. Always consult with a healthcare professional before starting any new exercise program. The workout timing and intervals are designed for general fitness purposes."
                )
                ExpandableInfoCard(
                    icon = Icons.Default.Info,
                    title = "Home Screen Widget",
                    content = "Add the IWT Workout widget to your home screen for quick access:\n\n1. Long press on your home screen\n2. Tap 'Widgets' or 'Add Widget'\n3. Find 'IWT Workout' in the widget list\n4. Drag and drop it to your home screen\n\nThe widget shows your current workout timer, activity (Walk Slow/Fast), and provides start/pause controls. Tap the widget to open the app."
                )

                // Contact Email Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                "Contact Us",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "tatavarthitarun@gmail.com",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // Fixed feedback section at bottom
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showFeedbackDialog = true }
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            "Send Feedback",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Have suggestions or issues? Let us know!",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Feedback Dialog
            if (showFeedbackDialog) {
                AlertDialog(
                    onDismissRequest = { showFeedbackDialog = false },
                    title = { Text("Send Feedback") },
                    text = {
                        Column {
                            Text("We value your feedback! Please describe your suggestion, issue, or comment below.")
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = feedbackText,
                                onValueChange = { feedbackText = it },
                                label = { Text("Your feedback") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                singleLine = false,
                                maxLines = 5
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "message/rfc822"
                                    putExtra(
                                        Intent.EXTRA_EMAIL,
                                        arrayOf("tatavarthitarun@gmail.com")
                                    )
                                    putExtra(Intent.EXTRA_SUBJECT, "IWT App Feedback")
                                    putExtra(Intent.EXTRA_TEXT, feedbackText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Send Feedback"))
                                showFeedbackDialog = false
                                feedbackText = ""
                            },
                            enabled = feedbackText.isNotBlank()
                        ) { Text("Send") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showFeedbackDialog = false }) { Text("Cancel") }
                    }
                )
            }
        }
    }
} 