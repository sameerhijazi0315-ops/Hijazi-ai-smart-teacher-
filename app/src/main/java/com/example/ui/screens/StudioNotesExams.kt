package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.core.CurriculumData
import com.example.core.MediaUtils
import com.example.core.TtsController
import com.example.data.GeneratedQuiz
import com.example.data.StudentProfile
import com.example.data.StudyNote
import com.example.data.TestResult
import com.example.ui.AiTaskState
import com.example.ui.AiTeacherViewModel
import com.example.ui.components.ErrorBanner
import com.example.ui.components.ResponseActionBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AcademicEmerald
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyPrimary
import kotlinx.coroutines.delay

// --- Q&A Generator ---
@Composable
fun QaGeneratorSubScreen(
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
    val state by aiViewModel.qaState.collectAsStateWithLifecycle()
    val isSpeaking by ttsController.isSpeaking.collectAsStateWithLifecycle()

    var subject by remember { mutableStateOf("Physics") }
    var topic by remember { mutableStateOf("") }
    var qaType by remember { mutableStateOf("MCQs") }
    var count by remember { mutableIntStateOf(5) }
    var difficulty by remember { mutableStateOf("Medium") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
            StudioSubTopBar(strings.moduleQaGen, onBack)
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CurriculumData.subjects) { s ->
                            FilterChip(selected = subject == s.nameEn, onClick = { subject = s.nameEn }, label = { Text(s.localizedName(language)) })
                        }
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CurriculumData.qaTypes) { t ->
                            FilterChip(selected = qaType == t, onClick = { qaType = t }, label = { Text(t) })
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Chapter or Topic") },
                        placeholder = { Text("e.g., Force & Motion / Chapter 2 Acids and Bases") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Easy", "Medium", "Hard").forEach { d ->
                            FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d) })
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        listOf(5, 8, 10).forEach { n ->
                            FilterChip(selected = count == n, onClick = { count = n }, label = { Text("$n Qs") })
                        }
                    }
                }
                item {
                    Button(
                        onClick = {
                            aiViewModel.generateQaSet(subject, topic, qaType, count, difficulty, profile.classGrade, profile.educationBoard, language)
                        },
                        enabled = state !is AiTaskState.Loading && topic.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = GoldBright),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (state is AiTaskState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = GoldBright, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(strings.generateBtn, fontWeight = FontWeight.Bold)
                    }
                }
                when (val s = state) {
                    is AiTaskState.Error -> item { ErrorBanner(s.message) }
                    is AiTaskState.Success -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(s.data.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                OutlinedButton(
                                    onClick = {
                                        onSaveNote(s.data.title, "Q&A", subject, s.data.toPlainText())
                                    }
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.saveToNotes)
                                }
                            }
                            ResponseActionBar(
                                isSpeaking = isSpeaking,
                                onCopy = {
                                    MediaUtils.copyToClipboard(context, s.data.title, s.data.toPlainText())
                                    onNotify(strings.copied)
                                },
                                onSpeakToggle = {
                                    if (isSpeaking) ttsController.stop() else ttsController.speak(s.data.toPlainText(), language, "qa_set")
                                },
                                onSaveNote = { onSaveNote(s.data.title, "Q&A", subject, s.data.toPlainText()) },
                                onExportPdf = {
                                    MediaUtils.exportNoteAsPdfAndShare(context, s.data.title, "$subject • $qaType", s.data.toPlainText())
                                        .onFailure { onNotify(it.localizedMessage ?: "Export failed") }
                                }
                            )
                        }
                        items(s.data.items, key = { it.number }) { item ->
                            var expanded by remember { mutableStateOf(false) }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Text(
                                            "Q${item.number}. ${item.question}",
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = "Toggle answer"
                                        )
                                    }
                                    item.options.forEachIndexed { idx, opt ->
                                        Text("  ${('A' + idx)}) $opt", style = MaterialTheme.typography.bodySmall)
                                    }
                                    AnimatedVisibility(visible = expanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 6.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                                                .padding(10.dp)
                                        ) {
                                            Text("Answer: ${item.answer}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                            if (item.explanation.isNotBlank()) {
                                                Text(item.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}

// --- Notes & PDF Reader Library ---
@Composable
fun NotesAndPdfSubScreen(
    profile: StudentProfile,
    language: AppLanguage,
    aiViewModel: AiTeacherViewModel,
    ttsController: TtsController,
    notes: List<StudyNote>,
    onBack: () -> Unit,
    onSaveNote: (title: String, category: String, subject: String, content: String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val genState by aiViewModel.notesGenState.collectAsStateWithLifecycle()
    val isSpeaking by ttsController.isSpeaking.collectAsStateWithLifecycle()

    var noteMode by remember { mutableStateOf(CurriculumData.noteModes.first()) }
    var subject by remember { mutableStateOf("Biology") }
    var topic by remember { mutableStateOf("") }
    var pdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pdfName by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            MediaUtils.readPdfBytes(context, uri)
                .onSuccess { (name, bytes) ->
                    pdfName = name
                    pdfBytes = bytes
                    onNotify("Attached $name")
                }
                .onFailure { onNotify(it.localizedMessage ?: "Failed to load PDF") }
        }
    }

    val filteredNotes = remember(notes, searchQuery) {
        if (searchQuery.isBlank()) notes
        else notes.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.subject.contains(searchQuery, ignoreCase = true) ||
                it.content.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
            StudioSubTopBar(strings.moduleNotesPdf, onBack)
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CurriculumData.noteModes) { m ->
                            FilterChip(selected = noteMode == m, onClick = { noteMode = m }, label = { Text(m) })
                        }
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CurriculumData.subjects) { s ->
                            FilterChip(selected = subject == s.nameEn, onClick = { subject = s.nameEn }, label = { Text(s.localizedName(language)) })
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Chapter / Lesson Topic") },
                        placeholder = { Text("e.g., Cell Division / Photosynthesis — or upload a PDF") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(pdfName?.take(14) ?: strings.attachPdf, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                aiViewModel.generateNotesOrReadPdf(
                                    noteMode, subject, topic, profile.classGrade, profile.educationBoard, language, pdfBytes, pdfName
                                )
                            },
                            enabled = genState !is AiTaskState.Loading && (topic.isNotBlank() || pdfBytes != null),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = GoldBright),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.newNoteBtn)
                        }
                    }
                }
                item {
                    StreamingResultBlock(
                        state = genState,
                        isSpeaking = isSpeaking,
                        title = topic.ifBlank { pdfName ?: "$subject Notes" }.take(80),
                        category = if (pdfBytes != null) "PDF" else "Notes",
                        subject = subject,
                        classGrade = profile.classGrade,
                        board = profile.educationBoard,
                        language = language,
                        ttsController = ttsController,
                        onSaveNote = onSaveNote,
                        onNotify = onNotify
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    SectionHeader("Saved Study Library (${notes.size})")
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search saved notes...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (filteredNotes.isEmpty()) {
                    item {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_empty_notes)
                        } else null
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AsyncImage(
                                model = R.drawable.img_empty_notes,
                                contentDescription = strings.notesEmptyTitle,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(130.dp).clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(strings.notesEmptyTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                strings.notesEmptyTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                } else {
                    items(filteredNotes, key = { it.id }) { note ->
                        var expanded by remember { mutableStateOf(false) }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${note.category} • ${note.subject} • Class ${note.classGrade}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldAccent
                                        )
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, modifier = Modifier.size(20.dp))
                                    }
                                }
                                AnimatedVisibility(visible = expanded) {
                                    Column(modifier = Modifier.padding(top = 8.dp)) {
                                        Text(note.content, style = MaterialTheme.typography.bodySmall)
                                        ResponseActionBar(
                                            isSpeaking = isSpeaking,
                                            onCopy = {
                                                MediaUtils.copyToClipboard(context, note.title, note.content)
                                                onNotify(strings.copied)
                                            },
                                            onSpeakToggle = {
                                                if (isSpeaking) ttsController.stop() else ttsController.speak(note.content, AppLanguage.fromCode(note.language), note.id)
                                            },
                                            onSaveNote = { onNotify("Already saved in your library") },
                                            onExportPdf = {
                                                MediaUtils.exportNoteAsPdfAndShare(
                                                    context, note.title, "${note.subject} • Class ${note.classGrade}", note.content
                                                ).onFailure { onNotify(it.localizedMessage ?: "Export failed") }
                                            }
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
}

// --- Timed Examination & Quiz Runner ---
@Composable
fun ExamsSubScreen(
    profile: StudentProfile,
    language: AppLanguage,
    aiViewModel: AiTeacherViewModel,
    testResults: List<TestResult>,
    onBack: () -> Unit,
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
    onPracticeWeakTopic: (subject: String, prompt: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val quizState by aiViewModel.quizState.collectAsStateWithLifecycle()

    var subject by remember { mutableStateOf("Mathematics") }
    var topic by remember { mutableStateOf("Algebra & Linear Equations") }
    var count by remember { mutableIntStateOf(5) }
    var difficulty by remember { mutableStateOf("Medium") }

    var currentIndex by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<Int, Int>() }
    var submitted by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    val activeQuiz: GeneratedQuiz? = (quizState as? AiTaskState.Success)?.data

    LaunchedEffect(activeQuiz, submitted) {
        if (activeQuiz != null && !submitted) {
            elapsedSeconds = 0
            selectedAnswers.clear()
            currentIndex = 0
            while (!submitted) {
                delay(1000L)
                elapsedSeconds++
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
            StudioSubTopBar(strings.moduleExams, onBack)
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeQuiz == null) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CurriculumData.subjects) { s ->
                                FilterChip(selected = subject == s.nameEn, onClick = { subject = s.nameEn }, label = { Text(s.localizedName(language)) })
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("Exam Topic / Chapter") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Easy", "Medium", "Hard").forEach { d ->
                                FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d) })
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            listOf(5, 8, 10).forEach { n ->
                                FilterChip(selected = count == n, onClick = { count = n }, label = { Text("$n Qs") })
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = {
                                submitted = false
                                aiViewModel.generateQuiz(subject, topic, count, difficulty, profile.classGrade, profile.educationBoard, language)
                            },
                            enabled = quizState !is AiTaskState.Loading && topic.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = GoldBright),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            if (quizState is AiTaskState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = GoldBright, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(strings.startExamBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (quizState is AiTaskState.Error) {
                        item { ErrorBanner((quizState as AiTaskState.Error).message) }
                    }
                    if (testResults.isNotEmpty()) {
                        item { SectionHeader("Past Exam Results") }
                        items(testResults.take(8), key = { it.id }) { res ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${res.subject}: ${res.topic}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${res.obtainedMarks}/${res.totalMarks} marks • ${res.timeTakenSeconds}s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        "${res.percentage.toInt()}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = if (res.percentage >= 70.0) AcademicEmerald else GoldAccent
                                    )
                                }
                            }
                        }
                    }
                } else if (!submitted) {
                    val q = activeQuiz.questions[currentIndex]
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Question ${currentIndex + 1} / ${activeQuiz.questions.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldAccent)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${elapsedSeconds / 60}:${"%02d".format(elapsedSeconds % 60)}", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (currentIndex + 1).toFloat() / activeQuiz.questions.size },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        )
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(q.question, style = MaterialTheme.typography.titleMedium)
                                q.options.forEachIndexed { optIdx, optText ->
                                    val chosen = selectedAnswers[currentIndex] == optIdx
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (chosen) NavyPrimary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, if (chosen) GoldBright else MaterialTheme.colorScheme.outlineVariant),
                                        onClick = { selectedAnswers[currentIndex] = optIdx },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${('A' + optIdx)})  $optText",
                                            color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (currentIndex > 0) {
                                OutlinedButton(onClick = { currentIndex-- }, modifier = Modifier.weight(1f)) {
                                    Text(strings.back)
                                }
                            }
                            if (currentIndex < activeQuiz.questions.lastIndex) {
                                Button(
                                    onClick = { currentIndex++ },
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = GoldBright),
                                    modifier = Modifier.weight(1f)
                                ) { Text(strings.nextQuestion) }
                            } else {
                                Button(
                                    onClick = {
                                        submitted = true
                                        val correct = activeQuiz.questions.indices.count { i ->
                                            selectedAnswers[i] == activeQuiz.questions[i].correctIndex
                                        }
                                        val total = activeQuiz.questions.size
                                        val weak = activeQuiz.questions.mapIndexedNotNull { i, item ->
                                            if (selectedAnswers[i] != item.correctIndex) item.subTopic else null
                                        }.distinct()
                                        onSaveTestResult(
                                            activeQuiz.subject, activeQuiz.topic, activeQuiz.difficulty,
                                            total, correct, correct, total - correct, elapsedSeconds, weak
                                        )
                                        onNotify("Exam graded & saved (+${25 + correct * 5} pts)")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AcademicEmerald, contentColor = Color.White),
                                    modifier = Modifier.weight(1f)
                                ) { Text(strings.submitExamBtn, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                } else {
                    // Result Summary
                    val correct = activeQuiz.questions.indices.count { i ->
                        selectedAnswers[i] == activeQuiz.questions[i].correctIndex
                    }
                    val total = activeQuiz.questions.size
                    val pct = (correct * 100) / total
                    val weakTopics = activeQuiz.questions.mapIndexedNotNull { i, q ->
                        if (selectedAnswers[i] != q.correctIndex) q.subTopic else null
                    }.distinct()

                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                            border = BorderStroke(1.5.dp, GoldBright),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(strings.scoreSummary, style = MaterialTheme.typography.titleMedium, color = GoldBright)
                                Text(
                                    "$pct%",
                                    style = MaterialTheme.typography.displaySmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "$correct / $total correct  •  ${elapsedSeconds}s",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                    if (weakTopics.isNotEmpty()) {
                        item {
                            Text(strings.weakTopicsLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(weakTopics) { wt ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onPracticeWeakTopic(activeQuiz.subject, "Help me master \"$wt\" in ${activeQuiz.subject} because I missed a quiz question on it.") },
                                        label = { Text("${strings.practiceWeakTopic}: $wt") }
                                    )
                                }
                            }
                        }
                    }
                    items(activeQuiz.questions, key = { it.number }) { q ->
                        val chosen = selectedAnswers[q.number - 1]
                        val isRight = chosen == q.correctIndex
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isRight) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isRight) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AcademicEmerald, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Q${q.number}. ${q.question}", style = MaterialTheme.typography.titleSmall)
                                }
                                Text("Correct: ${q.options[q.correctIndex]}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text(q.explanation, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = { aiViewModel.resetQuiz(); submitted = false },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = GoldBright),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) { Text("Take Another Exam") }
                    }
                }
            }
        }
    }
}
