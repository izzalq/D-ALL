package com.example.dl_all.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dl_all.domain.model.MediaItem
import com.example.dl_all.domain.model.Platform
import com.example.dl_all.ui.theme.DlAllTheme

@Composable
fun PlatformBadge(
    platform: Platform,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = DlAllTheme.colors
    val dotColor = Color(platform.accentColorHex)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = colors.glassSurfaceStrong.copy(alpha = if (colors.isDark) 0.9f else 0.95f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 4.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 6.dp else 7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(if (compact) 5.dp else 6.dp))
            Text(
                text = if (compact) platform.shortCode else platform.displayName,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 10.sp else 11.sp
                ),
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}

/**
 * Lightweight procedural media thumbnail artwork drawn with Compose Canvas (zero bundled images).
 */
@Composable
fun MediaThumbnailArtwork(
    item: MediaItem,
    modifier: Modifier = Modifier
) {
    val platformAccent = Color(item.platform.accentColorHex)
    val baseA = when (item.thumbnailSeed % 3) {
        0 -> Color(0xFF0E2A5C)
        1 -> Color(0xFF1E1B4B)
        else -> Color(0xFF0C3B5E)
    }
    val baseB = when (item.thumbnailSeed % 3) {
        0 -> Color(0xFF1D4ED8)
        1 -> Color(0xFF3730A3)
        else -> Color(0xFF0284C7)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(baseA, baseB.copy(alpha = 0.85f), platformAccent.copy(alpha = 0.55f))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = size.minDimension * 0.48f,
                center = Offset(size.width * 0.82f, size.height * 0.2f)
            )
            drawCircle(
                color = platformAccent.copy(alpha = 0.22f),
                radius = size.minDimension * 0.36f,
                center = Offset(size.width * 0.18f, size.height * 0.85f)
            )
        }

        // Top-left platform pill
        PlatformBadge(
            platform = item.platform,
            compact = true,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        )

        // Center glyph
        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .size(38.dp),
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.38f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = when {
                        item.isImageOnly -> Icons.Rounded.Image
                        item.isMusicDetected -> Icons.Rounded.MusicNote
                        else -> Icons.Rounded.PlayArrow
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Bottom-right duration / ♪ badge
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
            shape = RoundedCornerShape(8.dp),
            color = Color(0xBB060B18)
        ) {
            Text(
                text = item.formattedDuration,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }

        // Bottom-left tiny format indicator
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xBB1D4ED8)
            ) {
                Text(
                    text = item.selectedFormat.extension.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}
