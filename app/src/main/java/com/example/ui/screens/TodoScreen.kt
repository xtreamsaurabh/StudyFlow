package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.catalog.EducationCatalog
import com.example.data.local.StudyTaskEntity
import com.example.data.local.SubjectEntity
import com.example.ui.components.AccentPill
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.StudyCard
import com.example.ui.theme.StudyFlowTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodoScreen(
    tasks: List<StudyTaskEntity>,
    subjects: List<SubjectEntity>,
    onSaveTask: (StudyTaskEntity) -> Unit,
    onToggleCompleted: (StudyTaskEntity) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val ext = StudyFlowTokens.colors
    val filters = listOf("Today", "Upcoming", "Completed", "Overdue")
    var selectedFilter by remember { mutableIntStateOf(0) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<StudyTaskEntity?>(null) }

    val startOfToday = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val endOfToday = startOfToday + 86_400_000L

    val filteredTasks = remember(tasks, selectedFilter, startOfToday) {
        when (selectedFilter) {
            0 -> tasks.filter { !it.completed && it.dueDateMillis in startOfToday until endOfToday }
            1 -> tasks.filter { !it.completed && it.dueDateMillis >= endOfToday }
            2 -> tasks.filter { it.completed }
            3 -> tasks.filter { !it.completed && it.dueDateMillis < startOfToday }
            else -> tasks
        }
    }

    val dateFormatter = remember { SimpleDateFormat("dd MMM, EEE", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("To-Do & Homework", style = MaterialTheme.typography.headlineMedium)
                val pendingCount = tasks.count { !it.completed }
                Text("$pendingCount pending • ${tasks.count { it.completed }} completed", style = MaterialTheme.typography.bodySmall, color = ext.textSecondary)
            }
            Button(
                onClick = {
                    editingTask = null
                    showTaskDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("add_task_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Task")
            }
        }

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedFilter == idx,
                    onClick = { selectedFilter = idx },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (idx == 3) ext.accentOrange else MaterialTheme.colorScheme.primary,
                        selectedLabelColor = if (idx == 3) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            contentPadding = PaddingValues(18.dp, 6.dp, 18.dp, 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filteredTasks.isEmpty()) {
                item {
                    EmptyStateBanner(
                        icon = Icons.Default.TaskAlt,
                        title = "No ${filters[selectedFilter].lowercase()} tasks",
                        subtitle = "Tap + Add Task to schedule homework, assignments, mock tests, or revision."
                    )
                }
            } else {
                items(filteredTasks, key = { it.id }) { task ->
                    val priorityColor = when (task.priority) {
                        "URGENT" -> MaterialTheme.colorScheme.error
                        "HIGH" -> ext.accentOrange
                        "MEDIUM" -> ext.accentBlue
                        else -> ext.accentEmerald
                    }
                    StudyCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            IconButton(onClick = { onToggleCompleted(task) }) {
                                Icon(
                                    imageVector = if (task.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = "Toggle complete",
                                    tint = if (task.completed) MaterialTheme.colorScheme.primary else ext.textSecondary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                                if (task.description.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(task.description, style = MaterialTheme.typography.bodySmall, color = ext.textSecondary)
                                }
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AccentPill(text = task.taskType, color = ext.accentEmerald)
                                    AccentPill(text = task.priority, color = priorityColor)
                                    if (task.subjectName.isNotBlank()) {
                                        AccentPill(text = task.subjectName, color = ext.accentBlue)
                                    }
                                    AccentPill(
                                        text = "Due ${dateFormatter.format(Date(task.dueDateMillis))}",
                                        color = if (!task.completed && task.dueDateMillis < startOfToday) MaterialTheme.colorScheme.error else ext.textSecondary
                                    )
                                    if (task.reminderEnabled) {
                                        Icon(
                                            Icons.Default.NotificationsActive,
                                            contentDescription = "Reminder set",
                                            tint = ext.accentOrange,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Column {
                                IconButton(onClick = {
                                    editingTask = task
                                    showTaskDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit task", tint = ext.textSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteTask(task.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = ext.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        val existing = editingTask
        var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
        var desc by remember(existing) { mutableStateOf(existing?.description ?: "") }
        var taskType by remember(existing) { mutableStateOf(existing?.taskType ?: "Homework") }
        var priority by remember(existing) { mutableStateOf(existing?.priority ?: "MEDIUM") }
        var subjectName by remember(existing) { mutableStateOf(existing?.subjectName ?: subjects.firstOrNull()?.name.orEmpty()) }
        var dueOffsetDays by remember(existing) {
            val diff = if (existing != null) ((existing.dueDateMillis - startOfToday) / 86_400_000L).toInt() else 0
            mutableIntStateOf(diff)
        }
        var reminderEnabled by remember(existing) { mutableStateOf(existing?.reminderEnabled ?: true) }

        AlertDialog(
            onDismissRequest = { showTaskDialog = false },
            title = { Text(if (existing != null) "Edit Task" else "New Study Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (Optional)") }, modifier = Modifier.fillMaxWidth())
                    Text("Task Type", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EducationCatalog.taskTypes.forEach { type ->
                            FilterChip(selected = taskType == type, onClick = { taskType = type }, label = { Text(type) })
                        }
                    }
                    Text("Priority", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LOW", "MEDIUM", "HIGH", "URGENT").forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                        }
                    }
                    if (subjects.isNotEmpty()) {
                        Text("Subject", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            subjects.take(6).forEach { s ->
                                FilterChip(selected = subjectName == s.name, onClick = { subjectName = s.name }, label = { Text(s.name) })
                            }
                        }
                    }
                    Text("Deadline", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Today", 1 to "Tomorrow", 3 to "In 3d", 7 to "Next Wk").forEach { (d, lbl) ->
                            FilterChip(selected = dueOffsetDays == d, onClick = { dueOffsetDays = d }, label = { Text(lbl) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Study Reminder", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        val dueMs = startOfToday + (dueOffsetDays * 86_400_000L) + 43_200_000L
                        val matchedSubj = subjects.firstOrNull { it.name == subjectName }
                        onSaveTask(
                            (existing ?: StudyTaskEntity(id = "", userId = "", title = title, dueDateMillis = dueMs)).copy(
                                title = title.trim(),
                                description = desc.trim(),
                                taskType = taskType,
                                priority = priority,
                                subjectId = matchedSubj?.id.orEmpty(),
                                subjectName = subjectName,
                                dueDateMillis = dueMs,
                                reminderEnabled = reminderEnabled
                            )
                        )
                        showTaskDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showTaskDialog = false }) { Text("Cancel") } }
        )
    }
}
