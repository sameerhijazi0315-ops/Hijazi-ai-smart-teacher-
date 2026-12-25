package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.core.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiTeacherRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AiTeacherRepository {

    private class EmptyPrimaryResponseException(message: String) : RuntimeException(message)

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException || e is EmptyPrimaryResponseException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildTeacherSystemInstruction(
        classGrade: Int,
        board: String,
        language: AppLanguage,
        schoolOnlyMode: Boolean
    ): Content = content("system") {
        text(
            """
            You are Hijazi AI Smart Teacher — a patient, warm, accurate personal school teacher for Class 1–12 students.
            Current Student Profile:
            - Class/Grade: Class $classGrade
            - Education Board / Curriculum: $board
            - Response Language: ${language.aiLanguageName}. Never use Hindi or Devanagari script.
            Teaching Rules:
            1. Always explain concepts step by step in simple, age-appropriate language tailored to Class $classGrade.
            2. Double-check every calculation, chemical equation, grammar rule, and date before answering.
            3. Prioritize the $board curriculum conventions, but NEVER falsely claim a specific page number or verbatim official textbook quote unless provided by the student.
            4. If an attached photo is blurry, cropped, or unreadable, politely ask for a clearer photograph instead of inventing a question.
            5. Keep answers well-structured with clear headings and concise bullet points suitable for mobile reading and Text-to-Speech.
            ${if (schoolOnlyMode) {
                "6. STRICT SCHOOL-ONLY MODE: Only answer school education, subjects, homework, assignments, educational writing, exams, and study skills. If asked about entertainment, gaming, movies, celebrity gossip, or casual non-school chat, politely explain that Hijazi AI Smart Teacher is exclusively for school learning and guide the student back to studying. Always respond safely and helpfully to any safety or emergency concern."
            } else {
                "6. Focus primarily on school education while maintaining child-safe, age-appropriate responses."
            }}
            """.trimIndent()
        )
    }

    private fun textModelPair(system: Content): Pair<GenerativeModel, GenerativeModel> {
        val primary = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = system
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = system
        )
        return primary to fallback
    }

    // --- 1. Multi-turn Streaming AI Smart Teacher (with Photo & PDF support) ---
    fun streamTeacherReply(
        history: List<ChatMessage>,
        userText: String,
        subject: String,
        classGrade: Int,
        board: String,
        language: AppLanguage,
        schoolOnlyMode: Boolean,
        photoBitmap: Bitmap? = null,
        pdfBytes: ByteArray? = null,
        pdfName: String? = null
    ): Flow<String> = flow {
        val system = buildTeacherSystemInstruction(classGrade, board, language, schoolOnlyMode)
        val (primary, fallback) = textModelPair(system)

        val promptContent = content("user") {
            if (photoBitmap != null) image(photoBitmap)
            if (pdfBytes != null) inlineData(pdfBytes, "application/pdf")
            val header = buildString {
                append("[Subject: $subject | Class $classGrade | $board | Language: ${language.code}]")
                if (pdfName != null) append(" [Attached PDF: $pdfName]")
                appendLine()
                append(userText.ifBlank { "Please read and explain the attached school question step by step." })
            }
            text(header)
        }

        val chatHistory = history.takeLast(8).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }

        // Emit incrementally from whichever model succeeds
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primary.startChat(history = chatHistory)
                val acc = StringBuilder()
                chat.sendMessageStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
                if (acc.isBlank()) throw EmptyPrimaryResponseException("Empty response from primary model.")
            }
            return@flow
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Teacher stream primary timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Teacher stream transient failure; failing over", e)
        }

        withTimeout(FALLBACK_TIMEOUT_MS) {
            val chat = fallback.startChat(history = chatHistory)
            val acc = StringBuilder()
            chat.sendMessageStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    emit(acc.toString())
                }
            }
            if (acc.isBlank()) throw IllegalStateException("The AI teacher returned an empty response. Please retry.")
        }
    }

    // --- 2. Structured Math Solver (with handwritten / photo math recognition) ---
    private val mathSchema = Schema.obj(
        properties = mapOf(
            "topic" to Schema.string("Identified mathematics topic"),
            "questionRead" to Schema.string("Exact question read or transcribed"),
            "formula" to Schema.string("Relevant formula or mathematical rule"),
            "givenData" to Schema.string("Known values and variables from the question"),
            "steps" to Schema.array(Schema.string(), "Ordered step-by-step solution instructions"),
            "calculations" to Schema.string("Clean worked-out calculations"),
            "finalAnswer" to Schema.string("Clear final answer with units if applicable"),
            "simpleExplanation" to Schema.string("Easy explanation suitable for the student's class"),
            "alternativeMethod" to Schema.string("Alternative method if helpful, or empty string"),
            "verification" to Schema.string("Check/proof substituting the answer back to verify correctness")
        )
    )

    suspend fun solveMathStructured(
        problemText: String,
        topicHint: String,
        classGrade: Int,
        board: String,
        language: AppLanguage,
        photoBitmap: Bitmap? = null
    ): MathSolution {
        val system = buildTeacherSystemInstruction(classGrade, board, language, schoolOnlyMode = true)
        fun cfg(level: ThinkingLevel) = generationConfig {
            responseMimeType = "application/json"
            responseSchema = mathSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
        val primary = Firebase.ai.generativeModel(PRIMARY_MODEL, cfg(ThinkingLevel.LOW), systemInstruction = system)
        val fallback = Firebase.ai.generativeModel(FALLBACK_MODEL, cfg(ThinkingLevel.MINIMAL), systemInstruction = system)

        val prompt = content("user") {
            if (photoBitmap != null) image(photoBitmap)
            text(
                """
                Solve this school mathematics problem completely step by step in ${language.aiLanguageName}.
                Student Level: Class $classGrade ($board). Topic hint: $topicHint.
                If there is a photograph, transcribe the math equation(s) carefully. If blurry, state in questionRead that the photo is unclear and request a clearer photo.
                Problem: ${problemText.ifBlank { "Solve the handwritten/printed math problem shown in the photo." }}
                Always verify your final calculation.
                """.trimIndent()
            )
        }

        val jsonStr = runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk -> buf.append(chunk.text.orEmpty()) }
            buf.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Math solver returned an empty response.")
        val json = JSONObject(jsonStr)
        val stepsArr = json.optJSONArray("steps")
        val steps = if (stepsArr != null) {
            (0 until stepsArr.length()).map { stepsArr.optString(it) }.filter { it.isNotBlank() }
        } else emptyList()

        return MathSolution(
            topic = json.optString("topic", topicHint),
            questionRead = json.optString("questionRead", problemText),
            formula = json.optString("formula", ""),
            givenData = json.optString("givenData", ""),
            steps = steps,
            calculations = json.optString("calculations", ""),
            finalAnswer = json.optString("finalAnswer", ""),
            simpleExplanation = json.optString("simpleExplanation", ""),
            alternativeMethod = json.optString("alternativeMethod", ""),
            verification = json.optString("verification", "")
        )
    }

    // --- 3. One-shot Streaming Utility for Homework, Writing, Notes & PDF Reader ---
    fun streamStudioTask(
        instructionPrompt: String,
        classGrade: Int,
        board: String,
        language: AppLanguage,
        photoBitmap: Bitmap? = null,
        pdfBytes: ByteArray? = null
    ): Flow<String> = flow {
        val system = buildTeacherSystemInstruction(classGrade, board, language, schoolOnlyMode = true)
        val (primary, fallback) = textModelPair(system)
        val prompt = content("user") {
            if (photoBitmap != null) image(photoBitmap)
            if (pdfBytes != null) inlineData(pdfBytes, "application/pdf")
            text(instructionPrompt)
        }

        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val acc = StringBuilder()
                primary.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
                if (acc.isBlank()) throw EmptyPrimaryResponseException("Empty response.")
            }
            return@flow
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Studio stream primary timed out; falling over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Studio stream transient failure; falling over", e)
        }

        withTimeout(FALLBACK_TIMEOUT_MS) {
            val acc = StringBuilder()
            fallback.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    emit(acc.toString())
                }
            }
            if (acc.isBlank()) throw IllegalStateException("Empty response returned. Please try again.")
        }
    }

    // --- 4. Structured Q&A Generator ---
    private val qaSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Heading for this Q&A set"),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "number" to Schema.integer("1-based question number"),
                        "questionType" to Schema.string("MCQ, Short, Long, etc."),
                        "question" to Schema.string("Question text"),
                        "options" to Schema.array(Schema.string(), "4 options if MCQ else empty list"),
                        "answer" to Schema.string("Correct answer or complete model answer"),
                        "explanation" to Schema.string("Brief teaching explanation")
                    )
                ),
                description = "Generated questions and answer keys"
            )
        )
    )

    suspend fun generateQaSetStructured(
        subject: String,
        chapterOrTopic: String,
        qaType: String,
        questionCount: Int,
        difficulty: String,
        classGrade: Int,
        board: String,
        language: AppLanguage
    ): QaSet {
        val system = buildTeacherSystemInstruction(classGrade, board, language, schoolOnlyMode = true)
        fun cfg(level: ThinkingLevel) = generationConfig {
            responseMimeType = "application/json"
            responseSchema = qaSchema
            maxOutputTokens = 8192
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
        val primary = Firebase.ai.generativeModel(PRIMARY_MODEL, cfg(ThinkingLevel.LOW), systemInstruction = system)
        val fallback = Firebase.ai.generativeModel(FALLBACK_MODEL, cfg(ThinkingLevel.MINIMAL), systemInstruction = system)

        val prompt = """
            Generate exactly $questionCount $qaType questions with accurate answer keys in ${language.aiLanguageName}.
            Class: Class $classGrade | Board: $board | Subject: $subject | Topic/Chapter: $chapterOrTopic | Difficulty: $difficulty.
            For MCQs provide 4 clear options; for non-MCQ types return an empty options array.
        """.trimIndent()

        val jsonStr = runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk -> buf.append(chunk.text.orEmpty()) }
            buf.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Q&A generator returned empty response.")
        val json = JSONObject(jsonStr)
        val arr = json.optJSONArray("items")
        val items = mutableListOf<QaItem>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val optsArr = obj.optJSONArray("options")
                val opts = if (optsArr != null) {
                    (0 until optsArr.length()).map { optsArr.optString(it) }
                } else emptyList()
                items += QaItem(
                    number = obj.optInt("number", i + 1),
                    questionType = obj.optString("questionType", qaType),
                    question = obj.optString("question"),
                    options = opts,
                    answer = obj.optString("answer"),
                    explanation = obj.optString("explanation")
                )
            }
        }
        return QaSet(title = json.optString("title", "$subject — $chapterOrTopic"), items = items)
    }

    // --- 5. Structured Quiz / Exam Generator ---
    private val quizSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Exam title"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "number" to Schema.integer("1-based question number"),
                        "question" to Schema.string("Clear multiple-choice question"),
                        "options" to Schema.array(Schema.string(), "Exactly 4 options"),
                        "correctIndex" to Schema.integer("0-based index of the correct option (0 to 3)"),
                        "explanation" to Schema.string("Short explanation why the answer is correct"),
                        "subTopic" to Schema.string("Short sub-topic name for weak-topic tracking")
                    )
                ),
                description = "Exam questions"
            )
        )
    )

    suspend fun generateQuizStructured(
        subject: String,
        topic: String,
        questionCount: Int,
        difficulty: String,
        classGrade: Int,
        board: String,
        language: AppLanguage
    ): GeneratedQuiz {
        val system = buildTeacherSystemInstruction(classGrade, board, language, schoolOnlyMode = true)
        fun cfg(level: ThinkingLevel) = generationConfig {
            responseMimeType = "application/json"
            responseSchema = quizSchema
            maxOutputTokens = 8192
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
        val primary = Firebase.ai.generativeModel(PRIMARY_MODEL, cfg(ThinkingLevel.LOW), systemInstruction = system)
        val fallback = Firebase.ai.generativeModel(FALLBACK_MODEL, cfg(ThinkingLevel.MINIMAL), systemInstruction = system)

        val prompt = """
            Create an exam quiz of exactly $questionCount multiple-choice questions in ${language.aiLanguageName}.
            Class: Class $classGrade | Board: $board | Subject: $subject | Topic: $topic | Difficulty: $difficulty.
            Every question must have exactly 4 distinct options and a verified correctIndex (0..3).
        """.trimIndent()

        val jsonStr = runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk -> buf.append(chunk.text.orEmpty()) }
            buf.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Exam generator returned empty response.")
        val json = JSONObject(jsonStr)
        val arr = json.optJSONArray("questions")
        val qs = mutableListOf<QuizQuestion>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val optsArr = obj.optJSONArray("options")
                val opts = if (optsArr != null) {
                    (0 until optsArr.length()).map { optsArr.optString(it) }
                } else listOf("A", "B", "C", "D")
                val fixedOpts = if (opts.size >= 4) opts.take(4) else opts + List(4 - opts.size) { "—" }
                qs += QuizQuestion(
                    number = obj.optInt("number", i + 1),
                    question = obj.optString("question"),
                    options = fixedOpts,
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, 3),
                    explanation = obj.optString("explanation"),
                    subTopic = obj.optString("subTopic", topic).ifBlank { topic }
                )
            }
        }
        if (qs.isEmpty()) throw IllegalStateException("No exam questions could be generated.")
        return GeneratedQuiz(
            title = json.optString("title", "$subject Exam: $topic"),
            subject = subject,
            topic = topic,
            difficulty = difficulty,
            timeLimitMinutes = (qs.size * 1).coerceIn(3, 30),
            questions = qs
        )
    }
}
