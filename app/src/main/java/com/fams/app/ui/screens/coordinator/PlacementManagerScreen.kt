package com.fams.app.ui.screens.coordinator

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fams.app.data.export.ReportExporter
import com.fams.app.domain.model.AcademicTrack
import com.fams.app.domain.model.CocExam
import com.fams.app.domain.model.CocQuestion
import com.fams.app.domain.model.PlacementApplication
import com.fams.app.domain.model.PlacementCycleStatus
import com.fams.app.domain.model.PlacementOption
import com.fams.app.domain.model.PlacementStage
import com.fams.app.ui.components.FamsListShimmer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacementManagerScreen(
    onBack: () -> Unit,
    viewModel: PlacementViewModel = viewModel(factory = PlacementViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingOption by remember { mutableStateOf<PlacementOption?>(null) }
    var editingApp by remember { mutableStateOf<PlacementApplication?>(null) }
    var showPublishConfirm by remember { mutableStateOf(false) }
    var trackFilter by remember { mutableStateOf<AcademicTrack?>(null) }
    var cocOnlyFilter by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var pendingExportDept by remember { mutableStateOf<String?>(null) }

    val excelExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        val cycle = uiState.selectedCycle
        if (uri != null && cycle != null) {
            val sourceApps = uiState.previewResult?.updatedApplications ?: uiState.applications
            val result = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ReportExporter.exportDepartmentDistributionExcel(
                        outputStream = out,
                        cycle = cycle,
                        applications = sourceApps,
                        usersById = uiState.studentsById,
                        departmentFilter = pendingExportDept
                    )
                } ?: error("Unable to open output stream.")
            }
            val msg = if (result.isSuccess) {
                if (pendingExportDept != null) "$pendingExportDept Excel (.xlsx) saved!"
                else "All-Departments Distribution Excel (.xlsx) saved!"
            } else {
                "Excel export failed: ${result.exceptionOrNull()?.message}"
            }
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
        pendingExportDept = null
    }

    BackHandler(enabled = !uiState.isLoading, onBack = onBack)

    LaunchedEffect(uiState.successMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.successMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
            if (uiState.successMessage != null) {
                showCreateDialog = false
                showPublishConfirm = false
                editingOption = null
                editingApp = null
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Stream & Dept Placement",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            uiState.activePeriod?.displayName ?: "No active term",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !uiState.isLoading) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showCreateDialog = true }, enabled = !uiState.isLoading) {
                        Icon(Icons.Default.Add, contentDescription = "New cycle")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (uiState.cycles.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.cycles.forEach { cycle ->
                        FilterChip(
                            selected = uiState.selectedCycle?.id == cycle.id,
                            onClick = { viewModel.selectCycle(cycle) },
                            enabled = !uiState.isLoading,
                            label = { Text(cycle.title.ifBlank { cycle.stage.label }) }
                        )
                    }
                }
            }

            val cycle = uiState.selectedCycle
            if (uiState.isLoading && cycle == null) {
                FamsListShimmer(itemCount = 4, showHeaderCard = false)
            } else if (cycle == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.AssignmentTurnedIn,
                                contentDescription = null,
                                modifier = Modifier.size(44.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "No placement cycle yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "Create a Semester 2 Stream or Year 2 Department placement cycle with quotas and COC rules.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { showCreateDialog = true },
                                enabled = !uiState.isLoading,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Create Placement Cycle")
                            }
                        }
                    }
                }
            } else {
                SecondaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        enabled = !uiState.isLoading,
                        text = { Text("Quotas") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        enabled = !uiState.isLoading,
                        text = { Text("COC Portal") }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        enabled = !uiState.isLoading,
                        text = { Text("Applicants (${uiState.applications.size})") }
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        enabled = !uiState.isLoading,
                        text = { Text("Publish") }
                    )
                }

                when (selectedTab) {
                    0 -> LazyColumn(
                        contentPadding = PaddingValues(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        cycle.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        "${cycle.stage.label} • Deadline: ${cycle.deadline.ifBlank { "Not set" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PlacementCycleStatus.values().forEach { st ->
                                            FilterChip(
                                                selected = cycle.status == st,
                                                onClick = { viewModel.updateCycleStatus(st) },
                                                enabled = !uiState.isLoading,
                                                label = { Text(st.label) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Text(
                                "Streams / Departments & Quotas (tap to edit)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        items(cycle.options, key = { it.streamName }) { option ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !uiState.isLoading) { editingOption = option },
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            option.streamName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            buildString {
                                                append(option.parentTrack.label)
                                                append(" • ")
                                                append(if (option.requiresCoc) "COC Required" else "No COC")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = option.quota?.let { "Quota: $it" } ?: "Unlimited",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> CocPortalSetupTab(
                        cycleId = cycle.id,
                        cycleTitle = cycle.title.ifBlank { cycle.stage.label },
                        existingExam = uiState.cocExam,
                        isLoading = uiState.isLoading,
                        onSave = viewModel::saveCocExam
                    )

                    2 -> {
                        val cocOptionNames = cycle.options.filter { it.requiresCoc }.map { it.streamName.lowercase() }.toSet()
                        val filteredApps = uiState.applications.filter { app ->
                            val matchesTrack = trackFilter == null || app.parentTrack == trackFilter
                            val matchesCoc = !cocOnlyFilter || app.rankedChoices.any { it.lowercase() in cocOptionNames }
                            val matchesQuery = searchQuery.isBlank() ||
                                app.studentName.contains(searchQuery, ignoreCase = true) ||
                                app.studentNumber.contains(searchQuery, ignoreCase = true)
                            matchesTrack && matchesCoc && matchesQuery
                        }
                        Column(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !uiState.isLoading,
                                    placeholder = { Text("Search student name or ID") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = trackFilter == null,
                                        onClick = { trackFilter = null },
                                        enabled = !uiState.isLoading,
                                        label = { Text("All tracks") }
                                    )
                                    FilterChip(
                                        selected = trackFilter == AcademicTrack.NATURAL_SCIENCE,
                                        onClick = { trackFilter = AcademicTrack.NATURAL_SCIENCE },
                                        enabled = !uiState.isLoading,
                                        label = { Text("Natural Science") }
                                    )
                                    FilterChip(
                                        selected = trackFilter == AcademicTrack.SOCIAL_SCIENCE,
                                        onClick = { trackFilter = AcademicTrack.SOCIAL_SCIENCE },
                                        enabled = !uiState.isLoading,
                                        label = { Text("Social Science") }
                                    )
                                    FilterChip(
                                        selected = cocOnlyFilter,
                                        onClick = { cocOnlyFilter = !cocOnlyFilter },
                                        enabled = !uiState.isLoading,
                                        label = { Text("COC Applicants") }
                                    )
                                }
                            }
                            LazyColumn(
                                contentPadding = PaddingValues(24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (filteredApps.isEmpty()) {
                                    item {
                                        Text(
                                            "No matching applications yet.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                items(filteredApps, key = { it.id }) { app ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !uiState.isLoading) { editingApp = app },
                                        shape = RoundedCornerShape(24.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(20.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    app.studentName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    "Choices: ${app.rankedChoices.joinToString(" > ").ifBlank { "None" }}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                val tabWarn = if (app.cocTabSwitches > 0) " • ${app.cocTabSwitches} tab switches" else ""
                                                Text(
                                                    "Mark: ${app.academicMark} • COC: ${app.cocScore?.toString() ?: "Pending"}$tabWarn",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (app.cocTabSwitches > 0) MaterialTheme.colorScheme.error
                                                    else MaterialTheme.colorScheme.primary
                                                )
                                                if (app.assignedOption.isNotBlank()) {
                                                    Text(
                                                        "Assigned: ${app.assignedOption}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            Icon(Icons.Default.Edit, contentDescription = "Edit scores")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> LazyColumn(
                        contentPadding = PaddingValues(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.sharePrivateRanks() },
                                    modifier = Modifier.weight(1f),
                                    enabled = !uiState.isLoading,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (uiState.isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text("Share Ranks", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { viewModel.runPreview() },
                                    modifier = Modifier.weight(1f),
                                    enabled = !uiState.isLoading,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (uiState.isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    } else {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text("Preview", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        val preview = uiState.previewResult
                        if (preview != null) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            "Preview Summary",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            "Placed: ${preview.placedCount} • Unplaced: ${preview.unplacedCount}",
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            items(preview.summaries, key = { it.option.streamName }) { summary ->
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
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                summary.option.streamName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                "Cutoff: ${summary.cutoffScore?.let { String.format("%.1f", it) } ?: "--"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        val quotaLabel = summary.option.quota?.let { "/$it" } ?: ""
                                        Text(
                                            "${summary.placedCount}$quotaLabel",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            item {
                                Button(
                                    onClick = { showPublishConfirm = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !uiState.isLoading,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Publish, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Publish Placements", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        val placedApps = (preview?.updatedApplications ?: uiState.applications)
                            .filter { it.assignedOption.isNotBlank() }
                        val deptGroups = placedApps.groupBy { it.assignedOption }
                            .toSortedMap(String.CASE_INSENSITIVE_ORDER)

                        if (deptGroups.isNotEmpty()) {
                            item {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                                Text(
                                    "Department Student Distribution (Excel .xlsx)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    "Generate Excel files per department (e.g. Software Engineering) to send to each department.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            item {
                                OutlinedButton(
                                    onClick = {
                                        pendingExportDept = null
                                        val safeTitle = cycle.title.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_')
                                        excelExportLauncher.launch("${safeTitle}_All_Departments.xlsx")
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !uiState.isLoading,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (uiState.isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    } else {
                                        Icon(
                                            Icons.Default.TableView,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        "Export All Departments (${placedApps.size} students)",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            items(deptGroups.keys.toList(), key = { "export_$it" }) { deptName ->
                                val count = deptGroups[deptName]?.size ?: 0
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                deptName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                "$count placed student${if (count == 1) "" else "s"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                pendingExportDept = deptName
                                                val safeDept = deptName.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_')
                                                excelExportLauncher.launch("${safeDept}_Students.xlsx")
                                            },
                                            enabled = !uiState.isLoading,
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Excel")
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

    if (showCreateDialog) {
                                CreatePlacementCycleDialog(
                                    isLoading = uiState.isLoading,
                                    onDismiss = { showCreateDialog = false },
                                    onCreate = { title, stage, deadline ->
                                        viewModel.createCycle(title, stage, deadline)
                                    }
                                )
                            }

                            editingOption?.let { opt ->
                                EditPlacementOptionDialog(
                                    option = opt,
                                    isLoading = uiState.isLoading,
                                    onDismiss = { editingOption = null },
                                    onSave = { quota, requiresCoc ->
                                        viewModel.updateOptionQuota(opt.streamName, quota, requiresCoc)
                                    }
                                )
                            }

                            editingApp?.let { app ->
                                EditApplicantScoresDialog(
                                    application = app,
                                    isLoading = uiState.isLoading,
                                    onDismiss = { editingApp = null },
                                    onSave = { mark, coc ->
                                        viewModel.updateApplicantScores(app.id, mark, coc)
                                    }
                                )
                            }

                            if (showPublishConfirm) {
                                AlertDialog(
                                    onDismissRequest = { if (!uiState.isLoading) showPublishConfirm = false },
                                    shape = RoundedCornerShape(28.dp),
                                    title = {
                                        Text(
                                            "Publish Placements?",
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    },
                                    text = { Text("Students will see their assigned stream/department, department sections will be automatically created, and each student's profile section will be updated.") },
                                    confirmButton = {
                                        Button(
                                            onClick = { viewModel.publishPlacements() },
                                            enabled = !uiState.isLoading,
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            if (uiState.isLoading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                                Spacer(Modifier.width(8.dp))
                                            }
                                            Text("Publish", fontWeight = FontWeight.Bold)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(
                                            onClick = { showPublishConfirm = false },
                                            enabled = !uiState.isLoading
                                        ) { Text("Cancel") }
                                    }
                                )
                            }
}

@Composable
private fun CocPortalSetupTab(
    cycleId: String,
    cycleTitle: String,
    existingExam: CocExam?,
    isLoading: Boolean,
    onSave: (CocExam) -> Unit
) {
    var title by remember(existingExam, cycleId) {
        mutableStateOf(existingExam?.title?.ifBlank { "$cycleTitle COC Exam" } ?: "$cycleTitle COC Exam")
    }
    var roomPin by remember(existingExam, cycleId) {
        mutableStateOf(existingExam?.roomPin ?: "4829")
    }
    var durationText by remember(existingExam, cycleId) {
        mutableStateOf((existingExam?.durationMinutes ?: 45).toString())
    }
    var isActive by remember(existingExam, cycleId) {
        mutableStateOf(existingExam?.isActive ?: false)
    }
    val questions = remember(existingExam, cycleId) {
        mutableStateListOf<CocQuestion>().apply {
            addAll(existingExam?.questions.orEmpty())
        }
    }
    var showAddQuestion by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Supervised Web Exam Portal",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "URL: https://fams-development.web.app",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Students sign in at the campus lab, enter the Room PIN, and scores sync automatically to Applicants.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Exam Title") },
                singleLine = true,
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = roomPin,
                    onValueChange = { roomPin = it },
                    label = { Text("Room PIN") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it },
                    label = { Text("Duration (min)") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Exam Hall Open (Active)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            if (isActive) "Students with the Room PIN can start the exam."
                            else "Paused — students cannot start yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = isActive, onCheckedChange = { isActive = it }, enabled = !isLoading)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Questions (${questions.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (questions.isEmpty()) {
                        TextButton(onClick = {
                            questions.addAll(
                                listOf(
                                    CocQuestion(
                                        id = "q_1",
                                        question = "Which branch of government interprets laws under the FDRE Constitution?",
                                        options = listOf("Executive", "Judiciary", "Legislature", "House of Federation"),
                                        correctIndex = 1,
                                        points = 1
                                    ),
                                    CocQuestion(
                                        id = "q_2",
                                        question = "If f(x) = 3x^2 - 4x + 1, what is f'(2)?",
                                        options = listOf("6", "8", "10", "12"),
                                        correctIndex = 1,
                                        points = 1
                                    ),
                                    CocQuestion(
                                        id = "q_3",
                                        question = "Which organelle is primarily responsible for cellular ATP production?",
                                        options = listOf("Ribosome", "Golgi apparatus", "Mitochondrion", "Lysosome"),
                                        correctIndex = 2,
                                        points = 1
                                    )
                                )
                            )
                        }, enabled = !isLoading) { Text("Load Sample", fontWeight = FontWeight.Bold) }
                    }
                    FilledTonalButton(
                        onClick = { showAddQuestion = true },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Question")
                    }
                }
            }
        }

        items(questions, key = { it.id }) { q ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(q.question, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Answer: ${q.options.getOrNull(q.correctIndex).orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    IconButton(onClick = { questions.remove(q) }, enabled = !isLoading) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove question", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onSave(
                        CocExam(
                            cycleId = cycleId,
                            title = title,
                            roomPin = roomPin,
                            durationMinutes = durationText.toIntOrNull()?.coerceAtLeast(5) ?: 45,
                            isActive = isActive,
                            questions = questions.toList()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading && title.isNotBlank() && roomPin.isNotBlank() && questions.isNotEmpty(),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save & Publish", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showAddQuestion) {
        AddCocQuestionDialog(
            onDismiss = { showAddQuestion = false },
            onAdd = { q ->
                questions.add(q.copy(id = "q_${System.currentTimeMillis()}"))
                showAddQuestion = false
            }
        )
    }
}

@Composable
private fun AddCocQuestionDialog(
    onDismiss: () -> Unit,
    onAdd: (CocQuestion) -> Unit
) {
    var question by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }

    val options = listOf(optA, optB, optC, optD)
    val isValid = question.isNotBlank() && options.all { it.isNotBlank() }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                "Add COC Question",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Question") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                listOf("Option A" to optA, "Option B" to optB, "Option C" to optC, "Option D" to optD)
                    .forEachIndexed { idx, (label, value) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = correctIdx == idx,
                                onClick = { correctIdx = idx }
                            )
                            OutlinedTextField(
                                value = value,
                                onValueChange = { v ->
                                    when (idx) {
                                        0 -> optA = v
                                        1 -> optB = v
                                        2 -> optC = v
                                        else -> optD = v
                                    }
                                },
                                label = { Text(label) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(CocQuestion(question = question, options = options, correctIndex = correctIdx)) },
                enabled = isValid,
                shape = RoundedCornerShape(12.dp)
            ) { Text("Add", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePlacementCycleDialog(
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, PlacementStage, String) -> Unit
) {
    var stage by remember { mutableStateOf(PlacementStage.SEM2_STREAM) }
    var title by remember { mutableStateOf(stage.label) }
    var deadline by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                "Create Placement Cycle",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlacementStage.values().forEach { s ->
                        FilterChip(
                            selected = stage == s,
                            onClick = {
                                stage = s
                                title = s.label
                            },
                            enabled = !isLoading,
                            label = {
                                Text(
                                    if (s == PlacementStage.SEM2_STREAM) "Sem 2 Stream" else "Year 2 Dept",
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Cycle Title") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isLoading) { showDatePicker = true }
                ) {
                    OutlinedTextField(
                        value = deadline,
                        onValueChange = {},
                        enabled = false,
                        readOnly = true,
                        label = { Text("Choice Deadline") },
                        placeholder = { Text("Select deadline") },
                        trailingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, stage, deadline) },
                enabled = !isLoading && title.isNotBlank() && deadline.isNotBlank(),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Create", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        val initialMillis = runCatching {
            LocalDate.parse(deadline).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            shape = RoundedCornerShape(28.dp),
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            deadline = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC).toLocalDate().toString()
                        }
                        showDatePicker = false
                    },
                    enabled = state.selectedDateMillis != null
                ) { Text("Select", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun EditPlacementOptionDialog(
    option: PlacementOption,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSave: (Int?, Boolean) -> Unit
) {
    var quotaText by remember { mutableStateOf(option.quota?.toString() ?: "") }
    var requiresCoc by remember { mutableStateOf(option.requiresCoc) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                option.streamName,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = quotaText,
                    onValueChange = { quotaText = it },
                    label = { Text("Seat Quota (leave blank for unlimited)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("COC Exam Required", fontWeight = FontWeight.Medium)
                    Switch(checked = requiresCoc, onCheckedChange = { requiresCoc = it }, enabled = !isLoading)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = quotaText.trim().toIntOrNull()?.takeIf { it > 0 }
                    onSave(parsed, requiresCoc)
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isLoading) { Text("Cancel") } }
    )
}

@Composable
private fun EditApplicantScoresDialog(
    application: PlacementApplication,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSave: (Double, Double?) -> Unit
) {
    var markText by remember { mutableStateOf(application.academicMark.toString()) }
    var cocText by remember { mutableStateOf(application.cocScore?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                application.studentName,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = markText,
                    onValueChange = { markText = it },
                    label = { Text("Academic Mark / GPA Score") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cocText,
                    onValueChange = { cocText = it },
                    label = { Text("COC Exam Score (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mark = markText.toDoubleOrNull() ?: application.academicMark
                    val coc = cocText.trim().toDoubleOrNull()
                    onSave(mark, coc)
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isLoading) { Text("Cancel") } }
    )
}
