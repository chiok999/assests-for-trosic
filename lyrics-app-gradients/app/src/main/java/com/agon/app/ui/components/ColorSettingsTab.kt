package com.agon.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.data.LyricSettings
import com.agon.app.data.PaletteColors
import com.agon.app.data.PaletteLibrary
import com.agon.app.data.ThemePack
import com.agon.app.data.UiColorLibrary
import com.agon.app.ui.theme.LocalLyricUiColors
import com.agon.app.ui.theme.LyricUiColorResolver
import com.agon.app.ui.theme.LyricUiColors
import java.util.Locale

/**
 * Colors tab: one-tap looks, then the three independent choices they are made of
 * (accent, lyric color, panel tone), with a live preview on the current gradient.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColorsTabContent(
    settings: LyricSettings,
    extractedPalette: PaletteColors,
    activePalette: PaletteColors,
    onUpdateSettings: (LyricSettings) -> Unit,
) {
    val ui = LocalLyricUiColors.current
    val currentSettings by rememberUpdatedState(settings)

    // What each adaptive option would resolve to right now, so its dot shows the real color
    val autoAccent = remember(settings, activePalette) {
        LyricUiColorResolver.resolve(settings.copy(uiAccentId = UiColorLibrary.AUTO_ID), activePalette).accent
    }
    val autoLyric = remember(settings, activePalette) {
        LyricUiColorResolver.resolve(settings.copy(lyricColorId = UiColorLibrary.AUTO_ID), activePalette).lyric
    }
    val tintLyric = remember(settings, activePalette) {
        LyricUiColorResolver.resolve(settings.copy(lyricColorId = UiColorLibrary.TINT_ID), activePalette).lyric
    }
    val autoPanel = remember(settings, activePalette) {
        LyricUiColorResolver.resolve(settings.copy(panelToneId = UiColorLibrary.AUTO_ID), activePalette).panel
    }
    val lyricContrast = remember(settings, activePalette) {
        val resolved = LyricUiColorResolver.resolve(settings, activePalette)
        LyricUiColorResolver.lyricContrast(resolved, settings, activePalette)
    }

    ColorPreviewCard(ui = ui, palette = activePalette)

    // ---------------------------------------------------------------- One-tap looks

    SheetSectionLabel(
        text = "ONE-TAP LOOKS",
        trailing = "${UiColorLibrary.themePacks.size} looks",
    )

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(UiColorLibrary.themePacks, key = { it.id }) { pack ->
            ThemePackCard(
                pack = pack,
                extractedPalette = extractedPalette,
                selected = pack.matches(settings),
                onClick = {
                    onUpdateSettings(
                        currentSettings.copy(
                            selectedPalettePresetId = pack.paletteId,
                            uiAccentId = pack.accentId,
                            panelToneId = pack.panelToneId,
                            lyricColorId = pack.lyricColorId,
                            tintPlayerControls = pack.tintPlayerControls,
                        ),
                    )
                },
            )
        }
    }

    SheetDivider()

    // ---------------------------------------------------------------- Accent

    SheetSectionLabel(
        text = "ACCENT",
        trailing = UiColorLibrary.accent(settings.uiAccentId).name,
    )

    UiColorLibrary.accentGroups.forEach { group ->
        SheetGroupLabel(group.label)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            group.options.forEach { option ->
                val isAuto = option.id == UiColorLibrary.AUTO_ID
                ColorDot(
                    color = if (isAuto) autoAccent else Color(option.argb),
                    // Some names exist as both an accent and a lyric color: say which one this is
                    label = "${option.name} accent",
                    selected = settings.uiAccentId == option.id,
                    onClick = { onUpdateSettings(currentSettings.copy(uiAccentId = option.id)) },
                    icon = if (isAuto) Icons.Rounded.AutoAwesome else null,
                )
            }
        }
    }

    SettingToggleRow(
        title = "Tint Player Controls",
        subtitle = "Use the accent on the scrubber and play button",
        checked = settings.tintPlayerControls,
        onCheckedChange = { onUpdateSettings(settings.copy(tintPlayerControls = it)) },
    )

    SheetDivider()

    // ---------------------------------------------------------------- Lyric color

    SheetSectionLabel(
        text = "LYRIC COLOR",
        trailing = UiColorLibrary.lyricColor(settings.lyricColorId).name,
    )

    UiColorLibrary.lyricColorGroups.forEach { group ->
        SheetGroupLabel(group.label)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            group.options.forEach { option ->
                val color = when (option.id) {
                    UiColorLibrary.AUTO_ID -> autoLyric
                    UiColorLibrary.TINT_ID -> tintLyric
                    else -> Color(option.argb)
                }
                ColorDot(
                    color = color,
                    label = "${option.name} lyric color",
                    selected = settings.lyricColorId == option.id,
                    onClick = { onUpdateSettings(currentSettings.copy(lyricColorId = option.id)) },
                    icon = when (option.id) {
                        UiColorLibrary.AUTO_ID -> Icons.Rounded.AutoAwesome
                        UiColorLibrary.TINT_ID -> Icons.Rounded.Opacity
                        else -> null
                    },
                )
            }
        }
    }

    ContrastNote(contrast = lyricContrast)

    SheetDivider()

    // ---------------------------------------------------------------- Panel tone

    SheetSectionLabel(
        text = "PANEL TONE",
        trailing = UiColorLibrary.panelTone(settings.panelToneId).name,
    )

    // Panel tones are mostly near-black, so each one is shown as a named miniature of the sheet
    UiColorLibrary.panelToneGroups.forEach { group ->
        SheetGroupLabel(group.label)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(group.options, key = { it.id }) { option ->
                val isAuto = option.id == UiColorLibrary.AUTO_ID
                PanelToneCard(
                    name = option.name,
                    tone = if (isAuto) autoPanel else Color(option.argb),
                    isAuto = isAuto,
                    selected = settings.panelToneId == option.id,
                    onClick = { onUpdateSettings(currentSettings.copy(panelToneId = option.id)) },
                )
            }
        }
    }
}

private fun ThemePack.matches(settings: LyricSettings): Boolean =
    settings.selectedPalettePresetId == paletteId &&
        settings.uiAccentId == accentId &&
        settings.panelToneId == panelToneId &&
        settings.lyricColorId == lyricColorId &&
        settings.tintPlayerControls == tintPlayerControls

/** A miniature of the stage: lyric color and player accent on the live gradient. */
@Composable
private fun ColorPreviewCard(ui: LyricUiColors, palette: PaletteColors) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .paletteCorners(palette)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = "Every word in",
            color = ui.lyric.copy(alpha = 0.20f),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row {
            Text(
                text = "your own ",
                color = ui.lyric,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = "colors",
                color = ui.lyric.copy(alpha = 0.40f),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(12.dp))
        // Scrubber miniature
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .weight(0.42f)
                    .height(4.dp)
                    .background(ui.playerAccent, RoundedCornerShape(2.dp)),
            )
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(ui.playerAccent, CircleShape),
            )
            Box(
                modifier = Modifier
                    .weight(0.58f)
                    .height(4.dp)
                    .background(ui.chrome.copy(alpha = 0.18f), RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
private fun ThemePackCard(
    pack: ThemePack,
    extractedPalette: PaletteColors,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val ui = LocalLyricUiColors.current
    val palette = if (pack.paletteId == PaletteLibrary.ALBUM_ID) {
        extractedPalette
    } else {
        PaletteLibrary.find(pack.paletteId)?.colors ?: extractedPalette
    }
    val accent = Color(UiColorLibrary.accent(pack.accentId).argb)
    val panel = Color(UiColorLibrary.panelTone(pack.panelToneId).argb)

    Column(
        modifier = Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ui.panelCardSelected else ui.panelCard)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) ui.onPanel else ui.panelBorder,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Gradient on top, a strip of the panel tone below carrying the accent
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .paletteCorners(palette),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(Color(0x99000000), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .background(panel)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(6.dp)
                        .background(accent, RoundedCornerShape(3.dp)),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = pack.name,
            color = ui.onPanel,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PanelToneCard(
    name: String,
    tone: Color,
    isAuto: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val ui = LocalLyricUiColors.current
    val toneIsLight = tone.luminance() > 0.4f
    val onTone = if (toneIsLight) Color(0xFF14161A) else Color.White
    Column(
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ui.panelCardSelected else ui.panelCard)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) ui.onPanel else ui.panelBorder,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The tone with one "card" row on it, the way the sheet itself is built
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tone)
                .border(1.dp, ui.onPanel.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                .padding(6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Aa", color = onTone, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = onTone, modifier = Modifier.size(14.dp))
                } else if (isAuto) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = onTone, modifier = Modifier.size(14.dp))
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(onTone.copy(alpha = 0.12f), RoundedCornerShape(4.dp)),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = name,
            color = ui.onPanel,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** States the measured lyric contrast, and says so plainly when it is too low to read. */
@Composable
private fun ContrastNote(contrast: Float) {
    val ui = LocalLyricUiColors.current
    val isLow = contrast < 3f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ui.panelCard)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isLow) Icons.Rounded.WarningAmber else Icons.Rounded.Check,
            contentDescription = null,
            tint = if (isLow) ui.danger else ui.success,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = String.format(Locale.US, "Lyric contrast %.1f:1", contrast),
                color = ui.onPanel,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = if (isLow) {
                    "Hard to read on this gradient. Auto Contrast picks a readable color."
                } else {
                    "Readable on the current gradient and style."
                },
                color = ui.onPanelMuted,
                fontSize = 12.sp,
            )
        }
    }
}
