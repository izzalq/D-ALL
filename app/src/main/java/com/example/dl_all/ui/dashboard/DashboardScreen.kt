package com.example.dl_all.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dl_all.domain.model.CreatorLabelType
import com.example.dl_all.domain.model.MediaItem
import com.example.dl_all.domain.model.Platform
import com.example.dl_all.ui.components.GlassCard
import com.example.dl_all.ui.components.MediaThumbnailArtwork
import com.example.dl_all.ui.components.PlatformBadge
import com.example.dl_all.ui.components.WaveHeaderContainer
import com.example.dl_all.ui.components.formatSize
import com.example.dl_all.ui.theme.DlAllTheme

@Suppress("DEPRECATION")
@Composable
fun DashboardScreen(
    urlInput: String,
    detectedPlatform: Platform?,
    validationError: String?,
    isExtracting: Boolean,
    mediaQueue: List<MediaItem>,
    unreadNotifications: Int,
    showCellularPrompt: Boolean,
    onUrlChange: (String) -> Unit,
    onPasteAndDetect: (String) -> Unit,
    onSubmitUrl: () -> Unit,
    onClearAll: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onDownloadAll: () -> Unit,
    onDownloadAllCellularOverride: () -> Unit,
    onDismissCellularPrompt: () -> Unit,
    onMediaCardClick: (MediaItem) -> Unit,
    onQuickDownloadItem: (MediaItem) -> Unit,
    onRemoveItem: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DlAllTheme.colors
    val clipboard = LocalClipboardManager.current

    // Strictly enforce Multiple-Item Flow: banner + 2-column grid ONLY when > 1 item.
    val showMultipleFlow = mediaQueue.size > 1
    val totalSizeMb = mediaQueue.sumOf { it.activeEstimatedSizeMb }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Translucent Wave Gradient Header
        item(span = { GridItemSpan(2) }) {
            WaveHeaderContainer(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    // Top bar: Settings (sliders icon) + Notifications (bell icon)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenSettings,
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                            color = colors.glassSurfaceStrong.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, colors.glassBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Settings",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenNotifications,
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                            color = colors.glassSurfaceStrong.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, colors.glassBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (unreadNotifications > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(colors.error)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Concise static action hook
                    Text(
                        text = "Mau download apa?",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Paste link, beres.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textMuted
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Prominent rounded input bar: "Paste link here"
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = onUrlChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = "Paste link here",
                                color = colors.textMuted.copy(alpha = 0.8f)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.accent
                            )
                        },
                        trailingIcon = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                if (isExtracting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.accent
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                } else if (urlInput.isNotBlank() || showMultipleFlow) {
                                    // Quick clear (X) button resets Dashboard back to clean empty state
                                    IconButton(
                                        onClick = onClearAll,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear link & reset",
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (urlInput.isNotBlank()) {
                                        Surface(
                                            onClick = onSubmitUrl,
                                            shape = CircleShape,
                                            color = colors.accent,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = "Detect & Preview",
                                                    tint = if (colors.isDark) Color(0xFF061026) else Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        onClick = {
                                            val pasted = clipboard.getText()?.text
                                            if (!pasted.isNullOrBlank()) {
                                                onPasteAndDetect(pasted)
                                            }
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.accent.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentPaste,
                                                contentDescription = "Paste",
                                                tint = colors.accent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Paste",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.accent
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmitUrl() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.glassSurfaceStrong,
                            unfocusedContainerColor = colors.glassSurfaceStrong.copy(alpha = 0.9f),
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.glassBorder,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.accent
                        )
                    )

                    // Instant detected platform badge or validation error
                    AnimatedVisibility(
                        visible = detectedPlatform != null || validationError != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, start = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (validationError != null) {
                                Text(
                                    text = validationError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.error,
                                    modifier = Modifier.weight(1f)
                                )
                            } else if (detectedPlatform != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PlatformBadge(platform = detectedPlatform, compact = false)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isExtracting) "Inspecting link..." else "Source detected automatically",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }

        // Inline Wi-Fi Only Cellular Prompt
        if (showCellularPrompt) {
            item(span = { GridItemSpan(2) }) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    cornerRadius = 18.dp,
                    strong = true
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = colors.accentTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "You're on Cellular Data (Wi-Fi Only is ON)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Downloads will pause automatically until Wi-Fi is available, or you can override now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onDismissCellularPrompt,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.glassBorder)
                            ) {
                                Text("Wait for Wi-Fi", style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = onDownloadAllCellularOverride,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                            ) {
                                Text("Download Now", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        if (showMultipleFlow) {
            // Multiple-Item Flow ONLY: "Download All?" batch banner + 2-column grid
            item(span = { GridItemSpan(2) }) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp),
                    cornerRadius = 22.dp,
                    strong = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Download All?",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Total files: ${mediaQueue.size}  •  Total Size: ${formatSize(totalSizeMb)} MB",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onDownloadAll,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = if (colors.isDark) Color(0xFF061026) else Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download All", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Detected Items (${mediaQueue.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Tap card to confirm individually",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }

            itemsIndexed(
                items = mediaQueue,
                key = { _, item -> item.id }
            ) { index, item ->
                val startPad = if (index % 2 == 0) 16.dp else 0.dp
                val endPad = if (index % 2 == 1) 16.dp else 0.dp
                MediaGridCard(
                    item = item,
                    onClick = { onMediaCardClick(item) },
                    onDownloadClick = { onQuickDownloadItem(item) },
                    onRemoveClick = { onRemoveItem(item) },
                    modifier = Modifier.padding(start = startPad, end = endPad)
                )
            }
        } else {
            // Default / Clean Empty State (no banner, no placeholder cards)
            item(span = { GridItemSpan(2) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 72.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        modifier = Modifier.size(56.dp),
                        shape = CircleShape,
                        color = colors.glassSurface,
                        border = BorderStroke(1.dp, colors.glassBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = colors.accent.copy(alpha = 0.85f),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Paste a link to start",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Single links open a quick confirmation sheet. Carousels, slides, and playlists appear here as a batch grid.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaGridCard(
    item: MediaItem,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DlAllTheme.colors
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box {
                MediaThumbnailArtwork(
                    item = item,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.18f)
                )
                Surface(
                    onClick = onRemoveClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp),
                    shape = CircleShape,
                    color = Color(0x99060B18)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "${item.creator.labelType.label}: ${item.creator.name}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${formatSize(item.activeEstimatedSizeMb)} MB",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent
                )
                TextButton(
                    onClick = onDownloadClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download",
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = item.selectedFormat.extension.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent
                    )
                }
            }
        }
    }
}
