package com.fams.app.ui.screens.teacher

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fams.app.domain.model.ScheduleEntry
import com.fams.app.ui.components.FamsListShimmer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val scheduleDays = listOf(
    "Monday",
    "Tuesday",
    "Wednesday",
    "Thursday",
    "Friday",
    "Saturday",
    "Sunday"
)

@Composable
fun TeacherScheduleScreen(state: TeacherUiState, viewModel: TeacherViewModel) {
    val today = remember {
        SimpleDateFormat("EEEE", Locale.getDefault()).format(Calendar.getInstance().time)
    }
    val availableDays = remember(state.schedule) {
        scheduleDays.filter { day ->
            state.schedule.any { it.day.equals(day, ignoreCase = true) }
        }
    }
    var selectedDay by remember(availableDays) {
        mutableStateOf(
            availableDays.firstOrNull { it.equals(today, ignoreCase = true) }
                ?: availableDays.firstOrNull()
                ?: "Monday"
        )
    }
    val dayEntries = remember(state.schedule, selectedDay) {
        if (selectedDay == "All") {
            state.schedule.sortedWith(
                compareBy<ScheduleEntry>(
                    { entry -> scheduleDays.indexOfFirst { it.equals(entry.day, ignoreCase = true) }.let { if (it >= 0) it else Int.MAX_VALUE } },
                    { it.startTime }
                )
            )
        } else {
            state.schedule
                .filter { it.day.equals(selectedDay, ignoreCase = true) }
                .sortedBy { it.startTime }
        }
    }
    val sectionCount = remember(state.schedule) {
        state.schedule.map { it.sectionId }.distinct().size
    }
    var showSemesterCalendar by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScheduleOverview(
            classCount = state.schedule.size,
            sectionCount = sectionCount,
            todayClassCount = state.todayClasses.size
        )

        if (state.semesterSchedule != null) {
            Button(
                onClick = { showSemesterCalendar = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    "View Semester Calendar & Key Dates",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        if (showSemesterCalendar && state.semesterSchedule != null) {
            com.fams.app.ui.screens.coordinator.SemesterCalendarViewerDialog(
                schedule = state.semesterSchedule,
                onDismiss = { showSemesterCalendar = false }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (availableDays.size > 1) {
                FilterChip(
                    selected = selectedDay == "All",
                    onClick = { selectedDay = "All" },
                    label = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(
                                "All",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selectedDay == "All") FontWeight.ExtraBold else FontWeight.Bold
                            )
                            Text(
                                "${state.schedule.size} cl.",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedDay == "All",
                        borderColor = Color.Transparent,
                        selectedBorderColor = Color.Transparent
                    )
                )
            }
            availableDays.forEach { day ->
                val count = state.schedule.count {
                    it.day.equals(day, ignoreCase = true)
                }
                val isToday = day.equals(today, ignoreCase = true)
                FilterChip(
                    selected = selectedDay == day,
                    onClick = { selectedDay = day },
                    label = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(
                                day.take(3),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selectedDay == day) FontWeight.ExtraBold else FontWeight.Bold
                            )
                            Text(
                                "$count cl.",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    leadingIcon = if (isToday) {
                        {
                            Icon(
                                Icons.Default.Today,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    shape = RoundedCornerShape(16.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedDay == day,
                        borderColor = Color.Transparent,
                        selectedBorderColor = Color.Transparent
                    )
                )
            }
        }

        if (state.isLoading) {
            ScheduleLoadingState()
        } else if (state.schedule.isEmpty()) {
            ScheduleEmptyState(
                title = "No schedule available",
                message = "Your published teaching schedule will appear here."
            )
        } else if (dayEntries.isEmpty()) {
            ScheduleEmptyState(
                title = "No classes on $selectedDay",
                message = "Choose another day to view your schedule."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                selectedDay,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "${dayEntries.size} ${if (dayEntries.size == 1) "class" else "classes"}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selectedDay.equals(today, ignoreCase = true)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Today,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "Today",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedDay == "All") {
                    val grouped = dayEntries.groupBy { it.day }
                    grouped.forEach { (day, entriesForDay) ->
                        item(key = "header_$day") {
                            Text(
                                "$day (${entriesForDay.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        itemsIndexed(
                            entriesForDay,
                            key = { idx, e -> e.id.ifBlank { "${day}_${e.startTime}_${e.sectionId}_$idx" } }
                        ) { index, entry ->
                            ScheduleEntryDetailCard(
                                entry = entry,
                                isToday = day.equals(today, ignoreCase = true),
                                isFirst = index == 0,
                                isLast = index == entriesForDay.lastIndex
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        dayEntries,
                        key = { idx, e -> e.id.ifBlank { "${selectedDay}_${e.startTime}_${e.sectionId}_$idx" } }
                    ) { index, entry ->
                        ScheduleEntryDetailCard(
                            entry = entry,
                            isToday = selectedDay.equals(today, ignoreCase = true),
                            isFirst = index == 0,
                            isLast = index == dayEntries.lastIndex
                        )
                    }
                }

                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun ScheduleOverview(
    classCount: Int,
    sectionCount: Int,
    todayClassCount: Int
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(12.dp).size(24.dp)
                    )
                }
                Column {
                    Text(
                        "Weekly schedule",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Your classes at a glance",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ScheduleMetric(classCount.toString(), "Classes")
                ScheduleMetric(sectionCount.toString(), "Sections")
                ScheduleMetric(todayClassCount.toString(), "Today")
            }
        }
    }
}

@Composable
private fun ScheduleMetric(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ScheduleEntryDetailCard(
    entry: ScheduleEntry,
    isToday: Boolean,
    isFirst: Boolean,
    isLast: Boolean
) {
    val timeState = remember(entry, isToday) {
        if (!isToday) null else scheduleTimeState(entry.startTime, entry.endTime)
    }
    val accentColor = when (timeState) {
        ScheduleTimeState.IN_PROGRESS -> Color(0xFF16A34A)
        ScheduleTimeState.UPCOMING -> MaterialTheme.colorScheme.primary
        ScheduleTimeState.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
        null -> MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.width(48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!isFirst) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(16.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                )
            } else {
                Spacer(Modifier.height(16.dp))
            }
            Surface(
                modifier = Modifier.size(14.dp),
                shape = RoundedCornerShape(50),
                color = accentColor,
                border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.surface)
            ) {}
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                )
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 8.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            entry.subjectName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "${entry.startTime} – ${entry.endTime}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = accentColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    timeState?.let {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accentColor.copy(alpha = 0.1f)
                        ) {
                            Text(
                                it.label,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                ScheduleDetail(
                    icon = Icons.Default.Groups,
                    label = "Section",
                    value = entry.sectionName.ifBlank { "Not specified" }
                )
                ScheduleDetail(
                    icon = Icons.Default.Room,
                    label = "Room",
                    value = entry.roomName.ifBlank { "Not specified" }
                )
            }
        }
    }
}

@Composable
private fun ScheduleDetail(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun ScheduleLoadingState() {
    FamsListShimmer(itemCount = 4, showHeaderCard = false)
}

@Composable
private fun ScheduleEmptyState(title: String, message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(
                Icons.Default.EventBusy,
                contentDescription = null,
                modifier = Modifier
                    .size(72.dp)
                    .padding(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private enum class ScheduleTimeState(val label: String) {
    IN_PROGRESS("In progress"),
    UPCOMING("Upcoming"),
    COMPLETED("Completed")
}

private fun scheduleTimeState(startTime: String, endTime: String): ScheduleTimeState {
    val now = Calendar.getInstance()
    val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val startMinutes = parseScheduleMinutes(startTime)
    val endMinutes = parseScheduleMinutes(endTime)

    return when {
        startMinutes == null || endMinutes == null -> ScheduleTimeState.UPCOMING
        nowMinutes in startMinutes until endMinutes -> ScheduleTimeState.IN_PROGRESS
        nowMinutes < startMinutes -> ScheduleTimeState.UPCOMING
        else -> ScheduleTimeState.COMPLETED
    }
}

private fun parseScheduleMinutes(time: String): Int? {
    val normalized = time.trim().uppercase(Locale.getDefault())
    val formats = listOf("h:mm a", "H:mm", "HH:mm")
    formats.forEach { pattern ->
        runCatching {
            val parsed = SimpleDateFormat(pattern, Locale.getDefault()).parse(normalized)
            if (parsed != null) {
                val calendar = Calendar.getInstance()
                calendar.time = parsed
                return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
            }
        }
    }
    return null
}
