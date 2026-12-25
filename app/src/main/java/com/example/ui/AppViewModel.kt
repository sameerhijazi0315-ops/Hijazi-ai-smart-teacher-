package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.CurriculumData
import com.example.data.ConversationEntry
import com.example.data.PlatformConfig
import com.example.data.StudentProfile
import com.example.data.StudentRepository
import com.example.data.StudyNote
import com.example.data.StudyTask
import com.example.data.TestResult
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

class AppViewModel(
    private val repository: StudentRepository,
    val currentUserId: String,
    val userEmail: String,
    val userEmailVerified: Boolean,
    initialDisplayName: String,
    initialPhotoUrl: String?
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val isAdminOwner: Boolean =
        userEmail.equals(CurriculumData.OWNER_ADMIN_EMAIL, ignoreCase = true) && userEmailVerified

    val profileState: StateFlow<DataState<StudentProfile>> =
        repository.observeProfile(currentUserId)
            .map<StudentProfile?, DataState<StudentProfile>> { profile ->
                DataState.Success(
                    profile ?: StudentProfile(
                        userId = currentUserId,
                        displayName = initialDisplayName.ifBlank { "Student" },
                        email = userEmail,
                        photoUrl = initialPhotoUrl
                    )
                )
            }
            .catch { error -> handleStreamCatch(error, "profile") }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataState.Loading
            )

    val notesState: StateFlow<DataState<List<StudyNote>>> =
        repository.observeNotes(currentUserId)
            .map<List<StudyNote>, DataState<List<StudyNote>>> { DataState.Success(it) }
            .catch { error -> handleStreamCatch(error, "notes") }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataState.Loading
            )

    val conversationsState: StateFlow<DataState<List<ConversationEntry>>> =
        repository.observeConversations(currentUserId)
            .map<List<ConversationEntry>, DataState<List<ConversationEntry>>> { DataState.Success(it) }
            .catch { error -> handleStreamCatch(error, "conversations") }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataState.Loading
            )

    val testResultsState: StateFlow<DataState<List<TestResult>>> =
        repository.observeTestResults(currentUserId)
            .map<List<TestResult>, DataState<List<TestResult>>> { DataState.Success(it) }
            .catch { error -> handleStreamCatch(error, "testResults") }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataState.Loading
            )

    val studyTasksState: StateFlow<DataState<List<StudyTask>>> =
        repository.observeStudyTasks(currentUserId)
            .map<List<StudyTask>, DataState<List<StudyTask>>> { DataState.Success(it) }
            .catch { error -> handleStreamCatch(error, "studyTasks") }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataState.Loading
            )

    val platformConfigState: StateFlow<PlatformConfig?> =
        repository.observePlatformConfig()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = null
            )

    init {
        viewModelScope.launch {
            val res = repository.ensureProfileInitialized(
                userId = currentUserId,
                displayName = initialDisplayName,
                email = userEmail,
                photoUrl = initialPhotoUrl,
                defaultLanguage = AppLanguage.EN
            )
            res.onFailure { e ->
                Log.w(TAG, "Profile initialization check warning: ${e.message}")
            }
        }
    }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<DataState<Nothing>>.handleStreamCatch(
        error: Throwable,
        label: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        emit(DataState.Error(rootError.message ?: "Failed to load $label."))
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.updateProfileSettings(currentUserId, language = language)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to update language." }
        }
    }

    fun updateAcademicSettings(
        displayName: String,
        country: String,
        board: String,
        classGrade: Int,
        group: String,
        themeMode: String,
        voiceSpeed: Double
    ) {
        viewModelScope.launch {
            repository.updateProfileSettings(
                userId = currentUserId,
                displayName = displayName,
                country = country,
                educationBoard = board,
                classGrade = classGrade,
                academicGroup = group,
                themeMode = themeMode,
                voiceSpeed = voiceSpeed
            ).onSuccess {
                _toastMessage.value = "Settings saved"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save settings."
            }
        }
    }

    fun updateParentPin(enabled: Boolean, pin: String?) {
        viewModelScope.launch {
            repository.updateProfileSettings(
                userId = currentUserId,
                parentPinEnabled = enabled,
                parentPin = pin
            ).onSuccess {
                _toastMessage.value = if (enabled) "Parent lock enabled" else "Parent lock disabled"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to update parent lock."
            }
        }
    }

    fun saveNote(
        title: String,
        category: String,
        subject: String,
        language: AppLanguage,
        classGrade: Int,
        content: String,
        successMsg: String = "Saved to your study library"
    ) {
        viewModelScope.launch {
            repository.addNote(
                userId = currentUserId,
                title = title,
                category = category,
                subject = subject,
                language = language,
                classGrade = classGrade,
                content = content
            ).onSuccess {
                _toastMessage.value = successMsg
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not save note."
            }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(currentUserId, noteId)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not delete note." }
        }
    }

    fun deleteConversation(convId: String) {
        viewModelScope.launch {
            repository.deleteConversation(currentUserId, convId)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not delete history item." }
        }
    }

    fun addStudyTask(title: String, subject: String, dayLabel: String, timeLabel: String) {
        viewModelScope.launch {
            repository.addStudyTask(currentUserId, title, subject, dayLabel, timeLabel)
                .onSuccess { _toastMessage.value = "Added to study plan" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to add task." }
        }
    }

    fun toggleStudyTask(taskId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleStudyTask(currentUserId, taskId, completed)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to update task." }
        }
    }

    fun deleteStudyTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteStudyTask(currentUserId, taskId)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to delete task." }
        }
    }

    fun saveTestResult(
        subject: String,
        topic: String,
        board: String,
        classGrade: Int,
        language: AppLanguage,
        difficulty: String,
        totalMarks: Int,
        obtainedMarks: Int,
        correctCount: Int,
        incorrectCount: Int,
        timeTakenSeconds: Int,
        weakTopics: List<String>
    ) {
        viewModelScope.launch {
            repository.saveTestResult(
                userId = currentUserId,
                subject = subject,
                topic = topic,
                board = board,
                classGrade = classGrade,
                language = language,
                difficulty = difficulty,
                totalMarks = totalMarks,
                obtainedMarks = obtainedMarks,
                correctCount = correctCount,
                incorrectCount = incorrectCount,
                timeTakenSeconds = timeTakenSeconds,
                weakTopics = weakTopics
            ).onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save test result."
            }
        }
    }

    fun savePlatformConfig(
        announcement: String,
        schoolOnlyModeEnabled: Boolean,
        freeDailyQuestionLimit: Int,
        premiumPriceLabel: String,
        supportedBoardsSummary: String
    ) {
        viewModelScope.launch {
            repository.savePlatformConfig(
                announcement = announcement,
                schoolOnlyModeEnabled = schoolOnlyModeEnabled,
                freeDailyQuestionLimit = freeDailyQuestionLimit,
                premiumPriceLabel = premiumPriceLabel,
                supportedBoardsSummary = supportedBoardsSummary
            ).onSuccess {
                _toastMessage.value = "Platform settings published"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Admin update denied."
            }
        }
    }

    private companion object {
        const val TAG = "AppViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
