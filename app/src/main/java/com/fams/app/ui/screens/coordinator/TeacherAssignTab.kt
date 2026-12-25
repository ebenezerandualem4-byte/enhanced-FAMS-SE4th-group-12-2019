package com.fams.app.ui.screens.coordinator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fams.app.ui.components.SelectableItem
import com.fams.app.ui.components.SelectionModeHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherAssignTab(uiState: ScheduleUiState, viewModel: ScheduleViewModel) {
    TeacherSubjectsPanel(uiState, viewModel)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnavailabilityPanel(uiState: ScheduleUiState, viewModel: ScheduleViewModel) {
    var showDialog by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isSelectionMode) {
            SelectionModeHeader(
                totalCount = uiState.unavailabilities.size, selectedCount = selected.size,
                onSelectAll = { selected.clear(); selected.addAll(uiState.unavailabilities.map { it.id }) },
                onDeselectAll = { selected.clear() },
                onDeleteSelected = { showDeleteConfirm = true },
                onExitSelection = { isSelectionMode = false; selected.clear() }
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (!isSelectionMode) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Teacher Unavailability",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                            Text(
                                "Long press an entry to select and delete multiple.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
                if (uiState.unavailabilities.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.EventBusy,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                )
                                Text(
                                    "No unavailability rules",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    "Tap + to block specific time slots when a teacher cannot teach.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
                items(uiState.unavailabilities) { u ->
                    val teacher = uiState.teachers.find { it.uid == u.teacherId }
                    val slot = uiState.timeSlots.find { it.id == u.timeSlotId }
                    SelectableItem(
                        id = u.id, isSelectionMode = isSelectionMode, isSelected = u.id in selected,
                        onLongPress = { isSelectionMode = true; selected.add(u.id) },
                        onToggle = { if (u.id in selected) selected.remove(u.id) else selected.add(u.id) }
                    ) {
                        ListItemCard(
                            title = teacher?.fullName ?: "Unknown Teacher",
                            subtitle = slot?.let { "${it.day} ${it.startTime}–${it.endTime}" } ?: "Unknown Slot",
                            onDelete = if (!isSelectionMode) ({ viewModel.removeUnavailability(u.id) }) else null
                        )
                    }
                }
            }
            FloatingActionButton(onClick = { showDialog = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            ) { Icon(Icons.Default.Add, null) }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove ${selected.size} Unavailabilities?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Remove selected unavailability entries?") },
            shape = RoundedCornerShape(28.dp),
            confirmButton = {
                Button(onClick = {
                    viewModel.removeUnavailabilities(selected.toList())
                    selected.clear(); isSelectionMode = false; showDeleteConfirm = false
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
    if (showDialog) {
        AddUnavailabilityDialog(teachers = uiState.teachers, timeSlots = uiState.timeSlots,
            onDismiss = { showDialog = false },
            onConfirm = { tid, sid -> viewModel.addUnavailability(tid, sid); showDialog = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddUnavailabilityDialog(
    teachers: List<com.fams.app.domain.model.User>,
    timeSlots: List<com.fams.app.domain.model.TimeSlot>,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var selectedTeacherId by remember { mutableStateOf("") }
    var selectedSlotId by remember { mutableStateOf("") }
    var teacherExpanded by remember { mutableStateOf(false) }
    var slotExpanded by remember { mutableStateOf(false) }

    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("Add Unavailability", fontWeight = FontWeight.ExtraBold) },
        shape = RoundedCornerShape(28.dp),
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(expanded = teacherExpanded, onExpandedChange = { teacherExpanded = it }) {
                    OutlinedTextField(
                        value = teachers.find { it.uid == selectedTeacherId }?.fullName ?: "Select Teacher",
                        onValueChange = {}, readOnly = true, label = { Text("Teacher") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(teacherExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(16.dp))
                    ExposedDropdownMenu(expanded = teacherExpanded, onDismissRequest = { teacherExpanded = false }) {
                        teachers.forEach { t ->
                            DropdownMenuItem(text = { Text(t.fullName) },
                                onClick = { selectedTeacherId = t.uid; teacherExpanded = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = slotExpanded, onExpandedChange = { slotExpanded = it }) {
                    OutlinedTextField(
                        value = timeSlots.find { it.id == selectedSlotId }
                            ?.let { "${it.day} ${it.startTime}–${it.endTime}" } ?: "Select Time Slot",
                        onValueChange = {}, readOnly = true, label = { Text("Time Slot") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(slotExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(16.dp))
                    ExposedDropdownMenu(expanded = slotExpanded, onDismissRequest = { slotExpanded = false }) {
                        timeSlots.forEach { slot ->
                            DropdownMenuItem(
                                text = { Text("${slot.day} ${slot.startTime}–${slot.endTime}") },
                                onClick = { selectedSlotId = slot.id; slotExpanded = false })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedTeacherId, selectedSlotId) },
                enabled = selectedTeacherId.isNotBlank() && selectedSlotId.isNotBlank(),
                shape = RoundedCornerShape(16.dp)
            ) { Text("Add", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontWeight = FontWeight.Bold)
            }
        }
    )
}
