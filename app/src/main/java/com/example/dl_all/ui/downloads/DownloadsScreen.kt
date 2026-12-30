package com.example.dl_all.ui.downloads

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dl_all.domain.model.DownloadStatus
import com.example.dl_all.domain.model.DownloadTask
import com.example.dl_all.ui.components.GlassCard
import com.example.dl_all.ui.components.PlatformBadge
import com.example.dl_all.ui.components.formatSize
import com.example.dl_all.ui.monitor.CliLogLine
import com.example.dl_all.ui.theme.DlAllTheme
import com.example.dl_all.ui.theme.TerminalBorder
import kotlin.math.roundToInt

private enum class DownloadFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed")
}

private val playfulEmptyMessages = listOf(
    "Nothing here, just a download page.",
    "Masih kosong, cobain dulu aja!",
    "Sepi banget... paste link dulu gih.",
    "Belum ada jejak unduhan di sini.",
    "No downloads yet. Copy, paste, done."
)

@Composable
fun DownloadsScreen(
    tasks: List<DownloadTask>,
    storageDisplayPath: String,
    onPause: (String) -> Unit,
    onResume: (String, Boolean) -> Unit,
    onRemove: (String) -> Unit,
    onOverrideAllWifi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DlAllTheme.colors
    var selectedFilter by remember { mutableStateOf(DownloadFilter.ALL) }
    var inspectedFailureTask by remember { mutableStateOf<DownloadTask?>(null) }

    // Randomly picked each time the Downloads screen enters composition with an empty list
    val randomEmptyMessage = remember { playfulEmptyMessages.random() }

    val filteredTasks = remember(tasks, selectedFilter) {
        when (selectedFilter) {
            DownloadFilter.ALL -> tasks
            DownloadFilter.ACTIVE -> tasks.filter { it.status == DownloadStatus.ACTIVE || it.status == DownloadStatus.QUEUED }
            DownloadFilter.PAUSED -> tasks.filter { it.status == DownloadStatus.PAUSED || it.status == DownloadStatus.WAITING_FOR_WIFI }
            DownloadFilter.COMPLETED -> tasks.filter { it.status == DownloadStatus.COMPLETED }
            DownloadFilter.FAILED -> tasks.filter { it.status == DownloadStatus.FAILED }
        }
    }

    val waitingForWifiCount = tasks.count { it.status == DownloadStatus.WAITING_FOR_WIFI }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = "Downloads",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (tasks.isEmpty()) "Saved to $storageDisplayPath" else "Queue, pause/resume & failure diagnostics",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        }

        // Completely clean playful empty state when there are no downloads at all
        if (tasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp, vertical = 64.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                        color = colors.glassSurface,
                        border = BorderStroke(1.dp, colors.glassBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = colors.accent.copy(alpha = 0.85f),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = randomEmptyMessage,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            }
            return
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Filter chips (shown only once downloads exist)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DownloadFilter.entries) { filter ->
                val selected = filter == selectedFilter
                FilterChip(
                    selected = selected,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label) },
                    shape = RoundedCornerShape(999.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accent.copy(alpha = 0.2f),
                        selectedLabelColor = colors.accent
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = colors.glassBorder,
                        selectedBorderColor = colors.accent
                    )
                )
            }
        }

        if (waitingForWifiCount > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                cornerRadius = 16.dp,
                strong = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = colors.accentTertiary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$waitingForWifiCount download(s) waiting for Wi-Fi",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                    TextButton(onClick = onOverrideAllWifi) {
                        Text("Use Data", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filteredTasks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No ${selectedFilter.label.lowercase()} downloads right now.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(items = filteredTasks, key = { it.id }) { task ->
                    DownloadTaskCard(
                        task = task,
                        storageDisplayPath = storageDisplayPath,
                        onPause = { onPause(task.id) },
                        onResume = { overrideWifi -> onResume(task.id, overrideWifi) },
                        onRemove = { onRemove(task.id) },
                        onInspectFailure = { inspectedFailureTask = task }
                    )
                }
            }
        }
    }

    inspectedFailureTask?.let { failedTask ->
        FailureDetailsDialog(
            task = failedTask,
            onRetry = {
                inspectedFailureTask = null
                onResume(failedTask.id, false)
            },
            onDismiss = { inspectedFailureTask = null }
        )
    }
}

