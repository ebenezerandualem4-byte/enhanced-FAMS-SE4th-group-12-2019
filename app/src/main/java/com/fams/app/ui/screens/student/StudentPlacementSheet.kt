package com.fams.app.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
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
import com.fams.app.domain.model.AcademicTrack
import com.fams.app.domain.model.PlacementApplication
import com.fams.app.domain.model.PlacementCycle
import com.fams.app.domain.model.PlacementCycleStatus
import com.fams.app.domain.model.PlacementOption

@Composable
fun StudentPlacementBanner(
    cycle: PlacementCycle,
    application: PlacementApplication?,
    onOpenPlacementPage: () -> Unit
) {
    val isPublished = cycle.status == PlacementCycleStatus.PUBLISHED
    val assigned = application?.assignedOption.orEmpty()
    val focusOption = assigned.ifBlank { application?.rankedChoices?.firstOrNull().orEmpty() }
    val focusRank = application?.choiceRanks?.get(focusOption)
    val focusTotal = application?.choiceTotals?.get(focusOption)

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPlacementPage),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isPublished && assigned.isNotBlank())
                MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isPublished && assigned.isNotBlank())
                    MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = if (isPublished && assigned.isNotBlank())
                        Icons.Default.EmojiEvents
                    else Icons.Default.AssignmentTurnedIn,
                    contentDescription = null,
                    tint = if (isPublished && assigned.isNotBlank())
                        MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = cycle.title.ifBlank { cycle.stage.label },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                val subtitle = when {
                    isPublished && assigned.isNotBlank() && focusRank != null && focusTotal != null ->
                        "Placed: $assigned • Rank #$focusRank/$focusTotal"
                    isPublished && assigned.isNotBlank() ->
                        "Placed in: $assigned"
                    application != null && focusRank != null && focusTotal != null ->
                        "Choice #1: $focusOption • Rank #$focusRank/$focusTotal"
                    application != null ->
                        "Choice #1: $focusOption • Submitted"
                    else ->
                        "Open • Deadline: ${cycle.deadline.ifBlank { "Soon" }}"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onOpenPlacementPage,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    when {
                        isPublished || focusRank != null -> "View"
                        application == null -> "Choose"
                        else -> "Open"
                    }
                )
            }
        }
    }
}

