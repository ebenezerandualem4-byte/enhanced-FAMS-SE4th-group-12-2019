package com.fams.app.ui.screens.coordinator

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fams.app.domain.model.AcademicPeriod
import com.fams.app.domain.model.SemesterSchedule
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SemesterCalendarDialog(
    period: AcademicPeriod,
    existing: SemesterSchedule?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (SemesterSchedule) -> Unit
) {
    var draft by remember(existing, period.id) {
        mutableStateOf(
            existing ?: SemesterSchedule(
                id = period.id,
                academicPeriodId = period.id,
                academicYear = period.academicYear
            )
        )
    }
    var activeDateField by remember { mutableStateOf<Pair<String, String>?>(null) }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Semester Calendar", style = MaterialTheme.typography.titleLarge)
                            Text(
                                period.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            enabled = !isSaving
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = { onSave(draft) },
                            enabled = !isSaving
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = { onSave(draft) },
                            enabled = !isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Default.Save, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (draft.isPublished) "Save & Publish Calendar" else "Save Calendar Draft")
                        }
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (draft.isPublished)
                                MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (draft.isPublished) "Published Calendar" else "Draft Calendar",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${draft.configuredCount()}/16 milestones configured",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = draft.isPublished,
                                onCheckedChange = { draft = draft.copy(isPublished = it) },
                                enabled = !isSaving
                            )
                        }
                    }
                }

                item {
                    Text(
                        "First Semester Schedule",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                item {
                    MilestoneDateField(
                        label = "Class Starting Day",
                        value = draft.sem1ClassStart,
                        onPick = { if (!isSaving) activeDateField = "sem1ClassStart" to draft.sem1ClassStart }
                    )
                }
                item {
                    MilestoneDateField(
                        label = "Mid Exam Day",
                        value = draft.sem1MidExam,
                        onPick = { if (!isSaving) activeDateField = "sem1MidExam" to draft.sem1MidExam }
                    )
                }
                item {
                    MilestoneDateField(
                        label = "Assessment Finishing Day",
                        value = draft.sem1AssessmentEnd,
                        onPick = { if (!isSaving) activeDateField = "sem1AssessmentEnd" to draft.sem1AssessmentEnd }
                    )
                }
                item {
                    MilestoneDateField(
                        label = "Final Exam Day",
                        value = draft.sem1FinalExam,
                        onPick = { if (!isSaving) activeDateField = "sem1FinalExam" to draft.sem1FinalExam }
                    )
                }
                item {
                    MilestoneDateField(
                        label = "First Semester Placement Choice Day",
                        value = draft.sem1PlacementChoice,
                        onPick = { if (!isSaving) activeDateField = "sem1PlacementChoice" to draft.sem1PlacementChoice }
                    )
                }
                item {
                    MilestoneDateField(
                        label = "Quota & Mark Announcement Day",
                        value = draft.sem1QuotaAnnouncement,
                        onPick = { if (!isSaving) activeDateField = "sem1QuotaAnnouncement" to draft.sem1QuotaAnnouncement }
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.sem1RequiredMark,
                            onValueChange = { draft = draft.copy(sem1RequiredMark = it) },
                            label = { Text("Min Mark Required") },
                            placeholder = { Text("e.g. 65% / GPA 2.75") },
                            singleLine = true,
                            enabled = !isSaving,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draft.sem1QuotaNote,
                            onValueChange = { draft = draft.copy(sem1QuotaNote = it) },
                            label = { Text("Quota Summary") },
                            placeholder = { Text("e.g. Law: 80 seats") },
                            singleLine = true,
                            enabled = !isSaving,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    MilestoneDateField(
                        label = "First Semester Placement Result Day",
                        value = draft.sem1PlacementResult,
                        onPick = { if (!isSaving) activeDateField = "sem1PlacementResult" to draft.sem1PlacementResult }
                    )
                }
                item {
                    MilestoneDateField(
                        label = "First Semester Break",
                        value = draft.sem1Break,
                        onPick = { if (!isSaving) activeDateField = "sem1Break" to draft.sem1Break }
                    )
                }

                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        "Second Semester & Year-2 Distribution",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                item {
                    MilestoneDateField(
                        label = "Second Semester Class Starting Day",
                        value = draft.sem2ClassStart,
                        onPick = { if (!isSaving) activeDateField = "sem2ClassStart" to draft.sem2ClassStart }
                    )
                }
                item {
                    MilestoneDateField(
                        label = "Second Semester Mid Exam Day",
                        value = draft.sem2MidExam,
                        onPick = { if (!isSaving) activeDateField = "sem2MidExam" to draft.sem2MidExam }
                    )
                }
                item {
                    MilestoneDateField(
                        label = "Second Semester Assessment Finishing Day",
                        value = draft.sem2AssessmentEnd,
                        onPick = { if (!isSaving) activeDateField = "sem2AssessmentEnd" to draft.sem2AssessmentEnd }
                    )
                }
                item {
                    MilestoneDateField(
                        label = "Second Semester Final Exam Day",
                        value = draft.sem2FinalExam,
                        onPick = { if (!isSaving) activeDateField = "sem2FinalExam" to draft.sem2FinalExam }
                    )
                }
                item {
                    MilestoneDateField(
                        label = "Year-2 Placement Choice Day",
                        value = draft.sem2PlacementChoice,
                        onPick = { if (!isSaving) activeDateField = "sem2PlacementChoice" to draft.sem2PlacementChoice }
                    )
                }
                item {
                    MilestoneDateField(
                        label = "Sem 2 Quota & Mark Announcement Day",
                        value = draft.sem2QuotaAnnouncement,
                        onPick = { if (!isSaving) activeDateField = "sem2QuotaAnnouncement" to draft.sem2QuotaAnnouncement }
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.sem2RequiredMark,
                            onValueChange = { draft = draft.copy(sem2RequiredMark = it) },
                            label = { Text("Min Mark Required") },
                            placeholder = { Text("e.g. 70% / CGPA 3.0") },
                            singleLine = true,
                            enabled = !isSaving,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draft.sem2QuotaNote,
                            onValueChange = { draft = draft.copy(sem2QuotaNote = it) },
                            label = { Text("Quota Summary") },
                            placeholder = { Text("e.g. SE: 120, CS: 100") },
                            singleLine = true,
                            enabled = !isSaving,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    MilestoneDateField(
                        label = "Year-2 Placement Result Day",
                        value = draft.sem2PlacementResult,
                        onPick = { if (!isSaving) activeDateField = "sem2PlacementResult" to draft.sem2PlacementResult }
                    )
                }
                item {
                    MilestoneDateField(
                        label = "Department Student Distribution Day",
                        value = draft.sem2DeptDistribution,
                        onPick = { if (!isSaving) activeDateField = "sem2DeptDistribution" to draft.sem2DeptDistribution }
                    )
                }
            }
        }
    }

    activeDateField?.let { (fieldKey, currentValue) ->
        val initialMillis = runCatching {
            LocalDate.parse(currentValue).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { activeDateField = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = pickerState.selectedDateMillis
                        if (millis != null) {
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                            draft = updateDraftField(draft, fieldKey, picked)
                        }
                        activeDateField = null
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { activeDateField = null }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun MilestoneDateField(
    label: String,
    value: String,
    onPick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPick),
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge)
                Text(
                    value.ifBlank { "Tap to select date (YYYY-MM-DD)" },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (value.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.primary
                )
            }
            Icon(
                Icons.Default.CalendarMonth,
                contentDescription = "Pick date",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun updateDraftField(draft: SemesterSchedule, key: String, value: String): SemesterSchedule = when (key) {
    "sem1ClassStart" -> draft.copy(sem1ClassStart = value)
    "sem1MidExam" -> draft.copy(sem1MidExam = value)
    "sem1AssessmentEnd" -> draft.copy(sem1AssessmentEnd = value)
    "sem1FinalExam" -> draft.copy(sem1FinalExam = value)
    "sem1PlacementChoice" -> draft.copy(sem1PlacementChoice = value)
    "sem1QuotaAnnouncement" -> draft.copy(sem1QuotaAnnouncement = value)
    "sem1PlacementResult" -> draft.copy(sem1PlacementResult = value)
    "sem1Break" -> draft.copy(sem1Break = value)
    "sem2ClassStart" -> draft.copy(sem2ClassStart = value)
    "sem2MidExam" -> draft.copy(sem2MidExam = value)
    "sem2AssessmentEnd" -> draft.copy(sem2AssessmentEnd = value)
    "sem2FinalExam" -> draft.copy(sem2FinalExam = value)
    "sem2PlacementChoice" -> draft.copy(sem2PlacementChoice = value)
    "sem2QuotaAnnouncement" -> draft.copy(sem2QuotaAnnouncement = value)
    "sem2PlacementResult" -> draft.copy(sem2PlacementResult = value)
    "sem2DeptDistribution" -> draft.copy(sem2DeptDistribution = value)
    else -> draft
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SemesterCalendarViewerDialog(
    schedule: SemesterSchedule,
    onDismiss: () -> Unit
) {
    val sem1Items = listOf(
        "Class Starting Day" to schedule.sem1ClassStart,
        "Mid Exam Day" to schedule.sem1MidExam,
        "Assessment Finishing Day" to schedule.sem1AssessmentEnd,
        "Final Exam Day" to schedule.sem1FinalExam,
        "Placement Choice Day" to schedule.sem1PlacementChoice,
        "Quota & Mark Announcement" to buildString {
            append(schedule.sem1QuotaAnnouncement.ifBlank { "TBA" })
            if (schedule.sem1RequiredMark.isNotBlank()) append(" • Min Mark: ${schedule.sem1RequiredMark}")
            if (schedule.sem1QuotaNote.isNotBlank()) append(" • ${schedule.sem1QuotaNote}")
        },
        "Placement Result Day" to schedule.sem1PlacementResult,
        "First Semester Break" to schedule.sem1Break
    )
    val sem2Items = listOf(
        "Sem 2 Class Starting Day" to schedule.sem2ClassStart,
        "Sem 2 Mid Exam Day" to schedule.sem2MidExam,
        "Sem 2 Assessment Finishing Day" to schedule.sem2AssessmentEnd,
        "Sem 2 Final Exam Day" to schedule.sem2FinalExam,
        "Year-2 Placement Choice Day" to schedule.sem2PlacementChoice,
        "Sem 2 Quota & Mark Announcement" to buildString {
            append(schedule.sem2QuotaAnnouncement.ifBlank { "TBA" })
            if (schedule.sem2RequiredMark.isNotBlank()) append(" • Min Mark: ${schedule.sem2RequiredMark}")
            if (schedule.sem2QuotaNote.isNotBlank()) append(" • ${schedule.sem2QuotaNote}")
        },
        "Year-2 Placement Result Day" to schedule.sem2PlacementResult,
        "Department Student Distribution" to schedule.sem2DeptDistribution
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Semester Calendar", style = MaterialTheme.typography.titleLarge)
                            if (schedule.academicYear.isNotBlank()) {
                                Text(
                                    schedule.academicYear,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        "First Semester",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                sem1Items.forEach { (title, dateText) ->
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    dateText.ifBlank { "TBA" },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (dateText.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Second Semester & Year-2 Distribution",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                sem2Items.forEach { (title, dateText) ->
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    dateText.ifBlank { "TBA" },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (dateText.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
