package com.example.dl_all.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.dl_all.domain.model.AudioQuality
import com.example.dl_all.domain.model.NetworkRule
import com.example.dl_all.domain.model.Platform
import com.example.dl_all.domain.model.ThemeMode
import com.example.dl_all.domain.model.VideoQuality
import com.example.dl_all.ui.components.AnimatedWaveBackdrop
import com.example.dl_all.ui.components.GlassCard
import com.example.dl_all.ui.components.PlatformBadge
import com.example.dl_all.ui.theme.DlAllAppTheme
import com.example.dl_all.ui.theme.DlAllTheme
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    initialVideoQuality: VideoQuality = VideoQuality.P720,
    initialAudioQuality: AudioQuality = AudioQuality.KBPS_192,
    initialNetworkRule: NetworkRule = NetworkRule.WIFI_ONLY,
    initialAdvancedOpen: Boolean = false,
    onFinish: (VideoQuality, AudioQuality, NetworkRule, Boolean) -> Unit
) {
    val colors = DlAllTheme.colors
    var currentPage by remember { mutableIntStateOf(0) }
    var selectedVideo by remember { mutableStateOf(initialVideoQuality) }
    var selectedAudio by remember { mutableStateOf(initialAudioQuality) }
    var selectedNetwork by remember { mutableStateOf(initialNetworkRule) }
    // Smart Sync Rule: shared state so enabling/opening Advanced Option on Page 2
    // automatically opens/syncs it as active on Page 3.
    var advancedOptionOpen by remember { mutableStateOf(initialAdvancedOpen) }

    AnimatedWaveBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar with Back + Step indicator dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (currentPage > 0) {
                    IconButton(onClick = { currentPage -= 1 }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { index ->
                        val active = index == currentPage
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 28.dp else 8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) colors.accent else colors.textMuted.copy(alpha = 0.35f)
                                )
                        )
                    }
                }

                Text(
                    text = "${currentPage + 1}/3",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }

            // Animated separated portrait pages
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = currentPage,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally(tween(300)) { it / 2 } + fadeIn(tween(260))) togetherWith
                                (slideOutHorizontally(tween(260)) { -it / 3 } + fadeOut(tween(180)))
                        } else {
                            (slideInHorizontally(tween(300)) { -it / 2 } + fadeIn(tween(260))) togetherWith
                                (slideOutHorizontally(tween(260)) { it / 3 } + fadeOut(tween(180)))
                        }
                    },
                    label = "onboardingStep"
                ) { page ->
                    when (page) {
                        0 -> OnboardingIntroPage()
                        1 -> OnboardingVideoPage(
                            selectedQuality = selectedVideo,
                            advancedOpen = advancedOptionOpen,
                            selectedNetwork = selectedNetwork,
                            onSelectQuality = { selectedVideo = it },
                            onToggleAdvanced = { advancedOptionOpen = it },
                            onSelectNetwork = { selectedNetwork = it }
                        )

                        else -> OnboardingAudioPage(
                            selectedQuality = selectedAudio,
                            advancedOpen = advancedOptionOpen,
                            selectedNetwork = selectedNetwork,
                            onSelectQuality = { selectedAudio = it },
                            onToggleAdvanced = { advancedOptionOpen = it },
                            onSelectNetwork = { selectedNetwork = it }
                        )
                    }
                }
            }

            // Primary bottom action
            Button(
                onClick = {
                    if (currentPage < 2) {
                        currentPage += 1
                    } else {
                        onFinish(selectedVideo, selectedAudio, selectedNetwork, advancedOptionOpen)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = if (colors.isDark) Color(0xFF061026) else Color.White
                )
            ) {
                Text(
                    text = when (currentPage) {
                        0 -> "Mulai Setup"
                        1 -> "Lanjut ke Kualitas Audio"
                        else -> "Selesai & Masuk Dashboard"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingIntroPage() {
    val colors = DlAllTheme.colors
    val supportedPlatforms = listOf(
        Platform.YOUTUBE,
        Platform.INSTAGRAM,
        Platform.FACEBOOK,
        Platform.X,
        Platform.THREADS,
        Platform.PINTEREST,
        Platform.TIKTOK,
        Platform.SNACKVIDEO,
        Platform.REDDIT
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CopyPasteIllustration()
        Spacer(modifier = Modifier.height(26.dp))

        Text(
            text = "DL-ALL",
            style = MaterialTheme.typography.displaySmall,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "One Link. Zero Friction.",
            style = MaterialTheme.typography.titleMedium,
            color = colors.accent
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Cukup copy-paste link dari mana saja, aplikasi otomatis mendeteksi sumbernya dan mengunduh video/audio/foto tanpa ribet.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Supported Public Platforms",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    supportedPlatforms.forEach { platform ->
                        PlatformBadge(platform = platform)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Public sources only — no DRM services like Spotify.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun CopyPasteIllustration() {
    val colors = DlAllTheme.colors
    val infinite = rememberInfiniteTransition(label = "copyPaste")
    val pulse by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "floatY"
    )

    GlassCard(
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .height(132.dp),
        cornerRadius = 28.dp,
        strong = true
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            colors.wave1.copy(alpha = 0.35f),
                            colors.wave2.copy(alpha = 0.35f)
                        )
                    )
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IllustrationNode(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Copy",
                    modifier = Modifier.offset { IntOffset(0, pulse.roundToInt()) }
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(colors.accent.copy(alpha = 0.2f), colors.accent, colors.accentSecondary)
                            )
                        )
                )
                IllustrationNode(
                    icon = Icons.Rounded.ContentPaste,
                    label = "Paste",
                    highlight = true,
                    modifier = Modifier.offset { IntOffset(0, (-pulse).roundToInt()) }
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(colors.accentSecondary, colors.success)
                            )
                        )
                )
                IllustrationNode(
                    icon = Icons.Rounded.DownloadDone,
                    label = "Saved",
                    modifier = Modifier.offset { IntOffset(0, pulse.roundToInt()) }
                )
            }
        }
    }
}

