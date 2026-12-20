package com.agon.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.data.BackgroundRendererMode
import com.agon.app.data.LyricSettings
import com.agon.app.data.LyricTrack
import com.agon.app.data.PaletteColors
import com.agon.app.data.SampleTracks
import com.agon.app.ui.theme.AmllBorderSubtle
import com.agon.app.ui.theme.AmllCardDark
import com.agon.app.ui.theme.AmllCardElevated
import com.agon.app.ui.theme.AmllControlThumbBg
import com.agon.app.ui.theme.AmllMutedForeground
import com.agon.app.ui.theme.AmllPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndLyricsSheet(
    tracks: List<LyricTrack>,
    currentTrack: LyricTrack,
    extractedPalette: PaletteColors,
    settings: LyricSettings,
    importStatusMessage: String?,
    onSelectTrack: (LyricTrack) -> Unit,
    onImportLyricsText: (String) -> Unit,
    onOpenLyricsFile: () -> Unit,
    onUpdateSettings: (LyricSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    var pasteText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF2151519),
        contentColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 10.dp)
                    .width(44.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AmllControlThumbBg),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            // Segmented section switcher inside the sheet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF222228))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val tabs = listOf(
                    Triple(0, "Lyrics", Icons.Rounded.Lyrics),
                    Triple(1, "Background", Icons.Rounded.Palette),
                    Triple(2, "Typography", Icons.Rounded.TextFields),
                )
                tabs.forEach { (idx, label, icon) ->
                    val active = selectedTab == idx
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) Color(0xFF34343E) else Color.Transparent)
                            .clickable { selectedTab = idx }
                            .padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (active) Color.White else AmllMutedForeground,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = label,
                            color = if (active) Color.White else AmllMutedForeground,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (selectedTab) {
                    0 -> LyricsTabContent(
                        tracks = tracks,
                        currentTrack = currentTrack,
                        pasteText = pasteText,
                        importStatusMessage = importStatusMessage,
                        onPasteTextChange = { pasteText = it },
                        onSelectTrack = {
                            onSelectTrack(it)
                            onDismiss()
                        },
                        onImportText = {
                            if (pasteText.isNotBlank()) {
                                onImportLyricsText(pasteText)
                                pasteText = ""
                            }
                        },
                        onOpenFile = onOpenLyricsFile,
                    )

                    1 -> BackgroundTabContent(
                        settings = settings,
                        extractedPalette = extractedPalette,
                        onUpdateSettings = onUpdateSettings,
                    )

                    2 -> TypographyTabContent(
                        settings = settings,
                        onUpdateSettings = onUpdateSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsTabContent(
    tracks: List<LyricTrack>,
    currentTrack: LyricTrack,
    pasteText: String,
    importStatusMessage: String?,
    onPasteTextChange: (String) -> Unit,
    onSelectTrack: (LyricTrack) -> Unit,
    onImportText: () -> Unit,
    onOpenFile: () -> Unit,
) {
    Text(
        text = "BUILT-IN LYRIC SHOWCASES",
        color = AmllMutedForeground,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tracks.forEach { track ->
            val selected = track.id == currentTrack.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) Color(0xFF2B2B36) else AmllCardDark)
                    .border(
                        width = 1.dp,
                        color = if (selected) Color(0x44FFFFFF) else AmllBorderSubtle,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .clickable { onSelectTrack(track) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (track.coverResId != null) {
                    Image(
                        painter = painterResource(track.coverResId),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(9.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(track.fallbackPalette.c0), Color(track.fallbackPalette.c2)),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${track.artist} · ${track.lines.size} lines",
                        color = AmllMutedForeground,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Current",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }

    HorizontalDivider(color = AmllBorderSubtle)

    Text(
        text = "IMPORT LRC / ENHANCED LRC / TTML / TEXT",
        color = AmllMutedForeground,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
    )

    OutlinedTextField(
        value = pasteText,
        onValueChange = onPasteTextChange,
        placeholder = {
            Text(
                text = "[00:04.50]<00:04.50>Paste <00:05.10>word-timed <00:05.80>LRC or TTML...",
                color = AmllMutedForeground.copy(alpha = 0.7f),
                fontSize = 13.sp,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0x66FFFFFF),
            unfocusedBorderColor = AmllBorderSubtle,
            focusedContainerColor = Color(0xFF1E1E24),
            unfocusedContainerColor = Color(0xFF1A1A20),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = AmllPrimary,
        ),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = onOpenFile,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = SolidColor(Color(0x33FFFFFF))),
        ) {
            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
            Spacer(Modifier.width(6.dp))
            Text("Load File", color = Color.White, fontSize = 13.sp)
        }
        Button(
            onClick = onImportText,
            enabled = pasteText.isNotBlank(),
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AmllPrimary,
                contentColor = Color.White,
                disabledContainerColor = Color(0xFF32323A),
                disabledContentColor = AmllMutedForeground,
            ),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Display", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    if (!importStatusMessage.isNullOrBlank()) {
        Text(
            text = importStatusMessage,
            color = Color(0xFFB8E2C8),
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun BackgroundTabContent(
    settings: LyricSettings,
    extractedPalette: PaletteColors,
    onUpdateSettings: (LyricSettings) -> Unit,
) {
    Text(
        text = "AMLL SHADER RENDERER",
        color = AmllMutedForeground,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BackgroundRendererMode.entries.forEach { mode ->
            val selected = settings.rendererMode == mode
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) Color(0xFF31313D) else AmllCardDark)
                    .border(
                        1.dp,
                        if (selected) Color(0x55FFFFFF) else AmllBorderSubtle,
                        RoundedCornerShape(12.dp),
                    )
                    .clickable { onUpdateSettings(settings.copy(rendererMode = mode)) }
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = mode.label,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }

    Text(
        text = settings.rendererMode.subtitle,
        color = AmllMutedForeground,
        fontSize = 12.sp,
    )

    HorizontalDivider(color = AmllBorderSubtle)

    Text(
        text = "OKLAB 4-CORNER PALETTE",
        color = AmllMutedForeground,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SampleTracks.palettePresets.forEach { preset ->
            val previewColors = if (preset.id == "album") extractedPalette else preset.colors
            val selected = settings.selectedPalettePresetId == preset.id
            Column(
                modifier = Modifier
                    .width(92.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) Color(0xFF2D2D38) else AmllCardDark)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) Color.White else AmllBorderSubtle,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable {
                        onUpdateSettings(settings.copy(selectedPalettePresetId = preset.id))
                    }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(previewColors.c0),
                                    Color(previewColors.c1),
                                    Color(previewColors.c2),
                                    Color(previewColors.c3),
                                ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(Color(0x88000000), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = preset.name,
                    color = Color.White,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    val activeColors = if (settings.selectedPalettePresetId == "album") {
        extractedPalette
    } else {
        SampleTracks.palettePresets.firstOrNull { it.id == settings.selectedPalettePresetId }?.colors
            ?: extractedPalette
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        activeColors.toIntList().forEachIndexed { idx, argb ->
            val hex = String.format("#%06X", argb and 0x00FFFFFF)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AmllCardDark)
                    .border(1.dp, AmllBorderSubtle, RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color(argb), CircleShape)
                        .border(0.5.dp, Color(0x44FFFFFF), CircleShape),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = hex,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }

    HorizontalDivider(color = AmllBorderSubtle)

    SettingSliderRow(
        title = "Flow Speed",
        valueText = String.format("%.2fx", settings.flowSpeed),
        value = settings.flowSpeed,
        range = 0.2f..2.5f,
        onValueChange = { onUpdateSettings(settings.copy(flowSpeed = it)) },
    )

    SettingToggleRow(
        title = "Screen-Space Dithering",
        subtitle = "Interleaved gradient noise removes banding",
        checked = settings.enableDithering,
        onCheckedChange = { onUpdateSettings(settings.copy(enableDithering = it)) },
    )

    if (settings.rendererMode == BackgroundRendererMode.ISOLATION) {
        SettingToggleRow(
            title = "Light Wave Modulation",
            subtitle = "Subtle OkLab lightness wave ripple",
            checked = settings.enableLightWave,
            onCheckedChange = { onUpdateSettings(settings.copy(enableLightWave = it)) },
        )
    }

    if (settings.rendererMode == BackgroundRendererMode.TITANIUM) {
        SettingSliderRow(
            title = "Sand Grain",
            valueText = "${(settings.titaniumGrain * 100).toInt()}%",
            value = settings.titaniumGrain,
            range = 0f..1f,
            onValueChange = { onUpdateSettings(settings.copy(titaniumGrain = it)) },
        )
        SettingSliderRow(
            title = "Sparkle Glint",
            valueText = "${(settings.titaniumSparkle * 100).toInt()}%",
            value = settings.titaniumSparkle,
            range = 0f..1f,
            onValueChange = { onUpdateSettings(settings.copy(titaniumSparkle = it)) },
        )
        SettingSliderRow(
            title = "Sheen",
            valueText = "${(settings.titaniumSheen * 100).toInt()}%",
            value = settings.titaniumSheen,
            range = 0f..1f,
            onValueChange = { onUpdateSettings(settings.copy(titaniumSheen = it)) },
        )
        SettingSliderRow(
            title = "Metalness",
            valueText = "${(settings.titaniumMetalness * 100).toInt()}%",
            value = settings.titaniumMetalness,
            range = 0f..1f,
            onValueChange = { onUpdateSettings(settings.copy(titaniumMetalness = it)) },
        )
    }
}

@Composable
private fun TypographyTabContent(
    settings: LyricSettings,
    onUpdateSettings: (LyricSettings) -> Unit,
) {
    SettingSliderRow(
        title = "Lyric Font Size",
        valueText = "${settings.fontSizeSp.toInt()}sp",
        value = settings.fontSizeSp,
        range = 22f..40f,
        onValueChange = { onUpdateSettings(settings.copy(fontSizeSp = it)) },
    )
    SettingSliderRow(
        title = "Word Fade Width",
        valueText = String.format("%.2f em", settings.wordFadeWidth),
        value = settings.wordFadeWidth,
        range = 0.1f..1.4f,
        onValueChange = { onUpdateSettings(settings.copy(wordFadeWidth = it)) },
    )
    SettingSliderRow(
        title = "Vertical Align Position",
        valueText = "${(settings.alignPosition * 100).toInt()}%",
        value = settings.alignPosition,
        range = 0.20f..0.55f,
        onValueChange = { onUpdateSettings(settings.copy(alignPosition = it)) },
    )

    HorizontalDivider(color = AmllBorderSubtle)

    SettingToggleRow(
        title = "Depth-of-Field Blur",
        subtitle = "Gradually blur lines away from focal line",
        checked = settings.enableBlur,
        onCheckedChange = { onUpdateSettings(settings.copy(enableBlur = it)) },
    )
    SettingToggleRow(
        title = "Inactive Line Scale",
        subtitle = "Scale resting lines to 97% like AMLL",
        checked = settings.enableScale,
        onCheckedChange = { onUpdateSettings(settings.copy(enableScale = it)) },
    )
    SettingToggleRow(
        title = "Spring Scroll Physics",
        subtitle = "Analytical damped oscillator stagger",
        checked = settings.enableSpring,
        onCheckedChange = { onUpdateSettings(settings.copy(enableSpring = it)) },
    )
    SettingToggleRow(
        title = "Show Translation",
        subtitle = "Display translated sub-line at 0.5x scale",
        checked = settings.showTranslation,
        onCheckedChange = { onUpdateSettings(settings.copy(showTranslation = it)) },
    )
    SettingToggleRow(
        title = "Show Romanization",
        subtitle = "Display phonetic reading below translation",
        checked = settings.showRomanization,
        onCheckedChange = { onUpdateSettings(settings.copy(showRomanization = it)) },
    )
    SettingToggleRow(
        title = "Hide Passed Lines",
        subtitle = "Fade out completed lines during playback",
        checked = settings.hidePassedLines,
        onCheckedChange = { onUpdateSettings(settings.copy(hidePassedLines = it)) },
    )
    SettingToggleRow(
        title = "Postposition Background Vocals",
        subtitle = "Always place echo vocals below main line",
        checked = settings.alwaysPostpositionBg,
        onCheckedChange = { onUpdateSettings(settings.copy(alwaysPostpositionBg = it)) },
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AmllCardDark)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = AmllMutedForeground, fontSize = 12.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AmllPrimary,
                uncheckedThumbColor = Color(0xFFB4B4BC),
                uncheckedTrackColor = AmllCardElevated,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun SettingSliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AmllCardDark)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = valueText, color = AmllMutedForeground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color(0x33FFFFFF),
            ),
        )
    }
}
