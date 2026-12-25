package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppLanguage
import com.example.core.TtsController
import com.example.data.AiTeacherRepository
import com.example.data.StudentProfile
import com.example.data.StudentRepository
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.ui.AiTeacherViewModel
import com.example.ui.AppViewModel
import com.example.ui.AuthScreen
import com.example.ui.DataState
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HomeShortcutTarget
import com.example.ui.screens.MathSolverScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.StudioTool
import com.example.ui.screens.TeacherScreen
import com.example.ui.theme.HijaziTheme
import com.example.ui.theme.LocalAppStrings
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TEACHER(Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_teacher"),
    MATH(Icons.Rounded.Calculate, Icons.Outlined.Calculate, "nav_math"),
    STUDIO(Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_studio"),
    PROFILE(Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Required first step: App Check debug token from launch Intent before Compose / ViewModels.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var guestLanguage by remember { mutableStateOf(AppLanguage.EN) }

    val user = currentUser
    if (user == null) {
        HijaziTheme(language = guestLanguage) {
            AuthScreen(
                selectedLanguage = guestLanguage,
                onLanguageSelected = { guestLanguage = it },
                onAuthSuccess = {}
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedShell(
                uid = user.uid,
                email = user.email.orEmpty(),
                emailVerified = user.isEmailVerified,
                displayName = user.displayName.orEmpty().ifBlank { "Student" },
                photoUrl = user.photoUrl?.toString(),
                fallbackLanguage = guestLanguage
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    uid: String,
    email: String,
    emailVerified: Boolean,
    displayName: String,
    photoUrl: String?,
    fallbackLanguage: AppLanguage
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val ttsController = remember { TtsController(context) }

    DisposableEffect(ttsController) {
        onDispose { ttsController.shutdown() }
    }

    val appViewModel: AppViewModel = viewModel(
        key = "app_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AppViewModel(
                    repository = StudentRepository(db),
                    currentUserId = uid,
                    userEmail = email,
                    userEmailVerified = emailVerified,
                    initialDisplayName = displayName,
                    initialPhotoUrl = photoUrl
                )
            }
        }
    )

    val aiViewModel: AiTeacherViewModel = viewModel(
        key = "ai_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AiTeacherViewModel(
                    aiRepository = AiTeacherRepository(),
                    studentRepository = StudentRepository(db),
                    currentUserId = uid
                )
            }
        }
    )

    val profileState by appViewModel.profileState.collectAsStateWithLifecycle()
    val notesState by appViewModel.notesState.collectAsStateWithLifecycle()
    val conversationsState by appViewModel.conversationsState.collectAsStateWithLifecycle()
    val testResultsState by appViewModel.testResultsState.collectAsStateWithLifecycle()
    val studyTasksState by appViewModel.studyTasksState.collectAsStateWithLifecycle()
    val platformConfig by appViewModel.platformConfigState.collectAsStateWithLifecycle()
    val toastMsg by appViewModel.toastMessage.collectAsStateWithLifecycle()

    val profile = (profileState as? DataState.Success)?.data ?: StudentProfile(
        userId = uid,
        displayName = displayName,
        email = email,
        language = fallbackLanguage.code
    )
    val language = AppLanguage.fromCode(profile.language)

    LaunchedEffect(profile.voiceSpeed) {
        ttsController.setSpeechRate(profile.voiceSpeed.toFloat())
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        val m = toastMsg
        if (!m.isNullOrBlank()) {
            snackbarHostState.showSnackbar(m)
            appViewModel.clearToast()
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var studioTool by remember { mutableStateOf(StudioTool.HUB) }
    var prefillSubject by remember { mutableStateOf<String?>(null) }
    var prefillPrompt by remember { mutableStateOf<String?>(null) }

    val notes = (notesState as? DataState.Success)?.data.orEmpty()
    val conversations = (conversationsState as? DataState.Success)?.data.orEmpty()
    val testResults = (testResultsState as? DataState.Success)?.data.orEmpty()
    val studyTasks = (studyTasksState as? DataState.Success)?.data.orEmpty()
    val schoolOnlyMode = platformConfig?.schoolOnlyModeEnabled ?: true

    val openTeacherWithTopic: (String, String) -> Unit = { subj, prompt ->
        prefillSubject = subj
        prefillPrompt = prompt
        currentTab = MainTab.TEACHER
    }

    HijaziTheme(language = language, themeMode = profile.themeMode) {
        val strings = LocalAppStrings.current
        val tabLabel: (MainTab) -> String = { tab ->
            when (tab) {
                MainTab.HOME -> strings.navHome
                MainTab.TEACHER -> strings.navTeacher
                MainTab.MATH -> strings.navMath
                MainTab.STUDIO -> strings.navStudio
                MainTab.PROFILE -> strings.navProfile
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = tab
                                        if (tab == MainTab.STUDIO) studioTool = StudioTool.HUB
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel(tab)
                                        )
                                    },
                                    label = { Text(tabLabel(tab), maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .then(if (useRail) Modifier.safeDrawingPadding() else Modifier)
                ) {
                    if (useRail) {
                        NavigationRail {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = tab
                                        if (tab == MainTab.STUDIO) studioTool = StudioTool.HUB
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel(tab)
                                        )
                                    },
                                    label = { Text(tabLabel(tab)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        if (profileState is DataState.Loading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            when (currentTab) {
                                MainTab.HOME -> HomeScreen(
                                    profile = profile,
                                    language = language,
                                    recentConversations = conversations,
                                    platformConfig = platformConfig,
                                    onLanguageSelected = { appViewModel.updateLanguage(it) },
                                    onNavigateTarget = { target ->
                                        when (target) {
                                            HomeShortcutTarget.AI_TEACHER,
                                            HomeShortcutTarget.PHOTO_SOLVER,
                                            HomeShortcutTarget.VOICE_TEACHER -> currentTab = MainTab.TEACHER
                                            HomeShortcutTarget.MATH_SOLVER -> currentTab = MainTab.MATH
                                            HomeShortcutTarget.HOMEWORK -> { studioTool = StudioTool.HOMEWORK; currentTab = MainTab.STUDIO }
                                            HomeShortcutTarget.WRITING -> { studioTool = StudioTool.WRITING; currentTab = MainTab.STUDIO }
                                            HomeShortcutTarget.QA_MAKER -> { studioTool = StudioTool.QA_GENERATOR; currentTab = MainTab.STUDIO }
                                            HomeShortcutTarget.NOTES_PDF -> { studioTool = StudioTool.NOTES_PDF; currentTab = MainTab.STUDIO }
                                            HomeShortcutTarget.EXAMS -> { studioTool = StudioTool.EXAMS; currentTab = MainTab.STUDIO }
                                            HomeShortcutTarget.ALL_SUBJECTS -> { studioTool = StudioTool.SUBJECTS; currentTab = MainTab.STUDIO }
                                            HomeShortcutTarget.STUDY_PLAN -> currentTab = MainTab.PROFILE
                                        }
                                    },
                                    onOpenConversation = { conv ->
                                        openTeacherWithTopic(conv.subject, conv.prompt)
                                    }
                                )

                                MainTab.TEACHER -> TeacherScreen(
                                    profile = profile,
                                    language = language,
                                    schoolOnlyMode = schoolOnlyMode,
                                    aiViewModel = aiViewModel,
                                    ttsController = ttsController,
                                    history = conversations,
                                    prefillSubject = prefillSubject,
                                    prefillPrompt = prefillPrompt,
                                    onPrefillConsumed = {
                                        prefillSubject = null
                                        prefillPrompt = null
                                    },
                                    onSaveNote = { title, cat, subj, content ->
                                        appViewModel.saveNote(title, cat, subj, language, profile.classGrade, content, strings.savedSuccess)
                                    },
                                    onDeleteHistory = { appViewModel.deleteConversation(it) },
                                    onNotify = { appViewModel.showToast(it) }
                                )

                                MainTab.MATH -> MathSolverScreen(
                                    profile = profile,
                                    language = language,
                                    aiViewModel = aiViewModel,
                                    ttsController = ttsController,
                                    onSaveNote = { title, cat, subj, content ->
                                        appViewModel.saveNote(title, cat, subj, language, profile.classGrade, content, strings.savedSuccess)
                                    },
                                    onNotify = { appViewModel.showToast(it) }
                                )

                                MainTab.STUDIO -> StudioScreen(
                                    activeTool = studioTool,
                                    onToolChanged = { studioTool = it },
                                    profile = profile,
                                    language = language,
                                    aiViewModel = aiViewModel,
                                    ttsController = ttsController,
                                    notes = notes,
                                    testResults = testResults,
                                    onOpenTeacherWithTopic = openTeacherWithTopic,
                                    onSaveNote = { title, cat, subj, content ->
                                        appViewModel.saveNote(title, cat, subj, language, profile.classGrade, content, strings.savedSuccess)
                                    },
                                    onDeleteNote = { appViewModel.deleteNote(it) },
                                    onSaveTestResult = { subj, topic, diff, total, obtained, correct, incorrect, secs, weak ->
                                        appViewModel.saveTestResult(
                                            subj, topic, profile.educationBoard, profile.classGrade, language, diff,
                                            total, obtained, correct, incorrect, secs, weak
                                        )
                                    },
                                    onNotify = { appViewModel.showToast(it) }
                                )

                                MainTab.PROFILE -> ProfileScreen(
                                    profile = profile,
                                    language = language,
                                    isAdminOwner = appViewModel.isAdminOwner,
                                    platformConfig = platformConfig,
                                    testResults = testResults,
                                    studyTasks = studyTasks,
                                    onLanguageSelected = { appViewModel.updateLanguage(it) },
                                    onSaveAcademicSettings = { name, country, board, grade, group, theme, speed ->
                                        appViewModel.updateAcademicSettings(name, country, board, grade, group, theme, speed)
                                    },
                                    onUpdateParentPin = { enabled, pin -> appViewModel.updateParentPin(enabled, pin) },
                                    onAddStudyTask = { title, subj, day, time -> appViewModel.addStudyTask(title, subj, day, time) },
                                    onToggleStudyTask = { id, done -> appViewModel.toggleStudyTask(id, done) },
                                    onDeleteStudyTask = { id -> appViewModel.deleteStudyTask(id) },
                                    onSaveAdminConfig = { ann, schoolOnly, limit, price, boards ->
                                        appViewModel.savePlatformConfig(ann, schoolOnly, limit, price, boards)
                                    },
                                    onSignOut = {
                                        ttsController.stop()
                                        signOutUser(credentialManager, scope)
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
