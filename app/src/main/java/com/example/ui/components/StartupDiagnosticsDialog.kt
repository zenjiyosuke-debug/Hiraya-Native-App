package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.CrashClassification
import com.example.core.DiagnosticSnapshot
import com.example.core.StartupDiagnostics
import com.example.ui.theme.HirayaAmber
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaPinkDeep
import com.example.ui.theme.HirayaSkyBlue
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun StartupDiagnosticsDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf<DiagnosticSnapshot?>(null) }
    var fullReport by remember { mutableStateOf("") }
    var actionFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        snapshot = StartupDiagnostics.getSnapshot(context)
        fullReport = StartupDiagnostics.buildDiagnosticReport(context)
    }

    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val reportText = fullReport.ifBlank { StartupDiagnostics.buildDiagnosticReport(context) }
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(reportText.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                val hint = context.getString(R.string.startup_diagnostics_saved_hint)
                actionFeedback = hint
                Toast.makeText(context, hint, Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                actionFeedback = "Save failed: ${err.message ?: err.javaClass.simpleName}"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = immersiveDialogProperties(usePlatformDefaultWidth = false)
    ) {
        SyncImmersiveDialogWindow()
        Surface(
            color = HirayaSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, HirayaBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .testTag("startup_diagnostics_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = HirayaChampagneGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.startup_diagnostics_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = HirayaTextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = stringResource(R.string.startup_diagnostics_subtitle),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = HirayaTextSecondary,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("diagnostics_close_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.startup_diagnostics_close_button),
                            tint = HirayaTextSecondary
                        )
                    }
                }

                val snap = snapshot
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (snap != null) {
                        val diag = snap.previousDiagnosis
                        val badgeColor = when (diag.classification) {
                            CrashClassification.CLEAN_OR_ACTIVE -> HirayaEmerald
                            CrashClassification.NATIVE_CRASH,
                            CrashClassification.NATIVE_SIGNAL_TERMINATION,
                            CrashClassification.SUSPECTED_NATIVE_OR_LMK_CRASH -> HirayaCrimson
                            CrashClassification.JAVA_KOTLIN_CRASH -> HirayaPinkDeep
                            CrashClassification.SYSTEM_LOW_MEMORY_KILL,
                            CrashClassification.ANR_EXIT,
                            CrashClassification.OTHER_ABNORMAL_EXIT -> HirayaAmber
                        }

                        // Diagnosis classification badge + Stage summary
                        Surface(
                            color = HirayaInnerPanel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = diag.classification.badgeTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = badgeColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = diag.summary,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = HirayaTextPrimary,
                                        fontSize = 12.sp
                                    )
                                )
                                Spacer(Modifier.height(2.dp))
                                DiagKeyValueRow("Current Completed Stage", snap.currentLastCompletedStage.label)
                                DiagKeyValueRow("Previous Completed Stage", snap.previousLastCompletedStage.label)
                                DiagKeyValueRow("MediaPlayer State", snap.currentMediaState)
                                if (!snap.previousMediaError.isNullOrBlank()) {
                                    DiagKeyValueRow("Prev MediaPlayer Error", snap.previousMediaError)
                                }
                                val navErr = snap.currentNavigationFailure ?: snap.previousNavigationFailure
                                if (!navErr.isNullOrBlank()) {
                                    DiagKeyValueRow("Navigation Failure", navErr)
                                }
                                val backendDiag = snap.currentBackendDiagnostic ?: snap.previousBackendDiagnostic
                                if (!backendDiag.isNullOrBlank()) {
                                    DiagKeyValueRow("Backend Diagnostic", backendDiag)
                                }
                                if (!snap.previousJavaFatalClass.isNullOrBlank()) {
                                    DiagKeyValueRow(
                                        "Prev Java/Kotlin Error",
                                        "${snap.previousJavaFatalClass}: ${snap.previousJavaFatalMessage ?: ""}"
                                    )
                                }
                            }
                        }
                    }

                    // Scrollable report preview
                    Surface(
                        color = HirayaVoid,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HirayaBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp, max = 180.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            Text(
                                text = fullReport.ifBlank { "Loading diagnostic logs..." },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    color = HirayaTextSecondary,
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp
                                ),
                                modifier = Modifier.testTag("diagnostics_log_preview")
                            )
                        }
                    }
                }

                if (!actionFeedback.isNullOrBlank()) {
                    Text(
                        text = actionFeedback.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(color = HirayaChampagneGold)
                    )
                }

                // Export Actions
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(StartupDiagnostics.createShareIntent(context))
                            }.onFailure { err ->
                                actionFeedback = "Share failed: ${err.message ?: err.javaClass.simpleName}"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HirayaPinkDeep,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("diagnostics_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.startup_diagnostics_share_button),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val fileName = "hiraya_startup_diagnostics_${snapshot?.currentSessionId ?: "log"}.txt"
                                saveFileLauncher.launch(fileName)
                            },
                            border = BorderStroke(1.dp, HirayaSkyBlue.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("diagnostics_save_button")
                        ) {
                            Icon(
                                Icons.Rounded.Download,
                                contentDescription = null,
                                tint = HirayaSkyBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.startup_diagnostics_save_button),
                                color = HirayaTextPrimary,
                                fontSize = 12.sp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val reportText = fullReport.ifBlank { StartupDiagnostics.buildDiagnosticReport(context) }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("HIRAYA Startup Diagnostics", reportText))
                                val hint = context.getString(R.string.startup_diagnostics_copied_hint)
                                actionFeedback = hint
                                Toast.makeText(context, hint, Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.dp, HirayaChampagneGold.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("diagnostics_copy_button")
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = HirayaChampagneGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.startup_diagnostics_copy_button),
                                color = HirayaTextPrimary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.End)
                            .heightIn(min = 48.dp)
                            .testTag("diagnostics_done_button")
                    ) {
                        Text(
                            text = stringResource(R.string.startup_diagnostics_close_button),
                            color = HirayaTextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted, fontSize = 11.sp),
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                color = HirayaChampagneGold,
                fontSize = 11.sp
            )
        )
    }
}
