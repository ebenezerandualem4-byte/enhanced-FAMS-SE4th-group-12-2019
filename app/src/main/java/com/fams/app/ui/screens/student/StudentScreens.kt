package com.fams.app.ui.screens.student

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fams.app.data.export.ReportExporter
import com.fams.app.domain.analytics.AcademicAnalytics
import com.fams.app.domain.analytics.AcademicStanding
import com.fams.app.domain.model.*
import com.fams.app.ui.components.FamsStatCard
import com.fams.app.ui.components.QrCheckInDialog
import com.fams.app.ui.components.AttendanceOverviewCard
import com.fams.app.ui.components.AttendanceHistory
import com.fams.app.ui.components.PdfViewerDialog
import com.fams.app.ui.i18n.LocalAppStrings
import com.fams.app.ui.shared.courses.AcademicCoursesScreen
import com.fams.app.ui.shared.schedule.AcademicScheduleScreen
import com.fams.app.ui.util.FileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

// ── Home Screen ───────────────────────────────────────────────────────────────

@Composable
fun StudentHomeScreen(
    state: StudentUiState,
    onNavigateToTab: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val riskAlert = AcademicAnalytics.evaluateStudentRisk(
        grades = state.grades,
        attendance = state.attendanceRecords,
        assignments = state.assignments,
        submissions = state.mySubmissions,
        quizzes = state.quizzes,
        quizSessions = state.quizSessions
    )
    val assessment = AcademicAnalytics.evaluateAssessmentProgress(
        assignments = state.assignments,
        submissions = state.mySubmissions,
        quizzes = state.quizzes,
        quizSessions = state.quizSessions
    )
    val subjectSummaries = AcademicAnalytics.summarizeBySubject(state.grades, state.attendanceRecords)
    val attendanceRate = riskAlert.overallAttendanceRate ?: 0f
    val upcoming = state.assignments.filter { it.deadline > System.currentTimeMillis() }
        .sortedBy { it.deadline }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        ReportExporter.exportStudentTranscriptPdf(
                            outputStream = stream,
                            student = state.currentUser,
                            grades = state.grades,
                            attendance = state.attendanceRecords
                        )
                    } ?: error("Unable to open destination file.")
                }
            }
            val msg = if (result.isSuccess) "Transcript PDF saved"
            else "Export failed: ${result.exceptionOrNull()?.message}"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }
    val dateText = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(Date())
    val contextSubtitle = listOfNotNull(
        dateText,
        state.streamName?.takeIf { it.isNotBlank() },
        state.sectionName?.takeIf { it.isNotBlank() }
    ).joinToString(" • ")

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            com.fams.app.ui.components.HomeWelcomeHeader(
                roleLabel = strings.studentPortal,
                title = "${strings.welcome}, ${state.currentUser?.fullName ?: strings.student}",
                subtitle = contextSubtitle
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FamsStatCard(
                    Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab(1) },
                    Icons.Default.Today,
                    strings.todaysClasses,
                    state.todayClasses.size.toString(),
                    MaterialTheme.colorScheme.primaryContainer
                )
                FamsStatCard(
                    Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab(2) },
                    Icons.Default.BarChart,
                    strings.attendance,
                    "${attendanceRate.toInt()}%",
                    MaterialTheme.colorScheme.secondaryContainer
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FamsStatCard(
                    Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab(2) },
                    Icons.AutoMirrored.Filled.Assignment,
                    strings.pending,
                    upcoming.size.toString(),
                    MaterialTheme.colorScheme.tertiaryContainer
                )
                FamsStatCard(
                    Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab(2) },
                    Icons.AutoMirrored.Filled.MenuBook,
                    strings.courses,
                    maxOf(
                        state.registeredCourses.size,
                        state.schedule.map { it.subjectId }.distinct().size
                    ).toString(),
                    MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        item {
            com.fams.app.ui.components.HomeSectionHeader(
                title = strings.todaysClasses,
                actionLabel = if (state.schedule.isNotEmpty()) strings.fullSchedule else null,
                onAction = if (state.schedule.isNotEmpty()) { { onNavigateToTab(1) } } else null
            )
        }
        if (state.todayClasses.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                ) {
                    Text(
                        strings.noClassesToday,
                        modifier = Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.todayClasses, key = { it.id.ifBlank { "${it.day}_${it.startTime}_${it.subjectId}" } }) { entry ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToTab(1) },
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                entry.subjectName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "${entry.teacherName.ifBlank { strings.teacherTba }} • ${entry.startTime}–${entry.endTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (entry.roomName.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    entry.roomName,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            val containerColor = when {
                riskAlert.isAtRisk -> MaterialTheme.colorScheme.errorContainer
                riskAlert.standing == AcademicStanding.DEANS_LIST -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val contentColor = when {
                riskAlert.isAtRisk -> MaterialTheme.colorScheme.onErrorContainer
                riskAlert.standing == AcademicStanding.DEANS_LIST -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = containerColor.copy(alpha = if (containerColor == MaterialTheme.colorScheme.surfaceVariant) 0.3f else 1f),
                border = if (containerColor == MaterialTheme.colorScheme.surfaceVariant) 
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    else null
            ) {
                Row(
                    modifier = Modifier.padding(20.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = contentColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (riskAlert.isAtRisk) Icons.Default.Warning else Icons.Default.School,
                                contentDescription = null,
                                tint = contentColor
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.academicStanding}: ${riskAlert.standing.label}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = contentColor
                        )
                        if (riskAlert.isAtRisk) {
                            val reasons = buildList {
                                if (riskAlert.overallAttendanceRate != null &&
                                    riskAlert.overallAttendanceRate < AcademicAnalytics.ATTENDANCE_RISK_THRESHOLD) {
                                    add("Overall attendance is ${riskAlert.overallAttendanceRate.toInt()}% (below 75%)")
                                }
                                if (riskAlert.standing == AcademicStanding.ACADEMIC_WARNING) {
                                    add("GPA is below 2.00")
                                }
                                if (riskAlert.lowAttendanceSubjects.isNotEmpty()) {
                                    add("Low attendance in ${riskAlert.lowAttendanceSubjects.joinToString { it.subjectName }}")
                                }
                                if (riskAlert.missedAssignmentsCount > 0) {
                                    add("${riskAlert.missedAssignmentsCount} missed assignment(s)")
                                }
                                if (riskAlert.averageQuizPercent != null &&
                                    riskAlert.averageQuizPercent < AcademicAnalytics.ASSESSMENT_RISK_THRESHOLD) {
                                    add("Quiz avg ${riskAlert.averageQuizPercent.toInt()}% (below 50%)")
                                }
                                if (riskAlert.averageAssignmentPercent != null &&
                                    riskAlert.averageAssignmentPercent < AcademicAnalytics.ASSESSMENT_RISK_THRESHOLD) {
                                    add("Assignment avg ${riskAlert.averageAssignmentPercent.toInt()}% (below 50%)")
                                }
                            }
                            Text(
                                text = reasons.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = contentColor
                            )
                        } else {
                            Text(
                                text = strings.onTrackMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = contentColor
                            )
                        }
                    }
                }
            }
        }

        if (assessment.totalAvailableQuizzes > 0 || assessment.dueSoonAssignments.isNotEmpty() ||
            assessment.averageQuizPercent != null || assessment.averageAssignmentPercent != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.12f))
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            strings.assessmentStatus, 
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        val quizAvgText = assessment.averageQuizPercent?.let { "${it.toInt()}%" } ?: "--"
                        val assignAvgText = assessment.averageAssignmentPercent?.let { "${it.toInt()}%" } ?: "--"
                        Text(
                            text = "${strings.quizzes}: ${assessment.completedQuizzesCount}/${assessment.totalAvailableQuizzes} (Avg $quizAvgText)  •  ${strings.assignmentAvg}: $assignAvgText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (assessment.dueSoonAssignments.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Text(
                                text = "${strings.dueWithin72Hours} (${assessment.dueSoonAssignments.size}):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            assessment.dueSoonAssignments.take(3).forEach { a ->
                                val dueStr = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(a.deadline))
                                Text(
                                    text = "• ${a.title} (${a.subjectName}) — $dueStr",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        if (subjectSummaries.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        strings.subjectPerformance, 
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    TextButton(onClick = {
                        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                        pdfLauncher.launch("FAMS_Transcript_$date.pdf")
                    }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.exportPdf, fontWeight = FontWeight.Bold)
                    }
                }
            }
            items(subjectSummaries) { subj ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                subj.subjectName, 
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            val attText = subj.attendanceRate?.let {
                                "${strings.attendance}: ${it.toInt()}% (${subj.attendedCount}/${subj.totalSessions})"
                            } ?: strings.noAttendanceYet
                            Text(
                                text = attText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (subj.attendanceRate != null &&
                                    subj.attendanceRate < AcademicAnalytics.ATTENDANCE_RISK_THRESHOLD)
                                    MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (subj.latestGrade != null) {
                            val letter = subj.latestGrade.letterGrade.ifBlank {
                                AcademicAnalytics.scoreToLetter(subj.latestGrade.value)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(letter, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary)
                                Text("${subj.latestGrade.value.toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            Text("--", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }


        item { com.fams.app.ui.components.HomeSectionHeader(strings.upcomingDeadlines) }
        items(upcoming.take(3)) { a ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            a.title, 
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(a.subjectName, style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary)
                    }
                    Text(SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(a.deadline)),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error)
                }
            }
        }

        item { com.fams.app.ui.components.HomeSectionHeader(strings.announcements) }
        items(state.announcements.take(3)) { ann ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        ann.title, 
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(ann.body, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    Text("— ${ann.authorName}", style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

// ── Schedule Screen ───────────────────────────────────────────────────────────

@Composable
fun StudentScheduleScreen(state: StudentUiState) {
    AcademicScheduleScreen(
        schedule = state.schedule,
        todayClasses = state.todayClasses,
        isLoading = state.isLoading,
        semesterSchedule = state.semesterSchedule
    )
}

// ── Courses Screen ────────────────────────────────────────────────────────────

@Composable
fun StudentCoursesScreen(state: StudentUiState, viewModel: StudentViewModel) {
    val strings = LocalAppStrings.current
    AcademicCoursesScreen(
        schedule = state.schedule,
        tabLabels = listOf(
            strings.materials,
            strings.assignments,
            strings.quizzes,
            strings.grades,
            strings.attendance
        ),
        assignedSubjects = state.registeredCourses
    ) { course, selectedTab ->
        when (selectedTab) {
            0 -> StudentMaterialsTab(state, course.id)
            1 -> StudentAssignmentsTab(state, viewModel, course.id, state.isLoading)
            2 -> StudentQuizzesTab(state, viewModel, course.id)
            3 -> StudentGradesTab(state, course.id)
            4 -> StudentAttendanceTab(state, viewModel, course.id)
        }
    }
}

@Composable
fun StudentMaterialsTab(state: StudentUiState, subjectId: String) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val mats = state.materials.filter { it.subjectId == subjectId }
    var pdfAttachment by remember { mutableStateOf<Pair<String, String>?>(null) }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                "${strings.materials} (${mats.size})",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold
            )
        }
        if (mats.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                ) {
                    Text(
                        strings.noMaterialsYet,
                        modifier = Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(mats) { mat ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.12f))
            ) {
                Row(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(48.dp)
                                    .padding(12.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                mat.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "${strings.byAuthor} ${mat.uploaderName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (mat.fileName.isNotBlank()) {
                                Text(
                                    text = mat.fileName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (mat.fileUrl.isNotBlank()) {
                        FilledTonalIconButton(
                            onClick = {
                                if (mat.fileName.endsWith(".pdf", ignoreCase = true) ||
                                    mat.fileUrl.endsWith(".pdf", ignoreCase = true)
                                ) {
                                    pdfAttachment = mat.fileUrl to mat.fileName
                                } else {
                                    FileHelper.openFileOrUrl(context, mat.fileUrl, mat.attachmentType)
                                }
                            },
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (mat.attachmentType == "local") Icons.AutoMirrored.Filled.InsertDriveFile else Icons.Default.Download,
                                contentDescription = null
                            )
                        }
                    }

                    pdfAttachment?.let { (url, name) ->
                        PdfViewerDialog(
                            url = url,
                            fileName = name,
                            onDismiss = { pdfAttachment = null }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudentAssignmentsTab(state: StudentUiState, viewModel: StudentViewModel, subjectId: String, isLoading: Boolean) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val assignments = state.assignments.filter { it.subjectId == subjectId }
    var showSubmitDialog by remember { mutableStateOf<Assignment?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                "${strings.assignments} (${assignments.size})",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold
            )
        }
        items(assignments) { a ->
            val submission = state.mySubmissions[a.id]
            val isPast = a.deadline < System.currentTimeMillis()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.12f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                a.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "${strings.dueLabel}: ${SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault()).format(Date(a.deadline))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isPast && submission == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        when {
                            submission?.grade != null -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        "${submission.grade.toInt()}%",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            submission != null -> {
                                AssistChip(
                                    onClick = {},
                                    label = { Text(strings.submitted, fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) },
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                            isPast -> {
                                AssistChip(
                                    onClick = {},
                                    label = { Text(strings.missed, fontWeight = FontWeight.Bold) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        labelColor = MaterialTheme.colorScheme.onErrorContainer
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                            else -> {
                                Button(
                                    enabled = !isLoading,
                                    onClick = { showSubmitDialog = a },
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                                ) {
                                    Text(strings.submit, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (a.description.isNotBlank()) {
                        Text(
                            a.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (submission != null && submission.fileUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { FileHelper.openFileOrUrl(context, submission.fileUrl, submission.attachmentType) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(
                                imageVector = if (submission.attachmentType == "local") Icons.AutoMirrored.Filled.InsertDriveFile else Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (submission.fileName.isNotBlank()) "${strings.viewFilePrefix} ${submission.fileName}" else strings.viewSubmittedFile,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (submission?.feedback?.isNotBlank() == true) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    strings.feedbackLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    submission.feedback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    showSubmitDialog?.let { a ->
        // Auto-dismiss dialog when upload succeeds
        LaunchedEffect(state.successMessage) {
            if (state.successMessage == "Assignment submitted successfully") {
                showSubmitDialog = null
            }
        }

        var text by remember { mutableStateOf("") }
        var attachmentType by remember { mutableStateOf("url") } // "url" or "local"
        var webUrl by remember { mutableStateOf("") }
        var selectedFileUri by remember { mutableStateOf("") }
        var selectedFileName by remember { mutableStateOf("") }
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
            onDismissRequest = { if (!isLoading) showSubmitDialog = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("${strings.submitAssignment}: ${a.title}", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it; errorMessage = null },
                        label = { Text(strings.textAnswerNotes) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp)
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Text(strings.attachmentOption, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = attachmentType == "url",
                            onClick = { attachmentType = "url"; errorMessage = null },
                            label = { Text(strings.webUrl) },
                            leadingIcon = { Icon(Icons.Default.Link, null, Modifier.size(16.dp)) },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp)
                        )
                        FilterChip(
                            selected = attachmentType == "local",
                            onClick = { attachmentType = "local"; errorMessage = null },
                            label = { Text(strings.localFile) },
                            leadingIcon = { Icon(Icons.Default.AttachFile, null, Modifier.size(16.dp)) },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    if (attachmentType == "url") {
                        OutlinedTextField(
                            value = webUrl,
                            onValueChange = { webUrl = it; errorMessage = null },
                            label = { Text(strings.fileUrlLabel) },
                            placeholder = { Text("https://drive.google.com/...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp)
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
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isLoading,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.AttachFile, null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (selectedFileName.isBlank()) strings.chooseFileFromDevice else strings.changeFile)
                        }
                        if (selectedFileName.isNotBlank()) {
                            Text(
                                text = "${strings.attached}: $selectedFileName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isLoading) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.uploadProgress != null) {
                                LinearProgressIndicator(
                                    progress = { state.uploadProgress ?: 0f },
                                    modifier = Modifier.fillMaxWidth().height(8.dp),
                                    strokeCap = StrokeCap.Round
                                )
                                Text(
                                    text = "${strings.uploading}: ${(state.uploadProgress!! * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                CircularProgressIndicator()
                                Text(
                                    text = strings.processing,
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
                    shape = RoundedCornerShape(16.dp),
                    onClick = {
                        val fileUrl: String
                        val fileName: String
                        if (attachmentType == "url") {
                            if (webUrl.isNotBlank() && !FileHelper.isValidHttpUrl(webUrl)) {
                                errorMessage = "Enter a valid URL starting with http:// or https://"
                                return@Button
                            }
                            fileUrl = webUrl.trim()
                            fileName = if (webUrl.isNotBlank()) "Submitted Link" else ""
                        } else {
                            fileUrl = selectedFileUri
                            fileName = selectedFileName
                        }

                        if (text.isBlank() && fileUrl.isBlank()) {
                            errorMessage = "Provide an answer text or attach a file/URL."
                            return@Button
                        }

                        viewModel.submitAssignment(a.id, text, fileUrl, fileName, attachmentType)
                    }
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(strings.submit, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isLoading,
                    onClick = { showSubmitDialog = null }
                ) { Text(strings.cancel, fontWeight = FontWeight.Bold) }
            }
        )
    }
}

@Composable
fun StudentQuizzesTab(state: StudentUiState, viewModel: StudentViewModel, subjectId: String) {
    val strings = LocalAppStrings.current
    val quizzes = state.quizzes.filter { it.subjectId == subjectId && it.isAvailable }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                strings.availableQuizzes,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold
            )
        }
        if (quizzes.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                ) {
                    Text(
                        strings.noQuizzesAvailable,
                        modifier = Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(quizzes) { quiz ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.12f))
            ) {
                Row(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Quiz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(56.dp).padding(14.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            quiz.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "${quiz.questions.size} questions • ${quiz.timerMode.value} timer",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.startQuiz(quiz) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.startQuiz, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentGradesTab(state: StudentUiState, subjectId: String) {
    val strings = LocalAppStrings.current
    val grades = state.grades.filter { it.subjectId == subjectId }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                strings.assessmentsAndGrades,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold
            )
        }
        if (grades.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                ) {
                    Text(
                        strings.noGradesYet,
                        modifier = Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(grades, key = { it.id.ifBlank { it.subjectId } }) { grade ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.12f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                grade.subjectName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(Date(grade.recordedAt)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${grade.value.toInt()}%",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    grade.letterGrade,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (grade.assessments.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    strings.assessmentBreakdown,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                grade.assessments.forEach { item ->
                                    val scoreText = if (item.score % 1.0 == 0.0) item.score.toInt().toString()
                                    else String.format(Locale.US, "%.1f", item.score)
                                    val maxText = if (item.maxScore % 1.0 == 0.0) item.maxScore.toInt().toString()
                                    else String.format(Locale.US, "%.1f", item.maxScore)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(item.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "$scoreText / $maxText",
                                            style = MaterialTheme.typography.titleSmall,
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
    }
}

@Composable
fun StudentAttendanceTab(state: StudentUiState, viewModel: StudentViewModel, subjectId: String) {
    val records = state.attendanceRecords.filter { it.subjectId == subjectId }
    var showQrDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            AttendanceOverviewCard(
                records = records,
                onCheckIn = { showQrDialog = true }
            )
        }
        item {
            AttendanceHistory(records = records)
        }
    }

    if (showQrDialog) {
        QrCheckInDialog(
            isLoading = state.isLoading,
            onDismiss = { showQrDialog = false },
            onSubmitCode = { viewModel.checkInWithQrCode(it) }
        )
    }
}

// ── Notifications Screen ──────────────────────────────────────────────────────

@Composable
fun StudentNotificationsScreen(state: StudentUiState, viewModel: StudentViewModel) {
    val strings = LocalAppStrings.current
    LazyColumn(
        contentPadding = PaddingValues(24.dp), 
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(
                    strings.notifications, 
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold
                )
                val unread = state.notifications.count { !it.isRead }
                if (unread > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            unread.toString(),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
        if (state.notifications.isEmpty()) {
            item { 
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                ) {
                    Text(
                        strings.noNotificationsShort, 
                        modifier = Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(state.notifications) { notif ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = if (!notif.isRead) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                        else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp, 
                    if (!notif.isRead) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.12f)
                )
            ) {
                Row(modifier = Modifier.padding(20.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            notif.title, 
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(notif.body, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(SimpleDateFormat("MMM d HH:mm", Locale.getDefault()).format(Date(notif.createdAt)),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!notif.isRead) {
                        TextButton(onClick = { viewModel.markNotificationRead(notif.id) }) { 
                            Text(strings.read, fontWeight = FontWeight.Bold) 
                        }
                    }
                }
            }
        }
    }
}
