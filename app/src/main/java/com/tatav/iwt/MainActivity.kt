package com.tatav.iwt

import android.os.Bundle
import android.os.CountDownTimer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.tatav.iwt.ui.theme.IWTTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var textToSpeech: TextToSpeech

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize TextToSpeech
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech.language = Locale.US
            }
        }

        setContent {
            IWTTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutScreen(textToSpeech)
                }
            }
        }
    }

    override fun onDestroy() {
        // Shutdown TextToSpeech to release resources
        if (::textToSpeech.isInitialized) {
            textToSpeech.stop()
            textToSpeech.shutdown()
        }
        super.onDestroy()
    }
}

@Composable
fun WorkoutScreen(textToSpeech: TextToSpeech) {
    var isWorkoutRunning by remember { mutableStateOf(false) }
    var currentTime by remember { mutableLongStateOf(0L) }
    val timerDuration = 30 * 60 * 1000L
    val intervalDuration = 5 * 60 * 1000L
    var currentInterval by remember { mutableIntStateOf(0) }

    val timer = remember {
        object : CountDownTimer(timerDuration, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                currentTime = millisUntilFinished
                val elapsedIntervals = (timerDuration - millisUntilFinished) / intervalDuration
                if (elapsedIntervals > currentInterval) {
                    currentInterval = elapsedIntervals.toInt()
                    val message =
                        if (currentInterval % 2 == 0) "Start Slow Walk" else "Start Speed Walk"
                    textToSpeech.speak(message, TextToSpeech.QUEUE_FLUSH, null, null)
                }
            }

            override fun onFinish() {
                textToSpeech.speak("Workout Complete", TextToSpeech.QUEUE_FLUSH, null, null)
                isWorkoutRunning = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Workout Timer: ${currentTime / 1000 / 60}:${(currentTime / 1000) % 60}")
        Button(onClick = {
            if (isWorkoutRunning) {
                timer.cancel()
                isWorkoutRunning = false
            } else {
                timer.start()
                textToSpeech.speak("Starting Workout, Start Speed Walk", TextToSpeech.QUEUE_FLUSH, null, null)
                isWorkoutRunning = true
            }
        }) {
            Text(text = if (isWorkoutRunning) "Stop" else "Start")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    IWTTheme {
        WorkoutScreen(TextToSpeech(LocalContext.current, null))
    }
}