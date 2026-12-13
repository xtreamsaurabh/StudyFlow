package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.catalog.EducationCatalog
import com.example.data.local.StudyNoteEntity
import com.example.data.local.SubjectEntity
import com.example.ui.components.AccentPill
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.StudyCard
import com.example.ui.theme.StudyFlowTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotesScreen(
    notes: List<StudyNoteEntity>,
    subjects: List<SubjectEntity>,
    onBack: () -> Unit,
    onSaveNote: (StudyNoteEntity) -> Unit,
    onTogglePin: (StudyNoteEntity) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val ext = StudyFlowTokens.colors
    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("ALL") }
    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<StudyNoteEntity?>(null) }

    val filtered = remember(notes, searchQuery, selectedType) {
        notes.filter { note ->
            val matchesType = selectedType == "ALL" || note.noteType == selectedType
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.content.lowercase().contains(q) ||
                note.subjectName.lowercase().contains(q) ||
                note.tags.any { it.lowercase().contains(q) }
            matchesType && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Digital Notebook", style = MaterialTheme.typography.titleLarge)
            }
            Button(
                onClick = {
                    editingNote = null
                    showNoteDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("add_note_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Note")
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search notes, formulas, subjects, tags...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        )

        Spacer(Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = selectedType == "ALL", onClick = { selectedType = "ALL" }, label = { Text("All") })
            EducationCatalog.noteTypes.forEach { (code, label) ->
                FilterChip(selected = selectedType == code, onClick = { selectedType = code }, label = { Text(label) })
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(18.dp, 10.dp, 18.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateBanner(
                        icon = Icons.Default.EditNote,
                        title = "Your Notebook is Ready",
                        subtitle = "Create offline-accessible subject notes, formulas, revision sheets, and attach textbook photos."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { note ->
                    StudyCard(
                        highlightedBorder = if (note.pinned) ext.accentOrange.copy(alpha = 0.6f) else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(note.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Row {
                                IconButton(onClick = { onTogglePin(note) }) {
                                    Icon(
                                        Icons.Default.PushPin,
                                        contentDescription = "Pin note",
                                        tint = if (note.pinned) ext.accentOrange else ext.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = {
                                    editingNote = note
                                    showNoteDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit note", tint = ext.textSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteNote(note.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = ext.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AccentPill(text = note.subjectName, color = MaterialTheme.colorScheme.primary)
                            AccentPill(text = note.noteType, color = ext.accentBlue)
                            if (note.chapterName.isNotBlank()) {
                                AccentPill(text = note.chapterName, color = ext.accentEmerald)
                            }
                            note.tags.forEach { tag ->
                                AccentPill(text = "#$tag", color = ext.textSecondary)
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(note.content, style = MaterialTheme.typography.bodyMedium)

                        if (note.imageUri.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            AsyncImage(
                                model = Uri.parse(note.imageUri),
                                contentDescription = "Attached note image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        val existing = editingNote
        var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
        var content by remember(existing) { mutableStateOf(existing?.content ?: "") }
        var subjectName by remember(existing) { mutableStateOf(existing?.subjectName ?: subjects.firstOrNull()?.name ?: "General") }
        var chapterName by remember(existing) { mutableStateOf(existing?.chapterName ?: "") }
        var noteType by remember(existing) { mutableStateOf(existing?.noteType ?: "PERSONAL") }
        var tagsText by remember(existing) { mutableStateOf(existing?.tags?.joinToString(", ") ?: "") }
        var imageUri by remember(existing) { mutableStateOf(existing?.imageUri ?: "") }

        // Zero-permission Android Photo Picker (Google Play Policy compliant!)
        val photoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia(),
            onResult = { uri -> if (uri != null) imageUri = uri.toString() }
        )

        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text(if (existing != null) "Edit Note" else "New Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Note Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Content / Formulas / Key Points") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    if (subjects.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            subjects.take(5).forEach { s ->
                                FilterChip(selected = subjectName == s.name, onClick = { subjectName = s.name }, label = { Text(s.name) })
                            }
                        }
                    }
                    OutlinedTextField(value = chapterName, onValueChange = { chapterName = it }, label = { Text("Chapter (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EducationCatalog.noteTypes.forEach { (code, lbl) ->
                            FilterChip(selected = noteType == code, onClick = { noteType = code }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(value = tagsText, onValueChange = { tagsText = it }, label = { Text("Tags (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (imageUri.isNotBlank()) "Change Attached Photo" else "Attach Photo (Optional)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        val parsedTags = tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(10)
                        onSaveNote(
                            (existing ?: StudyNoteEntity(id = "", userId = "", title = title, content = content, subjectName = subjectName)).copy(
                                title = title.trim(),
                                content = content.trim(),
                                subjectName = subjectName.ifBlank { "General" },
                                chapterName = chapterName.trim(),
                                noteType = noteType,
                                tags = parsedTags,
                                imageUri = imageUri
                            )
                        )
                        showNoteDialog = false
                    }
                }) { Text("Save Note") }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") } }
        )
    }
}
