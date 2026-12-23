package com.fams.app.ui.shared.profile

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fams.app.data.export.ReportExporter
import com.fams.app.domain.model.Subject
import com.fams.app.domain.model.User
import com.fams.app.ui.i18n.LocalAppStrings
import com.fams.app.ui.theme.DbuBlue
import com.fams.app.ui.theme.DbuBlueDark

@Composable
fun AcademicProfileScreen(
    user: User?,
    roleTitle: String,
    sectionName: String?,
    sectionNameError: String?,
    streamName: String?,
    streamNameError: String?,
    isSaving: Boolean,
    onUpdateProfile: (fullName: String, phone: String) -> Unit,
    onOpenSettings: () -> Unit,
    successMessage: String?,
    errorMessage: String?,
    academicYear: String = "",
    semesterName: String = "",
    registeredCourses: List<Subject> = emptyList()
) {
    val context = LocalContext.current
    val slipPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ReportExporter.exportRegistrationSlipPdf(
                        outputStream = out,
                        studentName = user?.fullName.orEmpty().ifBlank { roleTitle },
                        studentIdNumber = user?.studentId.orEmpty(),
                        email = user?.email.orEmpty(),
                        academicYear = academicYear.ifBlank { "Current Year" },
                        semesterName = semesterName.ifBlank { "Active Semester" },
                        streamOrDepartment = streamName.orEmpty().ifBlank { "Not assigned" },
                        sectionName = sectionName.orEmpty().ifBlank { "Not assigned" },
                        courses = registeredCourses
                    )
                } ?: error("Unable to open destination file.")
            }
            val msg = if (result.isSuccess) "Registration Slip PDF saved!"
            else "Export failed: ${result.exceptionOrNull()?.message}"
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }
    var showEditDialog by rememberSaveable { mutableStateOf(false) }
    var editSubmitted by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isSaving, successMessage, errorMessage) {
        when {
            isSaving -> editSubmitted = true
            editSubmitted && errorMessage != null -> editSubmitted = false
            editSubmitted && successMessage == "Profile updated successfully." -> {
                showEditDialog = false
                editSubmitted = false
            }
        }
    }

    val initials = remember(user?.fullName) {
        user?.fullName
            ?.trim()
            ?.split("\\s+".toRegex())
            ?.take(2)
            ?.mapNotNull { it.firstOrNull()?.uppercase() }
            ?.joinToString("")
            ?.ifBlank { roleTitle.first().uppercase() }
            ?: roleTitle.first().uppercase()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(DbuBlueDark, DbuBlue)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(72.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                        border = BorderStroke(
                            2.dp,
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user?.fullName?.ifBlank { roleTitle } ?: roleTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = roleTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                            )
                        }
                    }

                    IconButton(
                        onClick = { showEditDialog = true },
                        enabled = !isSaving,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.1f),
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Profile")
                    }
                }
            }
        }

        item {
            AcademicProfileSection(
                title = "Personal information",
                subtitle = "Your account details",
                icon = Icons.Default.ContactPage,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                AcademicProfileRow(
                    Icons.Default.Email,
                    "Email",
                    user?.email.orEmpty().ifBlank { "Not set" }
                )
                AcademicProfileRow(
                    Icons.Default.Phone,
                    "Phone",
                    user?.phone.orEmpty().ifBlank { "Not set" }
                )
                AcademicProfileRow(
                    Icons.Default.Badge,
                    "Student ID",
                    user?.studentId.orEmpty().ifBlank { "Not set" }
                )
                AcademicProfileRow(
                    Icons.Default.Groups,
                    "Section",
                    sectionName?.takeIf { it.isNotBlank() } ?: when {
                        user?.sectionId.isNullOrBlank() -> "Not assigned"
                        sectionNameError != null -> "Could not load section name: $sectionNameError"
                        else -> "Section name unavailable"
                    }
                )
                AcademicProfileRow(
                    Icons.Default.School,
                    "Stream",
                    streamName?.takeIf { it.isNotBlank() } ?: when {
                        streamNameError != null -> "Could not load stream name: $streamNameError"
                        else -> "Not assigned"
                    }
                )
            }
        }

        if (!sectionName.isNullOrBlank() || !streamName.isNullOrBlank() || registeredCourses.isNotEmpty()) {
            item {
                Button(
                    onClick = {
                        val safeName = (user?.studentId?.ifBlank { user.fullName } ?: "Student")
                            .replace(Regex("[^A-Za-z0-9]+"), "_")
                            .trim('_')
                        slipPdfLauncher.launch("DBU_Registration_Slip_${safeName}.pdf")
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Download Registration Slip (PDF)")
                }
            }
        }

        item {
            val strings = LocalAppStrings.current
            FilledTonalButton(
                onClick = onOpenSettings,
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.settings)
            }
        }
    }

    if (showEditDialog) {
        AcademicEditProfileDialog(
            userName = user?.fullName.orEmpty(),
            phone = user?.phone.orEmpty(),
            isSaving = isSaving,
            onDismiss = {
                if (!isSaving) {
                    showEditDialog = false
                    editSubmitted = false
                }
            },
            onSave = onUpdateProfile
        )
    }

}

@Composable
private fun AcademicProfileSection(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider()
            content()
        }
    }
}

@Composable
private fun AcademicProfileRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AcademicEditProfileDialog(
    userName: String,
    phone: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by rememberSaveable(userName) { mutableStateOf(userName) }
    var phoneNumber by rememberSaveable(phone) { mutableStateOf(phone) }
    var nameError by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = it.trim().isBlank()
                    },
                    label = { Text("Full name") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    isError = nameError,
                    supportingText = {
                        if (nameError) Text("Full name is required")
                    },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("Phone number") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isBlank()) {
                        nameError = true
                    } else {
                        onSave(name, phoneNumber)
                    }
                },
                enabled = !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (isSaving) "Saving..." else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}