@Composable
private fun IllustrationNode(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val colors = DlAllTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(52.dp),
            shape = CircleShape,
            color = if (highlight) colors.accent else colors.glassSurfaceStrong,
            border = BorderStroke(1.dp, if (highlight) colors.accent else colors.glassBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (highlight) {
                        if (colors.isDark) Color(0xFF061026) else Color.White
                    } else {
                        colors.textPrimary
                    },
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun OnboardingVideoPage(
    selectedQuality: VideoQuality,
    advancedOpen: Boolean,
    selectedNetwork: NetworkRule,
    onSelectQuality: (VideoQuality) -> Unit,
    onToggleAdvanced: (Boolean) -> Unit,
    onSelectNetwork: (NetworkRule) -> Unit
) {
    val colors = DlAllTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 18.dp, bottom = 16.dp)
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(18.dp),
            color = colors.accent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.VideoSettings, contentDescription = null, tint = colors.accent, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Default Video Quality",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Pilih resolusi default untuk download MP4. Kamu tetap bisa mengubahnya kapan saja di Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted
        )
        Spacer(modifier = Modifier.height(20.dp))

        VideoQuality.entries.forEach { quality ->
            val badge = if (quality == VideoQuality.P720) "Default" else null
            val subtitle = when (quality) {
                VideoQuality.P480 -> "Hemat kuota & penyimpanan (~6.5 MB/menit)"
                VideoQuality.P720 -> "Seimbang, jernih & cepat (~12 MB/menit)"
                VideoQuality.P1080 -> "Full HD paling tajam (~22 MB/menit)"
            }
            SelectableOptionCard(
                title = quality.label,
                subtitle = subtitle,
                badge = badge,
                selected = selectedQuality == quality,
                onClick = { onSelectQuality(quality) }
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))
        AdvancedNetworkSection(
            expanded = advancedOpen,
            selectedNetwork = selectedNetwork,
            syncedHint = null,
            onToggleExpanded = onToggleAdvanced,
            onSelectNetwork = onSelectNetwork
        )
    }
}

