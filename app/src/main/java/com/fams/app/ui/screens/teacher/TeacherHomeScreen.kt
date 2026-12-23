package com.fams.app.ui.screens.teacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fams.app.domain.model.AppNotification
import com.fams.app.domain.model.ScheduleEntry
import com.fams.app.ui.components.FamsStatCard
import com.fams.app.ui.components.HomeSectionHeader
import com.fams.app.ui.components.HomeWelcomeHeader
import com.fams.app.ui.i18n.LocalAppStrings
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun TeacherHomeScreen(
    state: TeacherUiState,
    viewModel: TeacherViewModel,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val pendingGrading = state.submissions.count { it.grade == null }
    val unreadNotifs = state.notifications.count { !it.isRead }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            HomeWelcomeHeader(
                roleLabel = strings.facultyInstructor,
                title = "${strings.welcome}, ${state.currentUser?.fullName ?: strings.instructor}",
                subtitle = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(Date())
            )
        }

        // Stat cards
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                FamsStatCard(
                    Modifier
                        .weight(1f)
                        .clickable { viewModel.navigateToTab(1) },
                    Icons.Default.Today,
                    strings.todaysClasses,
                    state.todayClasses.size.toString(),
                    MaterialTheme.colorScheme.primaryContainer
                )
                FamsStatCard(
                    Modifier
                        .weight(1f)
                        .clickable { viewModel.triggerQuickAction(2) },
                    Icons.AutoMirrored.Filled.Assignment,
                    strings.pendingGrading,
                    pendingGrading.toString(),
                    MaterialTheme.colorScheme.secondaryContainer
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                FamsStatCard(
                    Modifier
                        .weight(1f)
                        .clickable { viewModel.triggerQuickAction(3) },
                    Icons.Default.Quiz,
                    strings.activeQuizzes,
                    state.quizzes.count { it.isAvailable }.toString(),
                    MaterialTheme.colorScheme.tertiaryContainer
                )
                FamsStatCard(
                    Modifier.weight(1f),
                    Icons.Default.Notifications,
                    strings.notifications,
                    unreadNotifs.toString(),
                    MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        // Today's schedule
        item {
            HomeSectionHeader(
                title = strings.todaysClasses,
                actionLabel = if (state.schedule.isNotEmpty()) strings.fullSchedule else null,
                onAction = if (state.schedule.isNotEmpty()) { { viewModel.navigateToTab(1) } } else null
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
        } else {
            items(state.todayClasses, key = { it.id.ifBlank { "${it.day}_${it.startTime}_${it.sectionId}" } }) { entry ->
                TodayClassCard(
                    entry = entry,
                    onClick = { viewModel.triggerQuickAction(0, entry.sectionId) }
                )
            }
        }

        // Quick actions
        item {
            HomeSectionHeader(title = strings.quickActions)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionButton(Modifier.weight(1f), Icons.Default.HowToReg, strings.attendance) {
                    viewModel.triggerQuickAction(0)
                }
                QuickActionButton(Modifier.weight(1f), Icons.Default.Upload, strings.material) {
                    viewModel.triggerQuickAction(1)
                }
                QuickActionButton(Modifier.weight(1f), Icons.AutoMirrored.Filled.Assignment, strings.assignment) {
                    viewModel.triggerQuickAction(2)
                }
                QuickActionButton(Modifier.weight(1f), Icons.Default.Quiz, strings.quiz) {
                    viewModel.triggerQuickAction(3)
                }
            }
        }

        // Recent notifications
        item { HomeSectionHeader(title = strings.recentNotifications) }
        if (state.notifications.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        strings.noRecentNotifications,
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.notifications.take(5), key = { it.id }) { notif ->
                NotificationCard(notif, onMarkRead = { viewModel.markNotificationRead(notif.id) })
            }
        }
    }
}

@Composable
fun TodayClassCard(entry: ScheduleEntry, onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(64.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    entry.startTime,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    entry.endTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(entry.subjectName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "${entry.sectionName} • ${entry.roomName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun QuickActionButton(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, null, modifier = Modifier.size(20.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NotificationCard(notif: AppNotification, onMarkRead: () -> Unit) {
    val strings = LocalAppStrings.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (!notif.isRead) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    notif.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!notif.isRead) {
                TextButton(onClick = onMarkRead) { Text(strings.markRead) }
            }
        }
    }
}
