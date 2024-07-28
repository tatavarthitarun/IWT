package com.tatav.iwt

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tatav.iwt.ui.theme.IWTTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
            IWTTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background
                ) {
                    WorkoutScreen(viewModel)
                }
            }
        }
    }

    private fun speak(text: String) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                // Handle language not supported
            } else {
                // TTS is successfully initialized, now create the ViewModel
                val speak: (String) -> Unit = { text ->
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
                }
                val viewModelFactory = WorkoutViewModelFactory(speak)
                viewModel = ViewModelProvider(this, viewModelFactory)[WorkoutViewModel::class.java]

                // Now set the content
                setContent {
                    val settings by viewModel.settings.collectAsState()

                    val isDarkMode = when (settings.isDarkMode) {
                        true -> true
                        false -> false
                        null -> isSystemInDarkTheme()
                    }
                    IWTTheme(darkTheme = isDarkMode) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            WorkoutScreen(viewModel)
                        }
                    }
                }
            }
        } else {
            // Handle TTS initialization failure
        }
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

class WorkoutViewModelFactory(private val speak: (String) -> Unit) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkoutViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST") return WorkoutViewModel(speak) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

class WorkoutViewModel(private val speak: (String) -> Unit = { }) : ViewModel() {


    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        viewModelScope.launch {
            settings.collect { newSettings ->
                _uiState.update { currentState ->
                    currentState.copy(timeRemaining = newSettings.workoutDuration * 60)
                }
            }
        }
    }

    fun updateSettings(newSettings: AppSettings) {
        _settings.value = newSettings
        resetWorkout()
    }

    fun resetWorkout() {
        _uiState.update { _ ->
            WorkoutUiState(timeRemaining = settings.value.workoutDuration * 60)
        }
    }

    private var timerJob: Job? = null
    private val motivationalQuotes = listOf(
        "Every step counts!",
        "You're doing great, keep it up!",
        "Stay strong, you've got this!",
        "Believe in yourself!",
        "Pain is temporary, achievement is forever!"
    )

    fun startWorkout() {
        _uiState.update {
            it.copy(
                workoutState = WorkoutState.RUNNING, currentActivity = "Walk Slow"
            )
        }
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

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            try {
                (1.._uiState.value.timeRemaining).asSequence()
                    .takeWhile { _uiState.value.workoutState == WorkoutState.RUNNING }
                    .forEach { secondsPassed ->
                        delay(1000)
                        updateTimerState(secondsPassed)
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

    private fun updateTimerState(secondsPassed: Int) {
        _uiState.update { state ->
            val newTimeRemaining = state.timeRemaining - 1
            val (newActivity, shouldSpeak) = getActivityUpdate(newTimeRemaining)
            Log.e("SecondsPassed", "$secondsPassed")
            if (shouldSpeak) {
                speak(if (newTimeRemaining > 0) newActivity else "Congratulations, Workout completed. Take a break")
            }

            val newSteps = state.steps + if (state.currentActivity == "Walk Fast") 2 else 1
            val newCalories = (newSteps * 0.05).roundToInt()
            val newQuote =
                if (newTimeRemaining % 300 == 0) motivationalQuotes.random() else state.motivationalQuote

            state.copy(
                timeRemaining = newTimeRemaining,
                currentActivity = newActivity,
                steps = newSteps,
                caloriesBurned = newCalories,
                motivationalQuote = newQuote
            )
        }
    }

    private fun getActivityUpdate(timeRemaining: Int): Pair<String, Boolean> =
        when (timeRemaining) {
            25 * 60, 15 * 60, 5 * 60 -> "Walk Fast" to true
            20 * 60, 10 * 60 -> "Walk Slow" to true
            0 -> "Completed" to true
            else -> _uiState.value.currentActivity to false
        }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}

@Composable
fun WorkoutScreen(viewModel: WorkoutViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var showInfoDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    val isDarkMode = when (settings.isDarkMode) {
        true -> true
        false -> false
        null -> isSystemInDarkTheme()
    }

    IWTTheme(darkTheme = isDarkMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WorkoutProgress(uiState, settings)
                Spacer(modifier = Modifier.height(32.dp))
                CurrentActivity(uiState.currentActivity)
                Spacer(modifier = Modifier.height(16.dp))
                WorkoutStats(uiState)
                Spacer(modifier = Modifier.height(16.dp))
                MotivationalQuote(uiState.motivationalQuote)
                Spacer(modifier = Modifier.height(32.dp))
                WorkoutControlButton(uiState.workoutState, viewModel)
            }

            TopRightButtons(onSettingsClick = { showSettingsDialog = true },
                onInfoClick = { showInfoDialog = true })
        }
    }

    if (showInfoDialog) {
        ExpandableInfoDialog(onDismiss = { showInfoDialog = false })
    }

    if (showSettingsDialog) {
        SettingsDialog(settings = settings,
            onSettingsChange = viewModel::updateSettings,
            onDismiss = { showSettingsDialog = false })
    }
}

