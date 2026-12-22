package com.agon.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.data.LyricSettings
import com.agon.app.data.LyricTrack
import com.agon.app.data.PaletteColors
import com.agon.app.ui.theme.LocalLyricUiColors

/**
 * The settings sheet. Its four tabs live in:
 * - this file: Lyrics (tracks + import) and Typography
 * - BackgroundSettingsTab.kt: gradient styles, the gradient library, the editor, tuning
 * - ColorSettingsTab.kt: one-tap looks, accent, lyric color, panel tone
 *
 * Every surface reads its colors from [LocalLyricUiColors].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndLyricsSheet(
    tracks: List<LyricTrack>,
    currentTrack: LyricTrack,
    extractedPalette: PaletteColors,
    activePalette: PaletteColors,
    settings: LyricSettings,
    importStatusMessage: String?,
    onSelectTrack: (LyricTrack) -> Unit,
    onImportLyricsText: (String) -> Unit,
    onOpenLyricsFile: () -> Unit,
    onUpdateSettings: (LyricSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val ui = LocalLyricUiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ui.panelContainer,
        contentColor = ui.onPanel,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 10.dp)
                    .width(44.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ui.panelHandle),
            )
        },
    ) {
        SettingsSheetContent(
            tracks = tracks,
            currentTrack = currentTrack,
            extractedPalette = extractedPalette,
            activePalette = activePalette,
            settings = settings,
            importStatusMessage = importStatusMessage,
            onSelectTrack = onSelectTrack,
            onImportLyricsText = onImportLyricsText,
            onOpenLyricsFile = onOpenLyricsFile,
            onUpdateSettings = onUpdateSettings,
            onDismiss = onDismiss,
        )
    }
}

/** Everything inside the sheet: the tab switcher and the scrolling tab body. */
@Composable
internal fun SettingsSheetContent(
    tracks: List<LyricTrack>,
    currentTrack: LyricTrack,
    extractedPalette: PaletteColors,
    activePalette: PaletteColors,
    settings: LyricSettings,
    importStatusMessage: String?,
    onSelectTrack: (LyricTrack) -> Unit,
    onImportLyricsText: (String) -> Unit,
    onOpenLyricsFile: () -> Unit,
    onUpdateSettings: (LyricSettings) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialTab: Int = 0,
) {
    val ui = LocalLyricUiColors.current
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var pasteText by remember { mutableStateOf("") }

    Column(
        modifier = modifier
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
                .background(ui.panelGroup)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val tabs = listOf(
                Triple(0, "Lyrics", Icons.Rounded.Lyrics),
                Triple(1, "Background", Icons.Rounded.Palette),
                Triple(2, "Colors", Icons.Rounded.ColorLens),
                Triple(3, "Typography", Icons.Rounded.TextFields),
            )
            tabs.forEach { (idx, label, icon) ->
                val active = selectedTab == idx
                // Icon above label, and the label may shrink a little: four tabs stay
                // readable on narrow phones
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) ui.panelRaised else Color.Transparent)
                        .clickable(role = Role.Tab) { selectedTab = idx }
                        .semantics { selected = active }
                        .padding(vertical = 7.dp, horizontal = 1.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (active) ui.accent else ui.onPanelMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = label,
                        color = if (active) ui.onPanel else ui.onPanelMuted,
                        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 11.sp, stepSize = 0.5.sp),
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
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
                    activePalette = activePalette,
                    onUpdateSettings = onUpdateSettings,
                )

                2 -> ColorsTabContent(
                    settings = settings,
                    extractedPalette = extractedPalette,
                    activePalette = activePalette,
                    onUpdateSettings = onUpdateSettings,
                )

                3 -> TypographyTabContent(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                )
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
    val ui = LocalLyricUiColors.current

    SheetSectionLabel(text = "BUILT-IN LYRIC SHOWCASES")

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tracks.forEach { track ->
            val selected = track.id == currentTrack.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) ui.panelCardSelected else ui.panelCard)
                    .border(
                        width = 1.dp,
                        color = if (selected) ui.accent.copy(alpha = 0.7f) else ui.panelBorder,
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
                            .paletteCorners(track.fallbackPalette),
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
                        color = ui.onPanel,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${track.artist} · ${track.lines.size} lines",
                        color = ui.onPanelMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Current",
                        tint = ui.accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }

    SheetDivider()

    SheetSectionLabel(text = "IMPORT LRC / ENHANCED LRC / TTML / TEXT")

    OutlinedTextField(
        value = pasteText,
        onValueChange = onPasteTextChange,
        placeholder = {
            Text(
                text = "[00:04.50]<00:04.50>Paste <00:05.10>word-timed <00:05.80>LRC or TTML...",
                color = ui.onPanelMuted.copy(alpha = 0.7f),
                fontSize = 13.sp,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ui.accent,
            unfocusedBorderColor = ui.panelBorder,
            focusedContainerColor = ui.panelInput,
            unfocusedContainerColor = ui.panelInput,
            focusedTextColor = ui.onPanel,
            unfocusedTextColor = ui.onPanel,
            cursorColor = ui.accent,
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
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = SolidColor(ui.panelBorderStrong)),
        ) {
            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = ui.onPanel)
            Spacer(Modifier.width(6.dp))
            Text("Load File", color = ui.onPanel, fontSize = 13.sp)
        }
        Button(
            onClick = onImportText,
            enabled = pasteText.isNotBlank(),
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ui.accent,
                contentColor = ui.onAccent,
                disabledContainerColor = ui.panelDisabled,
                disabledContentColor = ui.onPanelMuted,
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
            color = ui.success,
            fontSize = 12.sp,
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

    SheetDivider()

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
