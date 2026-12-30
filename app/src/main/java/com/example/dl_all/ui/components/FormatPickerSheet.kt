package com.example.dl_all.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dl_all.domain.model.AudioQuality
import com.example.dl_all.domain.model.CreatorLabelType
import com.example.dl_all.domain.model.MediaFormat
import com.example.dl_all.domain.model.MediaItem
import com.example.dl_all.domain.model.VideoQuality
import com.example.dl_all.ui.theme.DlAllTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormatPickerSheet(
    item: MediaItem,
    defaultVideoQuality: VideoQuality,
    defaultAudioQuality: AudioQuality,
    storageDisplayPath: String,
    onSelectFormat: (MediaFormat) -> Unit,
    onDownloadNow: (MediaFormat) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DlAllTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bgElevated,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            // Standard metadata preview header (no mid-video frame extraction)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaThumbnailArtwork(
                    item = item,
                    modifier = Modifier.size(width = 104.dp, height = 84.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    PlatformBadge(platform = item.platform, compact = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (item.creator.labelType == CreatorLabelType.ARTIST) {
                                Icons.Rounded.MusicNote
                            } else {
                                Icons.Rounded.Person
                            },
                            contentDescription = null,
                            tint = if (item.creator.labelType == CreatorLabelType.ARTIST) colors.accentTertiary else colors.textMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${item.creator.labelType.label}: ${item.creator.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (item.isMusicDetected) Icons.Rounded.MusicNote else Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item.formattedDuration,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Select Format",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))

            val availableFormats = if (item.isImageOnly) {
                listOf(MediaFormat.IMAGE)
            } else if (!item.platform.supportsAudioExtract) {
                listOf(MediaFormat.MP4, MediaFormat.IMAGE)
            } else {
                listOf(MediaFormat.MP4, MediaFormat.MP3)
            }

            availableFormats.forEach { format ->
                val isSelected = item.selectedFormat == format
                val subtitle = when (format) {
                    MediaFormat.MP4 -> "Default ${defaultVideoQuality.label} • Est. ~${formatSize(item.estimatedVideoSizeMb)} MB"
                    MediaFormat.MP3 -> {
                        val qualityNote = if (defaultAudioQuality == AudioQuality.KBPS_320 && !item.availableAudio320) {
                            "320 kbps unavailable → auto 192 kbps"
                        } else {
                            "Default ${defaultAudioQuality.label}"
                        }
                        "$qualityNote • Est. ~${formatSize(item.estimatedAudioSizeMb)} MB"
                    }

                    MediaFormat.IMAGE -> "Original quality • Est. ~${formatSize(item.estimatedImageSizeMb)} MB"
                }

                val icon: ImageVector = when (format) {
                    MediaFormat.MP4 -> Icons.Rounded.Movie
                    MediaFormat.MP3 -> Icons.Rounded.AudioFile
                    MediaFormat.IMAGE -> Icons.Rounded.Image
                }

                Surface(
                    onClick = { onSelectFormat(format) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) colors.accent.copy(alpha = 0.16f) else colors.glassSurface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) colors.accent else colors.glassBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) colors.accent else colors.textMuted,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = format.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }

            if (defaultAudioQuality == AudioQuality.KBPS_320 && !item.isImageOnly && !item.availableAudio320) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = colors.accentTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "320 kbps tidak tersedia di sumber ini — MP3 otomatis turun ke 192 kbps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Summary card: Estimated Download Size + Save Location
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.glassSurface,
                border = BorderStroke(1.dp, colors.glassBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = storageDisplayPath,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "~${formatSize(item.activeEstimatedSizeMb)} MB",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Cancel + Confirm & Download buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(0.38f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.glassBorder)
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                }
                Button(
                    onClick = { onDownloadNow(item.selectedFormat) },
                    modifier = Modifier
                        .weight(0.62f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = if (colors.isDark) Color(0xFF061026) else Color.White
                    )
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Confirm & Download",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

fun formatSize(mb: Double): String = String.format(Locale.US, "%.1f", mb)
