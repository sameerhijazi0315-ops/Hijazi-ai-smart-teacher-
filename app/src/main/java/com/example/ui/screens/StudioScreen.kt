package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.CurriculumData
import com.example.core.MediaUtils
import com.example.core.TtsController
import com.example.data.StudentProfile
import com.example.data.StudyNote
import com.example.data.TestResult
import com.example.ui.AiTaskState
import com.example.ui.AiTeacherViewModel
import com.example.ui.components.ErrorBanner
import com.example.ui.components.ResponseActionBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AcademicAmber
import com.example.ui.theme.AcademicEmerald
import com.example.ui.theme.AcademicPlum
import com.example.ui.theme.AcademicSky
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary

enum class StudioTool {
    HUB,
    SUBJECTS,
    HOMEWORK,
    WRITING,
    QA_GENERATOR,
    NOTES_PDF,
    EXAMS
}

private data class StudioHubItem(
    val tool: StudioTool,
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun StudioScreen(
    activeTool: StudioTool,
    onToolChanged: (StudioTool) -> Unit,
    profile: StudentProfile,
    language: AppLanguage,
    aiViewModel: AiTeacherViewModel,
    ttsController: TtsController,
    notes: List<StudyNote>,
    testResults: List<TestResult>,
    onOpenTeacherWithTopic: (subject: String, prompt: String) -> Unit,
    onSaveNote: (title: String, category: String, subject: String, content: String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onSaveTestResult: (
        subject: String,
        topic: String,
        difficulty: String,
        totalMarks: Int,
        obtainedMarks: Int,
        correct: Int,
        incorrect: Int,
        seconds: Int,
        weakTopics: List<String>
    ) -> Unit,
    onNotify: (String) -> Unit
) {
    if (activeTool != StudioTool.HUB) {
        BackHandler { onToolChanged(StudioTool.HUB) }
    }

    when (activeTool) {
        StudioTool.HUB -> StudioHubView(onToolChanged)
        StudioTool.SUBJECTS -> AllSubjectsSubScreen(
            language = language,
            onBack = { onToolChanged(StudioTool.HUB) },
            onSelectTopic = onOpenTeacherWithTopic
        )
        StudioTool.HOMEWORK -> HomeworkSubScreen(
            profile = profile,
            language = language,
            aiViewModel = aiViewModel,
            ttsController = ttsController,
            onBack = { onToolChanged(StudioTool.HUB) },
            onSaveNote = onSaveNote,
            onNotify = onNotify
        )
        StudioTool.WRITING -> WritingSubScreen(
            profile = profile,
            language = language,
            aiViewModel = aiViewModel,
            ttsController = ttsController,
            onBack = { onToolChanged(StudioTool.HUB) },
            onSaveNote = onSaveNote,
            onNotify = onNotify
        )
        StudioTool.QA_GENERATOR -> QaGeneratorSubScreen(
            profile = profile,
            language = language,
            aiViewModel = aiViewModel,
            ttsController = ttsController,
            onBack = { onToolChanged(StudioTool.HUB) },
            onSaveNote = onSaveNote,
            onNotify = onNotify
        )
        StudioTool.NOTES_PDF -> NotesAndPdfSubScreen(
            profile = profile,
            language = language,
            aiViewModel = aiViewModel,
            ttsController = ttsController,
            notes = notes,
            onBack = { onToolChanged(StudioTool.HUB) },
            onSaveNote = onSaveNote,
            onDeleteNote = onDeleteNote,
            onNotify = onNotify
        )
        StudioTool.EXAMS -> ExamsSubScreen(
            profile = profile,
            language = language,
            aiViewModel = aiViewModel,
            testResults = testResults,
            onBack = { onToolChanged(StudioTool.HUB) },
            onSaveTestResult = onSaveTestResult,
            onPracticeWeakTopic = onOpenTeacherWithTopic,
            onNotify = onNotify
        )
    }
}

@Composable
private fun StudioHubView(onOpen: (StudioTool) -> Unit) {
    val strings = LocalAppStrings.current
    val itemsList = listOf(
        StudioHubItem(StudioTool.SUBJECTS, strings.moduleSubjects, strings.moduleSubjectsDesc, Icons.AutoMirrored.Rounded.MenuBook, AcademicPlum),
        StudioHubItem(StudioTool.HOMEWORK, strings.moduleHomework, strings.moduleHomeworkDesc, Icons.Rounded.Assignment, AcademicEmerald),
        StudioHubItem(StudioTool.WRITING, strings.moduleWriting, strings.moduleWritingDesc, Icons.Rounded.EditNote, AcademicAmber),
        StudioHubItem(StudioTool.QA_GENERATOR, strings.moduleQaGen, strings.moduleQaGenDesc, Icons.Rounded.Quiz, AcademicSky),
        StudioHubItem(StudioTool.NOTES_PDF, strings.moduleNotesPdf, strings.moduleNotesPdfDesc, Icons.Rounded.Description, NavyContainer),
        StudioHubItem(StudioTool.EXAMS, strings.moduleExams, strings.moduleExamsDesc, Icons.Rounded.School, AcademicEmerald)
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(title = strings.navStudio, subtitle = strings.tagline)
                Spacer(modifier = Modifier.height(6.dp))
            }
            items(itemsList) { item ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(item.tool) }
                        .testTag("studio_${item.tool.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(item.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(item.icon, contentDescription = null, tint = item.accent, modifier = Modifier.size(26.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(item.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun StudioSubTopBar(title: String, onBack: () -> Unit) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun AllSubjectsSubScreen(
    language: AppLanguage,
    onBack: () -> Unit,
    onSelectTopic: (subject: String, prompt: String) -> Unit
) {
    val strings = LocalAppStrings.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
            StudioSubTopBar(strings.moduleSubjects, onBack)
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(CurriculumData.subjects, key = { it.id }) { subject ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(subject.accent)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(subject.localizedName(language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(subject.topics) { topic ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            onSelectTopic(
                                                subject.nameEn,
                                                "Teach me \"$topic\" in ${subject.nameEn} step by step with simple examples and 2 practice questions."
                                            )
                                        },
                                        label = { Text(topic) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeworkSubScreen(
    profile: StudentProfile,
    language: AppLanguage,
    aiViewModel: AiTeacherViewModel,
    ttsController: TtsController,
    onBack: () -> Unit,
    onSaveNote: (title: String, category: String, subject: String, content: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val state by aiViewModel.homeworkState.collectAsStateWithLifecycle()
    val isSpeaking by ttsController.isSpeaking.collectAsStateWithLifecycle()

    var selectedType by remember { mutableStateOf(CurriculumData.homeworkTypes.first()) }
    var selectedSubject by remember { mutableStateOf("English") }
    var questionText by remember { mutableStateOf("") }
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoBitmap = MediaUtils.loadScaledBitmap(context, uri)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
            StudioSubTopBar(strings.moduleHomework, onBack)
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CurriculumData.homeworkTypes) { t ->
                            FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t) })
                        }
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CurriculumData.subjects) { s ->
                            FilterChip(selected = selectedSubject == s.nameEn, onClick = { selectedSubject = s.nameEn }, label = { Text(s.localizedName(language)) })
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = questionText,
                        onValueChange = { questionText = it },
                        placeholder = { Text("Paste or type your homework exercise here...") },
                        minLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (photoBitmap != null) {
                    item {
                        photoBitmap?.let { previewBmp ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .padding(8.dp)
                            ) {
                                Image(
                                    bitmap = previewBmp.asImageBitmap(),
                                    contentDescription = "Homework photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(50.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Worksheet photo attached", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = { photoBitmap = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove")
                                }
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.attachPhoto)
                        }
                        Button(
                            onClick = {
                                aiViewModel.solveHomework(selectedType, selectedSubject, questionText, profile.classGrade, profile.educationBoard, language, photoBitmap)
                            },
                            enabled = state !is AiTaskState.Loading && (questionText.isNotBlank() || photoBitmap != null),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = GoldBright),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.solveStepByStep)
                        }
                    }
                }
                item {
                    StreamingResultBlock(
                        state = state,
                        isSpeaking = isSpeaking,
                        title = "$selectedSubject Homework",
                        category = "Homework",
                        subject = selectedSubject,
                        classGrade = profile.classGrade,
                        board = profile.educationBoard,
                        language = language,
                        ttsController = ttsController,
                        onSaveNote = onSaveNote,
                        onNotify = onNotify
                    )
                }
            }
        }
    }
}

