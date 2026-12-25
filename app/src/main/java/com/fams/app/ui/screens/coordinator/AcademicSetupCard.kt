package com.fams.app.ui.screens.coordinator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AcademicSetupCard(
    uiState: CoordinatorUiState,
    onNavigate: (CoordinatorSetupAction) -> Unit
) {
    var showAllSteps by rememberSaveable { mutableStateOf(false) }
    val steps = listOf(
        SetupChecklistStep(
            title = "Create and activate an academic term",
            description = "Choose the academic year, term, and date range.",
            complete = uiState.activeAcademicPeriod != null,
            action = CoordinatorSetupAction.ACADEMIC_PERIOD
        ),
        SetupChecklistStep(
            title = "Create term streams",
            description = "Add Natural Science and/or Social Science.",
            complete = uiState.academicStreams.isNotEmpty(),
            action = CoordinatorSetupAction.STREAMS
        ),
        SetupChecklistStep(
            title = "Create class sections",
            description = "Add sections under a stream.",
            complete = uiState.sections.isNotEmpty(),
            action = CoordinatorSetupAction.SECTIONS
        ),
        SetupChecklistStep(
            title = "Add courses",
            description = "Add at least one course before creating accounts.",
            complete = uiState.subjects.isNotEmpty(),
            action = CoordinatorSetupAction.SUBJECTS
        ),
        SetupChecklistStep(
            title = "Create teacher accounts",
            description = if (uiState.canProvisionTeachers) {
                "Teacher accounts are ready to be added."
            } else {
                "Available after a term, stream, section, and course are set up."
            },
            complete = uiState.teachers.isNotEmpty(),
            action = CoordinatorSetupAction.TEACHERS
        ),
        SetupChecklistStep(
            title = "Assign teachers to courses",
            description = if (uiState.teachers.isEmpty()) {
                "Create teacher accounts first."
            } else {
                "Assign at least one teacher to every course."
            },
            complete = uiState.teacherAssignmentsReady,
            action = CoordinatorSetupAction.TEACHER_ASSIGNMENTS
        ),
        SetupChecklistStep(
            title = "Enroll students",
            description = if (uiState.students.isNotEmpty() && !uiState.studentsEnrolled) {
                "Assign existing students to valid sections before adding more."
            } else if (uiState.canProvisionStudents) {
                "New student accounts must be assigned to a section."
            } else {
                "Available after every course has a teacher."
            },
            complete = uiState.studentsEnrolled,
            action = CoordinatorSetupAction.STUDENTS
        )
    )
    val completedCount = steps.count { it.complete }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Academic Setup",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Complete term, stream, and course setup.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "$completedCount/${steps.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { completedCount.toFloat() / steps.size },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                strokeCap = StrokeCap.Round
            )
            
            Spacer(modifier = Modifier.height(4.dp))

            if (showAllSteps) {
                steps.forEach { step ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = if (step.complete) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (step.complete) Icons.Default.CheckCircle
                                else Icons.Default.RadioButtonUnchecked,
                                contentDescription = if (step.complete) "Complete" else "Incomplete",
                                tint = if (step.complete) Color(0xFF2E7D32)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    step.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (step.complete) FontWeight.Medium else FontWeight.ExtraBold,
                                    color = if (step.complete) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            TextButton(
                                onClick = { onNavigate(step.action) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    if (step.complete) "Review" else "Open",
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            } else {
                val nextStep = steps.firstOrNull { !it.complete } ?: steps.first()
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (completedCount == steps.size) Icons.Default.CheckCircle
                            else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (completedCount == steps.size) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (completedCount == steps.size) "Setup Complete" else "Next: ${nextStep.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                if (completedCount == steps.size) "Everything is set up correctly."
                                else nextStep.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onNavigate(nextStep.action) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            Text(if (completedCount == steps.size) "Review" else "Start", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
            
            TextButton(
                onClick = { showAllSteps = !showAllSteps },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (showAllSteps) "Show Less" else "View All Steps",
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private data class SetupChecklistStep(
    val title: String,
    val description: String,
    val complete: Boolean,
    val action: CoordinatorSetupAction
)
