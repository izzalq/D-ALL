package com.example.dl_all.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dl_all.domain.model.AudioQuality
import com.example.dl_all.domain.model.NetworkRule
import com.example.dl_all.domain.model.ThemeMode
import com.example.dl_all.domain.model.UserPreferences
import com.example.dl_all.domain.model.VideoQuality
import com.example.dl_all.ui.components.GlassCard
import com.example.dl_all.ui.theme.DlAllTheme

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    storageDisplayPath: String,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectVideoQuality: (VideoQuality) -> Unit,
    onSelectAudioQuality: (AudioQuality) -> Unit,
    onSelectNetworkRule: (NetworkRule) -> Unit,
    onRerunOnboarding: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DlAllTheme.colors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Theme, quality defaults & network rules",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }
        }

        // Theme Toggle (Dark / Light / System)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, strong = true) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Translucent deep-blue wave aesthetic in Dark & Light modes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = preferences.themeMode == mode
                            val icon = when (mode) {
                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                            }
                            Surface(
                                onClick = { onSelectTheme(mode) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.accent else colors.glassSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.accent else colors.glassBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = mode.label,
                                        tint = if (selected) {
                                            if (colors.isDark) Color(0xFF061026) else Color.White
                                        } else {
                                            colors.textMuted
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            if (colors.isDark) Color(0xFF061026) else Color.White
                                        } else {
                                            colors.textPrimary
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Default Video Quality
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VideoSettings, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Default Video Quality (MP4)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoQuality.entries.forEach { quality ->
                            val selected = preferences.defaultVideoQuality == quality
                            Surface(
                                onClick = { onSelectVideoQuality(quality) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.accent.copy(alpha = 0.2f) else Color.Transparent,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.accent else colors.glassBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = quality.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) colors.accent else colors.textPrimary
                                    )
                                    if (quality == VideoQuality.P720) {
                                        Text("Default", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Default Audio Quality
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = colors.accentSecondary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Default Audio Quality (MP3)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AudioQuality.entries.forEach { quality ->
                            val selected = preferences.defaultAudioQuality == quality
                            Surface(
                                onClick = { onSelectAudioQuality(quality) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.accentSecondary.copy(alpha = 0.2f) else Color.Transparent,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) colors.accentSecondary else colors.glassBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = quality.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) colors.accentSecondary else colors.textPrimary
                                    )
                                    if (quality == AudioQuality.KBPS_192) {
                                        Text("Default", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "320 kbps: Jika tersedia; jika tidak, otomatis turun ke 192 kbps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }
        }

        // Network Rules
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Network Rules", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    NetworkRule.entries.forEach { rule ->
                        val selected = preferences.networkRule == rule
                        Surface(
                            onClick = { onSelectNetworkRule(rule) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.accent.copy(alpha = 0.16f) else Color.Transparent,
                            border = BorderStroke(1.dp, if (selected) colors.accent else colors.glassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (rule == NetworkRule.WIFI_ONLY) Icons.Rounded.Wifi else Icons.Rounded.SignalCellularAlt,
                                    contentDescription = null,
                                    tint = if (selected) colors.accent else colors.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rule.label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text(rule.description, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Storage & Engine Abstraction Info
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = colors.accentTertiary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Save Location", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(storageDisplayPath, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = colors.accentTertiary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Media Engine Adapter", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("MediaExtractor / MediaConverter ready for yt-dlp & FFmpeg plugin", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                        }
                    }
                    OutlinedButton(
                        onClick = onRerunOnboarding,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.glassBorder)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Replay First-Time Onboarding")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