@Composable
private fun WritingSubScreen(
    profile: StudentProfile,
    language: AppLanguage,
    aiViewModel: AiTeacherViewModel,
    ttsController: TtsController,
    onBack: () -> Unit,
    onSaveNote: (title: String, category: String, subject: String, content: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val state by aiViewModel.writingState.collectAsStateWithLifecycle()
    val isSpeaking by ttsController.isSpeaking.collectAsStateWithLifecycle()

    var docType by remember { mutableStateOf(CurriculumData.writingTypes.first()) }
    var topic by remember { mutableStateOf("") }
    var wordCount by remember { mutableIntStateOf(200) }
    var style by remember { mutableStateOf("Formal") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
            StudioSubTopBar(strings.moduleWriting, onBack)
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CurriculumData.writingTypes) { t ->
                            FilterChip(selected = docType == t, onClick = { docType = t }, label = { Text(t) })
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Topic / Reason") },
                        placeholder = { Text("e.g., 2 days sick leave due to fever / Essay on My Country") },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Formal", "Simple", "Detailed").forEach { s ->
                            FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s) })
                        }
                    }
                }
                item {
                    Column {
                        Text("Target Length: ~$wordCount words", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = wordCount.toFloat(),
                            onValueChange = { wordCount = it.toInt() },
                            valueRange = 80f..500f
                        )
                    }
                }
                item {
                    Button(
                        onClick = {
                            aiViewModel.generateWriting(docType, topic, wordCount, style, profile.classGrade, profile.educationBoard, language)
                        },
                        enabled = state !is AiTaskState.Loading && topic.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = GoldBright),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text(strings.generateBtn, fontWeight = FontWeight.Bold)
                    }
                }
                item {
                    StreamingResultBlock(
                        state = state,
                        isSpeaking = isSpeaking,
                        title = "$docType: $topic".take(80),
                        category = "Writing",
                        subject = if (language == AppLanguage.UR) "Urdu" else if (language == AppLanguage.AR) "Arabic" else "English",
                        classGrade = profile.classGrade,
                        board = profile.educationBoard,
                        language = language,
                        ttsController = ttsController,
                        onSaveNote = onSaveNote,
                        onNotify = onNotify
                    )
                }
            }
        }
    }
}

