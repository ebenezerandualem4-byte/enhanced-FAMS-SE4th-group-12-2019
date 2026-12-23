package com.fams.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/**
 * Student and class-rep check-in. The camera preview stays inside this dialog.
 */
@Composable
fun QrCheckInDialog(
    isLoading: Boolean = false,
    onDismiss: () -> Unit,
    onSubmitCode: (String) -> Unit
) {
    var sessionCode by remember { mutableStateOf("") }
    var scanning by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { if (!isLoading) onDismiss() }) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "Attendance check-in",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (scanning && !isLoading) {
                    Text(
                        "Hold the code inside the frame. The camera stays in FAMS.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    InAppQrScanner(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        onCode = { raw ->
                            scanning = false
                            onSubmitCode(raw)
                        }
                    )
                    TextButton(onClick = { scanning = false }) { Text("Type the code instead") }
                } else {
                    Text(
                        if (isLoading) "Checking you in…"
                        else "Scan the QR on the teacher's screen, or type the 6-character code.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                    } else {
                        Button(
                            onClick = { scanning = true },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Open camera")
                        }
                        OutlinedTextField(
                            value = sessionCode,
                            onValueChange = { sessionCode = it.uppercase().take(12) },
                            label = { Text("Session code") },
                            placeholder = { Text("AB12CD") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Cancel") }
                        Button(
                            onClick = { onSubmitCode(sessionCode) },
                            enabled = sessionCode.isNotBlank() && !isLoading,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Check in") }
                    }
                }
            }
        }
    }
}
