package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.AppLabels
import com.example.data.local.SubjectEntity
import com.example.data.local.UserProfileEntity
import com.example.data.remote.FsGroupMember
import com.example.data.remote.FsGroupMessage
import com.example.data.remote.FsStudyGroup
import com.example.ui.components.AccentPill
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudyCard
import com.example.ui.theme.StudyFlowTokens
import com.example.ui.viewmodel.GroupsUiState
import com.example.ui.viewmodel.StudyAnalyticsCalculator

@Composable
fun GroupsScreen(
    currentUserId: String,
    profile: UserProfileEntity?,
    subjects: List<SubjectEntity>,
    myGroupsState: GroupsUiState<List<FsStudyGroup>>,
    publicGroupsState: GroupsUiState<List<FsStudyGroup>>,
    selectedGroup: FsStudyGroup?,
    members: List<FsGroupMember>,
    messages: List<FsGroupMessage>,
    onSelectGroup: (FsStudyGroup?) -> Unit,
    onCreateGroup: (
        name: String,
        description: String,
        subjectTag: String,
        examTag: String,
        visibility: String,
        dailyTargetMinutes: Int
    ) -> Unit,
    onJoinGroup: (FsStudyGroup) -> Unit,
    onJoinByCode: (String) -> Unit,
    onLeaveGroup: (FsStudyGroup) -> Unit,
    onCheckIn: (FsStudyGroup) -> Unit,
    onUpdateAnnouncement: (FsStudyGroup, String) -> Unit,
    onSendMessage: (FsStudyGroup, String) -> Unit,
    onFlagMessage: (groupId: String, messageId: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val ext = StudyFlowTokens.colors
    val lang = profile?.language ?: "en"

    if (selectedGroup != null) {
        BackHandler { onSelectGroup(null) }
        GroupDetailView(
            currentUserId = currentUserId,
            group = selectedGroup,
            members = members,
            messages = messages,
            onBack = { onSelectGroup(null) },
            onJoin = { onJoinGroup(selectedGroup) },
            onLeave = { onLeaveGroup(selectedGroup) },
            onCheckIn = { onCheckIn(selectedGroup) },
            onUpdateAnnouncement = { onUpdateAnnouncement(selectedGroup, it) },
            onSendMessage = { onSendMessage(selectedGroup, it) },
            onFlagMessage = { msgId -> onFlagMessage(selectedGroup.id, msgId) },
            onNotify = onNotify
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = My Groups, 1 = Discover Public
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinCodeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AppLabels.t(lang, "Study Groups", "अध्ययन समूह"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = AppLabels.t(
                        lang,
                        "Accountability, daily check-ins & leaderboards",
                        "दैनिक लक्ष्य, उपस्थिति और समूह लीडरबोर्ड"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showJoinCodeDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("join_group_code_button")
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Code")
                }
                Button(
                    onClick = { showCreateDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("create_group_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        // Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(AppLabels.t(lang, "My Groups", "मेरे समूह")) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(AppLabels.t(lang, "Discover Public", "सार्वजनिक खोजें")) }
            )
        }

        // Search box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by class, board, subject, exam, or name...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("groups_search_input")
        )

        val currentState = if (selectedTab == 0) myGroupsState else publicGroupsState

        when (currentState) {
            is GroupsUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is GroupsUiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    StudyCard(highlightedBorder = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)) {
                        Text(
                            text = "Unable to load study groups",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = currentState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textSecondary
                        )
                    }
                }
            }
            is GroupsUiState.Success -> {
                val filtered = remember(currentState.data, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) currentState.data
                    else currentState.data.filter { g ->
                        g.name.lowercase().contains(q) ||
                            g.subjectTag.lowercase().contains(q) ||
                            g.examTag.lowercase().contains(q) ||
                            g.classOrBoard.lowercase().contains(q) ||
                            g.educationLevel.lowercase().contains(q)
                    }
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateBanner(
                            icon = Icons.Default.Group,
                            title = if (selectedTab == 0) "No study groups joined yet" else "No matching public groups",
                            subtitle = if (selectedTab == 0) {
                                "Create a group for your class or exam, join via invite code, or explore Discover Public."
                            } else {
                                "Try a different search or create the first public group for your course!"
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { group ->
                            val isMember = currentUserId in group.memberUids
                            StudyGroupCard(
                                group = group,
                                isMember = isMember,
                                onOpen = { onSelectGroup(group) },
                                onJoin = { onJoinGroup(group) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateGroupDialog(
            defaultSubject = subjects.firstOrNull()?.name ?: "",
            defaultExam = profile?.targetExams?.firstOrNull() ?: profile?.classOrCourse.orEmpty(),
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc, subj, exam, vis, target ->
                showCreateDialog = false
                onCreateGroup(name, desc, subj, exam, vis, target)
            }
        )
    }

    if (showJoinCodeDialog) {
        JoinByCodeDialog(
            onDismiss = { showJoinCodeDialog = false },
            onJoin = { code ->
                showJoinCodeDialog = false
                onJoinByCode(code)
            }
        )
    }
}

@Composable
private fun StudyGroupCard(
    group: FsStudyGroup,
    isMember: Boolean,
    onOpen: () -> Unit,
    onJoin: () -> Unit
) {
    val ext = StudyFlowTokens.colors
    StudyCard(onClick = onOpen) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (group.description.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = group.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            AccentPill(
                text = if (group.visibility == "PRIVATE") "Private" else "Public",
                color = if (group.visibility == "PRIVATE") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                icon = if (group.visibility == "PRIVATE") Icons.Default.Lock else Icons.Default.Public
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tags = listOf(group.classOrBoard, group.subjectTag, group.examTag)
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString(" • ")
            Text(
                text = "${group.memberCount} members • Goal ${group.dailyTargetMinutes}m/day" +
                    if (tags.isNotBlank()) "\n$tags" else "",
                style = MaterialTheme.typography.labelSmall,
                color = ext.textSecondary,
                modifier = Modifier.weight(1f)
            )
            if (isMember) {
                OutlinedButton(
                    onClick = onOpen,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Open")
                }
            } else {
                Button(
                    onClick = onJoin,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Join")
                }
            }
        }
    }
}

@Composable
private fun GroupDetailView(
    currentUserId: String,
    group: FsStudyGroup,
    members: List<FsGroupMember>,
    messages: List<FsGroupMessage>,
    onBack: () -> Unit,
    onJoin: () -> Unit,
    onLeave: () -> Unit,
    onCheckIn: () -> Unit,
    onUpdateAnnouncement: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onFlagMessage: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val ext = StudyFlowTokens.colors
    val clipboard = LocalClipboardManager.current
    val isMember = currentUserId in group.memberUids
    val isCreator = group.creatorId == currentUserId

    var messageDraft by remember { mutableStateOf("") }
    var showAnnouncementDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("group_detail_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${group.memberCount} members • Daily goal ${group.dailyTargetMinutes}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textSecondary
                )
            }
            if (isMember && !isCreator) {
                IconButton(onClick = onLeave, modifier = Modifier.testTag("leave_group_button")) {
                    Icon(
                        Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Leave group",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Invite Code & Check-in card
            item {
                StudyCard(highlightedBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Invite Code", style = MaterialTheme.typography.labelSmall, color = ext.textSecondary)
                            Text(
                                text = group.inviteCode,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(group.inviteCode))
                                onNotify("Invite code ${group.inviteCode} copied!")
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (isMember) {
                        Button(
                            onClick = onCheckIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("group_checkin_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Check In & Sync Today's Study Time", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onJoin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("group_detail_join_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Join Study Group", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Announcement Card
            item {
                StudyCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Announcement", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (isCreator) {
                            TextButton(onClick = { showAnnouncementDialog = true }) {
                                Text("Edit")
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = group.announcement.ifBlank { "No announcement posted yet." },
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textSecondary
                    )
                }
            }

            // Leaderboard
            item {
                SectionHeader(
                    title = "Today's Study Leaderboard",
                    subtitle = "${members.size} active members ranked by logged minutes"
                )
            }

            itemsIndexed(members, key = { _, m -> m.id.ifBlank { m.userId } }) { index, member ->
                StudyCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    when (index) {
                                        0 -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)
                                        1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                        else -> ext.cardElevated
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (index == 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = member.displayName + if (member.userId == currentUserId) " (You)" else "",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${member.attendanceDays} check-ins • Total ${StudyAnalyticsCalculator.formatDurationShort(member.totalMinutes * 60L)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.textSecondary
                            )
                        }
                        AccentPill(
                            text = "${member.todayMinutes}m",
                            color = MaterialTheme.colorScheme.primary,
                            icon = if (index == 0) Icons.Default.EmojiEvents else null
                        )
                    }
                }
            }

            // Moderated Chat
            item {
                SectionHeader(
                    title = "Group Discussion",
                    subtitle = "Stay respectful — tap flag icon to report abuse"
                )
            }

            if (messages.isEmpty()) {
                item {
                    Text(
                        text = "No messages yet. Share your study goal for today!",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textSecondary
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    StudyCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg.senderName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!msg.flagged) {
                                IconButton(
                                    onClick = { onFlagMessage(msg.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Flag,
                                        contentDescription = "Report message",
                                        tint = ext.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = "Flagged",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (msg.flagged) "[Reported for moderation]" else msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (msg.flagged) ext.textSecondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Message composer (only for members)
        if (isMember) {
            Surface(
                color = ext.cardSurface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = messageDraft,
                        onValueChange = { messageDraft = it },
                        placeholder = { Text("Share an update or study tip...") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("group_message_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (messageDraft.isNotBlank()) {
                                onSendMessage(messageDraft)
                                messageDraft = ""
                            }
                        },
                        modifier = Modifier.testTag("group_send_message_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send group message",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    if (showAnnouncementDialog) {
        var announcementInput by remember { mutableStateOf(group.announcement) }
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text("Update Group Announcement") },
            text = {
                OutlinedTextField(
                    value = announcementInput,
                    onValueChange = { announcementInput = it },
                    label = { Text("Announcement") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateAnnouncement(announcementInput)
                    showAnnouncementDialog = false
                }) { Text("Post") }
            },
            dismissButton = {
                TextButton(onClick = { showAnnouncementDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CreateGroupDialog(
    defaultSubject: String,
    defaultExam: String,
    onDismiss: () -> Unit,
    onCreate: (name: String, desc: String, subjectTag: String, examTag: String, visibility: String, targetMin: Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var subjectTag by remember { mutableStateOf(defaultSubject) }
    var examTag by remember { mutableStateOf(defaultExam) }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var dailyTarget by remember { mutableStateOf("180") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Study Group") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description / Goal") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subjectTag,
                    onValueChange = { subjectTag = it },
                    label = { Text("Subject Tag") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = examTag,
                    onValueChange = { examTag = it },
                    label = { Text("Exam / Course Tag") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dailyTarget,
                    onValueChange = { dailyTarget = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Daily Target (minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = visibility == "PUBLIC",
                        onClick = { visibility = "PUBLIC" },
                        label = { Text("Public") }
                    )
                    FilterChip(
                        selected = visibility == "PRIVATE",
                        onClick = { visibility = "PRIVATE" },
                        label = { Text("Private (Invite Code)") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        name,
                        description,
                        subjectTag,
                        examTag,
                        visibility,
                        dailyTarget.toIntOrNull()?.coerceIn(15, 1200) ?: 180
                    )
                },
                enabled = name.trim().length >= 2
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun JoinByCodeDialog(
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Join Group by Invite Code") },
        text = {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(12) },
                label = { Text("6-Character Invite Code") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onJoin(code) },
                enabled = code.length >= 4
            ) { Text("Join") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