@Composable
fun WorkoutProgress(uiState: WorkoutUiState, settings: AppSettings) {
    CircularProgressBar(
        percentage = 1f - (uiState.timeRemaining.toFloat() / (settings.workoutDuration * 60)),
        number = uiState.timeRemaining
    )
}

@Composable
fun CurrentActivity(activity: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Current Activity:", style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = activity,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun WorkoutStats(uiState: WorkoutUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        InfoCard(title = "Steps", value = "${uiState.steps}")
        InfoCard(title = "Calories", value = "${uiState.caloriesBurned}")
    }
}

@Composable
fun MotivationalQuote(quote: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp), shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = quote,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

@Composable
fun WorkoutControlButton(workoutState: WorkoutState, viewModel: WorkoutViewModel) {
    Button(
        onClick = {
            when (workoutState) {
                WorkoutState.IDLE -> viewModel.startWorkout()
                WorkoutState.RUNNING -> viewModel.pauseWorkout()
                WorkoutState.PAUSED -> viewModel.resumeWorkout()
                WorkoutState.FINISHED -> viewModel.resetWorkout()
            }
        }, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(
            containerColor = when (workoutState) {
                WorkoutState.IDLE, WorkoutState.PAUSED -> MaterialTheme.colorScheme.primary
                WorkoutState.RUNNING -> MaterialTheme.colorScheme.secondary
                WorkoutState.FINISHED -> MaterialTheme.colorScheme.tertiary
            }
        )
    ) {
        Text(
            text = when (workoutState) {
                WorkoutState.IDLE -> "Start"
                WorkoutState.RUNNING -> "Pause"
                WorkoutState.PAUSED -> "Resume"
                WorkoutState.FINISHED -> "Reset"
            }, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(8.dp)
        )
    }
}

@Composable
fun TopRightButtons(onSettingsClick: () -> Unit, onInfoClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Default.Settings, contentDescription = "Settings")
            }
            IconButton(onClick = onInfoClick) {
                Icon(Icons.Default.Info, contentDescription = "Information")
            }
        }
    }
}

@Composable
fun ExpandableInfoDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(500.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Information",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
                ExpandableSection(
                    title = "About IWT",
                    content = "Interval Walking Training (IWT) is a fitness approach that alternates between periods of fast and slow walking. This method can help improve cardiovascular health and overall fitness.",
                    icon = Icons.Default.Info
                )
                ExpandableSection(
                    title = "Privacy Policy",
                    content = "Our app respects your privacy. We do not collect, store, or share any personal information. All data is kept locally on your device.",
                    icon = Icons.Default.Lock
                )
                ExpandableSection(
                    title = "Terms and Conditions",
                    content = "By using this app, you agree to use it at your own risk. We are not responsible for any injuries or health issues that may occur during your workout. Always consult with a healthcare professional before starting any new exercise program.",
                    icon = Icons.Default.Build
                )
                ExpandableSection(
                    title = "Disclaimer",
                    content = "The step count and calorie burn displayed in this app are estimates for demonstration purposes only. They are not accurate measurements and should not be used for medical or fitness decisions. In future versions, we plan to integrate with fitness bands for more accurate data.",
                    icon = Icons.Default.Info
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss, modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
fun ExpandableSection(
    title: String, content: String, icon: ImageVector
) {
    var isExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .clickable { isExpanded = !isExpanded }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) "Collapse" else "Expand"
            )
        }
        if (isExpanded) {
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 56.dp, end = 16.dp, bottom = 16.dp)
            )
        }
    }
}

