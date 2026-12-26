package com.fams.app.ui.screens.teacher

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.fams.app.domain.analytics.AcademicAnalytics
import com.fams.app.domain.model.*
import com.fams.app.ui.components.QrCodeGenerator
import com.fams.app.ui.components.attendanceStatusPresentation
import com.fams.app.ui.util.FileHelper
import java.text.SimpleDateFormat
import java.util.*

// ── Attendance ────────────────────────────────────────────────────────────────

@Composable
fun AttendanceTab(state: TeacherUiState, viewModel: TeacherViewModel, sectionId: String) {
    val sdf = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    val dayFormat = remember {
        SimpleDateFormat("EEEE", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    
    val selectedDate = state.selectedAttendanceDate
    val selectedDayName = remember(selectedDate) {
        try {
            val date = sdf.parse(selectedDate)
            dayFormat.format(date ?: Date())
        } catch (e: Exception) { "" }
    }

    val todaySubjects = state.schedule.filter { 
        it.sectionId == sectionId && it.day.equals(selectedDayName, ignoreCase = true) 
    }
    
    var selectedEntry by remember { mutableStateOf<ScheduleEntry?>(null) }
    val attendanceMap = remember { mutableStateMapOf<String, AttendanceStatus>() }
    
    var showRescheduleDialog by remember { mutableStateOf<ScheduleEntry?>(null) }
    var rescheduleFlowType by remember { mutableStateOf("QR") } // "QR" or "MANUAL"

    LaunchedEffect(selectedEntry, state.todayClassAttendance, state.sectionStudents) {
        if (selectedEntry != null) {
            val existingByStudent = state.todayClassAttendance.associateBy { it.studentId }
            state.sectionStudents.forEach { s ->
                attendanceMap[s.uid] = existingByStudent[s.uid]?.status ?: AttendanceStatus.PRESENT
            }
        }
    }

    if (selectedEntry == null) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Text(
                    "Take attendance",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Select a date and choose a class session.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Schedule Override",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Enable to select any date or reschedule classes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.isOverrideMode,
                        onCheckedChange = { viewModel.setOverrideMode(it) }
                    )
                }
            }

            item {
                 EnhancedDatePicker(
                    selectedDate = selectedDate,
                    academicPeriod = state.activePeriod,
                    schedule = state.schedule.filter { it.sectionId == sectionId },
                    isOverrideMode = state.isOverrideMode,
                    onDateSelected = { viewModel.setSelectedAttendanceDate(it) }
                )
            }

            if (todaySubjects.isEmpty()) {
                if (state.isOverrideMode) {
                    val allSectionSubjects = state.schedule.filter { it.sectionId == sectionId }
                        .distinctBy { it.subjectId }
                    
                    if (allSectionSubjects.isNotEmpty()) {
                        item {
                            Text(
                                "Reschedule a class for today",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(allSectionSubjects) { entry ->
                            OverrideClassCard(
                                entry = entry,
                                date = selectedDate,
                                onReschedule = { type -> 
                                    rescheduleFlowType = type
                                    showRescheduleDialog = entry 
                                }
                            )
                        }
                    } else {
                        item { EmptyStateCard(selectedDayName, selectedDate) }
                    }
                } else {
                    item { EmptyStateCard(selectedDayName, selectedDate) }
                }
            }
            items(todaySubjects) { entry ->
                AttendanceClassCard(
                    entry = entry,
                    date = selectedDate,
                    state = state,
                    onManual = { 
                        selectedEntry = entry
                        viewModel.loadClassAttendance(sectionId, entry.subjectId, selectedDate, entry.id)
                    },
                    onQr = { 
                        rescheduleFlowType = "QR"
                        showRescheduleDialog = entry
                    }
                )
            }
        }
    } else {
        val entry = selectedEntry!!
        val existingByStudent = state.todayClassAttendance.associateBy { it.studentId }
        val hasExistingToday = existingByStudent.isNotEmpty()
        val presentCount = attendanceMap.values.count { it == AttendanceStatus.PRESENT }
        val lateCount = attendanceMap.values.count { it == AttendanceStatus.LATE }
        val absentCount = attendanceMap.values.count { it == AttendanceStatus.ABSENT }
        val markedCount = presentCount + lateCount + absentCount
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedEntry = null }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(
                        entry.subjectName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "$selectedDayName, $selectedDate · ${entry.startTime}–${entry.endTime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hasExistingToday) {
                        Text(
                            "Existing records loaded · Edit mode",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            "$markedCount of ${state.sectionStudents.size} students marked",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AttendanceCountSummary("Present", presentCount, Color(0xFF16A34A))
                    AttendanceCountSummary("Late", lateCount, Color(0xFFF59E0B))
                    AttendanceCountSummary("Absent", absentCount, MaterialTheme.colorScheme.error)
                }
            }
            LazyColumn(modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.sectionStudents) { student ->
                    val status = attendanceMap[student.uid] ?: AttendanceStatus.PRESENT
                    val existingRec = existingByStudent[student.uid]
                    // A QR check-in might have a different sessionId pattern than manual
                    val isFromQr = existingRec?.sessionId?.startsWith("QR_") == true
                    val statusPresentation = attendanceStatusPresentation(status)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = statusPresentation.color.copy(alpha = 0.14f)
                                ) {
                                    Icon(
                                        statusPresentation.icon,
                                        contentDescription = null,
                                        tint = statusPresentation.color,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        student.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        if (isFromQr) "Checked in via QR" else "Tap a status to change",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isFromQr) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    AttendanceStatus.PRESENT,
                                    AttendanceStatus.LATE,
                                    AttendanceStatus.ABSENT
                                ).forEach { studentStatus ->
                                    val presentation = attendanceStatusPresentation(studentStatus)
                                    FilterChip(
                                        selected = status == studentStatus,
                                        onClick = { attendanceMap[student.uid] = studentStatus },
                                        label = {
                                            Text(
                                                presentation.label,
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                                textAlign = TextAlign.Center,
                                                fontWeight = if (status == studentStatus) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                presentation.icon,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = presentation.color.copy(alpha = 0.16f),
                                            selectedLabelColor = presentation.color,
                                            selectedLeadingIconColor = presentation.color
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = status == studentStatus,
                                            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                            selectedBorderColor = presentation.color
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    val records = state.sectionStudents.map { student ->
                        val existing = existingByStudent[student.uid]
                        AttendanceRecord(
                            studentId = student.uid,
                            studentName = student.fullName,
                            teacherId = state.currentUser?.uid ?: "",
                            sectionId = sectionId,
                            subjectId = entry.subjectId,
                            subjectName = entry.subjectName,
                            date = selectedDate,
                            status = attendanceMap[student.uid] ?: AttendanceStatus.PRESENT,
                            sessionId = existing?.sessionId?.ifBlank { "${entry.id}_$selectedDate" }
                                ?: "${entry.id}_$selectedDate",
                            entryId = entry.id
                        )
                    }
                    viewModel.submitAttendance(
                        records = records,
                        allowUpdate = hasExistingToday,
                        rescheduleReason = if (state.isOverrideMode) "Manual marking in override mode" else null,
                        startTime = entry.startTime,
                        endTime = entry.endTime
                    )
                    selectedEntry = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = state.sectionStudents.isNotEmpty() && !state.isLoading
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 3.dp
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    if (hasExistingToday) "Update Attendance" else "Submit Attendance",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    showRescheduleDialog?.let { entry ->
        RescheduleSessionDialog(
            entry = entry,
            date = selectedDate,
            isOverride = state.isOverrideMode,
            onDismiss = { showRescheduleDialog = null },
            onConfirm = { reason: String, start: String, end: String ->
                if (rescheduleFlowType == "QR") {
                    viewModel.startQrSession(
                        entry = entry,
                        date = selectedDate,
                        rescheduleReason = if (reason.isBlank()) null else reason,
                        customStartTime = start,
                        customEndTime = end
                    )
                } else {
                    selectedEntry = entry.copy(startTime = start, endTime = end)
                    viewModel.loadClassAttendance(sectionId, entry.subjectId, selectedDate, entry.id)
                }
                showRescheduleDialog = null
            }
        )
    }

    state.activeQrSession?.let { session ->
        val qrBitmap = remember(session.code) {
            QrCodeGenerator.generateBitmap("FAMS_ATT:${session.code}", 512)
        }
        val expiresText = remember(session.expiresAt) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(session.expiresAt))
        }
        Dialog(onDismissRequest = { if (!state.isLoading) viewModel.closeQrSession() }) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text("QR attendance", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(
                        session.subjectName,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Students scan this from the FAMS camera. It does not leave the app.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (qrBitmap != null) {
                        Surface(
                            shape = RoundedCornerShape(24.dp), 
                            color = MaterialTheme.colorScheme.surface, 
                            tonalElevation = 2.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Attendance QR Code",
                                modifier = Modifier.padding(16.dp).size(240.dp)
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                        Column(
                            modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Session code", style = MaterialTheme.typography.labelLarge)
                            Text(
                                session.code,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = {
                                if (state.sectionStudents.isEmpty()) 0f
                                else (state.qrSessionCheckIns.size.toFloat() / state.sectionStudents.size).coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            "${state.qrSessionCheckIns.size} of ${state.sectionStudents.size} checked in · expires $expiresText",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (state.qrSessionCheckIns.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.qrSessionCheckIns.take(6).forEach { rec ->
                                    Text("• ${rec.studentName}", style = MaterialTheme.typography.bodyMedium)
                                }
                                if (state.qrSessionCheckIns.size > 6) {
                                    Text(
                                        "${state.qrSessionCheckIns.size - 6} more checked in...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { viewModel.closeQrSession() },
                        enabled = !state.isLoading,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Close Session") }
                    Button(
                        onClick = { viewModel.finalizeQrSessionWithAbsents() },
                        enabled = !state.isLoading,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text("Finalize & Mark Absents")
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceCountSummary(label: String, count: Int, color: Color) {
    Column(
        modifier = Modifier.padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            count.toString(),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnhancedDatePicker(
    selectedDate: String,
    academicPeriod: AcademicPeriod?,
    schedule: List<ScheduleEntry>,
    isOverrideMode: Boolean = false,
    onDateSelected: (String) -> Unit
) {
    val sdfUtc = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    var showPicker by remember { mutableStateOf(false) }

    val minDateMillis = remember(academicPeriod) {
        try {
            sdfUtc.parse(academicPeriod?.startDate ?: "")?.time
        } catch (e: Exception) { null }
    }
    val maxDateMillis = remember(academicPeriod) {
        try {
            sdfUtc.parse(academicPeriod?.endDate ?: "")?.time
        } catch (e: Exception) { null }
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = remember(selectedDate) {
            try {
                sdfUtc.parse(selectedDate)?.time
            } catch (e: Exception) {
                val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
        },
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val withinBounds = (minDateMillis == null || utcTimeMillis >= minDateMillis) &&
                        (maxDateMillis == null || utcTimeMillis <= maxDateMillis)
                if (!withinBounds) return false
                if (isOverrideMode) return true

                val dayNameFormat = SimpleDateFormat("EEEE", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val dayOfWeek = dayNameFormat.format(Date(utcTimeMillis))
                return schedule.any { it.day.equals(dayOfWeek, ignoreCase = true) }
            }
        }
    )

    Surface(
        onClick = { showPicker = true },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Selected Date",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    try {
                        val date = sdfUtc.parse(selectedDate)
                        SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }.format(date ?: Date())
                    } catch (e: Exception) { selectedDate },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Icon(
                Icons.Default.EditCalendar,
                contentDescription = "Change Date",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }

    if (showPicker) {
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            onDateSelected(sdfUtc.format(Date(it)))
                        }
                        showPicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}


@Composable
fun HorizontalDatePicker(
    selectedDate: String,
    onDateSelected: (String) -> Unit
) {
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val dayFormat = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val dayNumberFormat = remember { SimpleDateFormat("d", Locale.getDefault()) }

    val dates = remember {
        val list = mutableListOf<Date>()
        val cal = Calendar.getInstance()
        // Show 7 days before and 7 days after today
        cal.add(Calendar.DAY_OF_YEAR, -7)
        repeat(15) {
            list.add(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        list
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        dates.forEach { date ->
            val dateString = sdf.format(date)
            val isSelected = dateString == selectedDate
            
            Surface(
                onClick = { onDateSelected(dateString) },
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                modifier = Modifier.width(64.dp)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = dayFormat.format(date).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = dayNumberFormat.format(date),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

// ── Materials ─────────────────────────────────────────────────────────────────

@Composable
fun MaterialsTab(state: TeacherUiState, viewModel: TeacherViewModel, sectionId: String) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    val mats = state.materials.filter { it.sectionId == sectionId }
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    "Materials",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Shared resources for this section (${mats.size})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                )
            }
            items(mats) { mat ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                ) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Row(modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Icon(
                                    Icons.Default.PictureAsPdf, null,
                                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp).size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mat.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                Text(mat.subjectName, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (mat.fileName.isNotBlank()) {
                                    Text(
                                        text = "File: ${mat.fileName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (mat.fileUrl.isNotBlank()) {
                                FilledTonalIconButton(onClick = {
                                    FileHelper.openFileOrUrl(context, mat.fileUrl, mat.attachmentType)
                                }) {
                                    Icon(
                                        imageVector = if (mat.attachmentType == "local") Icons.Default.InsertDriveFile else Icons.Default.OpenInNew,
                                        contentDescription = "Open Material",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.deleteMaterial(mat.id, sectionId) },
                                enabled = !state.isLoading
                            ) {
                                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) { Icon(Icons.Default.Add, null, modifier = Modifier.size(28.dp)) }
    }
    if (showAddDialog) {
        val subjects = state.schedule.filter { it.sectionId == sectionId }.map { it.subjectId to it.subjectName }.distinct()

        // Auto-dismiss dialog when upload succeeds
        LaunchedEffect(state.successMessage) {
            if (state.successMessage == "Material uploaded") {
                showAddDialog = false
            }
        }

        AddMaterialDialog(
            subjects = subjects,
            isLoading = state.isLoading,
            uploadProgress = state.uploadProgress,
            onDismiss = { showAddDialog = false },
            onConfirm = { title, subId, subName, fileUrl, fileName, attachmentType ->
                viewModel.addMaterial(
                    Material(
                        title = title,
                        subjectId = subId,
                        subjectName = subName,
                        sectionId = sectionId,
                        uploadedBy = state.currentUser?.uid ?: "",
                        uploaderName = state.currentUser?.fullName ?: "",
                        fileUrl = fileUrl,
                        fileName = fileName,
                        attachmentType = attachmentType
                    )
                )
            }
        )
    }
}

@Composable
fun AddMaterialDialog(
    subjects: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, subjectId: String, subjectName: String, fileUrl: String, fileName: String, attachmentType: String) -> Unit,
    isLoading: Boolean = false,
    uploadProgress: Float? = null
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var sel by remember { mutableStateOf(subjects.firstOrNull()) }
    var attachmentType by remember { mutableStateOf("url") } // "url" or "local"
    var webUrl by remember { mutableStateOf("") }
    var selectedFileUri by remember { mutableStateOf<String>("") }
    var selectedFileName by remember { mutableStateOf<String>("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) { }
            selectedFileUri = uri.toString()
            selectedFileName = FileHelper.getFileNameFromUri(context, uri)
            errorMessage = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Course Material") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMessage = null },
                    label = { Text("Material Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text("Subject:", style = MaterialTheme.typography.labelMedium)
                subjects.forEach { (id, name) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = sel?.first == id, onClick = { sel = id to name })
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                HorizontalDivider()

                Text("Attachment Method:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = attachmentType == "url",
                        onClick = { attachmentType = "url"; errorMessage = null },
                        label = { Text("Shareable Web URL") },
                        leadingIcon = { Icon(Icons.Default.Link, null, Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = attachmentType == "local",
                        onClick = { attachmentType = "local"; errorMessage = null },
                        label = { Text("Local File") },
                        leadingIcon = { Icon(Icons.Default.AttachFile, null, Modifier.size(16.dp)) }
                    )
                }

                if (attachmentType == "url") {
                    OutlinedTextField(
                        value = webUrl,
                        onValueChange = { webUrl = it; errorMessage = null },
                        label = { Text("Web URL (Google Drive / Web link)") },
                        placeholder = { Text("https://drive.google.com/...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Text(
                        text = "ℹ️ Shared web URLs are openable by all students in your class.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Button(
                        onClick = {
                            filePickerLauncher.launch(
                                arrayOf(
                                    "application/pdf",
                                    "application/msword",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "image/*",
                                    "*/*"
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AttachFile, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (selectedFileName.isBlank()) "Choose File from Device" else "Change File")
                    }
                    if (selectedFileName.isNotBlank()) {
                        Text(
                            text = "Selected: $selectedFileName",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "ℹ️ Local files selected via SAF remain openable on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isLoading) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uploadProgress != null) {
                            LinearProgressIndicator(
                                progress = { uploadProgress },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                text = "Uploading: ${(uploadProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = "Processing...",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading,
                onClick = {
                    val s = sel ?: run {
                        errorMessage = "Please select a subject."
                        return@Button
                    }
                    if (title.isBlank()) {
                        errorMessage = "Please enter a material title."
                        return@Button
                    }
                    if (attachmentType == "url") {
                        if (webUrl.isBlank()) {
                            errorMessage = "Please enter a web URL."
                            return@Button
                        }
                        if (!FileHelper.isValidHttpUrl(webUrl)) {
                            errorMessage = "Enter a valid URL starting with http:// or https://"
                            return@Button
                        }
                        onConfirm(title, s.first, s.second, webUrl.trim(), "Shared Link", "url")
                    } else {
                        if (selectedFileUri.isBlank()) {
                            errorMessage = "Please select a local file."
                            return@Button
                        }
                        onConfirm(title, s.first, s.second, selectedFileUri, selectedFileName, "local")
                    }
                }
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Add Material")
            }
        },
    )
}

@Composable
fun AttendanceClassCard(
    entry: ScheduleEntry,
    date: String,
    state: TeacherUiState,
    onManual: () -> Unit,
    onQr: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        entry.subjectName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "${entry.startTime} – ${entry.endTime} • ${entry.roomName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        "Scheduled",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onManual,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !state.isLoading
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Manual")
                }
                OutlinedButton(
                    onClick = onQr,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !state.isLoading
                ) {
                    Icon(Icons.Default.QrCode, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("QR Code")
                }
            }
        }
    }
}

@Composable
fun OverrideClassCard(
    entry: ScheduleEntry,
    date: String,
    onReschedule: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                ) {
                    Icon(
                        Icons.Default.EventRepeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        entry.subjectName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Normal schedule: ${entry.day}, ${entry.startTime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onReschedule("MANUAL") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("Reschedule Manual") }
                OutlinedButton(
                    onClick = { onReschedule("QR") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("Reschedule QR") }
            }
        }
    }
}

@Composable
fun EmptyStateCard(dayName: String, date: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                Icons.Default.EventBusy,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            Text(
                "No classes scheduled",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                "There are no classes scheduled for $dayName, $date.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun RescheduleSessionDialog(
    entry: ScheduleEntry,
    date: String,
    isOverride: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (reason: String, start: String, end: String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf(entry.startTime) }
    var endTime by remember { mutableStateOf(entry.endTime) }
    
    val isRequiredFieldsFilled = if (isOverride) reason.isNotBlank() else true

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isOverride) "Reschedule Session" else "Start Session",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "Session: ${entry.subjectName}\nDate: $date",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                if (isOverride) {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason for Rescheduling (Mandatory)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start Time") },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("HH:mm") }
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End Time") },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("HH:mm") }
                    )
                }
                
                if (isOverride) {
                    Text(
                        "Note: Rescheduled sessions are flagged in reports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason, startTime, endTime) },
                enabled = isRequiredFieldsFilled
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ── Assignments ───────────────────────────────────────────────────────────────

@Composable
fun AssignmentsTab(state: TeacherUiState, viewModel: TeacherViewModel, sectionId: String) {
    var showCreate by remember { mutableStateOf(false) }
    var selectedAssignment by remember { mutableStateOf<Assignment?>(null) }
    val assignments = state.assignments.filter { it.sectionId == sectionId }

    if (selectedAssignment == null) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(
                        "Assignments",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Track tasks and student submissions (${assignments.size})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                    )
                }
                if (assignments.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        ) {
                            Column(
                                modifier = Modifier.padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.Assignment, null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                                Text("No assignments yet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    "Create an assignment to start tracking student progress.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                items(assignments) { a ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                        onClick = {
                            selectedAssignment = a
                            viewModel.loadSubmissions(a.id)
                        }
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Icon(
                                        Icons.Default.Task, null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(a.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                    Text(a.subjectName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "Due: ${SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(a.deadline))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            FloatingActionButton(
                onClick = { showCreate = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
                shape = RoundedCornerShape(20.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Default.Add, null, modifier = Modifier.size(28.dp)) }
        }
    } else {
        val a = selectedAssignment!!
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedAssignment = null }) { Icon(Icons.Default.ArrowBack, null) }
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    Text(a.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("Submissions: ${state.submissions.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(state.submissions) { sub ->
                    SubmissionCard(
                        sub = sub,
                        isLoading = state.isLoading,
                        onGrade = { g, f -> viewModel.gradeSubmission(sub.id, g, f) }
                    )
                }
            }
        }
    }

    if (showCreate) {
        val subjects = state.schedule.filter { it.sectionId == sectionId }.map { it.subjectId to it.subjectName }.distinct()
        
        LaunchedEffect(state.successMessage) {
            if (state.successMessage == "Assignment created") {
                showCreate = false
            }
        }

        CreateAssignmentDialog(
            subjects = subjects,
            isLoading = state.isLoading,
            onDismiss = { showCreate = false },
            onConfirm = { title, desc, subId, subName, deadline ->
                viewModel.createAssignment(Assignment(title = title, description = desc,
                    subjectId = subId, subjectName = subName, sectionId = sectionId,
                    teacherId = state.currentUser?.uid ?: "", deadline = deadline))
            }
        )
    }
}

@Composable
fun SubmissionCard(sub: Submission, isLoading: Boolean, onGrade: (Double, String) -> Unit) {
    val context = LocalContext.current
    var showGrade by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Icon(Icons.Default.Person, null, modifier = Modifier.padding(8.dp).size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    Text(sub.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                if (sub.grade != null) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            "${sub.grade.toInt()}/100",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Button(
                        onClick = { showGrade = true },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) { Text("Grade") }
                }
            }
            if (sub.textResponse.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        sub.textResponse,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (sub.fileUrl.isNotBlank()) {
                OutlinedButton(
                    onClick = { FileHelper.openFileOrUrl(context, sub.fileUrl, sub.attachmentType) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Icon(
                        imageVector = if (sub.attachmentType == "local") Icons.Default.InsertDriveFile else Icons.Default.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (sub.fileName.isNotBlank()) "Open ${sub.fileName}" else "Open Attachment",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (sub.feedback.isNotBlank()) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Feedback, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Feedback: ${sub.feedback}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
    if (showGrade) GradeDialog(
        isLoading = isLoading,
        onDismiss = { showGrade = false },
        onConfirm = { g, f -> onGrade(g, f) }
    )
}

@Composable
fun GradeDialog(isLoading: Boolean, onDismiss: () -> Unit, onConfirm: (Double, String) -> Unit) {
    var grade by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Grade Submission", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = grade, onValueChange = { grade = it },
                    label = { Text("Grade (0-100)") }, 
                    modifier = Modifier.fillMaxWidth(), 
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = feedback, onValueChange = { feedback = it },
                    label = { Text("Feedback") }, 
                    modifier = Modifier.fillMaxWidth(), 
                    maxLines = 3,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { grade.toDoubleOrNull()?.let { onConfirm(it, feedback) } },
                enabled = !isLoading && grade.toDoubleOrNull() != null,
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Save Grade")
            }
        },
    )
}


@Composable
fun CreateAssignmentDialog(subjects: List<Pair<String,String>>, isLoading: Boolean, onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, Long) -> Unit) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var sel by remember { mutableStateOf(subjects.firstOrNull()) }
    var days by remember { mutableStateOf("7") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Create Assignment", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    label = { Text("Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    enabled = !isLoading, shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = desc, onValueChange = { desc = it },
                    label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), maxLines = 3,
                    enabled = !isLoading, shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = days, onValueChange = { days = it },
                    label = { Text("Days until deadline") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    enabled = !isLoading, shape = RoundedCornerShape(14.dp)
                )
                
                Text("Select Subject", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    subjects.forEach { (id, name) ->
                        Surface(
                            onClick = { sel = id to name },
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel?.first == id) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            enabled = !isLoading
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(selected = sel?.first == id, onClick = null, enabled = !isLoading)
                                Text(name, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val s = sel ?: return@Button
                    val deadline = System.currentTimeMillis() + (days.toLongOrNull() ?: 7L) * 86400000L
                    if (title.isNotBlank()) onConfirm(title, desc, s.first, s.second, deadline)
                },
                enabled = !isLoading && title.isNotBlank(),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Create")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isLoading) { Text("Cancel") } }
    )
}

// ── Quizzes ───────────────────────────────────────────────────────────────────

@Composable
fun QuizzesTab(state: TeacherUiState, viewModel: TeacherViewModel, sectionId: String) {
    var showCreate by remember { mutableStateOf(false) }
    var selectedQuiz by remember { mutableStateOf<Quiz?>(null) }
    val quizzes = state.quizzes.filter { it.sectionId == sectionId }

    if (showCreate) {
        val subjects = state.schedule
            .filter { it.sectionId == sectionId }
            .map { it.subjectId to it.subjectName }
            .distinct()
        CreateQuizScreen(
            subjects = subjects,
            sectionId = sectionId,
            teacherId = state.currentUser?.uid ?: "",
            onDismiss = { showCreate = false },
            onConfirm = { quiz ->
                viewModel.createQuiz(quiz)
                showCreate = false
            }
        )
        return
    }

    if (selectedQuiz == null) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(
                        "Quizzes",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Interactive assessments and results (${quizzes.size})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                    )
                }
                if (quizzes.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        ) {
                            Column(
                                modifier = Modifier.padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.Quiz, null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                                Text("No quizzes yet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    "Tap the + button to create your first quiz for this class.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                items(quizzes) { quiz ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(quiz.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        "${quiz.questions.size} questions • ${quiz.subjectName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        if (quiz.timerMode == TimerMode.TOTAL)
                                            "Total: ${quiz.totalTimeSeconds / 60} min"
                                        else "${quiz.perQuestionSeconds}s per question",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            if (quiz.isAvailable) "Live" else "Hidden",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (quiz.isAvailable) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Switch(
                                            checked = quiz.isAvailable,
                                            onCheckedChange = { viewModel.setQuizAvailability(quiz.id, it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = MaterialTheme.colorScheme.primary,
                                                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                            )
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            selectedQuiz = quiz
                                            viewModel.loadQuizSessions(quiz.id)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Default.Analytics, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Results")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            FloatingActionButton(
                onClick = { showCreate = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
                shape = RoundedCornerShape(20.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(28.dp))
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedQuiz = null }) { Icon(Icons.Default.ArrowBack, null) }
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    Text("${selectedQuiz!!.title} — Results", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("${state.quizSessions.size} submissions",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.quizSessions.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                        ) {
                            Text(
                                "No submissions yet.",
                                modifier = Modifier.padding(24.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                itemsIndexed(state.quizSessions.sortedByDescending { it.score }) { index, session ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                        tonalElevation = 1.dp
                    ) {
                        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = when (index) {
                                        0 -> Color(0xFFFFD700).copy(alpha = 0.2f)
                                        1 -> Color(0xFFC0C0C0).copy(alpha = 0.2f)
                                        2 -> Color(0xFFCD7F32).copy(alpha = 0.2f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "#${index + 1}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = when (index) {
                                                0 -> Color(0xFFB8860B)
                                                1 -> Color(0xFF708090)
                                                2 -> Color(0xFF8B4513)
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                                Text(session.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    "${session.score.toInt()} / ${session.maxScore.toInt()}",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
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

// ── Grades & Assessments ──────────────────────────────────────────────────────

private val DEFAULT_ASSESSMENT_TEMPLATE = listOf(
    AssessmentTemplateItem("Mid Exam", 30.0),
    AssessmentTemplateItem("Assignment", 20.0),
    AssessmentTemplateItem("Final Exam", 50.0)
)

@Composable
fun GradesTab(state: TeacherUiState, viewModel: TeacherViewModel, sectionId: String) {
    val subjects = remember(state.schedule, sectionId) {
        state.schedule.filter { it.sectionId == sectionId }
            .map { it.subjectId to it.subjectName }
            .distinct()
    }
    var selectedSubjectId by remember(subjects) {
        mutableStateOf(subjects.firstOrNull()?.first.orEmpty())
    }
    val selectedSubject = subjects.firstOrNull { it.first == selectedSubjectId } ?: subjects.firstOrNull()

    val activeScheme = state.assessmentSchemes.firstOrNull {
        it.sectionId == sectionId && it.subjectId == selectedSubject?.first
    }
    val templateItems = activeScheme?.items?.takeIf { it.isNotEmpty() } ?: DEFAULT_ASSESSMENT_TEMPLATE

    var showDesignDialog by remember { mutableStateOf(false) }
    var selStudent by remember { mutableStateOf<User?>(null) }
    var existingGrade by remember { mutableStateOf<Grade?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Grades & Assessments",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Configure assessment weights and manage student marks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (subjects.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    subjects.forEach { (subId, subName) ->
                        FilterChip(
                            selected = selectedSubject?.first == subId,
                            onClick = { selectedSubjectId = subId },
                            label = { Text(subName, modifier = Modifier.padding(vertical = 4.dp)) },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }
        }

        if (selectedSubject != null) {
            item {
                val totalWeight = templateItems.sumOf { it.maxScore }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Assessment Design",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    "${selectedSubject.second} • Total Weight: ${formatMark(totalWeight)} pts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            FilledTonalButton(
                                onClick = { showDesignDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Edit Weights")
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            templateItems.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        "${item.name} (${formatMark(item.maxScore)})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.sectionStudents.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                ) {
                    Text(
                        "No students enrolled in this section.",
                        modifier = Modifier.padding(32.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (selectedSubject != null) {
            items(state.sectionStudents, key = { it.uid }) { student ->
                val grade = state.grades.find {
                    it.studentId == student.uid && it.subjectId == selectedSubject.first
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) {
                                    Icon(Icons.Default.Badge, null, modifier = Modifier.padding(8.dp).size(20.dp), tint = MaterialTheme.colorScheme.secondary)
                                }
                                Column {
                                    Text(student.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    if (student.studentId.isNotBlank()) {
                                        Text(
                                            student.studentId,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (grade != null) {
                                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                        Text(
                                            "${grade.value.toInt()}% (${grade.letterGrade})",
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        selStudent = student
                                        existingGrade = grade
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(if (grade != null) Icons.Default.Edit else Icons.Default.Add, null)
                                }
                            }
                        }

                        if (grade != null && grade.assessments.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                grade.assessments.forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            "${item.name}: ${formatMark(item.score)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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

    if (showDesignDialog && selectedSubject != null) {
        SectionAssessmentDesignDialog(
            subjectName = selectedSubject.second,
            initialItems = templateItems,
            isLoading = state.isLoading,
            onDismiss = { showDesignDialog = false },
            onSave = { items ->
                viewModel.saveAssessmentScheme(
                    sectionId = sectionId,
                    subjectId = selectedSubject.first,
                    subjectName = selectedSubject.second,
                    items = items
                )
            }
        )
    }

    if (selStudent != null && selectedSubject != null) {
        StudentMarksDialog(
            studentName = selStudent!!.fullName,
            subjectName = selectedSubject.second,
            templateItems = templateItems,
            existingGrade = existingGrade,
            isLoading = state.isLoading,
            onDismiss = { selStudent = null },
            onSave = { totalPercent, items ->
                viewModel.saveGrade(
                    Grade(
                        studentId = selStudent!!.uid,
                        studentName = selStudent!!.fullName,
                        subjectId = selectedSubject.first,
                        subjectName = selectedSubject.second,
                        teacherId = state.currentUser?.uid ?: "",
                        value = totalPercent,
                        assessments = items
                    ),
                    sectionId
                )
            }
        )
    }
}

private data class EditableTemplateRow(
    val id: Int,
    var name: String,
    var maxScoreText: String
)

private fun formatMark(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)

@Composable
private fun SectionAssessmentDesignDialog(
    subjectName: String,
    initialItems: List<AssessmentTemplateItem>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSave: (List<AssessmentTemplateItem>) -> Unit
) {
    var nextRowId by remember { mutableIntStateOf(100) }
    val rows = remember(initialItems) {
        mutableStateListOf<EditableTemplateRow>().apply {
            initialItems.forEachIndexed { idx, item ->
                add(EditableTemplateRow(idx, item.name, formatMark(item.maxScore)))
            }
        }
    }
    var newName by remember { mutableStateOf("") }
    var newMax by remember { mutableStateOf("10") }
    var showAddForm by remember { mutableStateOf(false) }

    val totalWeight = rows.sumOf { (it.maxScoreText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column {
                Text("Design Section Assessments", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    "$subjectName • Applies to all students",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rows.forEachIndexed { idx, row ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = row.name,
                                onValueChange = { rows[idx] = row.copy(name = it) },
                                label = { Text("Assessment") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = row.maxScoreText,
                                onValueChange = { rows[idx] = row.copy(maxScoreText = it) },
                                label = { Text("Max") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(0.75f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            if (rows.size > 1) {
                                IconButton(
                                    onClick = { rows.removeAt(idx) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }

                if (showAddForm) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Add Component", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Quiz", "Lab Exam", "Project", "Test", "Presentation").forEach { preset ->
                                    AssistChip(
                                        onClick = { newName = preset },
                                        label = { Text(preset) },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newName,
                                    onValueChange = { newName = it },
                                    label = { Text("Name") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                OutlinedTextField(
                                    value = newMax,
                                    onValueChange = { newMax = it },
                                    label = { Text("Max") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(0.8f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { showAddForm = false }) { Text("Cancel") }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        val trimmed = newName.trim()
                                        if (trimmed.isNotBlank()) {
                                            rows.add(EditableTemplateRow(nextRowId++, trimmed, newMax.ifBlank { "10" }))
                                            newName = ""
                                            newMax = "10"
                                            showAddForm = false
                                        }
                                    },
                                    enabled = newName.isNotBlank() && (newMax.toDoubleOrNull() ?: 0.0) > 0.0,
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Add") }
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { showAddForm = true },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Add Assessment Component")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Total Weight", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "${formatMark(totalWeight)} pts",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val valid = rows.mapNotNull { row ->
                        val name = row.name.trim()
                        val max = row.maxScoreText.toDoubleOrNull() ?: 0.0
                        if (name.isNotBlank() && max > 0.0) AssessmentTemplateItem(name, max) else null
                    }
                    if (valid.isNotEmpty()) onSave(valid)
                },
                enabled = !isLoading && totalWeight > 0.0 && rows.any { it.name.isNotBlank() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Save Changes")
            }
        },
    )
}


@Composable
private fun StudentMarksDialog(
    studentName: String,
    subjectName: String,
    templateItems: List<AssessmentTemplateItem>,
    existingGrade: Grade?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSave: (Double, List<AssessmentItem>) -> Unit
) {
    val scoreTexts = remember(templateItems, existingGrade) {
        mutableStateListOf<String>().apply {
            val existingByName = existingGrade?.assessments.orEmpty()
                .associateBy { it.name.trim().lowercase() }
            templateItems.forEach { item ->
                val matched = existingByName[item.name.trim().lowercase()]
                add(matched?.let { formatMark(it.score) } ?: "")
            }
        }
    }

    val parsedItems = templateItems.mapIndexed { idx, item ->
        val raw = scoreTexts.getOrNull(idx)?.toDoubleOrNull() ?: 0.0
        AssessmentItem(
            name = item.name,
            score = raw.coerceIn(0.0, item.maxScore),
            maxScore = item.maxScore
        )
    }
    val totalEarned = parsedItems.sumOf { it.score }
    val totalMax = parsedItems.sumOf { it.maxScore }
    val percentage = if (totalMax > 0.0) ((totalEarned / totalMax) * 100.0).coerceIn(0.0, 100.0) else 0.0
    val letter = AcademicAnalytics.scoreToLetter(percentage)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column {
                Text(studentName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    subjectName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                templateItems.forEachIndexed { idx, item ->
                    OutlinedTextField(
                        value = scoreTexts[idx],
                        onValueChange = { scoreTexts[idx] = it },
                        label = { Text("${item.name} (out of ${formatMark(item.maxScore)})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Overall Result", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "${formatMark(totalEarned)} / ${formatMark(totalMax)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            "${percentage.toInt()}% ($letter)",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(percentage, parsedItems) },
                enabled = !isLoading && totalMax > 0.0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Save Marks")
            }
        },
    )
}
