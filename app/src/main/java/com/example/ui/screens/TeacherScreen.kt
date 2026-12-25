package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.speech.RecognizerIntent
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.CurriculumData
import com.example.core.MediaUtils
import com.example.core.TtsController
import com.example.data.ChatMessage
import com.example.data.ConversationEntry
import com.example.data.StudentProfile
import com.example.ui.AiTeacherViewModel
import com.example.ui.components.ErrorBanner
import com.example.ui.components.ResponseActionBar
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherScreen(
    profile: StudentProfile,
    language: AppLanguage,
    schoolOnlyMode: Boolean,
    aiViewModel: AiTeacherViewModel,
    ttsController: TtsController,
    history: List<ConversationEntry>,
    prefillSubject: String?,
    prefillPrompt: String?,
    onPrefillConsumed: () -> Unit,
    onSaveNote: (title: String, category: String, subject: String, content: String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val messages by aiViewModel.chatMessages.collectAsStateWithLifecycle()
    val isBusy by aiViewModel.isChatBusy.collectAsStateWithLifecycle()
    val chatError by aiViewModel.chatError.collectAsStateWithLifecycle()
    val isSpeaking by ttsController.isSpeaking.collectAsStateWithLifecycle()
    val activeUtterance by ttsController.activeUtteranceId.collectAsStateWithLifecycle()

    var selectedSubject by remember { mutableStateOf(prefillSubject ?: "Mathematics") }
    var inputText by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var attachedPdfName by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showHistorySheet by remember { mutableStateOf(false) }

    LaunchedEffect(prefillSubject, prefillPrompt) {
        if (!prefillSubject.isNullOrBlank()) selectedSubject = prefillSubject
        if (!prefillPrompt.isNullOrBlank()) inputText = prefillPrompt
        if (prefillSubject != null || prefillPrompt != null) onPrefillConsumed()
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // Zero-permission Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = MediaUtils.loadScaledBitmap(context, uri)
            if (bmp != null) {
                attachedBitmap = bmp
                attachedPdfBytes = null
                attachedPdfName = null
            } else {
                onNotify("Could not read selected image.")
            }
        }
    }

    // Camera capture with runtime CAMERA permission
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            val bmp = MediaUtils.loadScaledBitmap(context, uri)
            if (bmp != null) {
                attachedBitmap = bmp
                attachedPdfBytes = null
                attachedPdfName = null
            }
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
            onNotify("Camera permission is needed to snap textbook questions.")
        }
    }

    // SAF PDF picker
    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            MediaUtils.readPdfBytes(context, uri)
                .onSuccess { (name, bytes) ->
                    attachedPdfBytes = bytes
                    attachedPdfName = name
                    attachedBitmap = null
                }
                .onFailure { onNotify(it.localizedMessage ?: "Failed to attach PDF.") }
        }
    }

    // Speech recognition with runtime RECORD_AUDIO permission
    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }
    val launchVoiceInput = {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.ttsLocaleTag)
                putExtra(RecognizerIntent.EXTRA_PROMPT, strings.listenVoice)
            }
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            onNotify("Voice recognition is not available on this device.")
        }
    }
    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchVoiceInput()
        else onNotify("Microphone permission is required for Voice Teacher.")
    }

    fun submitMessage(overrideText: String? = null) {
        val textToSend = overrideText ?: inputText
        if (textToSend.isBlank() && attachedBitmap == null && attachedPdfBytes == null) return
        val label = when {
            attachedPdfName != null -> "PDF: $attachedPdfName"
            attachedBitmap != null -> "Attached photo"
            else -> null
        }
        aiViewModel.sendTeacherMessage(
            prompt = textToSend,
            subject = selectedSubject,
            classGrade = profile.classGrade,
            board = profile.educationBoard,
            language = language,
            schoolOnlyMode = schoolOnlyMode,
            photoBitmap = attachedBitmap,
            pdfBytes = attachedPdfBytes,
            pdfName = attachedPdfName,
            attachmentLabel = label,
            mode = if (attachedBitmap != null) "PHOTO" else "TEACHER"
        )
        if (overrideText == null) inputText = ""
        attachedBitmap = null
        attachedPdfBytes = null
        attachedPdfName = null
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .imePadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.moduleAiTeacher,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${strings.classLabel} ${profile.classGrade} • ${profile.educationBoard}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = { ttsController.repeat(language) }) {
                    Icon(Icons.Rounded.Replay, contentDescription = "Repeat last voice reply")
                }
                IconButton(onClick = { showHistorySheet = true }) {
                    Icon(Icons.Rounded.History, contentDescription = strings.historyTitle)
                }
                IconButton(onClick = { aiViewModel.startNewChat(); ttsController.stop() }) {
                    Icon(Icons.Rounded.Add, contentDescription = "New Lesson")
                }
            }

            // Subject Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CurriculumData.subjects) { subj ->
                    FilterChip(
                        selected = selectedSubject == subj.nameEn,
                        onClick = { selectedSubject = subj.nameEn },
                        label = { Text(subj.localizedName(language)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Messages list
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        EmptyTeacherCard(
                            language = language,
                            subject = selectedSubject,
                            onQuickPrompt = { prompt -> submitMessage(prompt) }
                        )
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        isSpeaking = isSpeaking && activeUtterance == msg.id,
                        onCopy = {
                            MediaUtils.copyToClipboard(context, "Hijazi Teacher", msg.text)
                            onNotify(strings.copied)
                        },
                        onSpeakToggle = {
                            if (isSpeaking && activeUtterance == msg.id) {
                                ttsController.stop()
                            } else {
                                ttsController.speak(msg.text, language, msg.id)
                            }
                        },
                        onSaveNote = {
                            onSaveNote(
                                msg.subject + " Lesson",
                                "Teacher",
                                msg.subject,
                                msg.text
                            )
                        }
                    )
                }

                if (messages.isNotEmpty() && !messages.last().isUser && !messages.last().isStreaming && !isBusy) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                AssistChip(
                                    onClick = { submitMessage(strings.followUpExample) },
                                    label = { Text(strings.followUpExample) }
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = { submitMessage(strings.followUpSimpler) },
                                    label = { Text(strings.followUpSimpler) }
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = { submitMessage(strings.followUpQuizMe) },
                                    label = { Text(strings.followUpQuizMe) }
                                )
                            }
                        }
                    }
                }

                if (chatError != null) {
                    item {
                        ErrorBanner(
                            message = chatError.orEmpty(),
                            onRetry = { aiViewModel.clearChatError() }
                        )
                    }
                }
            }

            // Attachment preview
            if (attachedBitmap != null || attachedPdfName != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val previewBmp = attachedBitmap
                        if (previewBmp != null) {
                            Image(
                                bitmap = previewBmp.asImageBitmap(),
                                contentDescription = "Selected photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Photo ready to analyze",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = GoldAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = attachedPdfName.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        IconButton(
                            onClick = {
                                attachedBitmap = null
                                attachedPdfBytes = null
                                attachedPdfName = null
                            }
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Composer
            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = strings.attachPhoto, tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    val uri = MediaUtils.createCameraCaptureUri(context)
                                    pendingCameraUri = uri
                                    cameraLauncher.launch(uri)
                                } else {
                                    cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = strings.takePhoto, tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { pdfLauncher.launch(arrayOf("application/pdf")) }
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = strings.attachPdf, tint = GoldAccent)
                        }
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchVoiceInput()
                                else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.testTag("teacher_mic_button")
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = strings.listenVoice, tint = MaterialTheme.colorScheme.tertiary)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(20.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text(strings.askAnythingHint) },
                            maxLines = 4,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("teacher_prompt_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = if (isBusy) MaterialTheme.colorScheme.surfaceVariant else NavyPrimary,
                            onClick = { submitMessage() },
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("teacher_send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = strings.send,
                                    tint = if (isBusy) MaterialTheme.colorScheme.onSurfaceVariant else GoldBright,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(strings.historyTitle, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                if (history.isEmpty()) {
                    Text(
                        strings.noHistoryYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(340.dp)
                    ) {
                        items(history, key = { it.id }) { item ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                onClick = {
                                    showHistorySheet = false
                                    selectedSubject = item.subject
                                    inputText = item.prompt
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text(
                                            "${item.subject} • ${item.mode} • ${item.language}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteHistory(item.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun EmptyTeacherCard(
    language: AppLanguage,
    subject: String,
    onQuickPrompt: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val suggestions = when (language) {
        AppLanguage.UR -> listOf(
            "نیوٹن کا دوسرا قانون مثال کے ساتھ سمجھائیں",
            "Active and Passive Voice کے اصول مثال سمیت بتائیں",
            "پودوں میں فوٹوسنتھیسز کیسے ہوتا ہے؟"
        )
        AppLanguage.AR -> listOf(
            "اشرح قانون نيوتن الثاني مع مثال بسيط",
            "ما الفرق بين الفعل الماضي والمضارع مع أمثلة؟",
            "كيف تحدث عملية البناء الضوئي في النباتات؟"
        )
        AppLanguage.EN -> listOf(
            "Explain Newton's second law (F = ma) with an easy example",
            "Teach me Active and Passive Voice rules for $subject",
            "How does photosynthesis work step by step?"
        )
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(NavyPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.School, contentDescription = null, tint = GoldBright, modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(strings.brandShort, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                strings.childSafetyBanner,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            suggestions.forEach { prompt ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    onClick = { onQuickPrompt(prompt) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(prompt, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isSpeaking: Boolean,
    onCopy: () -> Unit,
    onSpeakToggle: () -> Unit,
    onSaveNote: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            color = if (message.isUser) NavyPrimary else MaterialTheme.colorScheme.surface,
            border = if (message.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 600.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                if (!message.attachmentLabel.isNullOrBlank()) {
                    Text(
                        text = message.attachmentLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isUser) GoldBright else GoldAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                if (message.text.isBlank() && message.isStreaming) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.thinkingLabel, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (message.isUser) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
                if (!message.isUser && !message.isStreaming && message.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    ResponseActionBar(
                        isSpeaking = isSpeaking,
                        onCopy = onCopy,
                        onSpeakToggle = onSpeakToggle,
                        onSaveNote = onSaveNote
                    )
                }
            }
        }
    }
}