data class AppSettings(
    val workoutDuration: Int = 30,
    val useTextToSpeech: Boolean = true,
    val isDarkMode: Boolean? = null // null means use system default
)

@Composable
fun SettingsDialog(
    settings: AppSettings, onSettingsChange: (AppSettings) -> Unit, onDismiss: () -> Unit
) {
    var workoutDuration by remember { mutableIntStateOf(settings.workoutDuration) }
    var useTextToSpeech by remember { mutableStateOf(settings.useTextToSpeech) }
    var themeMode by remember {
        mutableStateOf(
            when (settings.isDarkMode) {
                true -> ThemeMode.DARK
                false -> ThemeMode.LIGHT
                null -> ThemeMode.SYSTEM
            }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                WorkoutDurationSetting(
                    duration = workoutDuration,
                    onDurationChange = { workoutDuration = it })

                TextToSpeechSetting(
                    isEnabled = useTextToSpeech,
                    onEnabledChange = { useTextToSpeech = it })

                ThemeModeSetting(currentMode = themeMode, onModeChange = { themeMode = it })

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        onSettingsChange(
                            AppSettings(
                                workoutDuration, useTextToSpeech, when (themeMode) {
                                    ThemeMode.DARK -> true
                                    ThemeMode.LIGHT -> false
                                    ThemeMode.SYSTEM -> null
                                }
                            )
                        )
                        onDismiss()
                    }, modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Save")
                }
            }
        }
    }
}

@Composable
fun WorkoutDurationSetting(duration: Int, onDurationChange: (Int) -> Unit) {
    SettingSection(title = "Workout Duration (minutes)") {
        Slider(value = duration.toFloat(),
            onValueChange = { onDurationChange(it.toInt()) },
            valueRange = 5f..60f,
            steps = 11,
            modifier = Modifier.semantics { contentDescription = "Adjust workout duration" })
        Text("$duration minutes")
    }
}

@Composable
fun TextToSpeechSetting(isEnabled: Boolean, onEnabledChange: (Boolean) -> Unit) {
    SettingSection(title = "Text-to-Speech") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = isEnabled,
                onCheckedChange = onEnabledChange,
                modifier = Modifier.semantics { contentDescription = "Toggle text-to-speech" })
            Text("Enable Text-to-Speech")
        }
    }
}

@Composable
fun ThemeModeSetting(currentMode: ThemeMode, onModeChange: (ThemeMode) -> Unit) {
    SettingSection(title = "Theme") {
        Row(
            modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ThemeModeButton(mode = ThemeMode.SYSTEM,
                currentMode = currentMode,
                onClick = { onModeChange(ThemeMode.SYSTEM) })
            ThemeModeButton(mode = ThemeMode.LIGHT,
                currentMode = currentMode,
                onClick = { onModeChange(ThemeMode.LIGHT) })
            ThemeModeButton(mode = ThemeMode.DARK,
                currentMode = currentMode,
                onClick = { onModeChange(ThemeMode.DARK) })
        }
    }
}

@Composable
fun SettingSection(title: String, content: @Composable () -> Unit) {
    Column {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        content()
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun ThemeModeButton(mode: ThemeMode, currentMode: ThemeMode, onClick: () -> Unit) {
    Button(
        onClick = onClick, colors = ButtonDefaults.buttonColors(
            containerColor = if (mode == currentMode) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.secondary
        )
    ) {
        Text(mode.name.uppercase())
    }
}

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun CircularProgressBar(
    percentage: Float,
    number: Int,
    fontSize: Int = 28,
    radius: Float = 150f,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Float = 50f,  // Increased thickness
) {
    var animationPlayed by remember {
        mutableStateOf(false)
    }
    val curPercentage = animateFloatAsState(
        targetValue = if (animationPlayed) percentage else 0f,
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = ""
    )
    LaunchedEffect(key1 = true) {
        animationPlayed = true
    }

    Box(
        contentAlignment = Alignment.Center, modifier = Modifier.size(radius.dp * 2f)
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
        modifier = Modifier.padding(8.dp), shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title, style = MaterialTheme.typography.bodyMedium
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