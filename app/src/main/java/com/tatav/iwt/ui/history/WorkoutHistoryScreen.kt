package com.tatav.iwt.ui.history

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.tatav.iwt.R
import com.tatav.iwt.data.WorkoutHistoryViewModel
import com.tatav.iwt.data.WorkoutSession
import com.tatav.iwt.ui.theme.IWTShapes
import com.tatav.iwt.ui.theme.StitchSuccess
import com.tatav.iwt.ui.theme.StitchWarning
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.core.graphics.toColorInt
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutHistoryScreen(
    viewModel: WorkoutHistoryViewModel,
    onBack: () -> Unit,
    embeddedInTabs: Boolean = false
) {
    val sessions by viewModel.sessions.collectAsState()
    var selectedSession by remember { mutableStateOf<WorkoutSession?>(null) }
    var showDeleteDialog by remember { mutableStateOf<WorkoutSession?>(null) }
    
    LaunchedEffect(Unit) { viewModel.loadHistory() }
    
    Scaffold(
        topBar = if (embeddedInTabs) { {} } else {
            {
                TopAppBar(
                    title = { Text("Workout History") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.a11y_back))
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(modifier = Modifier.padding(innerPadding)) {
            item {
                SummaryBlock(sessions = sessions)
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "RECENT SESSIONS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            items(
                items = sessions,
                key = { it.id }
            ) { session ->
                WorkoutHistoryItem(
                    session = session,
                    onLongPress = { showDeleteDialog = session },
                    onClick = { selectedSession = session }
                )
            }
        }
    }
    
    // Delete confirmation dialog
    showDeleteDialog?.let { session ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Delete Workout") },
            text = { Text("Are you sure you want to delete this workout? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSession(session)
                        showDeleteDialog = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }
    
    // Workout details dialog
    selectedSession?.let { session ->
        WorkoutDetailsDialog(
            session = session,
            onDismiss = { selectedSession = null }
        )
    }
}

@Composable
private fun SummaryBlock(sessions: List<WorkoutSession>) {
    val totalWorkouts = sessions.size
    val totalMinutes = sessions.sumOf { it.durationMinutes }
    val totalTimeText = if (totalMinutes >= 60) {
        "%.1fh".format(totalMinutes / 60.0)
    } else {
        "$totalMinutes min"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SummaryCard(
            label = "TOTAL WORKOUTS",
            value = "$totalWorkouts",
            modifier = Modifier.weight(1f)
        )
        SummaryCard(
            label = "TOTAL TIME",
            value = totalTimeText,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = primary.copy(alpha = 0.1f)
        ),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun WorkoutHistoryItem(
    session: WorkoutSession,
    onLongPress: () -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val isCompletedWorkout = session.notes?.contains("Workout completed") == true

    LaunchedEffect(session) {
        Log.d("WorkoutHistory", "Session: ${session.durationMinutes} min, completed: $isCompletedWorkout, notes: ${session.notes}")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongPress() }
                )
            },
        shape = IWTShapes.cardSmall,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            // (1) Full workout completed + green check at top if completed
            if (isCompletedWorkout) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = stringResource(R.string.a11y_completed),
                        tint = StitchSuccess,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Full workout completed",
                        style = MaterialTheme.typography.bodySmall,
                        color = StitchSuccess,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            // (2) Date (bold) and (6) share button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())
                        .format(Date(session.timestamp)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (isCompletedWorkout) {
                    IconButton(
                        onClick = { shareWorkoutToSocialMedia(context, session) }
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = stringResource(R.string.a11y_share_workout),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // (3) Duration and intervals with schedule/layers icons
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${session.durationMinutes} minutes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Repeat,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${session.intervals.size} intervals",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // (4) Notes below if any
            session.notes?.let { notes ->
                if (notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // (5) Streak/achievement row if present
            session.streakInfo?.let { streakInfo ->
                if (streakInfo.dailyStreak > 0 || streakInfo.achievements.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.LocalFireDepartment,
                            contentDescription = stringResource(R.string.a11y_streak),
                            tint = StitchWarning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${streakInfo.dailyStreak} day streak",
                            style = MaterialTheme.typography.bodySmall,
                            color = StitchWarning
                        )
                        if (streakInfo.achievements.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "🏆 ${streakInfo.achievements.first()}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkoutDetailsDialog(
    session: WorkoutSession,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isCompletedWorkout = session.notes?.contains("Workout completed") == true
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Workout Details")
        },
        text = {
            Column {
                Text(
                    text = SimpleDateFormat("EEEE, MMMM dd, yyyy 'at' HH:mm", Locale.getDefault())
                        .format(Date(session.timestamp)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                DetailRow("Duration", "${session.durationMinutes} minutes")
                DetailRow("Total Intervals", "${session.intervals.size}")
                
                val fastIntervals = session.intervals.count { it.type == "Fast" }
                val slowIntervals = session.intervals.count { it.type == "Slow" }
                DetailRow("Fast Intervals", "$fastIntervals")
                DetailRow("Slow Intervals", "$slowIntervals")
                
                val totalFastTime = session.intervals.filter { it.type == "Fast" }.sumOf { it.durationSeconds }
                val totalSlowTime = session.intervals.filter { it.type == "Slow" }.sumOf { it.durationSeconds }
                DetailRow("Fast Walking Time", "${totalFastTime / 60} min ${totalFastTime % 60} sec")
                DetailRow("Slow Walking Time", "${totalSlowTime / 60} min ${totalSlowTime % 60} sec")
                
                session.notes?.let { notes ->
                    if (notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Notes:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                
                session.streakInfo?.let { streakInfo ->
                    if (streakInfo.dailyStreak > 0 || streakInfo.achievements.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = IWTShapes.cardSmall,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Achievements",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                DetailRow("Daily Streak", "${streakInfo.dailyStreak} days")
                                DetailRow("Weekly Streak", "${streakInfo.weeklyStreak} weeks")
                                if (streakInfo.achievements.isNotEmpty()) {
                                    DetailRow("Unlocked", streakInfo.achievements.joinToString(", "))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isCompletedWorkout) {
                Button(
                    onClick = {
                        shareWorkoutToSocialMedia(context, session)
                        onDismiss()
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = stringResource(R.string.a11y_share_workout))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

fun shareWorkoutToSocialMedia(context: Context, session: WorkoutSession) {
    try {
        // Generate the workout completion image
        val bitmap = generateWorkoutCompletionImage(session)
        
        // Save the bitmap to a file
        val imageFile = File(context.cacheDir, "workout_completion_${System.currentTimeMillis()}.png")
        val outputStream = FileOutputStream(imageFile)
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        outputStream.close()
        
        // Get the content URI for the file
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
        
        // Create share intent with image
        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_TEXT, "Just completed my IWT workout! 💪 #IWT #IntervalWalkingTraining #Fitness")
            type = "image/png"
            clipData = ClipData.newUri(context.contentResolver, "IWT", contentUri) // gives the chooser preview access
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        
        val chooserIntent = Intent.createChooser(shareIntent, "Share your workout")
        context.startActivity(chooserIntent)
        
    } catch (e: Exception) {
        Log.e("WorkoutShare", "Error sharing workout image", e)
        // Fallback to text sharing if image generation fails
        shareWorkoutAsText(context, session)
    }
}

private fun shareWorkoutAsText(context: Context, session: WorkoutSession) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    
    val shareText = buildString {
        append("🏃‍♂️ Just completed my IWT workout!\n\n")
        append("📅 Date: ${dateFormat.format(Date(session.timestamp))}\n")
        append("⏱️ Duration: ${session.durationMinutes} minutes\n")
        append("🔄 Intervals: ${session.intervals.size}\n")
        
        val fastIntervals = session.intervals.count { it.type == "Fast" }
        val slowIntervals = session.intervals.count { it.type == "Slow" }
        append("⚡ Fast intervals: $fastIntervals\n")
        append("🚶 Slow intervals: $slowIntervals\n")
        
        session.streakInfo?.let { streakInfo ->
            if (streakInfo.dailyStreak > 0) {
                append("🔥 Day streak: ${streakInfo.dailyStreak} days\n")
            }
            if (streakInfo.achievements.isNotEmpty()) {
                append("🏆 Achievement: ${streakInfo.achievements.first()}\n")
            }
        }
        
        append("\n#IWT #IntervalWalkingTraining #Fitness #Health")
    }
    
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, shareText)
        type = "text/plain"
    }
    
    val shareIntent = Intent.createChooser(sendIntent, "Share your workout")
    context.startActivity(shareIntent)
}

private fun generateWorkoutCompletionImage(session: WorkoutSession): Bitmap {
    val size = 1080
    val bitmap = createBitmap(size, size)
    val canvas = Canvas(bitmap)

    // Multi-color gradient background
    val gradient = android.graphics.LinearGradient(
        0f, 0f, size.toFloat(), size.toFloat(),
        intArrayOf(
            "#ffecd2".toColorInt(), // light yellow
            "#fcb69f".toColorInt(), // peach
            "#a1c4fd".toColorInt(), // blue
            "#c2e9fb".toColorInt()  // light blue
        ),
        null,
        android.graphics.Shader.TileMode.CLAMP
    )

    val bgPaint = Paint().apply { shader = gradient }
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

    // Confetti effect (random colored circles)
    val confettiPaint = Paint().apply { isAntiAlias = true }
    val confettiColors = listOf(
        "#FFD700".toColorInt(), // gold
        "#FF69B4".toColorInt(), // pink
        "#00CFFF".toColorInt(), // cyan
        "#FF9800".toColorInt(), // orange
        "#8BC34A".toColorInt()  // green
    )
    val rnd = java.util.Random(session.timestamp)
    repeat(60) {
        confettiPaint.color = confettiColors[rnd.nextInt(confettiColors.size)]
        val x = rnd.nextInt(size)
        val y = rnd.nextInt(size)
        val r = 12 + rnd.nextInt(18)
        canvas.drawCircle(x.toFloat(), y.toFloat(), r.toFloat(), confettiPaint)
    }

    // Large celebratory emoji
    val emojiPaint = Paint().apply {
        textSize = 160f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("🎉", size / 2f, 180f, emojiPaint)

    // 'COMPLETED!' ribbon
    val ribbonPaint = Paint().apply {
        color = "#FF9800".toColorInt()
        isAntiAlias = true
    }
    val ribbonRect = Rect(180, 220, size - 180, 320)
    canvas.drawRoundRect(
        ribbonRect.left.toFloat(), ribbonRect.top.toFloat(),
        ribbonRect.right.toFloat(), ribbonRect.bottom.toFloat(),
        60f, 60f, ribbonPaint
    )
    val ribbonTextPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 60f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("COMPLETED!", size / 2f, 290f, ribbonTextPaint)

    // Clean stats section with simple white card
    val cardRect = Rect(90, 350, size - 90, 750)
    val shadowPaint = Paint()
    shadowPaint.color = "#33000000".toColorInt()
    shadowPaint.setShadowLayer(24f, 0f, 12f, "#33000000".toColorInt())
    canvas.drawRoundRect(
        cardRect.left + 8f, cardRect.top + 16f,
        cardRect.right + 8f, cardRect.bottom + 16f,
        48f, 48f, shadowPaint
    )
    
    val cardPaint = Paint()
    cardPaint.color = android.graphics.Color.WHITE
    cardPaint.isAntiAlias = true
    canvas.drawRoundRect(
        cardRect.left.toFloat(), cardRect.top.toFloat(),
        cardRect.right.toFloat(), cardRect.bottom.toFloat(),
        48f, 48f, cardPaint
    )

    // Clean stats layout
    val statTitlePaint = Paint()
    statTitlePaint.color = "#333333".toColorInt()
    statTitlePaint.textSize = 48f
    statTitlePaint.textAlign = Paint.Align.CENTER
    statTitlePaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    
    val statLabelPaint = Paint()
    statLabelPaint.color = "#666666".toColorInt()
    statLabelPaint.textSize = 32f
    statLabelPaint.textAlign = Paint.Align.CENTER
    
    val yStart = 440f
    val yStep = 90f
    
    // Duration
    canvas.drawText("⏱️", size / 2f - 200f, yStart, statTitlePaint)
    canvas.drawText("${session.durationMinutes} min", size / 2f, yStart, statTitlePaint)
    canvas.drawText("Duration", size / 2f + 200f, yStart, statLabelPaint)
    
    // Intervals
    canvas.drawText("🔄", size / 2f - 200f, yStart + yStep, statTitlePaint)
    canvas.drawText("${session.intervals.size}", size / 2f, yStart + yStep, statTitlePaint)
    canvas.drawText("Intervals", size / 2f + 200f, yStart + yStep, statLabelPaint)
    
    // Fast/Slow
    val fastIntervals = session.intervals.count { it.type == "Fast" }
    val slowIntervals = session.intervals.count { it.type == "Slow" }
    canvas.drawText("⚡", size / 2f - 200f, yStart + 2 * yStep, statTitlePaint)
    canvas.drawText("$fastIntervals", size / 2f, yStart + 2 * yStep, statTitlePaint)
    canvas.drawText("Fast", size / 2f + 200f, yStart + 2 * yStep, statLabelPaint)
    
    canvas.drawText("🚶", size / 2f - 200f, yStart + 3 * yStep, statTitlePaint)
    canvas.drawText("$slowIntervals", size / 2f, yStart + 3 * yStep, statTitlePaint)
    canvas.drawText("Slow", size / 2f + 200f, yStart + 3 * yStep, statLabelPaint)

    // Clean streak section
    session.streakInfo?.let { streakInfo ->
        if (streakInfo.dailyStreak > 0 || streakInfo.achievements.isNotEmpty()) {
            val streakPaint = Paint()
            streakPaint.color = "#FF9800".toColorInt()
            streakPaint.textSize = 52f
            streakPaint.textAlign = Paint.Align.CENTER
            streakPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("🔥 ${streakInfo.dailyStreak} Day Streak", size / 2f, 820f, streakPaint)
            
            // Hashtags below streak
            val hashtagPaint = Paint()
            hashtagPaint.color = "#CCCCCC".toColorInt()
            hashtagPaint.textSize = 28f
            hashtagPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("#IWT #IntervalWalkingTraining", size / 2f, 870f, hashtagPaint)
            
            // Achievement below hashtags
            if (streakInfo.achievements.isNotEmpty()) {
                val achievementPaint = Paint()
                achievementPaint.color = "#FFD700".toColorInt()
                achievementPaint.textSize = 32f
                achievementPaint.textAlign = Paint.Align.CENTER
                achievementPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("🏆 ${streakInfo.achievements.first()}", size / 2f, 920f, achievementPaint)
            }
        }
    }

    // App logo on the top left side
    val appLogoSize = 80
    val appLogoX = 60f
    val appLogoY = 40f
    
    // Draw app logo (using a simple circle with "IWT" text as placeholder)
    val logoBgPaint = Paint().apply {
        color = "#2196F3".toColorInt() // Blue background
        isAntiAlias = true
    }
    canvas.drawCircle(appLogoX + appLogoSize/2f, appLogoY + appLogoSize/2f, appLogoSize/2f, logoBgPaint)
    
    val logoTextPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 32f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("IWT", appLogoX + appLogoSize/2f, appLogoY + appLogoSize/2f + 10, logoTextPaint)
    
    // QR Code on the top right side
    val qrCodeSize = 120
    val qrCodeX = size - qrCodeSize - 40
    val qrCodeY = 20
    val playStoreUrl = "https://play.google.com/store/apps/details?id=com.tatav.iwt&pcampaignid=web_share"
    val qrCodeBitmap = generateQRCode(playStoreUrl, qrCodeSize)
    
    // Draw QR code with white background
    val qrBgRect = Rect(qrCodeX - 10, qrCodeY - 10, qrCodeX + qrCodeSize + 10, qrCodeY + qrCodeSize + 10)
    val qrBgPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        isAntiAlias = true
    }
    canvas.drawRoundRect(
        qrBgRect.left.toFloat(), qrBgRect.top.toFloat(),
        qrBgRect.right.toFloat(), qrBgRect.bottom.toFloat(),
        20f, 20f, qrBgPaint
    )
    canvas.drawBitmap(qrCodeBitmap, qrCodeX.toFloat(), qrCodeY.toFloat(), null)

    return bitmap
}

private fun generateQRCode(content: String, size: Int): Bitmap {
    val hints = HashMap<EncodeHintType, Any>().apply {
        put(EncodeHintType.CHARACTER_SET, "UTF-8")
        put(EncodeHintType.MARGIN, 1)
    }
    
    val bits = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
    val bitmap = createBitmap(size, size)
    
    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap[x, y] =
                if (bits[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
    }
    
    return bitmap
} 