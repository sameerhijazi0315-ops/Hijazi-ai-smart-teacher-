package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.CurriculumData
import com.example.data.PlatformConfig
import com.example.data.StudentProfile
import com.example.data.StudyTask
import com.example.data.TestResult
import com.example.ui.components.LanguagePillBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubjectScoreBarChart
import com.example.ui.theme.AcademicEmerald
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary

@Composable
fun ProfileScreen(
    profile: StudentProfile,
    language: AppLanguage,
    isAdminOwner: Boolean,
    platformConfig: PlatformConfig?,
    testResults: List<TestResult>,
    studyTasks: List<StudyTask>,
    onLanguageSelected: (AppLanguage) -> Unit,
    onSaveAcademicSettings: (
        displayName: String,
        country: String,
        board: String,
        classGrade: Int,
        group: String,
        themeMode: String,
        voiceSpeed: Double
    ) -> Unit,
    onUpdateParentPin: (enabled: Boolean, pin: String?) -> Unit,
    onAddStudyTask: (title: String, subject: String, day: String, time: String) -> Unit,
    onToggleStudyTask: (taskId: String, completed: Boolean) -> Unit,
    onDeleteStudyTask: (taskId: String) -> Unit,
    onSaveAdminConfig: (
        announcement: String,
        schoolOnlyMode: Boolean,
        freeLimit: Int,
        priceLabel: String,
        boardsSummary: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current

    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var country by remember(profile.country) { mutableStateOf(profile.country) }
    var board by remember(profile.educationBoard) { mutableStateOf(profile.educationBoard) }
    var classGrade by remember(profile.classGrade) { mutableIntStateOf(profile.classGrade) }
    var group by remember(profile.academicGroup) { mutableStateOf(profile.academicGroup) }
    var themeMode by remember(profile.themeMode) { mutableStateOf(profile.themeMode) }
    var voiceSpeed by remember(profile.voiceSpeed) { mutableDoubleStateOf(profile.voiceSpeed) }

    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showParentDialog by remember { mutableStateOf(false) }
    var parentUnlocked by remember { mutableStateOf(!profile.parentPinEnabled) }
    var pinInput by remember { mutableStateOf("") }
    var showAdminDialog by remember { mutableStateOf(false) }

    val subjectAverages = remember(testResults) {
        testResults.groupBy { it.subject }
            .map { (subj, list) -> subj to list.map { it.percentage }.average().toFloat() }
            .sortedByDescending { it.second }
    }

    val badges = listOf(
        Triple("First Step", profile.totalQuestionsAsked >= 1, Icons.Rounded.Star),
        Triple("Math Scholar", profile.totalMathSolved >= 3, Icons.Rounded.EmojiEvents),
        Triple("Note Keeper", profile.totalNotesCreated >= 2, Icons.Rounded.CheckCircle),
        Triple("Quiz Ready", profile.totalTestsTaken >= 1, Icons.Rounded.VerifiedUser),
        Triple("3-Day Streak", profile.streakDays >= 3, Icons.Rounded.LocalFireDepartment)
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identity Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(GoldBright),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = profile.displayName.firstOrNull()?.uppercase() ?: "S",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = NavyDeep,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text(profile.email, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f))
                                Text("${strings.levelLabel} ${profile.level}  •  ${profile.learningPoints} ${strings.pointsLabel}", style = MaterialTheme.typography.labelMedium, color = GoldBright)
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniStat("Questions", "${profile.totalQuestionsAsked}")
                            MiniStat("Math", "${profile.totalMathSolved}")
                            MiniStat("Notes", "${profile.totalNotesCreated}")
                            MiniStat("Exams", "${profile.totalTestsTaken}")
                        }
                    }
                }
            }

            // Badges
            item {
                SectionHeader("Achievements & Progress")
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(badges) { (label, earned, icon) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (earned) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = if (earned) BorderStroke(1.dp, GoldAccent) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, contentDescription = null, tint = if (earned) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (earned) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }

            if (subjectAverages.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Subject Performance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(10.dp))
                            SubjectScoreBarChart(subjectAverages)
                        }
                    }
                }
            }

            // Daily Study Plan
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.studyPlanTitle, style = MaterialTheme.typography.titleLarge)
                    OutlinedButton(onClick = { showAddTaskDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addTaskBtn)
                    }
                }
            }
            if (studyTasks.isEmpty()) {
                item {
                    Text(
                        "Add daily subjects and revision goals to build your study timetable.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(studyTasks, key = { it.id }) { task ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleStudyTask(task.id, !task.completed) }) {
                                Icon(
                                    imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Toggle done",
                                    tint = if (task.completed) AcademicEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.titleSmall)
                                Text("${task.subject} • ${task.dayLabel} • ${task.timeLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteStudyTask(task.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Academic & Language Settings
            item {
                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader(strings.academicProfile)
            }
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(strings.languageLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        LanguagePillBar(selected = language, onSelect = onLanguageSelected)

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Student Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("${strings.classLabel}: Class $classGrade", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CurriculumData.classes) { c ->
                                FilterChip(selected = classGrade == c, onClick = { classGrade = c }, label = { Text("$c") })
                            }
                        }

                        Text(strings.boardLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CurriculumData.educationBoards) { b ->
                                FilterChip(selected = board == b, onClick = { board = b }, label = { Text(b) })
                            }
                        }

                        Text(strings.groupLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CurriculumData.academicGroups) { g ->
                                FilterChip(selected = group == g, onClick = { group = g }, label = { Text(g) })
                            }
                        }

                        Text(strings.themeLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (key, lbl) ->
                                FilterChip(selected = themeMode == key, onClick = { themeMode = key }, label = { Text(lbl) })
                            }
                        }

                        Text("${strings.voiceSpeedLabel}: ${"%.1f".format(voiceSpeed)}x", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = voiceSpeed.toFloat(),
                            onValueChange = { voiceSpeed = it.toDouble() },
                            valueRange = 0.7f..1.5f
                        )

                        Button(
                            onClick = {
                                onSaveAcademicSettings(displayName, country, board, classGrade, group, themeMode, voiceSpeed)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = GoldBright),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(strings.save, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Parent Summary & Admin Control Center
            item {
                OutlinedButton(
                    onClick = {
                        parentUnlocked = !profile.parentPinEnabled
                        pinInput = ""
                        showParentDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.FamilyRestroom, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.parentDashboard)
                }
            }

            if (isAdminOwner) {
                item {
                    Button(
                        onClick = { showAdminDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = NavyDeep),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_console_btn")
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.adminConsole, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.childSafetyBanner, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.signOut)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showAddTaskDialog) {
        var taskTitle by remember { mutableStateOf("") }
        var taskSubject by remember { mutableStateOf("Mathematics") }
        var taskDay by remember { mutableStateOf("Today") }
        var taskTime by remember { mutableStateOf("5:00 PM") }
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text(strings.addTaskBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = taskTitle, onValueChange = { taskTitle = it }, label = { Text("Task / Chapter") }, singleLine = true)
                    OutlinedTextField(value = taskSubject, onValueChange = { taskSubject = it }, label = { Text("Subject") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = taskDay, onValueChange = { taskDay = it }, label = { Text("Day") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = taskTime, onValueChange = { taskTime = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (taskTitle.isNotBlank()) {
                            onAddStudyTask(taskTitle, taskSubject, taskDay, taskTime)
                            showAddTaskDialog = false
                        }
                    }
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddTaskDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showParentDialog) {
        val avgScore = if (testResults.isEmpty()) 0 else testResults.map { it.percentage }.average().toInt()
        val recentWeak = testResults.flatMap { it.weakTopics }.distinct().take(4)
        AlertDialog(
            onDismissRequest = { showParentDialog = false },
            title = { Text(strings.parentDashboard) },
            text = {
                if (!parentUnlocked) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enter 4-digit Parent PIN", style = MaterialTheme.typography.bodyMedium)
                        }
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it.take(4) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true
                        )
                        Button(onClick = {
                            if (pinInput == profile.parentPin) parentUnlocked = true
                        }) { Text("Unlock") }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Student: ${profile.displayName} (Class ${profile.classGrade})", fontWeight = FontWeight.Bold)
                        Text("Study Time Logged: ${profile.totalStudyMinutes} min")
                        Text("Study Streak: ${profile.streakDays} days")
                        Text("Average Exam Score: $avgScore% (${testResults.size} tests)")
                        if (recentWeak.isNotEmpty()) {
                            Text("Focus Areas: ${recentWeak.joinToString(", ")}", color = GoldAccent)
                        }
                        var newPin by remember { mutableStateOf(profile.parentPin.orEmpty()) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Lock with PIN", modifier = Modifier.weight(1f))
                            Switch(
                                checked = profile.parentPinEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && newPin.length == 4) onUpdateParentPin(true, newPin)
                                    else if (!enable) onUpdateParentPin(false, "")
                                }
                            )
                        }
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { newPin = it.filter(Char::isDigit).take(4) },
                            label = { Text("4-digit PIN") },
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showParentDialog = false }) { Text("Close") } }
        )
    }

    if (showAdminDialog && isAdminOwner) {
        var announcement by remember { mutableStateOf(platformConfig?.announcement.orEmpty()) }
        var schoolOnly by remember { mutableStateOf(platformConfig?.schoolOnlyModeEnabled ?: true) }
        var freeLimit by remember { mutableStateOf((platformConfig?.freeDailyQuestionLimit ?: 25).toString()) }
        var priceLabel by remember { mutableStateOf(platformConfig?.premiumPriceLabel ?: "PKR 499 / month") }
        var boardsSummary by remember { mutableStateOf(platformConfig?.supportedBoardsSummary ?: "Sindh, Karachi BSEK, Punjab, Federal, KPK, Balochistan, O/A-Level") }

        AlertDialog(
            onDismissRequest = { showAdminDialog = false },
            title = { Text(strings.adminConsole) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Super Admin: ${profile.email}", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                    OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Global Announcement") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("School-Only AI Mode", modifier = Modifier.weight(1f))
                        Switch(checked = schoolOnly, onCheckedChange = { schoolOnly = it })
                    }
                    OutlinedTextField(value = freeLimit, onValueChange = { freeLimit = it.filter(Char::isDigit) }, label = { Text("Free Daily Question Limit") }, singleLine = true)
                    OutlinedTextField(value = priceLabel, onValueChange = { priceLabel = it }, label = { Text("Premium Plan Price Label") }, singleLine = true)
                    OutlinedTextField(value = boardsSummary, onValueChange = { boardsSummary = it }, label = { Text("Supported Boards Summary") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAdminConfig(
                            announcement,
                            schoolOnly,
                            freeLimit.toIntOrNull() ?: 25,
                            priceLabel,
                            boardsSummary
                        )
                        showAdminDialog = false
                    }
                ) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showAdminDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFamily, color = Color.White, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
    }
}
