package com.tatav.iwt.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WorkoutHistoryRepository(
    private val sessionDao: WorkoutSessionDao,
    private val settingsDao: UserSettingsDao
) {
    // Workout Session methods
    suspend fun insertSession(session: WorkoutSession) = sessionDao.insertSession(session)
    suspend fun getAllSessions(): List<WorkoutSession> = sessionDao.getAllSessions()
    suspend fun getSessionById(id: Long): WorkoutSession? = sessionDao.getSessionById(id)
    suspend fun deleteSession(session: WorkoutSession) = sessionDao.deleteSession(session)
    suspend fun clearAll() = sessionDao.clearAll()
    
    // User Settings methods
    suspend fun getSettings(userId: String = "default"): UserSettings? = settingsDao.getSettings(userId)
    suspend fun saveSettings(settings: UserSettings) = settingsDao.insertSettings(settings)
    suspend fun updateSettings(settings: UserSettings) = settingsDao.updateSettings(settings)
    suspend fun deleteSettings(settings: UserSettings) = settingsDao.deleteSettings(settings)
}

class WorkoutHistoryViewModel(private val repository: WorkoutHistoryRepository) : ViewModel() {
    private val _sessions = MutableStateFlow<List<WorkoutSession>>(emptyList())
    val sessions: StateFlow<List<WorkoutSession>> = _sessions.asStateFlow()

    /** False until the first read of saved walks has finished (History shows a soft placeholder until then). */
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    fun loadHistory() {
        viewModelScope.launch {
            try {
                _sessions.value = repository.getAllSessions()
            } finally {
                _loaded.value = true
            }
        }
    }

    fun addSession(session: WorkoutSession) {
        viewModelScope.launch {
            repository.insertSession(session)
            loadHistory()
        }
    }

    fun deleteSession(session: WorkoutSession) {
        viewModelScope.launch {
            repository.deleteSession(session)
            loadHistory()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearAll()
            loadHistory()
        }
    }
}

class WorkoutHistoryViewModelFactory(private val repository: WorkoutHistoryRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkoutHistoryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return WorkoutHistoryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
} 