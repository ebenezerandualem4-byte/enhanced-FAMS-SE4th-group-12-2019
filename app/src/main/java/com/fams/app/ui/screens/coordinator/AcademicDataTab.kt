package com.fams.app.ui.screens.coordinator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fams.app.ui.components.SelectableItem
import com.fams.app.ui.components.SelectionModeHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicDataTab(
    uiState: ScheduleUiState,
    viewModel: ScheduleViewModel,
    initialSection: Int = 0,
    sectionRequest: Int = 0
) {
    SubjectsSection(uiState, viewModel)
}

// ── Subjects ──────────────────────────────────────────────────────────────────

@Composable
fun SubjectsSection(uiState: ScheduleUiState, viewModel: ScheduleViewModel) {
    var showDialog by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isSelectionMode) {
            SelectionModeHeader(
                totalCount = uiState.subjects.size,
                selectedCount = selected.size,
                onSelectAll = { selected.clear(); selected.addAll(uiState.subjects.map { it.id }) },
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
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                "Subjects",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "DBU Freshman Curriculum Preset",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        "Seed Natural & Social Science streams and common/program-specific courses for the active term.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        OutlinedButton(
                                            onClick = { viewModel.seedDbuFreshmanCurriculum(1) },
                                            enabled = !uiState.isLoading,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Text("Load Sem 1", maxLines = 1, fontWeight = FontWeight.Bold)
                                        }
                                        Button(
                                            onClick = { viewModel.seedDbuFreshmanCurriculum(2) },
                                            enabled = !uiState.isLoading,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Text("Load Sem 2", maxLines = 1, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                items(uiState.subjects, key = { it.id }) { subject ->
                    SelectableItem(
                        id = subject.id,
                        isSelectionMode = isSelectionMode,
                        isSelected = subject.id in selected,
                        onLongPress = { isSelectionMode = true; selected.add(subject.id) },
                        onToggle = { if (subject.id in selected) selected.remove(subject.id) else selected.add(subject.id) }
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                        ) {
                            Row(modifier = Modifier.padding(20.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val title = if (subject.code.isNotBlank()) "${subject.code} • ${subject.name}" else subject.name
                                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    val scopeText = if (subject.targetStreams.isEmpty()) {
                                        "Common (${subject.parentTrack.label})"
                                    } else {
                                        subject.targetStreams.joinToString(", ")
                                    }
                                    Text(
                                        "${subject.creditHours} cr • Sem ${subject.semester} • $scopeText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (subject.description.isNotBlank())
                                        Text(
                                            subject.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                        )
                                }
                                if (!isSelectionMode) {
                                    IconButton(
                                        onClick = { viewModel.deleteSubject(subject.id) },
                                        enabled = !uiState.isLoading
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            null,
                                            tint = if (uiState.isLoading) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            FloatingActionButton(
                onClick = { showDialog = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            ) { Icon(Icons.Default.Add, null) }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isLoading) showDeleteConfirm = false },
            title = { Text("Delete ${selected.size} Subjects?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("This will permanently delete the selected subjects.") },
            shape = RoundedCornerShape(28.dp),
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSubjects(selected.toList())
                        selected.clear(); isSelectionMode = false; showDeleteConfirm = false
                    },
                    enabled = !uiState.isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onError,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Delete", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !uiState.isLoading
                ) { Text("Cancel", fontWeight = FontWeight.Bold) }
            }
        )
    }
    if (showDialog) {
        AddSubjectDialog(
            isLoading = uiState.isLoading,
            onDismiss = { showDialog = false },
            onConfirm = { name, desc, hours -> viewModel.addSubject(name, desc, hours); showDialog = false }
        )
    }
}

@Composable
fun AddSubjectDialog(isLoading: Boolean, onDismiss: () -> Unit, onConfirm: (String, String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("3") }
    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Add Subject", fontWeight = FontWeight.ExtraBold) },
        shape = RoundedCornerShape(28.dp),
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it },
                    label = { Text("Subject Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp))
                OutlinedTextField(value = desc, onValueChange = { desc = it },
                    label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp))
                OutlinedTextField(value = hours, onValueChange = { hours = it },
                    label = { Text("Credit Hours") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { Text("e.g. 3 = 3 sessions per week") }, enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name, desc, hours.toIntOrNull() ?: 3) },
                enabled = !isLoading && name.isNotBlank(),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) { Text("Cancel", fontWeight = FontWeight.Bold) }
        }
    )
}

// ── Rooms ─────────────────────────────────────────────────────────────────────

@Composable
fun RoomsSection(uiState: ScheduleUiState, viewModel: ScheduleViewModel) {
    var showDialog by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isSelectionMode) {
            SelectionModeHeader(
                totalCount = uiState.rooms.size, selectedCount = selected.size,
                onSelectAll = { selected.clear(); selected.addAll(uiState.rooms.map { it.id }) },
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
                        Text(
                            "Rooms",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
                items(uiState.rooms) { room ->
                    SelectableItem(id = room.id, isSelectionMode = isSelectionMode, isSelected = room.id in selected,
                        onLongPress = { isSelectionMode = true; selected.add(room.id) },
                        onToggle = { if (room.id in selected) selected.remove(room.id) else selected.add(room.id) }
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                        ) {
                            Row(modifier = Modifier.padding(20.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(room.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Capacity: ${room.capacity} students", style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (!isSelectionMode) {
                                    IconButton(
                                        onClick = { viewModel.deleteRoom(room.id) },
                                        enabled = !uiState.isLoading
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, null, tint = if (uiState.isLoading) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            FloatingActionButton(onClick = { showDialog = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            ) { Icon(Icons.Default.Add, null) }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isLoading) showDeleteConfirm = false },
            title = { Text("Delete ${selected.size} Rooms?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Permanently delete selected rooms?") },
            shape = RoundedCornerShape(28.dp),
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteRooms(selected.toList()); selected.clear(); isSelectionMode = false; showDeleteConfirm = false },
                    enabled = !uiState.isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onError,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Delete", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !uiState.isLoading
                ) { Text("Cancel", fontWeight = FontWeight.Bold) }
            }
        )
    }
    if (showDialog) {
        AddRoomDialog(
            isLoading = uiState.isLoading,
            onDismiss = { showDialog = false },
            onConfirm = { name, cap -> viewModel.addRoom(name, cap); showDialog = false }
        )
    }
}

@Composable
fun AddRoomDialog(isLoading: Boolean, onDismiss: () -> Unit, onConfirm: (String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("30") }
    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Add Room", fontWeight = FontWeight.ExtraBold) },
        shape = RoundedCornerShape(28.dp),
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it },
                    label = { Text("Room Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp))
                OutlinedTextField(value = capacity, onValueChange = { capacity = it },
                    label = { Text("Capacity") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name, capacity.toIntOrNull() ?: 30) },
                enabled = !isLoading && name.isNotBlank(),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) { Text("Cancel", fontWeight = FontWeight.Bold) }
        }
    )
}

// ── Time Slots ────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeSlotsSection(uiState: ScheduleUiState, viewModel: ScheduleViewModel) {
    var showAutoDialog by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val days = listOf("Monday","Tuesday","Wednesday","Thursday","Friday")
    val grouped = uiState.timeSlots.groupBy { it.day }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isSelectionMode) {
            SelectionModeHeader(
                totalCount = uiState.timeSlots.size, selectedCount = selected.size,
                onSelectAll = { selected.clear(); selected.addAll(uiState.timeSlots.map { it.id }) },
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
                item {
                    if (!isSelectionMode) {
                        Text(
                            "Time Slots",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { showAutoDialog = true },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        enabled = !uiState.isLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("Auto-Generate Time Slots", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                days.forEach { day ->
                    val slots = grouped[day] ?: emptyList()
                    if (slots.isNotEmpty()) {
                        item {
                            Text(
                                day,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 8.dp, top = 8.dp),
                                letterSpacing = 1.sp
                            )
                        }
                        items(slots) { slot ->
                            SelectableItem(id = slot.id, isSelectionMode = isSelectionMode, isSelected = slot.id in selected,
                                onLongPress = { isSelectionMode = true; selected.add(slot.id) },
                                onToggle = { if (slot.id in selected) selected.remove(slot.id) else selected.add(slot.id) }
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Schedule,
                                                null,
                                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                "${slot.startTime} – ${slot.endTime}",
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (!isSelectionMode) {
                                            IconButton(
                                                onClick = { viewModel.deleteTimeSlot(slot.id) },
                                                enabled = !uiState.isLoading
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, null, tint = if (uiState.isLoading) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            FloatingActionButton(onClick = { showManualDialog = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            ) { Icon(Icons.Default.Add, null) }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isLoading) showDeleteConfirm = false },
            title = { Text("Delete ${selected.size} Time Slots?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Permanently delete selected time slots?") },
            shape = RoundedCornerShape(28.dp),
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteTimeSlots(selected.toList()); selected.clear(); isSelectionMode = false; showDeleteConfirm = false },
                    enabled = !uiState.isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onError,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Delete", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !uiState.isLoading
                ) { Text("Cancel", fontWeight = FontWeight.Bold) }
            }
        )
    }
    if (showAutoDialog) {
        AutoGenerateTimeSlotsDialog(
            isLoading = uiState.isLoading,
            onDismiss = { showAutoDialog = false },
            onConfirm = { days2, s, e, d -> viewModel.autoGenerateTimeSlots(days2, s, e, d); showAutoDialog = false }
        )
    }
    if (showManualDialog) {
        AddTimeSlotDialog(
            isLoading = uiState.isLoading,
            onDismiss = { showManualDialog = false },
            onConfirm = { day, start, end -> viewModel.addTimeSlot(day, start, end); showManualDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoGenerateTimeSlotsDialog(isLoading: Boolean, onDismiss: () -> Unit, onConfirm: (List<String>, Int, Int, Int) -> Unit) {
    val allDays = listOf("Monday","Tuesday","Wednesday","Thursday","Friday","Saturday")
    val selectedDays = remember { mutableStateListOf("Monday","Tuesday","Wednesday","Thursday","Friday") }
    var startHour by remember { mutableStateOf("08") }
    var endHour by remember { mutableStateOf("17") }
    var duration by remember { mutableStateOf("90") }
    val start = startHour.toIntOrNull() ?: 8
    val end = endHour.toIntOrNull() ?: 17
    val dur = duration.toIntOrNull() ?: 90
    val periodsPerDay = if (dur > 0) ((end - start) * 60) / dur else 0

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Auto-Generate Time Slots", fontWeight = FontWeight.ExtraBold) },
        shape = RoundedCornerShape(28.dp),
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Select days:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    allDays.forEach { day ->
                        val sel = day in selectedDays
                        FilterChip(
                            selected = sel,
                            onClick = { if (sel) selectedDays.remove(day) else selectedDays.add(day) },
                            label = { Text(day.take(3)) },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startHour, onValueChange = { startHour = it }, label = { Text("Start Hour") },
                        modifier = Modifier.weight(1f), singleLine = true, enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), supportingText = { Text("e.g. 08") })
                    OutlinedTextField(value = endHour, onValueChange = { endHour = it }, label = { Text("End Hour") },
                        modifier = Modifier.weight(1f), singleLine = true, enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), supportingText = { Text("e.g. 17") })
                }
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Period Duration (min)") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                if (periodsPerDay > 0 && selectedDays.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    ) {
                        Text("${selectedDays.size} days × $periodsPerDay periods = ${selectedDays.size * periodsPerDay} slots",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(16.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (selectedDays.isNotEmpty() && periodsPerDay > 0) onConfirm(selectedDays.toList(), start, end, dur) },
                enabled = !isLoading && selectedDays.isNotEmpty() && periodsPerDay > 0,
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Generate", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) { Text("Cancel", fontWeight = FontWeight.Bold) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTimeSlotDialog(isLoading: Boolean, onDismiss: () -> Unit, onConfirm: (String, String, String) -> Unit) {
    val days = listOf("Monday","Tuesday","Wednesday","Thursday","Friday","Saturday")
    var selectedDay by remember { mutableStateOf(days[0]) }
    var dayExpanded by remember { mutableStateOf(false) }
    var startTime by remember { mutableStateOf("08:00") }
    var endTime by remember { mutableStateOf("09:30") }
    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Add Time Slot", fontWeight = FontWeight.ExtraBold) },
        shape = RoundedCornerShape(28.dp),
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(expanded = dayExpanded, onExpandedChange = { if (!isLoading) dayExpanded = it }) {
                    OutlinedTextField(value = selectedDay, onValueChange = {}, readOnly = true, label = { Text("Day") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(dayExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(), enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp))
                    ExposedDropdownMenu(expanded = dayExpanded, onDismissRequest = { dayExpanded = false }) {
                        days.forEach { day -> DropdownMenuItem(text = { Text(day) }, onClick = { selectedDay = day; dayExpanded = false }, enabled = !isLoading) }
                    }
                }
                OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start (HH:MM)") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp))
                OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End (HH:MM)") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = { if (startTime.isNotBlank()) onConfirm(selectedDay, startTime, endTime) },
                enabled = !isLoading && startTime.isNotBlank(),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) { Text("Cancel", fontWeight = FontWeight.Bold) }
        }
    )
}
