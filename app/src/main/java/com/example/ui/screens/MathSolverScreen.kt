package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.core.CurriculumData
import com.example.core.MediaUtils
import com.example.core.TtsController
import com.example.data.MathSolution
import com.example.data.StudentProfile
import com.example.ui.AiTaskState
import com.example.ui.AiTeacherViewModel
import com.example.ui.components.ErrorBanner
import com.example.ui.components.MathGraphCanvas
import com.example.ui.components.ResponseActionBar
import com.example.ui.theme.AcademicEmerald
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MathSolverScreen(
    profile: StudentProfile,
    language: AppLanguage,
    aiViewModel: AiTeacherViewModel,
    ttsController: TtsController,
    onSaveNote: (title: String, category: String, subject: String, content: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val mathState by aiViewModel.mathState.collectAsStateWithLifecycle()
    val isSpeaking by ttsController.isSpeaking.collectAsStateWithLifecycle()

    var problemText by remember { mutableStateOf("") }
    var selectedTopic by remember { mutableStateOf("Algebra & Equations") }
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showFormulasSheet by remember { mutableStateOf(false) }
    var showGraphSheet by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoBitmap = MediaUtils.loadScaledBitmap(context, uri)
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            photoBitmap = MediaUtils.loadScaledBitmap(context, uri)
        }
    }
    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val uri = MediaUtils.createCameraCaptureUri(context)
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            } catch (_: Exception) {
                onNotify("No camera app is available on this device.")
            }
        } else {
            onNotify("Camera permission is needed to scan math equations.")
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Blueprint Hero Banner
            item {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_math_banner)
                } else null
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_math_banner,
                            contentDescription = null,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(NavyDeep.copy(alpha = 0.88f), NavyPrimary.copy(alpha = 0.35f))
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                strings.moduleMathSolver,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${strings.classLabel} ${profile.classGrade} • ${profile.educationBoard}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldBright
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = GoldBright,
                                    onClick = { showFormulasSheet = true },
                                    modifier = Modifier.testTag("math_formulas_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Functions, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.formulaLibrary, style = MaterialTheme.typography.labelMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.16f),
                                    onClick = { showGraphSheet = true },
                                    modifier = Modifier.testTag("math_graph_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.graphSketcher, style = MaterialTheme.typography.labelMedium, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Topic chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CurriculumData.mathTopics) { topic ->
                        FilterChip(
                            selected = selectedTopic == topic,
                            onClick = { selectedTopic = topic },
                            label = { Text(topic) }
                        )
                    }
                }
            }

            // Input card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = problemText,
                            onValueChange = { problemText = it },
                            placeholder = { Text(strings.mathHint) },
                            minLines = 3,
                            maxLines = 6,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("math_problem_input")
                        )

                        val previewBmp = photoBitmap
                        if (previewBmp != null) {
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
                                    contentDescription = "Math problem photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Handwritten / textbook photo attached", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = { photoBitmap = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove photo")
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.attachPhoto, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                    if (ok) {
                                        val uri = MediaUtils.createCameraCaptureUri(context)
                                        pendingCameraUri = uri
                                        cameraLauncher.launch(uri)
                                    } else {
                                        cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.takePhoto, maxLines = 1)
                            }
                        }

                        Button(
                            onClick = {
                                aiViewModel.solveMath(
                                    problemText = problemText,
                                    topicHint = selectedTopic,
                                    classGrade = profile.classGrade,
                                    board = profile.educationBoard,
                                    language = language,
                                    photoBitmap = photoBitmap
                                )
                            },
                            enabled = mathState !is AiTaskState.Loading && (problemText.isNotBlank() || photoBitmap != null),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = GoldBright),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("math_solve_button")
                        ) {
                            if (mathState is AiTaskState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = GoldBright, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.thinkingLabel)
                            } else {
                                Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.solveStepByStep, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Solution display
            when (val state = mathState) {
                is AiTaskState.Error -> {
                    item {
                        ErrorBanner(
                            message = state.message,
                            onRetry = {
                                aiViewModel.solveMath(
                                    problemText, selectedTopic, profile.classGrade, profile.educationBoard, language, photoBitmap
                                )
                            }
                        )
                    }
                }
                is AiTaskState.Success -> {
                    item {
                        MathSolutionView(
                            solution = state.data,
                            isSpeaking = isSpeaking,
                            onCopy = {
                                MediaUtils.copyToClipboard(context, "Math Solution", state.data.toPlainText())
                                onNotify(strings.copied)
                            },
                            onSpeakToggle = {
                                if (isSpeaking) ttsController.stop()
                                else ttsController.speak(state.data.toPlainText(), language, "math_sol")
                            },
                            onSaveNote = {
                                onSaveNote(
                                    "Math: ${state.data.topic}",
                                    "Math",
                                    "Mathematics",
                                    state.data.toPlainText()
                                )
                            },
                            onExportPdf = {
                                MediaUtils.exportNoteAsPdfAndShare(
                                    context = context,
                                    title = "Math Solution: ${state.data.topic}",
                                    subtitle = "Class ${profile.classGrade} • ${profile.educationBoard}",
                                    content = state.data.toPlainText()
                                ).onFailure { onNotify(it.localizedMessage ?: "PDF export failed.") }
                            }
                        )
                    }
                }
                else -> Unit
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showFormulasSheet) {
        ModalBottomSheet(onDismissRequest = { showFormulasSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(strings.formulaLibrary, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(420.dp)
                ) {
                    items(CurriculumData.formulaLibrary) { f ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                Text("${f.category} • ${f.title}", style = MaterialTheme.typography.labelMedium, color = GoldAccent, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(f.formula, style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFamily)
                                Text(f.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showGraphSheet) {
        GraphSketcherSheet(onDismiss = { showGraphSheet = false })
    }
}

@Composable
private fun MathSolutionView(
    solution: MathSolution,
    isSpeaking: Boolean,
    onCopy: () -> Unit,
    onSpeakToggle: () -> Unit,
    onSaveNote: () -> Unit,
    onExportPdf: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Final Answer highlight card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = NavyPrimary),
            border = BorderStroke(1.5.dp, GoldBright),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "${strings.topicLabel}: ${solution.topic}",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldBright
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.finalAnswerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
                Text(
                    text = solution.finalAnswer,
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        ResponseActionBar(
            isSpeaking = isSpeaking,
            onCopy = onCopy,
            onSpeakToggle = onSpeakToggle,
            onSaveNote = onSaveNote,
            onExportPdf = onExportPdf
        )

        if (solution.formula.isNotBlank()) {
            StepCard(title = strings.formulaLabel, body = solution.formula, monospace = true, accent = GoldAccent)
        }
        if (solution.givenData.isNotBlank()) {
            StepCard(title = strings.givenDataLabel, body = solution.givenData)
        }
        if (solution.steps.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.stepsLabel, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    solution.steps.forEachIndexed { idx, step ->
                        Row(verticalAlignment = Alignment.Top) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(step, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        if (solution.calculations.isNotBlank()) {
            StepCard(title = strings.calculationsLabel, body = solution.calculations, monospace = true)
        }
        if (solution.simpleExplanation.isNotBlank()) {
            StepCard(title = strings.simpleExplanationLabel, body = solution.simpleExplanation)
        }
        if (solution.alternativeMethod.isNotBlank()) {
            StepCard(title = strings.altMethodLabel, body = solution.alternativeMethod)
        }
        if (solution.verification.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AcademicEmerald, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(strings.verificationLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        Text(solution.verification, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepCard(
    title: String,
    body: String,
    monospace: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = if (monospace) MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily)
                else MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GraphSketcherSheet(onDismiss: () -> Unit) {
    val strings = LocalAppStrings.current
    var preset by remember { mutableIntStateOf(1) }
    var aVal by remember { mutableFloatStateOf(0.5f) }
    var bVal by remember { mutableFloatStateOf(0f) }
    var cVal by remember { mutableFloatStateOf(-2f) }

    val equationLabel = when (preset) {
        0 -> "y = ${"%.1f".format(aVal)}x + ${"%.1f".format(bVal)}"
        1 -> "y = ${"%.1f".format(aVal)}x² + ${"%.1f".format(bVal)}x + ${"%.1f".format(cVal)}"
        else -> "y = ${"%.1f".format(aVal)} · sin(${"%.1f".format(bVal.coerceAtLeast(0.5f))}x)"
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(strings.graphSketcher, style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = preset == 0, onClick = { preset = 0; aVal = 1f; bVal = 0f }, label = { Text("Linear") })
                FilterChip(selected = preset == 1, onClick = { preset = 1; aVal = 0.4f; bVal = 0f; cVal = -2f }, label = { Text("Quadratic") })
                FilterChip(selected = preset == 2, onClick = { preset = 2; aVal = 2.5f; bVal = 1f }, label = { Text("Sine") })
            }
            Text(equationLabel, style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFamily, color = GoldAccent)
            MathGraphCanvas(presetIndex = preset, aParam = aVal, bParam = if (preset == 2) bVal.coerceAtLeast(0.5f) else bVal, cParam = cVal)
            Text("a = ${"%.1f".format(aVal)}", style = MaterialTheme.typography.labelSmall)
            Slider(value = aVal, onValueChange = { aVal = it }, valueRange = -3f..3f)
            Text("b = ${"%.1f".format(bVal)}", style = MaterialTheme.typography.labelSmall)
            Slider(value = bVal, onValueChange = { bVal = it }, valueRange = -4f..4f)
            if (preset == 1) {
                Text("c = ${"%.1f".format(cVal)}", style = MaterialTheme.typography.labelSmall)
                Slider(value = cVal, onValueChange = { cVal = it }, valueRange = -5f..5f)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
