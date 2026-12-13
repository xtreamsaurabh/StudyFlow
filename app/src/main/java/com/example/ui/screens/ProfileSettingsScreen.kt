package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.catalog.AppLabels
import com.example.data.local.SubjectEntity
import com.example.data.local.UserProfileEntity
import com.example.data.remote.signOutFromStudyFlow
import com.example.ui.components.AccentPill
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudyCard
import com.example.ui.theme.StudyFlowTokens
import com.example.ui.viewmodel.RealStudyAnalytics
import com.example.ui.viewmodel.StudyAnalyticsCalculator
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    profile: UserProfileEntity?,
    userEmail: String?,
    subjects: List<SubjectEntity>,
    analytics: RealStudyAnalytics,
    syncStatus: String,
    onBack: () -> Unit,
    onEditAcademicProfile: () -> Unit,
    onUpdateSettings: ((UserProfileEntity) -> UserProfileEntity) -> Unit,
    onBuildExportJson: suspend () -> String,
    onBeforeSignOut: () -> Unit,
    onDeleteAccountAndData: (onDeleted: () -> Unit) -> Unit,
    onNotify: (String) -> Unit
) {
    val ext = StudyFlowTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val lang = profile?.language ?: "en"

    var dailyGoalSlider by remember(profile?.dailyGoalMinutes) {
        mutableFloatStateOf((profile?.dailyGoalMinutes ?: 180).toFloat())
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = AppLabels.t(lang, "Profile & Settings", "प्रोफ़ाइल और सेटिंग्स"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            AccentPill(
                text = syncStatus,
                color = MaterialTheme.colorScheme.primary,
                icon = Icons.Default.CloudDone
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Student Identity Card
            item {
                StudyCard(highlightedBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName?.ifBlank { "Student" } ?: "Student",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textSecondary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            val eduLine = listOfNotNull(
                                profile?.educationLevel?.takeIf { it.isNotBlank() },
                                profile?.classOrCourse?.takeIf { it.isNotBlank() },
                                profile?.board?.takeIf { it.isNotBlank() },
                                profile?.stream?.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            Text(
                                text = eduLine.ifBlank { "Tap Edit to customize academic profile" },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (!profile?.targetExams.isNullOrEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            profile?.targetExams.orEmpty().forEach { exam ->
                                AccentPill(text = exam, color = MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "${subjects.size} selected subjects • Target year ${profile?.targetExamYear ?: "2027"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onEditAcademicProfile,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("edit_academic_profile_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            AppLabels.t(lang, "Edit Class, Board, Exams & Subjects", "कक्षा, बोर्ड, परीक्षा और विषय बदलें"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Real Lifetime Stats Summary
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricTile(
                        label = AppLabels.t(lang, "All-Time Study", "कुल अध्ययन"),
                        value = StudyAnalyticsCalculator.formatDurationShort(analytics.totalSecondsAllTime),
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Default.Timer,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = AppLabels.t(lang, "Study Streak", "अध्ययन स्ट्रीक"),
                        value = "${analytics.currentStreakDays}d",
                        accent = MaterialTheme.colorScheme.tertiary,
                        icon = Icons.Default.LocalFireDepartment,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Study Goal & Pomodoro Preferences
            item {
                SectionHeader(title = AppLabels.t(lang, "Study Goals & Timer", "अध्ययन लक्ष्य और टाइमर"))
                Spacer(Modifier.height(8.dp))
                StudyCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = AppLabels.t(lang, "Daily Study Target", "दैनिक अध्ययन लक्ष्य"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${dailyGoalSlider.toInt() / 60}h ${dailyGoalSlider.toInt() % 60}m",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = dailyGoalSlider,
                        onValueChange = { dailyGoalSlider = it },
                        onValueChangeFinished = {
                            val snapped = ((dailyGoalSlider.toInt() / 15) * 15).coerceIn(15, 720)
                            onUpdateSettings { it.copy(dailyGoalMinutes = snapped) }
                        },
                        valueRange = 30f..600f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = AppLabels.t(lang, "Pomodoro Cycle Preset", "पोमोडोरो प्रीसेट"),
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.textSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    val presets = listOf(25 to 5, 45 to 10, 50 to 10, 60 to 15)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { (work, brk) ->
                            val selected = profile?.pomodoroWorkMinutes == work && profile.pomodoroBreakMinutes == brk
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(pomodoroWorkMinutes = work, pomodoroBreakMinutes = brk)
                                    }
                                },
                                label = { Text("${work}m / ${brk}m") }
                            )
                        }
                    }
                }
            }

            // Appearance, Language & Privacy
            item {
                SectionHeader(title = AppLabels.t(lang, "Preferences & Privacy", "प्राथमिकताएँ और गोपनीयता"))
                Spacer(Modifier.height(8.dp))
                StudyCard {
                    // Language selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(AppLabels.t(lang, "App Language", "ऐप की भाषा"), style = MaterialTheme.typography.titleSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = lang == "en",
                                onClick = { onUpdateSettings { it.copy(language = "en") } },
                                label = { Text("English") }
                            )
                            FilterChip(
                                selected = lang == "hi",
                                onClick = { onUpdateSettings { it.copy(language = "hi") } },
                                label = { Text("हिन्दी") }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    SettingToggleRow(
                        icon = Icons.Default.DarkMode,
                        title = AppLabels.t(lang, "Dark Mode", "डार्क मोड"),
                        subtitle = AppLabels.t(lang, "Default deep black & neon green theme", "डिफ़ॉल्ट डार्क और नियॉन ग्रीन थीम"),
                        checked = profile?.darkTheme ?: true,
                        testTag = "toggle_dark_mode",
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(darkTheme = enabled) } }
                    )

                    Spacer(Modifier.height(10.dp))
                    SettingToggleRow(
                        icon = Icons.Default.Notifications,
                        title = AppLabels.t(lang, "Study Reminders & Timer Alerts", "अध्ययन रिमाइंडर और अलर्ट"),
                        subtitle = AppLabels.t(lang, "Show persistent timer & reminder notifications", "टाइमर और रिमाइंडर सूचनाएँ दिखाएँ"),
                        checked = profile?.notificationsEnabled ?: true,
                        testTag = "toggle_notifications",
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(notificationsEnabled = enabled) } }
                    )

                    Spacer(Modifier.height(10.dp))
                    SettingToggleRow(
                        icon = Icons.Default.AutoAwesome,
                        title = AppLabels.t(lang, "AI Study Progress Access", "AI अध्ययन डेटा अनुमति"),
                        subtitle = AppLabels.t(lang, "Allow StudyFlow AI to analyze your real study logs", "StudyFlow AI को अपने अध्ययन आँकड़े देखने की अनुमति दें"),
                        checked = profile?.aiDataPermission ?: false,
                        testTag = "toggle_ai_permission",
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(aiDataPermission = enabled) } }
                    )

                    Spacer(Modifier.height(10.dp))
                    SettingToggleRow(
                        icon = Icons.Default.Lock,
                        title = AppLabels.t(lang, "Public Study Profile", "सार्वजनिक अध्ययन प्रोफ़ाइल"),
                        subtitle = AppLabels.t(lang, "Private by default — opt in to share profile info", "डिफ़ॉल्ट रूप से निजी रहता है"),
                        checked = profile?.publicProfileEnabled ?: false,
                        testTag = "toggle_public_profile",
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(publicProfileEnabled = enabled) } }
                    )
                }
            }

            // Data Export & Account Controls
            item {
                SectionHeader(title = AppLabels.t(lang, "Data & Account", "डेटा और खाता"))
                Spacer(Modifier.height(8.dp))
                StudyCard {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onBuildExportJson()
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "StudyFlow Study Data Export")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export StudyFlow Data"))
                                onNotify("Study data export ready!")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_data_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(AppLabels.t(lang, "Export My Study Data (JSON)", "मेरा अध्ययन डेटा एक्सपोर्ट करें (JSON)"))
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            signOutFromStudyFlow(
                                credentialManager = credentialManager,
                                scope = scope,
                                beforeSignOut = { onBeforeSignOut() }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("logout_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(AppLabels.t(lang, "Sign Out", "साइन आउट करें"))
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_account_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(AppLabels.t(lang, "Delete All Study Data & Sign Out", "सारा डेटा हटाएँ और साइन आउट करें"))
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account Data?") },
            text = {
                Text("This permanently deletes your profile, study sessions, syllabus progress, tasks, timetable, notes, and quiz history from both this device and cloud storage.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountAndData {
                            signOutFromStudyFlow(
                                credentialManager = credentialManager,
                                scope = scope,
                                beforeSignOut = { onBeforeSignOut() }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = StudyFlowTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = ext.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