@Composable
internal fun StreamingResultBlock(
    state: AiTaskState<String>,
    isSpeaking: Boolean,
    title: String,
    category: String,
    subject: String,
    classGrade: Int,
    board: String,
    language: AppLanguage,
    ttsController: TtsController,
    onSaveNote: (title: String, category: String, subject: String, content: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    when (state) {
        AiTaskState.Idle -> Unit
        AiTaskState.Loading -> {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(strings.thinkingLabel, style = MaterialTheme.typography.bodyMedium)
            }
        }
        is AiTaskState.Streaming -> {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(state.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
            }
        }
        is AiTaskState.Success -> {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(state.data, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    ResponseActionBar(
                        isSpeaking = isSpeaking,
                        onCopy = {
                            MediaUtils.copyToClipboard(context, title, state.data)
                            onNotify(strings.copied)
                        },
                        onSpeakToggle = {
                            if (isSpeaking) ttsController.stop() else ttsController.speak(state.data, language, category)
                        },
                        onSaveNote = { onSaveNote(title, category, subject, state.data) },
                        onExportPdf = {
                            MediaUtils.exportNoteAsPdfAndShare(
                                context,
                                title = title,
                                subtitle = "$category • Class $classGrade • $board",
                                content = state.data
                            ).onFailure { onNotify(it.localizedMessage ?: "PDF export failed.") }
                        }
                    )
                }
            }
        }
        is AiTaskState.Error -> {
            ErrorBanner(message = state.message)
        }
    }
}
