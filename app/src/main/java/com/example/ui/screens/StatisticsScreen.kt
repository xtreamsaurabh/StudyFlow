package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.EducationCatalog
import com.example.data.local.StudySessionEntity
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudyCard
import com.example.ui.components.parseHexColor
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudyFlowTokens
import com.example.ui.viewmodel.DailyPoint
import com.example.ui.viewmodel.RealStudyAnalytics
import com.example.ui.viewmodel.StudyAnalyticsCalculator

@Composable
fun StatisticsScreen(
    analytics: RealStudyAnalytics,
    sessions: List<StudySessionEntity>,
    onBack: () -> Unit
) {
    val ext = StudyFlowTokens.colors
    val tabs = listOf("Day", "Week", "Month", "Year", "Trends")
    var selectedTab by remember { mutableIntStateOf(1) }
    var selectedDateKey by remember { mutableStateOf(StudyAnalyticsCalculator.todayDateKey()) }

    val selectedDateSessions = remember(sessions, selectedDateKey) {
        sessions.filter { it.dateKey == selectedDateKey }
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text("Study Statistics & Analytics", style = MaterialTheme.typography.titleLarge)
                Text("100% calculated from your saved study sessions", style = MaterialTheme.typography.bodySmall, color = ext.textSecondary)
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Core KPI Grid
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        label = "Total Study",
                        value = StudyAnalyticsCalculator.formatDurationShort(analytics.totalSecondsAllTime),
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Default.AccessTime,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Daily Avg (7d)",
                        value = StudyAnalyticsCalculator.formatDurationShort(analytics.averageDailySecondsLast7),
                        accent = ext.accentOrange,
                        icon = Icons.Default.BarChart,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        label = "Longest Session",
                        value = StudyAnalyticsCalculator.formatDurationShort(analytics.longestSessionSeconds),
                        accent = ext.accentEmerald,
                        icon = Icons.Default.EmojiEvents,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Study Streak",
                        value = "${analytics.currentStreakDays} days",
                        accent = ext.accentOrange,
                        icon = Icons.Default.LocalFireDepartment,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        label = "Sessions Logged",
                        value = "${analytics.totalSessionsCount}",
                        accent = ext.accentBlue,
                        icon = Icons.Default.Timer,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Productivity",
                        value = "${analytics.productivityScore}/100",
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Tab-specific Chart
            item {
                when (selectedTab) {
                    0 -> { // Day
                        SectionHeader(title = "Today's Breakdown", subtitle = StudyAnalyticsCalculator.todayDateKey())
                        Spacer(Modifier.height(8.dp))
                        val todaySessions = sessions.filter { it.dateKey == StudyAnalyticsCalculator.todayDateKey() }
                        if (todaySessions.isEmpty()) {
                            EmptyStateBanner(
                                icon = Icons.Default.Timer,
                                title = "No study sessions today yet",
                                subtitle = "Start the study timer or log a session to see today's real breakdown."
                            )
                        } else {
                            StudyCard {
                                todaySessions.forEach { s ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.subjectName, style = MaterialTheme.typography.titleSmall)
                                            Text("${s.studyMode}${if (s.chapterName.isNotBlank()) " • ${s.chapterName}" else ""}", style = MaterialTheme.typography.bodySmall, color = ext.textSecondary)
                                        }
                                        Text(
                                            StudyAnalyticsCalculator.formatDurationShort(s.durationSeconds),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> { // Week Bar Chart
                        SectionHeader(
                            title = "Daily Study Bar Chart (Last 7 Days)",
                            subtitle = "Week-over-week: ${if (analytics.weekOverWeekDeltaPercent >= 0) "+" else ""}${analytics.weekOverWeekDeltaPercent}%"
                        )
                        Spacer(Modifier.height(8.dp))
                        BarChartCard(points = analytics.last7Days, highlightLast = true)
                    }

                    2 -> { // Month Heatmap
                        SectionHeader(
                            title = "Study Activity Heatmap (Last 35 Days)",
                            subtitle = "Tap any date cell to inspect that day's real study history"
                        )
                        Spacer(Modifier.height(8.dp))
                        CalendarHeatmapCard(
                            heatmapByDate = analytics.heatmapByDate,
                            selectedDateKey = selectedDateKey,
                            onSelectDate = { selectedDateKey = it }
                        )
                    }

                    3 -> { // Year Bar Chart
                        SectionHeader(title = "Monthly Performance (12 Months)")
                        Spacer(Modifier.height(8.dp))
                        BarChartCard(points = analytics.last12Months, highlightLast = true)
                    }

                    4 -> { // Trends Line Chart
                        SectionHeader(
                            title = "8-Week Productivity Trend",
                            subtitle = "Weekly cumulative hours progression"
                        )
                        Spacer(Modifier.height(8.dp))
                        WeeklyLineChartCard(points = analytics.last8Weeks)
                    }
                }
            }

            // Always show Calendar Heatmap & Date Tap History when not on Month tab (or show date detail directly!)
            if (selectedTab != 2) {
                item {
                    SectionHeader(
                        title = "Study Calendar Heatmap",
                        subtitle = "Tap a date to inspect exact study history"
                    )
                    Spacer(Modifier.height(8.dp))
                    CalendarHeatmapCard(
                        heatmapByDate = analytics.heatmapByDate,
                        selectedDateKey = selectedDateKey,
                        onSelectDate = { selectedDateKey = it }
                    )
                }
            }

            // Tapped Date Detail History
            item {
                StudyCard(highlightedBorder = ext.accentOrange.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("History for $selectedDateKey", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = StudyAnalyticsCalculator.formatDurationShort(selectedDateSessions.sumOf { it.durationSeconds }),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                            color = ext.accentOrange
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (selectedDateSessions.isEmpty()) {
                        Text("No sessions logged on $selectedDateKey.", style = MaterialTheme.typography.bodySmall, color = ext.textSecondary)
                    } else {
                        selectedDateSessions.forEach { sess ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${sess.subjectName} (${sess.studyMode})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    StudyAnalyticsCalculator.formatDurationShort(sess.durationSeconds),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Subject-wise Distribution Pie/Donut Chart
            item {
                SectionHeader(title = "Subject-Wise Distribution")
                Spacer(Modifier.height(8.dp))
                if (analytics.subjectDistribution.isEmpty()) {
                    EmptyStateBanner(
                        icon = Icons.Default.BarChart,
                        title = "No subject stats yet",
                        subtitle = "Complete your first study session to see subject distribution."
                    )
                } else {
                    StudyCard {
                        val colors = EducationCatalog.subjectColorPalette.map { parseHexColor(it) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(modifier = Modifier.size(128.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    var startAngle = -90f
                                    analytics.subjectDistribution.forEachIndexed { idx, item ->
                                        val sweep = (item.fraction * 360f).coerceAtLeast(3f)
                                        drawArc(
                                            color = colors[idx % colors.size],
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            style = Stroke(width = 22.dp.toPx())
                                        )
                                        startAngle += sweep
                                    }
                                }
                                Text(
                                    text = "${analytics.subjectDistribution.size}\nsubjects",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.textSecondary
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                analytics.subjectDistribution.take(6).forEachIndexed { idx, item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(colors[idx % colors.size])
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(item.subjectName, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                        }
                                        Text(
                                            "${(item.fraction * 100).toInt()}% • ${StudyAnalyticsCalculator.formatDurationShort(item.totalSeconds)}",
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
    }
}

@Composable
private fun BarChartCard(points: List<DailyPoint>, highlightLast: Boolean) {
    val ext = StudyFlowTokens.colors
    StudyCard {
        val maxVal = (points.maxOfOrNull { it.totalSeconds } ?: 0L).coerceAtLeast(1800L)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEachIndexed { idx, pt ->
                val ratio = (pt.totalSeconds.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
                val isLast = highlightLast && idx == points.lastIndex
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (pt.totalSeconds > 0L) {
                        Text(
                            text = StudyAnalyticsCalculator.formatDurationShort(pt.totalSeconds),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLast) ext.accentOrange else ext.textSecondary,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Box(
                        modifier = Modifier
                            .width(if (points.size > 8) 12.dp else 22.dp)
                            .height((96f * ratio).dp)
                            .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                            .background(
                                when {
                                    pt.totalSeconds == 0L -> ext.cardElevated
                                    isLast -> ext.accentOrange
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = pt.shortLabel.take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLast) ext.accentOrange else ext.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyLineChartCard(points: List<DailyPoint>) {
    val ext = StudyFlowTokens.colors
    val lineColor = MaterialTheme.colorScheme.primary
    val dotColor = ext.accentOrange
    val gridColor = ext.cardBorder
    StudyCard {
        val maxVal = (points.maxOfOrNull { it.totalSeconds } ?: 0L).coerceAtLeast(3600L).toFloat()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            // Horizontal grid lines
            for (i in 0..3) {
                val y = size.height * (i / 3f)
                drawLine(color = gridColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
            if (points.size >= 2) {
                val stepX = size.width / (points.size - 1).coerceAtLeast(1)
                val path = Path()
                points.forEachIndexed { idx, pt ->
                    val x = idx * stepX
                    val y = size.height - (pt.totalSeconds.toFloat() / maxVal).coerceIn(0f, 1f) * size.height
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path = path, color = lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                points.forEachIndexed { idx, pt ->
                    val x = idx * stepX
                    val y = size.height - (pt.totalSeconds.toFloat() / maxVal).coerceIn(0f, 1f) * size.height
                    drawCircle(color = if (idx == points.lastIndex) dotColor else lineColor, radius = 5.dp.toPx(), center = Offset(x, y))
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            points.forEach { pt ->
                Text(pt.shortLabel, style = MaterialTheme.typography.labelSmall, color = ext.textSecondary)
            }
        }
    }
}

@Composable
private fun CalendarHeatmapCard(
    heatmapByDate: Map<String, Long>,
    selectedDateKey: String,
    onSelectDate: (String) -> Unit
) {
    val ext = StudyFlowTokens.colors
    val primary = MaterialTheme.colorScheme.primary
    val dates35 = remember {
        (-34..0).map { offset -> StudyAnalyticsCalculator.dateKeyOffsetDays(offset) }
    }

    StudyCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            dates35.chunked(7).forEach { weekRow ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekRow.forEach { dateKey ->
                        val secs = heatmapByDate[dateKey] ?: 0L
                        val intensity = when {
                            secs <= 0L -> 0f
                            secs < 1800L -> 0.28f
                            secs < 5400L -> 0.55f
                            secs < 10800L -> 0.8f
                            else -> 1f
                        }
                        val isSelected = dateKey == selectedDateKey
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (intensity == 0f) ext.cardElevated else primary.copy(alpha = intensity),
                            border = if (isSelected) BorderStroke(2.dp, ext.accentOrange) else null,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clickable { onSelectDate(dateKey) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = dateKey.takeLast(2),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (intensity >= 0.55f) MaterialTheme.colorScheme.onPrimary else ext.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
