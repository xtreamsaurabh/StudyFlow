package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.EducationCatalog
import com.example.data.local.StudySessionEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.TimetableSlotEntity
import com.example.ui.components.AccentPill
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.StudyCard
import com.example.ui.components.parseHexColor
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudyFlowTokens
import com.example.ui.viewmodel.StudyAnalyticsCalculator
import java.util.Calendar
import java.util.Locale

private val DAY_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarTimetableScreen(
    slots: List<TimetableSlotEntity>,
    subjects: List<SubjectEntity>,
    sessions: List<StudySessionEntity>,
    onSaveSlot: (TimetableSlotEntity) -> Unit,
    onDeleteSlot: (String) -> Unit
) {
    val ext = StudyFlowTokens.colors
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Daily, 1=Weekly, 2=Monthly
    val todayDow = remember {
        val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        if (dow == Calendar.SUNDAY) 7 else dow - 1
    }
    var selectedDay by remember { mutableIntStateOf(todayDow) }
    val currentMinuteOfDay = remember {
        val cal = Calendar.getInstance()
        cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    var showSlotDialog by remember { mutableStateOf(false) }
    var editingSlot by remember { mutableStateOf<TimetableSlotEntity?>(null) }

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
                Text("Timetable & Calendar", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Current time: ${StudyAnalyticsCalculator.formatMinuteOfDay(currentMinuteOfDay)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.accentOrange
                )
            }
            Button(
                onClick = {
                    editingSlot = null
                    showSlotDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("add_timetable_slot_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Block")
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Daily") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Weekly") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Monthly") })
        }

        when (selectedTab) {
            0 -> {
                // Day selector row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DAY_LABELS.forEachIndexed { idx, lbl ->
                        val dayNum = idx + 1
                        val selected = selectedDay == dayNum
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else ext.cardSurface,
                            border = BorderStroke(1.dp, if (dayNum == todayDow && !selected) ext.accentOrange else ext.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp)
                                .clickable { selectedDay = dayNum }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                val daySlots = remember(slots, selectedDay) {
                    slots.filter { it.dayOfWeek == selectedDay || it.dayOfWeek == 0 }
                        .sortedBy { it.startMinuteOfDay }
                }

                LazyColumn(
                    contentPadding = PaddingValues(18.dp, 6.dp, 18.dp, 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (daySlots.isEmpty()) {
                        item {
                            EmptyStateBanner(
                                icon = Icons.Default.CalendarMonth,
                                title = "No blocks scheduled for ${DAY_LABELS[selectedDay - 1]}",
                                subtitle = "Add Study, Exam Prep, Homework, Break, or Sleep blocks."
                            )
                        }
                    } else {
                        var nowIndicatorShown = false
                        daySlots.forEach { slot ->
                            if (selectedDay == todayDow && !nowIndicatorShown && slot.startMinuteOfDay >= currentMinuteOfDay) {
                                nowIndicatorShown = true
                                item(key = "now_line") {
                                    CurrentTimeIndicator(currentMinuteOfDay)
                                }
                            }
                            item(key = slot.id) {
                                val overlaps = StudyAnalyticsCalculator.findOverlaps(
                                    existing = slots,
                                    candidateDay = slot.dayOfWeek,
                                    startMin = slot.startMinuteOfDay,
                                    endMin = slot.endMinuteOfDay,
                                    excludeId = slot.id
                                )
                                val slotColor = parseHexColor(slot.colorHex)
                                StudyCard(
                                    highlightedBorder = if (overlaps.isNotEmpty()) MaterialTheme.colorScheme.error else null
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Box(
                                                modifier = Modifier
                                                    .width(5.dp)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(slotColor)
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(slot.title, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "${StudyAnalyticsCalculator.formatMinuteOfDay(slot.startMinuteOfDay)} – ${StudyAnalyticsCalculator.formatMinuteOfDay(slot.endMinuteOfDay)}",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                                    color = ext.textSecondary
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    AccentPill(text = slot.slotType, color = slotColor)
                                                    if (slot.subjectName.isNotBlank()) {
                                                        AccentPill(text = slot.subjectName, color = ext.accentBlue)
                                                    }
                                                }
                                                if (overlaps.isNotEmpty()) {
                                                    Spacer(Modifier.height(4.dp))
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                            "Overlaps with ${overlaps.first().title}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Column {
                                            IconButton(onClick = {
                                                editingSlot = slot
                                                showSlotDialog = true
                                            }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit slot", tint = ext.textSecondary, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { onDeleteSlot(slot.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete slot", tint = ext.textSecondary, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (selectedDay == todayDow && !nowIndicatorShown) {
                            item(key = "now_line_end") {
                                CurrentTimeIndicator(currentMinuteOfDay)
                            }
                        }
                    }
                }
            }

            1 -> {
                // Weekly overview
                LazyColumn(
                    contentPadding = PaddingValues(18.dp, 12.dp, 18.dp, 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DAY_LABELS.forEachIndexed { idx, dayName ->
                        val dayNum = idx + 1
                        val daySlots = slots.filter { it.dayOfWeek == dayNum || it.dayOfWeek == 0 }
                            .sortedBy { it.startMinuteOfDay }
                        item(key = "week_$dayNum") {
                            StudyCard(highlightedBorder = if (dayNum == todayDow) MaterialTheme.colorScheme.primary else null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (dayNum == todayDow) "$dayName (Today)" else dayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (dayNum == todayDow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text("${daySlots.size} blocks", style = MaterialTheme.typography.labelMedium, color = ext.textSecondary)
                                }
                                if (daySlots.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    daySlots.forEach { s ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(s.title, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                            Text(
                                                "${StudyAnalyticsCalculator.formatMinuteOfDay(s.startMinuteOfDay)} - ${StudyAnalyticsCalculator.formatMinuteOfDay(s.endMinuteOfDay)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                color = ext.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Monthly calendar showing study activity per date
                val cal = remember { Calendar.getInstance() }
                val year = cal.get(Calendar.YEAR)
                val month = cal.get(Calendar.MONTH)
                val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val todayDay = cal.get(Calendar.DAY_OF_MONTH)
                val sessionsByDate = remember(sessions) {
                    sessions.groupBy { it.dateKey }.mapValues { (_, list) -> list.sumOf { it.durationSeconds } }
                }
                var tappedDateKey by remember { mutableStateOf(StudyAnalyticsCalculator.todayDateKey()) }

                LazyColumn(
                    contentPadding = PaddingValues(18.dp, 12.dp, 18.dp, 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        StudyCard {
                            Text(
                                text = String.format(Locale.US, "%tB %d", cal, year),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(10.dp))
                            val dayNumbers = (1..daysInMonth).toList()
                            dayNumbers.chunked(7).forEach { week ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    week.forEach { d ->
                                        val key = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, d)
                                        val studied = (sessionsByDate[key] ?: 0L) > 0L
                                        val selected = key == tappedDateKey
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = when {
                                                selected -> ext.accentOrange
                                                studied -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                                else -> ext.cardElevated
                                            },
                                            border = if (d == todayDay && !selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clickable { tappedDateKey = key }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "$d",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }

                    item {
                        val daySessions = sessions.filter { it.dateKey == tappedDateKey }
                        StudyCard {
                            Text("Activity on $tappedDateKey", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            if (daySessions.isEmpty()) {
                                Text("No study sessions recorded on this date.", style = MaterialTheme.typography.bodySmall, color = ext.textSecondary)
                            } else {
                                daySessions.forEach { s ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${s.subjectName} • ${s.studyMode}", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            StudyAnalyticsCalculator.formatDurationShort(s.durationSeconds),
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.primary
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

    if (showSlotDialog) {
        val existing = editingSlot
        var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
        var slotType by remember(existing) { mutableStateOf(existing?.slotType ?: "STUDY") }
        var subjectName by remember(existing) { mutableStateOf(existing?.subjectName ?: subjects.firstOrNull()?.name.orEmpty()) }
        var dayOfWeek by remember(existing) { mutableIntStateOf(existing?.dayOfWeek ?: selectedDay) }
        var startHour by remember(existing) { mutableIntStateOf((existing?.startMinuteOfDay ?: 540) / 60) }
        var endHour by remember(existing) { mutableIntStateOf((existing?.endMinuteOfDay ?: 600) / 60) }
        var repeatWeekly by remember(existing) { mutableStateOf(existing?.repeatWeekly ?: true) }
        var reminderEnabled by remember(existing) { mutableStateOf(existing?.reminderEnabled ?: true) }

        val candidateStart = (startHour.coerceIn(0, 22)) * 60
        val candidateEnd = (endHour.coerceIn(startHour + 1, 24)) * 60
        val overlapConflicts = StudyAnalyticsCalculator.findOverlaps(
            existing = slots,
            candidateDay = dayOfWeek,
            startMin = candidateStart,
            endMin = candidateEnd,
            excludeId = existing?.id.orEmpty()
        )

        AlertDialog(
            onDismissRequest = { showSlotDialog = false },
            title = { Text(if (existing != null) "Edit Schedule Block" else "Add Schedule Block") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Block Title (e.g. Math Revision)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EducationCatalog.slotTypes.forEach { (code, lbl) ->
                            FilterChip(selected = slotType == code, onClick = { slotType = code }, label = { Text(lbl) })
                        }
                    }

                    if (subjects.isNotEmpty() && slotType in listOf("STUDY", "EXAM_PREP", "HOMEWORK")) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            subjects.take(5).forEach { s ->
                                FilterChip(
                                    selected = subjectName == s.name,
                                    onClick = {
                                        subjectName = s.name
                                        if (title.isBlank()) title = "${s.name} Study"
                                    },
                                    label = { Text(s.name) }
                                )
                            }
                        }
                    }

                    Text("Day", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = dayOfWeek == 0, onClick = { dayOfWeek = 0 }, label = { Text("Daily") })
                        DAY_LABELS.forEachIndexed { idx, d ->
                            FilterChip(selected = dayOfWeek == idx + 1, onClick = { dayOfWeek = idx + 1 }, label = { Text(d) })
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Start: ${StudyAnalyticsCalculator.formatMinuteOfDay(candidateStart)}", style = MaterialTheme.typography.labelSmall)
                            Row {
                                TextButton(onClick = { startHour = (startHour - 1).coerceAtLeast(0) }) { Text("-1h") }
                                TextButton(onClick = {
                                    startHour = (startHour + 1).coerceAtMost(22)
                                    if (endHour <= startHour) endHour = (startHour + 1).coerceAtMost(24)
                                }) { Text("+1h") }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("End: ${StudyAnalyticsCalculator.formatMinuteOfDay(candidateEnd)}", style = MaterialTheme.typography.labelSmall)
                            Row {
                                TextButton(onClick = { endHour = (endHour - 1).coerceAtLeast(startHour + 1) }) { Text("-1h") }
                                TextButton(onClick = { endHour = (endHour + 1).coerceAtMost(24) }) { Text("+1h") }
                            }
                        }
                    }

                    if (overlapConflicts.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Overlap Warning: Conflicts with \"${overlapConflicts.first().title}\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Repeat Weekly", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = repeatWeekly, onCheckedChange = { repeatWeekly = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Study Reminder", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cleanTitle = title.trim().ifBlank { "$slotType Block" }
                    val slotColor = when (slotType) {
                        "BREAK" -> "#4DA6FF"
                        "SLEEP" -> "#B57BFF"
                        "EXAM_PREP" -> "#FF812F"
                        else -> "#70F05D"
                    }
                    onSaveSlot(
                        (existing ?: TimetableSlotEntity(
                            id = "",
                            userId = "",
                            title = cleanTitle,
                            startMinuteOfDay = candidateStart,
                            endMinuteOfDay = candidateEnd
                        )).copy(
                            title = cleanTitle,
                            slotType = slotType,
                            subjectName = if (slotType in listOf("BREAK", "SLEEP")) "" else subjectName,
                            dayOfWeek = dayOfWeek,
                            startMinuteOfDay = candidateStart,
                            endMinuteOfDay = candidateEnd,
                            repeatWeekly = repeatWeekly,
                            reminderEnabled = reminderEnabled,
                            colorHex = slotColor
                        )
                    )
                    showSlotDialog = false
                }) { Text("Save Block") }
            },
            dismissButton = { TextButton(onClick = { showSlotDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CurrentTimeIndicator(currentMinuteOfDay: Int) {
    val ext = StudyFlowTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(ext.accentOrange)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "NOW • ${StudyAnalyticsCalculator.formatMinuteOfDay(currentMinuteOfDay)}",
            style = MaterialTheme.typography.labelSmall,
            color = ext.accentOrange,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(8.dp))
        HorizontalDivider(modifier = Modifier.weight(1f), color = ext.accentOrange, thickness = 1.5.dp)
    }
}