@Composable
fun StudentPlacementScreen(
    state: StudentUiState,
    viewModel: StudentViewModel
) {
    AcademicPlacementScreen(
        cycle = state.activePlacementCycle,
        application = state.myPlacementApplication,
        streamName = state.streamName,
        isLoading = state.isLoading,
        onSubmitChoices = { choices -> viewModel.submitPlacementChoices(choices) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicPlacementScreen(
    cycle: PlacementCycle?,
    application: PlacementApplication?,
    streamName: String?,
    isLoading: Boolean,
    onSubmitChoices: (List<String>) -> Unit
) {

    if (cycle == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.AssignmentTurnedIn,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("No active placement cycle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Stream and department placement choices and rankings will appear here when opened by the coordinator.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val isPublished = cycle.status == PlacementCycleStatus.PUBLISHED
    var selectedSubTab by remember(cycle.id) {
        mutableIntStateOf(if (isPublished || (application?.choiceRanks?.isNotEmpty() == true)) 1 else 0)
    }

    val track = remember(streamName) {
        val s = streamName.orEmpty()
        if (s.contains("Social", ignoreCase = true) || s.contains("Law", ignoreCase = true)) {
            AcademicTrack.SOCIAL_SCIENCE
        } else {
            AcademicTrack.NATURAL_SCIENCE
        }
    }

    val eligibleOptions = remember(cycle, track) {
        cycle.options.filter { it.parentTrack == track || it.parentTrack == AcademicTrack.SHARED }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    cycle.title.ifBlank { cycle.stage.label },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${track.label} • ${cycle.status.label} • Deadline: ${cycle.deadline.ifBlank { "Open" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        SecondaryTabRow(selectedTabIndex = selectedSubTab) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text("My Choices") }
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = { Text("My Ranking") }
            )
        }

        when (selectedSubTab) {
            0 -> PlacementChoicesTab(
                cycle = cycle,
                eligibleOptions = eligibleOptions,
                application = application,
                isLoading = isLoading,
                onSubmit = onSubmitChoices
            )
            1 -> PlacementRankingTab(
                cycle = cycle,
                eligibleOptions = eligibleOptions,
                application = application
            )
        }
    }
}

@Composable
private fun PlacementChoicesTab(
    cycle: PlacementCycle,
    eligibleOptions: List<PlacementOption>,
    application: PlacementApplication?,
    isLoading: Boolean,
    onSubmit: (List<String>) -> Unit
) {
    val isPublished = cycle.status == PlacementCycleStatus.PUBLISHED
    val selectedChoices = remember(application, eligibleOptions) {
        mutableStateListOf<String>().apply {
            val existing = application?.rankedChoices.orEmpty()
                .filter { name -> eligibleOptions.any { it.streamName == name } }
            addAll(existing)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    if (isPublished) "Choices are locked because placement results have been published."
                    else "Tap streams/departments in order of your preference (#1, #2, ...).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selectedChoices.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = "Priority Order: ${selectedChoices.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("  →  ")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }
            }

            itemsIndexed(eligibleOptions, key = { _, o -> o.streamName }) { _, option ->
                val choiceIndex = selectedChoices.indexOf(option.streamName)
                val isSelected = choiceIndex >= 0
                val isAssigned = application?.assignedOption.equals(option.streamName, ignoreCase = true)

                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isPublished) {
                            if (isSelected) selectedChoices.remove(option.streamName)
                            else selectedChoices.add(option.streamName)
                        },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (isSelected || isAssigned) 1.5.dp else 1.dp,
                        color = if (isSelected || isAssigned) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    ),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = if (isSelected || isAssigned)
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(option.streamName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            val meta = buildString {
                                append(if (option.requiresCoc) "COC Exam Required" else "Direct / Mark-Based")
                                if (option.quota != null) append(" • ${option.quota} seats")
                            }
                            Text(
                                meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    "Choice #${choiceIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!isPublished) {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = { onSubmit(selectedChoices.toList()) },
                    enabled = selectedChoices.isNotEmpty() && !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(50.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(if (application == null) "Submit Choices" else "Update Choices")
                    }
                }
            }
        }
    }
}

@Composable
private fun PlacementRankingTab(
    cycle: PlacementCycle,
    eligibleOptions: List<PlacementOption>,
    application: PlacementApplication?
) {
    val isPublished = cycle.status == PlacementCycleStatus.PUBLISHED
    val assigned = application?.assignedOption.orEmpty()
    val optionByName = eligibleOptions.associateBy { it.streamName.lowercase() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isPublished) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (assigned.isNotBlank())
                            MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (assigned.isNotBlank()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ) {
                            Icon(
                                imageVector = if (assigned.isNotBlank()) Icons.Default.EmojiEvents
                                else Icons.Default.Info,
                                contentDescription = null,
                                tint = if (assigned.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(14.dp)
                                    .size(32.dp)
                            )
                        }
                        Text(
                            text = if (assigned.isNotBlank()) "Official Placement Announcement"
                            else "Placement Results Published",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (assigned.isNotBlank()) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (assigned.isNotBlank()) {
                            Text(
                                text = "You have been assigned to",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            Text(
                                text = assigned,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = cycle.title.ifBlank { cycle.stage.label },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = "No department or stream assignment was recorded for your account in this cycle. Please contact the Academic Coordinator.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            return@LazyColumn
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Private Standing: Only your own rank numbers are shown. Other students' names are hidden.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        if (application == null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("No choices submitted yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Go to the My Choices tab to select and submit your preferred streams/departments.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Academic Mark", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                String.format("%.1f%%", application.academicMark),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Card(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("COC Score", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                application.cocScore?.let { String.format("%.1f%%", it) } ?: "Pending",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (application.choiceRanks.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.HourglassEmpty, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Rankings Pending", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Your choices are recorded. Your private rank will appear here once the coordinator shares ranks or publishes placements.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            itemsIndexed(application.rankedChoices, key = { idx, name -> "${idx}_$name" }) { idx, choiceName ->
                val option = optionByName[choiceName.lowercase()]
                val rank = application.choiceRanks[choiceName]
                val total = application.choiceTotals[choiceName]
                val quota = option?.quota
                val withinQuota = rank != null && (quota == null || rank <= quota)
                val isAssigned = assigned.equals(choiceName, ignoreCase = true)

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (isAssigned) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Choice #${idx + 1} • $choiceName",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val quotaLabel = quota?.let { "$it seats" } ?: "Unlimited seats"
                                val cocLabel = if (option?.requiresCoc == true) "COC Required" else "Mark-Based"
                                Text(
                                    "$cocLabel • $quotaLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (rank != null) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                                    Text(
                                        "#$rank",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (rank != null && total != null && total > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Rank #$rank out of $total applicants",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (withinQuota) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.tertiary
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isAssigned || withinQuota) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = when {
                                            isAssigned -> "Placed"
                                            withinQuota -> "Within Quota"
                                            else -> "Above Quota"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            val progress = ((total - rank + 1).toFloat() / total.toFloat()).coerceIn(0.05f, 1f)
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = if (withinQuota) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.tertiary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
