package com.fams.app.ui.screens.coordinator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fams.app.domain.model.ScheduleEntry

private val WEEKDAY_ORDER = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
)

@Composable
fun WeeklyGridView(
    entries: List<ScheduleEntry>,
    modifier: Modifier = Modifier
) {
    val days = remember(entries) {
        val base = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday")
        val extra = entries.map { it.day }.distinct()
            .filter { d -> base.none { it.equals(d, ignoreCase = true) } }
        (base + extra).sortedBy { d ->
            val idx = WEEKDAY_ORDER.indexOfFirst { it.equals(d, ignoreCase = true) }
            if (idx >= 0) idx else Int.MAX_VALUE
        }
    }
    val sections = remember(entries) {
        entries.map { it.sectionName }.distinct().sorted()
    }
    var selectedSection by remember(entries) { mutableStateOf("All") }
    var selectedDay by remember(entries) { mutableStateOf("All") }

    val filteredEntries = remember(entries, selectedSection, selectedDay) {
        entries
            .filter {
                (selectedSection == "All" || it.sectionName == selectedSection) &&
                    (selectedDay == "All" || it.day.equals(selectedDay, ignoreCase = true))
            }
            .sortedWith(
                compareBy<ScheduleEntry>(
                    { d -> WEEKDAY_ORDER.indexOfFirst { it.equals(d.day, ignoreCase = true) }.let { if (it >= 0) it else Int.MAX_VALUE } },
                    { it.startTime },
                    { it.sectionName }
                )
            )
    }

    if (entries.isEmpty()) {
        SchedulePreviewEmptyState()
        return
    }

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (sections.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScheduleFilterChip(
                    label = "All sections",
                    selected = selectedSection == "All",
                    onClick = { selectedSection = "All" }
                )
                sections.forEach { section ->
                    ScheduleFilterChip(
                        label = section,
                        selected = selectedSection == section,
                        onClick = { selectedSection = section }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val allCount = entries.count {
                selectedSection == "All" || it.sectionName == selectedSection
            }
            ScheduleFilterChip(
                label = "All days · $allCount",
                selected = selectedDay == "All",
                onClick = { selectedDay = "All" }
            )
            days.forEach { day ->
                val count = entries.count {
                    (selectedSection == "All" || it.sectionName == selectedSection) &&
                        it.day.equals(day, ignoreCase = true)
                }
                ScheduleFilterChip(
                    label = "${day.take(3)} · $count",
                    selected = selectedDay == day,
                    onClick = { selectedDay = day }
                )
            }
        }

        if (filteredEntries.isEmpty()) {
            SchedulePreviewEmptyState(
                title = if (selectedDay == "All") "No classes found" else "No classes on $selectedDay",
                message = "Try another day or section."
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (selectedDay == "All") {
                    val grouped = filteredEntries.groupBy { it.day }
                    grouped.forEach { (day, dayEntries) ->
                        Text(
                            "$day (${dayEntries.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 8.dp, top = 8.dp),
                            letterSpacing = 1.sp
                        )
                        dayEntries.forEach { entry ->
                            SchedulePreviewCard(entry)
                        }
                    }
                } else {
                    filteredEntries.forEach { entry ->
                        SchedulePreviewCard(entry)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold) },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f),
            selectedBorderColor = MaterialTheme.colorScheme.primary,
            borderWidth = 1.dp
        )
    )
}

@Composable
private fun SchedulePreviewCard(entry: ScheduleEntry) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        entry.startTime,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        entry.endTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entry.subjectName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    entry.teacherName.ifBlank { "Teacher not assigned" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SchedulePreviewDetail(Icons.Default.Groups, entry.sectionName)
                    SchedulePreviewDetail(Icons.Default.Room, entry.roomName)
                }
            }
        }
    }
}

@Composable
private fun SchedulePreviewDetail(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String
) {
    if (value.isBlank()) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
        )
        Text(
            value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SchedulePreviewEmptyState(
    title: String = "No schedule to preview",
    message: String = "Generate a timetable to review it here."
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Default.CalendarMonth,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            )
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
