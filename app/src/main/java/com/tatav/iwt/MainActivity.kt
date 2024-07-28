package com.tatav.iwt

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
                    modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background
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
    val workoutState: WorkoutState = WorkoutState.IDLE, val timeRemaining: Int = 30 * 60
)

class WorkoutViewModel(private val speak: (String) -> Unit) : ViewModel() {
    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun startWorkout() {
        _uiState.update { it.copy(workoutState = WorkoutState.RUNNING) }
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
                        when (newTimeRemaining) {
                            25 * 60 -> speak("Walk Fast")
                            20 * 60 -> speak("Walk Slow")
                            15 * 60 -> speak("Walk Fast")
                            10 * 60 -> speak("Walk Slow")
                            5 * 60 -> speak("Walk Fast")
                            0 -> speak("Congratulations, Workout completed. Take a break")
                        }
                        state.copy(timeRemaining = newTimeRemaining)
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
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Time Remaining: ${uiState.timeRemaining / 60}:${
                String.format(
                    "%02d", uiState.timeRemaining % 60
                )
            }", style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = {
            when (uiState.workoutState) {
                WorkoutState.IDLE -> viewModel.startWorkout()
                WorkoutState.RUNNING -> viewModel.pauseWorkout()
                WorkoutState.PAUSED -> viewModel.resumeWorkout()
                WorkoutState.FINISHED -> viewModel.resetWorkout()
            }
        }) {
            Text(
                when (uiState.workoutState) {
                    WorkoutState.IDLE -> "Start"
                    WorkoutState.RUNNING -> "Pause"
                    WorkoutState.PAUSED -> "Resume"
                    WorkoutState.FINISHED -> "Reset"
                }
            )
        }
    }
}

enum class WorkoutState {
    IDLE, RUNNING, PAUSED, FINISHED
}