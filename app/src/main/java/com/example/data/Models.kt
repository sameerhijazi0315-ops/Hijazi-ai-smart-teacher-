package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Student",
    val email: String = "",
    val photoUrl: String? = null,
    val language: String = "EN",
    val country: String = "Pakistan",
    val educationBoard: String = "Federal Board (FBISE)",
    val classGrade: Int = 10,
    val academicGroup: String = "Science",
    val themeMode: String = "SYSTEM",
    val voiceSpeed: Double = 1.0,
    val learningPoints: Long = 0L,
    val streakDays: Long = 1L,
    val totalQuestionsAsked: Long = 0L,
    val totalMathSolved: Long = 0L,
    val totalNotesCreated: Long = 0L,
    val totalTestsTaken: Long = 0L,
    val totalStudyMinutes: Long = 0L,
    val lastActiveDate: String = "",
    val parentPinEnabled: Boolean = false,
    val parentPin: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val level: Int
        get() = ((learningPoints / 100L) + 1L).toInt().coerceAtLeast(1)
}

@Keep
@IgnoreExtraProperties
data class ConversationEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "General",
    val language: String = "EN",
    val mode: String = "TEACHER",
    val prompt: String = "",
    val response: String = "",
    val hasAttachment: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "Notes",
    val subject: String = "General",
    val language: String = "EN",
    val classGrade: Int = 10,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TestResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val topic: String = "",
    val board: String = "",
    val classGrade: Int = 10,
    val language: String = "EN",
    val difficulty: String = "Medium",
    val totalMarks: Int = 0,
    val obtainedMarks: Int = 0,
    val percentage: Double = 0.0,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val timeTakenSeconds: Int = 0,
    val weakTopics: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "Mathematics",
    val dayLabel: String = "Today",
    val timeLabel: String = "5:00 PM",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "",
    val announcement: String = "",
    val schoolOnlyModeEnabled: Boolean = true,
    val freeDailyQuestionLimit: Int = 25,
    val premiumPriceLabel: String = "PKR 499 / month",
    val supportedBoardsSummary: String = "Sindh, Karachi BSEK, Punjab, Federal, KPK, Balochistan, O/A-Level",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Domain models for AI structured output & chat
data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val attachmentLabel: String? = null,
    val subject: String = "General",
    val isStreaming: Boolean = false
)

data class MathSolution(
    val topic: String,
    val questionRead: String,
    val formula: String,
    val givenData: String,
    val steps: List<String>,
    val calculations: String,
    val finalAnswer: String,
    val simpleExplanation: String,
    val alternativeMethod: String,
    val verification: String
) {
    fun toPlainText(): String = buildString {
        appendLine("Topic: $topic")
        appendLine("Question: $questionRead")
        appendLine()
        appendLine("Formula:")
        appendLine(formula)
        appendLine()
        if (givenData.isNotBlank()) {
            appendLine("Given Data:")
            appendLine(givenData)
            appendLine()
        }
        appendLine("Step-by-Step Solution:")
        steps.forEachIndexed { idx, step -> appendLine("${idx + 1}. $step") }
        appendLine()
        appendLine("Calculations:")
        appendLine(calculations)
        appendLine()
        appendLine("Final Answer: $finalAnswer")
        appendLine()
        appendLine("Simple Explanation:")
        appendLine(simpleExplanation)
        if (alternativeMethod.isNotBlank()) {
            appendLine()
            appendLine("Alternative Method:")
            appendLine(alternativeMethod)
        }
        appendLine()
        appendLine("Verification:")
        appendLine(verification)
    }
}

data class QaItem(
    val number: Int,
    val questionType: String,
    val question: String,
    val options: List<String>,
    val answer: String,
    val explanation: String
)

data class QaSet(
    val title: String,
    val items: List<QaItem>
) {
    fun toPlainText(): String = buildString {
        appendLine(title)
        appendLine()
        items.forEach { item ->
            appendLine("Q${item.number}. [${item.questionType}] ${item.question}")
            item.options.forEachIndexed { i, opt -> appendLine("   ${('A' + i)}) $opt") }
            appendLine("Answer: ${item.answer}")
            if (item.explanation.isNotBlank()) appendLine("Explanation: ${item.explanation}")
            appendLine()
        }
    }
}

data class QuizQuestion(
    val number: Int,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val subTopic: String
)

data class GeneratedQuiz(
    val title: String,
    val subject: String,
    val topic: String,
    val difficulty: String,
    val timeLimitMinutes: Int,
    val questions: List<QuizQuestion>
)
