package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.data.AiTeacherRepository
import com.example.data.ChatMessage
import com.example.data.GeneratedQuiz
import com.example.data.MathSolution
import com.example.data.QaSet
import com.example.data.StudentRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Streaming(val text: String) : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

class AiTeacherViewModel(
    private val aiRepository: AiTeacherRepository,
    private val studentRepository: StudentRepository,
    private val currentUserId: String
) : ViewModel() {

    // --- AI Smart Teacher Chat ---
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatBusy = MutableStateFlow(false)
    val isChatBusy: StateFlow<Boolean> = _isChatBusy.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    // --- Math Solver ---
    private val _mathState = MutableStateFlow<AiTaskState<MathSolution>>(AiTaskState.Idle)
    val mathState: StateFlow<AiTaskState<MathSolution>> = _mathState.asStateFlow()

    // --- Homework Solver ---
    private val _homeworkState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val homeworkState: StateFlow<AiTaskState<String>> = _homeworkState.asStateFlow()

    // --- Writing Lab ---
    private val _writingState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val writingState: StateFlow<AiTaskState<String>> = _writingState.asStateFlow()

    // --- Notes / PDF Summarizer ---
    private val _notesGenState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val notesGenState: StateFlow<AiTaskState<String>> = _notesGenState.asStateFlow()

    // --- Q&A Generator ---
    private val _qaState = MutableStateFlow<AiTaskState<QaSet>>(AiTaskState.Idle)
    val qaState: StateFlow<AiTaskState<QaSet>> = _qaState.asStateFlow()

    // --- Exam / Quiz Generator ---
    private val _quizState = MutableStateFlow<AiTaskState<GeneratedQuiz>>(AiTaskState.Idle)
    val quizState: StateFlow<AiTaskState<GeneratedQuiz>> = _quizState.asStateFlow()

    fun clearChatError() {
        _chatError.value = null
    }

    fun startNewChat() {
        _chatMessages.value = emptyList()
        _chatError.value = null
    }

    fun sendTeacherMessage(
        prompt: String,
        subject: String,
        classGrade: Int,
        board: String,
        language: AppLanguage,
        schoolOnlyMode: Boolean,
        photoBitmap: Bitmap? = null,
        pdfBytes: ByteArray? = null,
        pdfName: String? = null,
        attachmentLabel: String? = null,
        mode: String = "TEACHER"
    ) {
        if (_isChatBusy.value) return
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank() && photoBitmap == null && pdfBytes == null) return

        val previousHistory = _chatMessages.value.filter { !it.isStreaming }
        val userMsgId = UUID.randomUUID().toString()
        val aiMsgId = UUID.randomUUID().toString()

        _chatError.value = null
        _isChatBusy.value = true
        _chatMessages.value = previousHistory +
            ChatMessage(
                id = userMsgId,
                isUser = true,
                text = cleanPrompt.ifBlank { "Please read and explain this attachment step by step." },
                attachmentLabel = attachmentLabel,
                subject = subject
            ) +
            ChatMessage(
                id = aiMsgId,
                isUser = false,
                text = "",
                subject = subject,
                isStreaming = true
            )

        viewModelScope.launch {
            var latestReply = ""
            try {
                aiRepository.streamTeacherReply(
                    history = previousHistory,
                    userText = cleanPrompt,
                    subject = subject,
                    classGrade = classGrade,
                    board = board,
                    language = language,
                    schoolOnlyMode = schoolOnlyMode,
                    photoBitmap = photoBitmap,
                    pdfBytes = pdfBytes,
                    pdfName = pdfName
                ).collect { partial ->
                    latestReply = partial
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == aiMsgId) msg.copy(text = partial, isStreaming = true) else msg
                    }
                }
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == aiMsgId) msg.copy(text = latestReply, isStreaming = false) else msg
                }
                if (latestReply.isNotBlank()) {
                    studentRepository.saveConversation(
                        userId = currentUserId,
                        title = cleanPrompt.ifBlank { pdfName ?: "Photo Question" }.take(60),
                        subject = subject,
                        language = language,
                        mode = mode,
                        prompt = cleanPrompt.ifBlank { "Attached media question" },
                        response = latestReply,
                        hasAttachment = photoBitmap != null || pdfBytes != null
                    )
                    studentRepository.recordLearningActivity(
                        userId = currentUserId,
                        pointsDelta = 10L,
                        questionsDelta = 1L,
                        minutesDelta = 2L
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Teacher reply timed out", e)
                dropStreamingPlaceholder(aiMsgId)
                _chatError.value = "The AI teacher timed out. Please check your connection and try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Teacher reply failed", e)
                dropStreamingPlaceholder(aiMsgId)
                _chatError.value = e.localizedMessage ?: "Could not reach the AI teacher right now."
            } finally {
                _isChatBusy.value = false
            }
        }
    }

    private fun dropStreamingPlaceholder(aiMsgId: String) {
        _chatMessages.value = _chatMessages.value.filterNot { it.id == aiMsgId && it.text.isBlank() }
    }

    fun solveMath(
        problemText: String,
        topicHint: String,
        classGrade: Int,
        board: String,
        language: AppLanguage,
        photoBitmap: Bitmap? = null
    ) {
        if (problemText.isBlank() && photoBitmap == null) return
        _mathState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val solution = aiRepository.solveMathStructured(
                    problemText = problemText,
                    topicHint = topicHint,
                    classGrade = classGrade,
                    board = board,
                    language = language,
                    photoBitmap = photoBitmap
                )
                _mathState.value = AiTaskState.Success(solution)
                studentRepository.saveConversation(
                    userId = currentUserId,
                    title = "Math: ${solution.topic}".take(60),
                    subject = "Mathematics",
                    language = language,
                    mode = "MATH",
                    prompt = problemText.ifBlank { solution.questionRead },
                    response = solution.toPlainText(),
                    hasAttachment = photoBitmap != null
                )
                studentRepository.recordLearningActivity(
                    userId = currentUserId,
                    pointsDelta = 20L,
                    mathDelta = 1L,
                    minutesDelta = 4L
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Math solve timed out", e)
                _mathState.value = AiTaskState.Error("Math solver timed out. Please retry with a simpler image or shorter question.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Math solve failed", e)
                _mathState.value = AiTaskState.Error(e.localizedMessage ?: "Unable to solve problem right now.")
            }
        }
    }

    fun solveHomework(
        homeworkType: String,
        subject: String,
        questionText: String,
        classGrade: Int,
        board: String,
        language: AppLanguage,
        photoBitmap: Bitmap? = null
    ) {
        if (questionText.isBlank() && photoBitmap == null) return
        val prompt = """
            Task Type: $homeworkType
            Subject: $subject | Class $classGrade | Board: $board
            Language: ${language.aiLanguageName}
            Instructions: Provide a complete, neat, copy-ready school homework solution with step-by-step explanations and answer keys where applicable. If an image is attached and unclear, ask for a clearer photo.
            Homework:
            ${questionText.ifBlank { "Solve the textbook/workbook exercise shown in the photo." }}
        """.trimIndent()
        runStudioStream(
            target = _homeworkState,
            instructionPrompt = prompt,
            classGrade = classGrade,
            board = board,
            language = language,
            photoBitmap = photoBitmap,
            pointsAwarded = 15L
        )
    }

    fun generateWriting(
        docType: String,
        topic: String,
        wordCount: Int,
        style: String,
        classGrade: Int,
        board: String,
        language: AppLanguage
    ) {
        if (topic.isBlank()) return
        val prompt = """
            Write a properly formatted, ready-to-submit school $docType in ${language.aiLanguageName}.
            Class: Class $classGrade | Board: $board
            Topic / Purpose: $topic
            Target Length: approximately $wordCount words
            Writing Style: $style
            Include proper headings, salutation, paragraphs, and closing signature placeholder appropriate for a Pakistani/international school student.
        """.trimIndent()
        runStudioStream(
            target = _writingState,
            instructionPrompt = prompt,
            classGrade = classGrade,
            board = board,
            language = language,
            pointsAwarded = 15L
        )
    }

    fun generateNotesOrReadPdf(
        noteMode: String,
        subject: String,
        chapterOrTopic: String,
        classGrade: Int,
        board: String,
        language: AppLanguage,
        pdfBytes: ByteArray? = null,
        pdfName: String? = null
    ) {
        if (chapterOrTopic.isBlank() && pdfBytes == null) return
        val prompt = """
            Task: $noteMode
            Subject: $subject | Class $classGrade | Board: $board
            Language: ${language.aiLanguageName}
            ${if (pdfName != null) "Attached Document: $pdfName" else ""}
            Topic / Chapter: ${chapterOrTopic.ifBlank { "Read and analyze the attached PDF thoroughly." }}
            Organize clearly with Title, Key Definitions, Main Bullet Points, Important Formulas/Facts, and Quick Revision Questions.
        """.trimIndent()
        runStudioStream(
            target = _notesGenState,
            instructionPrompt = prompt,
            classGrade = classGrade,
            board = board,
            language = language,
            pdfBytes = pdfBytes,
            pointsAwarded = 20L
        )
    }

    private fun runStudioStream(
        target: MutableStateFlow<AiTaskState<String>>,
        instructionPrompt: String,
        classGrade: Int,
        board: String,
        language: AppLanguage,
        photoBitmap: Bitmap? = null,
        pdfBytes: ByteArray? = null,
        pointsAwarded: Long
    ) {
        target.value = AiTaskState.Loading
        viewModelScope.launch {
            var full = ""
            try {
                aiRepository.streamStudioTask(
                    instructionPrompt = instructionPrompt,
                    classGrade = classGrade,
                    board = board,
                    language = language,
                    photoBitmap = photoBitmap,
                    pdfBytes = pdfBytes
                ).collect { partial ->
                    full = partial
                    target.value = AiTaskState.Streaming(partial)
                }
                if (full.isNotBlank()) {
                    target.value = AiTaskState.Success(full)
                    studentRepository.recordLearningActivity(
                        userId = currentUserId,
                        pointsDelta = pointsAwarded,
                        questionsDelta = 1L,
                        minutesDelta = 3L
                    )
                } else {
                    target.value = AiTaskState.Error("The AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Studio task timed out", e)
                target.value = AiTaskState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Studio task failed", e)
                target.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate content.")
            }
        }
    }

    fun generateQaSet(
        subject: String,
        topic: String,
        qaType: String,
        count: Int,
        difficulty: String,
        classGrade: Int,
        board: String,
        language: AppLanguage
    ) {
        if (topic.isBlank()) return
        _qaState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val result = aiRepository.generateQaSetStructured(
                    subject = subject,
                    chapterOrTopic = topic,
                    qaType = qaType,
                    questionCount = count,
                    difficulty = difficulty,
                    classGrade = classGrade,
                    board = board,
                    language = language
                )
                _qaState.value = AiTaskState.Success(result)
                studentRepository.recordLearningActivity(
                    userId = currentUserId,
                    pointsDelta = 20L,
                    questionsDelta = 1L,
                    minutesDelta = 3L
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Q&A generation timed out", e)
                _qaState.value = AiTaskState.Error("Q&A generation timed out. Please try fewer questions or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Q&A generation failed", e)
                _qaState.value = AiTaskState.Error(e.localizedMessage ?: "Could not generate Q&A set.")
            }
        }
    }

    fun generateQuiz(
        subject: String,
        topic: String,
        count: Int,
        difficulty: String,
        classGrade: Int,
        board: String,
        language: AppLanguage
    ) {
        if (topic.isBlank()) return
        _quizState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val quiz = aiRepository.generateQuizStructured(
                    subject = subject,
                    topic = topic,
                    questionCount = count,
                    difficulty = difficulty,
                    classGrade = classGrade,
                    board = board,
                    language = language
                )
                _quizState.value = AiTaskState.Success(quiz)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _quizState.value = AiTaskState.Error("Exam generator timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _quizState.value = AiTaskState.Error(e.localizedMessage ?: "Could not generate exam.")
            }
        }
    }

    fun resetQuiz() {
        _quizState.value = AiTaskState.Idle
    }

    private companion object {
        const val TAG = "AiTeacherVM"
    }
}