@Composable
private fun DownloadTaskCard(
    task: DownloadTask,
    storageDisplayPath: String,
    onPause: () -> Unit,
    onResume: (Boolean) -> Unit,
    onRemove: () -> Unit,
    onInspectFailure: () -> Unit
) {
    val colors = DlAllTheme.colors
    val statusColor = when (task.status) {
        DownloadStatus.ACTIVE, DownloadStatus.QUEUED -> colors.accent
        DownloadStatus.PAUSED, DownloadStatus.WAITING_FOR_WIFI -> colors.accentTertiary
        DownloadStatus.COMPLETED -> colors.success
        DownloadStatus.FAILED -> colors.error
    }
    val statusText = when (task.status) {
        DownloadStatus.QUEUED -> "Queued"
        DownloadStatus.ACTIVE -> "Downloading"
        DownloadStatus.PAUSED -> "Paused"
        DownloadStatus.WAITING_FOR_WIFI -> "Waiting for Wi-Fi"
        DownloadStatus.COMPLETED -> "Completed"
        DownloadStatus.FAILED -> "Failed • Tap for reason"
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        onClick = if (task.status == DownloadStatus.FAILED) onInspectFailure else null
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlatformBadge(platform = task.mediaItem.platform, compact = true)
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${task.format.extension.uppercase()} • ${task.resolvedQualityLabel}",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove",
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = task.mediaItem.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (task.fallbackApplied) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Requested ${task.requestedQualityLabel} unavailable → auto-adjusted to ${task.resolvedQualityLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accentTertiary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (task.status != DownloadStatus.COMPLETED) {
                LinearProgressIndicator(
                    progress = { task.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = statusColor,
                    trackColor = colors.glassBorder.copy(alpha = 0.35f)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = when (task.status) {
                            DownloadStatus.COMPLETED -> Icons.Rounded.CheckCircle
                            DownloadStatus.FAILED -> Icons.Rounded.ErrorOutline
                            DownloadStatus.WAITING_FOR_WIFI -> Icons.Rounded.WifiOff
                            else -> Icons.Rounded.PlayArrow
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    val pct = (task.progress * 100).roundToInt()
                    val detail = when (task.status) {
                        DownloadStatus.ACTIVE -> "$pct% • ${formatSize(task.downloadedMb)}/${formatSize(task.totalMb)} MB • ${task.speedMbps} MB/s"
                        DownloadStatus.PAUSED -> "$pct% • ${formatSize(task.downloadedMb)}/${formatSize(task.totalMb)} MB"
                        DownloadStatus.COMPLETED -> "${formatSize(task.totalMb)} MB • $storageDisplayPath"
                        else -> statusText
                    }
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when (task.status) {
                    DownloadStatus.ACTIVE, DownloadStatus.QUEUED -> {
                        Surface(
                            onClick = onPause,
                            shape = CircleShape,
                            color = colors.accent.copy(alpha = 0.16f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = colors.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    DownloadStatus.PAUSED -> {
                        Surface(
                            onClick = { onResume(false) },
                            shape = CircleShape,
                            color = colors.accent.copy(alpha = 0.16f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = colors.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    DownloadStatus.WAITING_FOR_WIFI -> {
                        TextButton(onClick = { onResume(true) }) {
                            Text("Override", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                        }
                    }

                    DownloadStatus.FAILED -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                onClick = onInspectFailure,
                                shape = CircleShape,
                                color = colors.error.copy(alpha = 0.15f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Terminal, contentDescription = "Inspect Log", tint = colors.error, modifier = Modifier.size(16.dp))
                                }
                            }
                            Surface(
                                onClick = { onResume(false) },
                                shape = CircleShape,
                                color = colors.accent.copy(alpha = 0.16f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Retry", tint = colors.accent, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    DownloadStatus.COMPLETED -> Unit
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun FailureDetailsDialog(
    task: DownloadTask,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DlAllTheme.colors
    val clipboard = LocalClipboardManager.current
    var showAdvancedLog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.bgElevated,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = colors.error,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Download Failed",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = task.mediaItem.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = task.failureReason ?: "An unknown error interrupted this download.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
                if (!task.failureSuggestion.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = task.failureSuggestion,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = { showAdvancedLog = !showAdvancedLog },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showAdvancedLog) "Hide Advanced CLI Log" else "Advanced (Show CLI Log)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                AnimatedVisibility(
                    visible = showAdvancedLog,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .heightIn(max = 220.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.terminalBg,
                        border = BorderStroke(1.dp, TerminalBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recorded CLI Log",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accentTertiary
                                )
                                TextButton(
                                    onClick = {
                                        val dump = task.cliLogs.joinToString("\n") { "[${it.timestamp}] [${it.level.tag}] ${it.message}" }
                                        clipboard.setText(AnnotatedString(dump))
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(24.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            if (task.cliLogs.isEmpty()) {
                                Text(
                                    text = "No CLI log entries recorded for this task.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    task.cliLogs.forEach { entry ->
                                        CliLogLine(entry = entry)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = colors.textMuted)
            }
        },
        confirmButton = {
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry", color = if (colors.isDark) Color(0xFF061026) else Color.White)
            }
        }
    )
}
