package com.example.dl_all.ui.monitor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dl_all.domain.model.CliLogEntry
import com.example.dl_all.domain.model.CliLogLevel
import com.example.dl_all.domain.model.DownloadStatus
import com.example.dl_all.domain.model.DownloadTask
import com.example.dl_all.domain.model.Platform
import com.example.dl_all.ui.components.GlassCard
import com.example.dl_all.ui.components.PlatformBadge
import com.example.dl_all.ui.theme.DlAllTheme
import com.example.dl_all.ui.theme.MonoTextStyle
import com.example.dl_all.ui.theme.TerminalBorder
import com.example.dl_all.ui.theme.TerminalErr
import com.example.dl_all.ui.theme.TerminalOk
import com.example.dl_all.ui.theme.TerminalPrompt
import com.example.dl_all.ui.theme.TerminalText
import com.example.dl_all.ui.theme.TerminalWarn
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Suppress("DEPRECATION")
@Composable
fun CliMonitorScreen(
    detectedPlatform: Platform?,
    inspectStatus: String,
    isExtracting: Boolean,
    activeTasks: List<DownloadTask>,
    cliLogs: List<CliLogEntry>,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DlAllTheme.colors
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    val primaryActiveTask = activeTasks.firstOrNull { it.status == DownloadStatus.ACTIVE }
    val isBusy = isExtracting || primaryActiveTask != null

    // Lightweight CLI ASCII spinner frames
    val spinnerFrames = remember { listOf("|", "/", "-", "\\") }
    var frameIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(isBusy) {
        while (isBusy) {
            frameIndex = (frameIndex + 1) % spinnerFrames.size
            delay(140)
        }
    }

    LaunchedEffect(cliLogs.size) {
        if (cliLogs.isNotEmpty()) {
            listState.animateScrollToItem(cliLogs.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 104.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "CLI Monitor",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Live extractor & background worker stdout",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }

            Row {
                IconButton(
                    onClick = {
                        val raw = cliLogs.joinToString("\n") { "[${it.timestamp}] [${it.level.tag}] ${it.message}" }
                        clipboard.setText(AnnotatedString(raw))
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy Logs",
                        tint = colors.textMuted
                    )
                }
                IconButton(onClick = onClearLogs) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear Logs",
                        tint = colors.textMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Detected Platform Inspector card
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, strong = true) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isBusy) colors.accentTertiary else colors.success)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBusy) "[${spinnerFrames[frameIndex]}] RUNNING" else "[OK] IDLE",
                            style = MonoTextStyle.copy(fontWeight = FontWeight.Bold),
                            color = if (isBusy) colors.accent else colors.success
                        )
                    }
                    if (detectedPlatform != null) {
                        PlatformBadge(platform = detectedPlatform, compact = true)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = inspectStatus,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (primaryActiveTask != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val pct = (primaryActiveTask.progress * 100).roundToInt().coerceIn(0, 100)
                    val filled = pct / 5
                    val bar = "=".repeat(filled) + if (filled < 20) ">" + ".".repeat(19 - filled) else ""
                    Text(
                        text = "[$bar] ${pct.toString().padStart(3, ' ')}%  ${primaryActiveTask.speedMbps} MB/s  ETA ${primaryActiveTask.etaSeconds}s",
                        style = MonoTextStyle.copy(color = colors.accentTertiary, fontSize = 11.sp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Translucent dark terminal window
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(20.dp),
            color = colors.terminalBg,
            border = BorderStroke(1.dp, TerminalBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Terminal title bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.04f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFFB7185)))
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF93C5FD)))
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF34D399)))
                    }
                    Text(
                        text = "dl-all@android:~$ tail -f worker.log",
                        style = MonoTextStyle.copy(fontSize = 10.5.sp),
                        color = TerminalText.copy(alpha = 0.7f)
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(items = cliLogs, key = { it.id }) { entry ->
                        CliLogLine(entry = entry)
                    }
                    item {
                        Text(
                            text = if (isBusy) "$ _ ${spinnerFrames[frameIndex]}" else "$ awaiting next task_",
                            style = MonoTextStyle,
                            color = TerminalPrompt.copy(alpha = 0.85f),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CliLogLine(entry: CliLogEntry) {
    val levelColor = when (entry.level) {
        CliLogLevel.CMD -> TerminalPrompt
        CliLogLevel.OK -> TerminalOk
        CliLogLevel.WARN -> TerminalWarn
        CliLogLevel.ERROR -> TerminalErr
        CliLogLevel.PROGRESS -> Color(0xFF7DD3FC)
        CliLogLevel.INFO -> TerminalText.copy(alpha = 0.78f)
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "${entry.timestamp} ",
            style = MonoTextStyle.copy(fontSize = 10.5.sp),
            color = TerminalText.copy(alpha = 0.45f)
        )
        Text(
            text = "[${entry.level.tag}] ",
            style = MonoTextStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
            color = levelColor
        )
        Text(
            text = entry.message,
            style = MonoTextStyle.copy(fontSize = 11.sp),
            color = if (entry.level == CliLogLevel.ERROR) TerminalErr else TerminalText,
            modifier = Modifier.weight(1f)
        )
    }
}
