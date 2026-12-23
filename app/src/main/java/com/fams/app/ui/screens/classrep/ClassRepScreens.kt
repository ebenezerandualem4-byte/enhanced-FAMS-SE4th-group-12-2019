package com.fams.app.ui.screens.classrep

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fams.app.domain.model.*
import com.fams.app.ui.components.FamsStatCard
import com.fams.app.ui.components.HomeSectionHeader
import com.fams.app.ui.components.HomeWelcomeHeader
import com.fams.app.ui.i18n.LocalAppStrings
import com.fams.app.ui.shared.schedule.AcademicScheduleScreen
import java.text.SimpleDateFormat
import java.util.*

// ── Home Screen ───────────────────────────────────────────────────────────────

@Composable
fun ClassRepHomeScreen(
    state: ClassRepUiState,
    viewModel: ClassRepViewModel,
    onNavigateToTab: (Int) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val presentCount = state.attendanceRecords.count { it.status == AttendanceStatus.PRESENT }
    val myAttendanceRate = if (state.attendanceRecords.isEmpty()) 0
    else ((presentCount.toFloat() / state.attendanceRecords.size) * 100f).toInt()

    val dateText = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(Date())
    val contextSubtitle = listOfNotNull(
        dateText,
        state.streamName?.takeIf { it.isNotBlank() },
        state.sectionName?.takeIf { it.isNotBlank() }
    ).joinToString(" • ")

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            HomeWelcomeHeader(
                roleLabel = strings.classRepresentative,
                title = state.currentUser?.fullName ?: strings.classRepresentative,
                subtitle = contextSubtitle
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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
                    strings.myAttendance,
                    "$myAttendanceRate%",
                    MaterialTheme.colorScheme.secondaryContainer
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                FamsStatCard(
                    Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab(2) },
                    Icons.AutoMirrored.Filled.Assignment,
                    strings.assignments,
                    state.assignments.size.toString(),
                    MaterialTheme.colorScheme.tertiaryContainer
                )
                FamsStatCard(
                    Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab(4) },
                    Icons.Default.Campaign,
                    strings.announcements,
                    state.announcements.size.toString(),
                    MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        item {
            HomeSectionHeader(
                title = strings.todaysClasses,
                actionLabel = if (state.schedule.isNotEmpty()) strings.fullSchedule else null,
                onAction = if (state.schedule.isNotEmpty()) { { onNavigateToTab(1) } } else null
            )
        }
        if (state.todayClasses.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        strings.noClassesToday,
                        modifier = Modifier.padding(18.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(state.todayClasses, key = { it.id.ifBlank { "${it.day}_${it.startTime}_${it.subjectId}" } }) { entry ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToTab(1) },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(entry.subjectName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${entry.teacherName} • ${entry.startTime}–${entry.endTime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        entry.roomName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            HomeSectionHeader(
                title = strings.announcements,
                actionLabel = if (state.announcements.isNotEmpty()) strings.viewAll else null,
                onAction = if (state.announcements.isNotEmpty()) { { onNavigateToTab(4) } } else null
            )
        }
        if (state.announcements.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        strings.noAnnouncementsYet,
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.announcements.take(3), key = { it.id }) { ann ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToTab(4) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(ann.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            ann.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                        Text(
                            "— ${ann.authorName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

// ── Schedule Screen ───────────────────────────────────────────────────────────

@Composable
fun ClassRepScheduleScreen(state: ClassRepUiState) {
    AcademicScheduleScreen(
        schedule = state.schedule,
        todayClasses = state.todayClasses,
        isLoading = state.isLoading,
        semesterSchedule = state.semesterSchedule
    )
}

// ── Chat Screen ───────────────────────────────────────────────────────────────

@Composable
fun ClassRepChatScreen(state: ClassRepUiState, viewModel: ClassRepViewModel) {
    com.fams.app.ui.screens.shared.SharedChatScreen(
        currentUserId = state.currentUser?.uid ?: "",
        currentUserName = state.currentUser?.fullName ?: "",
        chatThreads = state.chatThreads,
        messages = state.messages,
        availableUsers = state.availableUsers,
        onLoadMessages = { otherId -> viewModel.loadMessages(otherId) },
        onSendMessage = { receiverId, receiverName, text ->
            viewModel.sendMessage(receiverId, receiverName, text)
        },
        onLoadAvailableUsers = { viewModel.loadAvailableUsers() }
    )
}
