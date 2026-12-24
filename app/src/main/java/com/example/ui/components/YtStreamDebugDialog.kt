package com.example.ui.components

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.provider.ytmusic.InnerTubeClient
import com.example.data.provider.ytmusic.NewPipeStreamExtractor
import com.example.data.provider.ytmusic.StreamAttemptLog
import com.example.player.SmartAutoplayEngine
import com.example.util.AppLogger
import com.example.util.CrashHandler
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.CoolZinc
import com.example.ui.theme.EditorialError
import com.example.ui.theme.EditorialErrorTint
import com.example.ui.theme.EditorialSuccess
import com.example.ui.theme.EditorialSuccessTint
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.PureSnow

/**
 * On-phone diagnostic dialog showing every InnerTube client attempt and NewPipeExtractor attempt
 * for the most recent YouTube Music stream resolution.
 */
@Composable
fun YtStreamDebugDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val logs by InnerTubeClient.lastAttemptLogs.collectAsStateWithLifecycle()
    val videoId by InnerTubeClient.lastAttemptVideoId.collectAsStateWithLifecycle()
    val summary by InnerTubeClient.lastDiagnostic.collectAsStateWithLifecycle()
    val botBlocked by InnerTubeClient.botBlockDetected.collectAsStateWithLifecycle()
    val timing by InnerTubeClient.lastTiming.collectAsStateWithLifecycle()
    val autoplaySummary by SmartAutoplayEngine.latestSummary.collectAsStateWithLifecycle()
    val autoplayLogs by SmartAutoplayEngine.latestLogs.collectAsStateWithLifecycle()
    var lastCrashLog by remember { mutableStateOf(CrashHandler.readLastCrashLog(context)) }
    val recentLogs = remember(logs, timing, autoplayLogs) { AppLogger.recentLogs(limit = 25) }

    val internetGranted = remember {
        ContextCompat.checkSelfPermission(context, Manifest.permission.INTERNET) ==
            PackageManager.PERMISSION_GRANTED
    }
    val newPipeReady = NewPipeStreamExtractor.isInitialized()
    val newPipeInitErr = NewPipeStreamExtractor.lastInitError

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 680.dp)
                .testTag("yt_stream_debug_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = CharcoalSlate,
            border = BorderStroke(1.dp, ObsidianBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BugReport,
                        contentDescription = null,
                        tint = ElectricIndigo,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "YouTube Stream Debug",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureSnow,
                        )
                        Text(
                            text = "Tag: ${InnerTubeClient.DEBUG_TAG} · videoId: ${videoId ?: "none"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoolZinc,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close debug log",
                            tint = CoolZinc,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (botBlocked) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EditorialErrorTint,
                            border = BorderStroke(1.dp, EditorialError.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = EditorialError,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "IP / Bot block detected (LOGIN_REQUIRED or \"Sign in to confirm you're not a bot\"). This means YouTube is blocking this device/network IP rather than a code bug.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = PureSnow,
                                )
                            }
                        }
                    }

                    // Environment checks
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "System Checks",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = PureSnow,
                            )
                            Text(
                                text = "INTERNET permission: ${if (internetGranted) "GRANTED" else "MISSING"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (internetGranted) EditorialSuccess else EditorialError,
                            )
                            Text(
                                text = "NewPipe.init(): ${if (newPipeReady) "OK (initialized)" else "Not yet called"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (newPipeReady) EditorialSuccess else CoolZinc,
                            )
                            if (!newPipeInitErr.isNullOrBlank()) {
                                Text(
                                    text = "NewPipe init error: $newPipeInitErr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EditorialError,
                                )
                            }
                            if (!summary.isNullOrBlank()) {
                                Text(
                                    text = "Summary: $summary",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoolZinc,
                                )
                            }
                            DebugMonoLine(
                                text = "Timing: ${timing.summaryLine()}",
                                color = if (timing.firstFrameMs > 0L) EditorialSuccess else ElectricIndigo,
                            )
                        }
                    }

                    // Last Crash Log card (always visible so users can report crashes easily)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianBg,
                        border = BorderStroke(
                            1.dp,
                            if (!lastCrashLog.isNullOrBlank()) EditorialError.copy(alpha = 0.5f) else ObsidianBorder
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("yt_debug_crash_log_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Last crash log",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (!lastCrashLog.isNullOrBlank()) EditorialError else PureSnow,
                                    modifier = Modifier.weight(1f),
                                )
                                if (!lastCrashLog.isNullOrBlank()) {
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Trubble Crash Log", lastCrashLog))
                                            Toast.makeText(context, "Crash log copied", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.testTag("crash_log_copy_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy crash log",
                                            tint = ElectricIndigo,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            CrashHandler.clearLastCrashLog(context)
                                            lastCrashLog = null
                                            Toast.makeText(context, "Crash log cleared", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.testTag("crash_log_clear_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Clear crash log",
                                            tint = CoolZinc,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            if (lastCrashLog.isNullOrBlank()) {
                                Text(
                                    text = "No crashes recorded.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EditorialSuccess,
                                )
                            } else {
                                DebugMonoLine(
                                    text = lastCrashLog.orEmpty().lineSequence().take(18).joinToString("\n"),
                                    color = CoolZinc,
                                )
                            }
                        }
                    }

                    // Autoplay summary card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth().testTag("yt_debug_autoplay_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Autoplay",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = PureSnow,
                            )
                            DebugMonoLine(text = autoplaySummary, color = CoolZinc)
                            if (autoplayLogs.isNotEmpty()) {
                                DebugMonoLine(
                                    text = autoplayLogs.takeLast(4).joinToString("\n"),
                                    color = CoolZinc.copy(alpha = 0.8f),
                                )
                            }
                        }
                    }

                    if (recentLogs.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianBg,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = "Recent In-App Logs",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PureSnow,
                                )
                                DebugMonoLine(
                                    text = recentLogs.joinToString("\n"),
                                    color = CoolZinc.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }

                    if (logs.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianBg,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "No stream attempts recorded yet. Play a YouTube Music song first, then reopen this debug log.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolZinc,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    } else {
                        logs.forEach { entry ->
                            AttemptLogCard(entry)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = {
                            val report = InnerTubeClient.buildFullDebugReport(internetGranted)
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Trubble YT Debug", report))
                            Toast.makeText(context, "Debug report copied", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = ElectricIndigo,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("yt_debug_copy_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = Color(0xFF09090B),
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Copy Full Log",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF09090B),
                            )
                        }
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Close",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureSnow,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttemptLogCard(entry: StreamAttemptLog) {
    var expanded by remember(entry) { mutableStateOf(!entry.stackTrace.isNullOrBlank()) }
    val statusColor = if (entry.succeeded) EditorialSuccess else EditorialError
    val statusBg = if (entry.succeeded) EditorialSuccessTint else EditorialErrorTint

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianBg,
        border = BorderStroke(1.dp, if (entry.succeeded) EditorialSuccess.copy(alpha = 0.4f) else ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !entry.stackTrace.isNullOrBlank()) { expanded = !expanded },
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(statusBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (entry.succeeded) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Text(
                    text = entry.clientName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = PureSnow,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${entry.elapsedMs}ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolZinc,
                )
            }

            if (entry.onMainThread) {
                DebugMonoLine("WARNING: Executed on MAIN THREAD!", EditorialError)
            }
            if (entry.httpStatus != null) {
                DebugMonoLine("HTTP: ${entry.httpStatus}", if (entry.httpStatus in 200..299) EditorialSuccess else EditorialError)
            }
            if (!entry.apiKeyInfo.isNullOrBlank()) {
                DebugMonoLine("API key: ${entry.apiKeyInfo}", CoolZinc)
            }
            if (!entry.playabilityStatus.isNullOrBlank() || !entry.playabilityReason.isNullOrBlank()) {
                DebugMonoLine(
                    "playability: ${entry.playabilityStatus ?: "null"} · ${entry.playabilityReason ?: "no reason"}",
                    if (entry.playabilityStatus == "OK") EditorialSuccess else EditorialError,
                )
            }
            if (!entry.formatSummary.isNullOrBlank()) {
                DebugMonoLine("formats: ${entry.formatSummary}", CoolZinc)
            }
            if (!entry.probeResult.isNullOrBlank()) {
                DebugMonoLine("probe: ${entry.probeResult}", if (entry.succeeded) EditorialSuccess else EditorialError)
            }
            if (!entry.errorMessage.isNullOrBlank()) {
                DebugMonoLine("error: ${entry.errorMessage}", EditorialError)
            }
            if (!entry.stackTrace.isNullOrBlank() && expanded) {
                DebugMonoLine(
                    entry.stackTrace.lineSequence().take(8).joinToString("\n"),
                    CoolZinc.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun DebugMonoLine(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
        ),
        color = color,
    )
}
