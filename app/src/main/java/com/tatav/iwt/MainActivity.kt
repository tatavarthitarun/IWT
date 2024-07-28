package com.tatav.iwt

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private lateinit var viewModel: WorkoutViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        viewModel = WorkoutViewModel(::speak)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    WorkoutScreen(viewModel)
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                // Handle language not supported
            }
        } else {
            // Handle TTS initialization failure
        }
    }

    private fun speak(text: String) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onDestroy() {
        tts.stop()
        tts.shutdown()
        super.onDestroy()
    }
}

data class WorkoutUiState(
    val workoutState: WorkoutState = WorkoutState.IDLE,
    val timeRemaining: Int = 30 * 60,
    val currentActivity: String = "Get Ready",
    val steps: Int = 0,
    val caloriesBurned: Int = 0,
    val motivationalQuote: String = "Ready to start your journey!"
)

class WorkoutViewModel(private val speak: (String) -> Unit) : ViewModel() {
    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private val motivationalQuotes = listOf(
        "Every step counts!",
        "You're doing great, keep it up!",
        "Stay strong, you've got this!",
        "Believe in yourself!",
        "Pain is temporary, achievement is forever!"
    )

    fun startWorkout() {
        _uiState.update { it.copy(workoutState = WorkoutState.RUNNING, currentActivity = "Walk Slow") }
        speak("Workout Started, Walk Slow")
        startTimer()
    }

    fun pauseWorkout() {
        _uiState.update { it.copy(workoutState = WorkoutState.PAUSED) }
        timerJob?.cancel()
    }

    fun resumeWorkout() {
        _uiState.update { it.copy(workoutState = WorkoutState.RUNNING) }
        startTimer()
    }

    fun resetWorkout() {
        timerJob?.cancel()
        _uiState.value = WorkoutUiState()
    }


    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            try {
                flow {
                    while (_uiState.value.timeRemaining > 0 && _uiState.value.workoutState == WorkoutState.RUNNING) {
                        emit(Unit)
                        delay(1000)
                    }
                }.collect {
                    _uiState.update { state ->
                        val newTimeRemaining = state.timeRemaining - 1
                        val (newActivity, shouldSpeak) = when (newTimeRemaining) {
                            25 * 60 -> "Walk Fast" to true
                            20 * 60 -> "Walk Slow" to true
                            15 * 60 -> "Walk Fast" to true
                            10 * 60 -> "Walk Slow" to true
                            5 * 60 -> "Walk Fast" to true
                            0 -> "Completed" to true
                            else -> state.currentActivity to false
                        }
                        if (shouldSpeak) {
                            speak(if (newTimeRemaining > 0) newActivity else "Congratulations, Workout completed. Take a break")
                        }

                        // Update steps and calories
                        val newSteps = state.steps + (if (state.currentActivity == "Walk Fast") 2 else 1)
                        val newCalories = (newSteps * 0.05).roundToInt()

                        // Update motivational quote every 5 minutes
                        val newQuote = if (newTimeRemaining % 300 == 0) motivationalQuotes.random() else state.motivationalQuote

                        state.copy(
                            timeRemaining = newTimeRemaining,
                            currentActivity = newActivity,
                            steps = newSteps,
                            caloriesBurned = newCalories,
                            motivationalQuote = newQuote
                        )
                    }
                }
            } catch (e: Exception) {
                // Handle exceptions
            } finally {
                if (_uiState.value.timeRemaining == 0) {
                    _uiState.update { it.copy(workoutState = WorkoutState.FINISHED) }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}

@Composable
fun WorkoutScreen(viewModel: WorkoutViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressBar(
            percentage = 1f - (uiState.timeRemaining.toFloat() / (30 * 60)),
            number = uiState.timeRemaining
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Current Activity:",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = uiState.currentActivity,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            InfoCard(title = "Steps", value = "${uiState.steps}")
            InfoCard(title = "Calories", value = "${uiState.caloriesBurned}")
        }
        Spacer(modifier = Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = uiState.motivationalQuote,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = {
                when (uiState.workoutState) {
                    WorkoutState.IDLE -> viewModel.startWorkout()
                    WorkoutState.RUNNING -> viewModel.pauseWorkout()
                    WorkoutState.PAUSED -> viewModel.resumeWorkout()
                    WorkoutState.FINISHED -> viewModel.resetWorkout()
                }
            },
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = when (uiState.workoutState) {
                    WorkoutState.IDLE, WorkoutState.PAUSED -> MaterialTheme.colorScheme.primary
                    WorkoutState.RUNNING -> MaterialTheme.colorScheme.secondary
                    WorkoutState.FINISHED -> MaterialTheme.colorScheme.tertiary
                }
            )
        ) {
            Text(
                text = when (uiState.workoutState) {
                    WorkoutState.IDLE -> "Start"
                    WorkoutState.RUNNING -> "Pause"
                    WorkoutState.PAUSED -> "Resume"
                    WorkoutState.FINISHED -> "Reset"
                },
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Composable
fun CircularProgressBar(
    percentage: Float,
    number: Int,
    fontSize: Int = 28,
    radius: Float = 150f,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Float = 8f,
    animDuration: Int = 1000,
    animDelay: Int = 0
) {
    var animationPlayed by remember {
        mutableStateOf(false)
    }
    val curPercentage = animateFloatAsState(
        targetValue = if (animationPlayed) percentage else 0f,
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec
    )
    LaunchedEffect(key1 = true) {
        animationPlayed = true
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(radius.dp * 2f)
    ) {
        Canvas(modifier = Modifier.size(radius.dp * 2f)) {
            drawArc(
                color = color,
                -90f,
                360 * curPercentage.value,
                useCenter = false,
                style = Stroke(strokeWidth, cap = StrokeCap.Round)
            )
        }
        Text(
            text = (number / 60).toString() + ":" + String.format("%02d", number % 60),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
@Composable
fun InfoCard(title: String, value: String) {
    Card(
        modifier = Modifier.padding(8.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
enum class WorkoutState {
    IDLE, RUNNING, PAUSED, FINISHED
}