package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.data.ConversationEntry
import com.example.data.PlatformConfig
import com.example.data.StudentProfile
import com.example.ui.components.LanguagePillBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AcademicAmber
import com.example.ui.theme.AcademicEmerald
import com.example.ui.theme.AcademicPlum
import com.example.ui.theme.AcademicSky
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary

enum class HomeShortcutTarget {
    AI_TEACHER,
    MATH_SOLVER,
    PHOTO_SOLVER,
    VOICE_TEACHER,
    HOMEWORK,
    WRITING,
    QA_MAKER,
    NOTES_PDF,
    EXAMS,
    ALL_SUBJECTS,
    STUDY_PLAN
}

private data class ModuleTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val target: HomeShortcutTarget,
    val tag: String
)

@Composable
fun HomeScreen(
    profile: StudentProfile,
    language: AppLanguage,
    recentConversations: List<ConversationEntry>,
    platformConfig: PlatformConfig?,
    onLanguageSelected: (AppLanguage) -> Unit,
    onNavigateTarget: (HomeShortcutTarget) -> Unit,
    onOpenConversation: (ConversationEntry) -> Unit
) {
    val strings = LocalAppStrings.current
    val modules = listOf(
        ModuleTile(strings.moduleAiTeacher, strings.moduleAiTeacherDesc, Icons.Rounded.AutoAwesome, NavyContainer, HomeShortcutTarget.AI_TEACHER, "tile_teacher"),
        ModuleTile(strings.moduleMathSolver, strings.moduleMathSolverDesc, Icons.Rounded.Calculate, GoldAccent, HomeShortcutTarget.MATH_SOLVER, "tile_math"),
        ModuleTile(strings.modulePhotoSolver, strings.modulePhotoSolverDesc, Icons.Rounded.CameraAlt, AcademicSky, HomeShortcutTarget.PHOTO_SOLVER, "tile_photo"),
        ModuleTile(strings.moduleVoiceTeacher, strings.moduleVoiceTeacherDesc, Icons.Rounded.Mic, AcademicPlum, HomeShortcutTarget.VOICE_TEACHER, "tile_voice"),
        ModuleTile(strings.moduleHomework, strings.moduleHomeworkDesc, Icons.Rounded.Assignment, AcademicEmerald, HomeShortcutTarget.HOMEWORK, "tile_homework"),
        ModuleTile(strings.moduleWriting, strings.moduleWritingDesc, Icons.Rounded.EditNote, AcademicAmber, HomeShortcutTarget.WRITING, "tile_writing"),
        ModuleTile(strings.moduleQaGen, strings.moduleQaGenDesc, Icons.Rounded.Quiz, AcademicSky, HomeShortcutTarget.QA_MAKER, "tile_qa"),
        ModuleTile(strings.moduleNotesPdf, strings.moduleNotesPdfDesc, Icons.Rounded.Description, NavyContainer, HomeShortcutTarget.NOTES_PDF, "tile_notes"),
        ModuleTile(strings.moduleExams, strings.moduleExamsDesc, Icons.Rounded.School, AcademicEmerald, HomeShortcutTarget.EXAMS, "tile_exams"),
        ModuleTile(strings.moduleSubjects, strings.moduleSubjectsDesc, Icons.AutoMirrored.Rounded.MenuBook, AcademicPlum, HomeShortcutTarget.ALL_SUBJECTS, "tile_subjects"),
        ModuleTile(strings.moduleStudyPlan, strings.moduleStudyPlanDesc, Icons.Rounded.EventNote, GoldAccent, HomeShortcutTarget.STUDY_PLAN, "tile_plan")
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner
            item {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_hero_academy)
                } else null

                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.28f)),
                    colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_hero_academy,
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
                                        listOf(
                                            NavyDeep.copy(alpha = 0.88f),
                                            NavyPrimary.copy(alpha = 0.65f),
                                            NavyDeep.copy(alpha = 0.35f)
                                        )
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = GoldBright.copy(alpha = 0.18f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = GoldBright,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = strings.schoolOnlyBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldBright,
                                            maxLines = 1
                                        )
                                    }
                                }
                                LanguagePillBar(
                                    selected = language,
                                    onSelect = onLanguageSelected,
                                    darkBackdrop = true
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = strings.welcomeBack,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = profile.displayName.substringBefore(" ").ifBlank { profile.displayName },
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${strings.classLabel} ${profile.classGrade}  •  ${profile.educationBoard}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldBright
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatMiniPill(Icons.Rounded.Star, "${profile.learningPoints}", strings.pointsLabel, Modifier.weight(1f))
                                StatMiniPill(Icons.Rounded.LocalFireDepartment, "${profile.streakDays}${strings.daysUnit}", strings.streakLabel, Modifier.weight(1f))
                                StatMiniPill(Icons.Rounded.WorkspacePremium, "${profile.level}", strings.levelLabel, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Admin Announcement (if published)
            if (!platformConfig?.announcement.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = platformConfig?.announcement.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Featured CTA: Ask AI Smart Teacher
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateTarget(HomeShortcutTarget.AI_TEACHER) }
                        .testTag("home_cta_ask_teacher")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(NavyPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.brandShort,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.askAnythingHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = strings.moduleAiTeacher,
                            tint = GoldAccent
                        )
                    }
                }
            }

            // Modules Header + 2-column grid
            item {
                SectionHeader(title = strings.quickActions, subtitle = strings.tagline)
            }

            val rows = modules.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { tile ->
                        ModuleCard(
                            tile = tile,
                            onClick = { onNavigateTarget(tile.target) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Recent Activity
            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(title = strings.recentActivity)
            }

            if (recentConversations.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.noHistoryYet,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.startFirstLesson,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(recentConversations.take(4), key = { it.id }) { conv ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenConversation(conv) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (conv.mode == "MATH") Icons.Rounded.Calculate else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = conv.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${conv.subject} • ${conv.language}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StatMiniPill(icon: ImageVector, value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ModuleCard(tile: ModuleTile, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(tile.tag)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tile.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = null,
                    tint = tile.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = tile.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = tile.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