@Composable
private fun OnboardingAudioPage(
    selectedQuality: AudioQuality,
    advancedOpen: Boolean,
    selectedNetwork: NetworkRule,
    onSelectQuality: (AudioQuality) -> Unit,
    onToggleAdvanced: (Boolean) -> Unit,
    onSelectNetwork: (NetworkRule) -> Unit
) {
    val colors = DlAllTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 18.dp, bottom = 16.dp)
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(18.dp),
            color = colors.accentSecondary.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, colors.accentSecondary.copy(alpha = 0.4f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = colors.accentSecondary, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Default Audio Quality",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Pilih bitrate default untuk ekstraksi MP3. Jika sumber tidak mendukung 320 kbps, sistem otomatis menyesuaikan.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted
        )
        Spacer(modifier = Modifier.height(20.dp))

        AudioQuality.entries.forEach { quality ->
            val badge = if (quality == AudioQuality.KBPS_192) "Default" else null
            val subtitle = when (quality) {
                AudioQuality.KBPS_128 -> "Ukuran ringan (~1.0 MB/menit)"
                AudioQuality.KBPS_192 -> "Kualitas optimal untuk musik & podcast (~1.4 MB/menit)"
                AudioQuality.KBPS_320 -> "Jika tersedia; jika tidak, otomatis turun ke 192 kbps"
            }
            SelectableOptionCard(
                title = quality.label,
                subtitle = subtitle,
                badge = badge,
                selected = selectedQuality == quality,
                onClick = { onSelectQuality(quality) }
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))
        AdvancedNetworkSection(
            expanded = advancedOpen,
            selectedNetwork = selectedNetwork,
            syncedHint = if (advancedOpen) "Synced with Video Quality settings" else null,
            onToggleExpanded = onToggleAdvanced,
            onSelectNetwork = onSelectNetwork
        )
    }
}

@Composable
private fun SelectableOptionCard(
    title: String,
    subtitle: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = DlAllTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) colors.accent.copy(alpha = 0.16f) else colors.glassSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colors.accent else colors.glassBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) colors.accent else colors.textMuted,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    if (badge != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.accent.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
        }
    }
}

@Composable
private fun AdvancedNetworkSection(
    expanded: Boolean,
    selectedNetwork: NetworkRule,
    syncedHint: String?,
    onToggleExpanded: (Boolean) -> Unit,
    onSelectNetwork: (NetworkRule) -> Unit
) {
    val colors = DlAllTheme.colors
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpanded(!expanded) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = colors.accentTertiary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Advanced Option",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = syncedHint ?: "Network rules (Wi-Fi Only vs Cellular Data)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (syncedHint != null) colors.accent else colors.textMuted
                    )
                }
                Switch(
                    checked = expanded,
                    onCheckedChange = onToggleExpanded,
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.textMuted
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NetworkRule.entries.forEach { rule ->
                        val active = rule == selectedNetwork
                        Surface(
                            onClick = { onSelectNetwork(rule) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) colors.accent.copy(alpha = 0.16f) else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (active) colors.accent else colors.glassBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (rule == NetworkRule.WIFI_ONLY) Icons.Rounded.Wifi else Icons.Rounded.SignalCellularAlt,
                                    contentDescription = null,
                                    tint = if (active) colors.accent else colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = rule.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted
                                    )
                                }
                                Icon(
                                    imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (active) colors.accent else colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingDarkPreview() {
    DlAllAppTheme(ThemeMode.DARK) {
        OnboardingScreen(onFinish = { _, _, _, _ -> })
    }
}
