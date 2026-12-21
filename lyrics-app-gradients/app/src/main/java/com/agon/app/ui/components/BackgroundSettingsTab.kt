package com.agon.app.ui.components

import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.data.BackgroundRendererMode
import com.agon.app.data.CustomPalettes
import com.agon.app.data.LyricSettings
import com.agon.app.data.PaletteCategory
import com.agon.app.data.PaletteColors
import com.agon.app.data.PaletteLibrary
import com.agon.app.data.PalettePreset
import com.agon.app.graphics.PaletteGenerator
import com.agon.app.ui.theme.LocalLyricUiColors
import java.util.Locale
import kotlin.math.roundToInt

private const val GRID_COLUMNS = 3

private val cornerLabels = listOf("Top left", "Top right", "Bottom left", "Bottom right")

private fun hexOf(argb: Int): String = String.format(Locale.US, "%06X", argb and 0x00FFFFFF)

/**
 * Background tab: gradient style, the gradient library (by collection), the user's own
 * gradients with a 4-corner editor, and tuning that applies on top of any palette.
 */
@Composable
internal fun BackgroundTabContent(
    settings: LyricSettings,
    extractedPalette: PaletteColors,
    activePalette: PaletteColors,
    onUpdateSettings: (LyricSettings) -> Unit,
) {
    val ui = LocalLyricUiColors.current
    val currentSettings by rememberUpdatedState(settings)

    val selectedPreset = PaletteLibrary.resolve(settings.selectedPalettePresetId, settings.customPalettes)
    val selectedId = selectedPreset?.id ?: PaletteLibrary.ALBUM_ID
    // Untuned colors of the active gradient: what "Edit" starts from and what the hex row shows
    val selectedBaseColors = when {
        selectedPreset == null || selectedId == PaletteLibrary.ALBUM_ID -> extractedPalette
        else -> selectedPreset.colors
    }

    var category by remember { mutableStateOf(selectedPreset?.category ?: PaletteCategory.ESSENTIALS) }
    var editing by remember { mutableStateOf(false) }
    var editCorner by remember { mutableIntStateOf(0) }

    val categories = remember { PaletteLibrary.categories + PaletteCategory.CUSTOM }

    // ---------------------------------------------------------------- Gradient style

    SheetSectionLabel(
        text = "GRADIENT STYLE",
        trailing = "${BackgroundRendererMode.entries.size} styles",
    )

    val styleListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (settings.rendererMode.ordinal - 1).coerceAtLeast(0),
    )
    LazyRow(
        state = styleListState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(BackgroundRendererMode.entries, key = { it.name }) { mode ->
            val selected = settings.rendererMode == mode
            Column(
                modifier = Modifier
                    .width(88.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) ui.panelCardSelected else ui.panelCard)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) ui.accent else ui.panelBorder,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable(role = Role.RadioButton) {
                        onUpdateSettings(currentSettings.copy(rendererMode = mode))
                    }
                    .semantics { this.selected = selected }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GradientStyleThumbnail(
                    mode = mode,
                    palette = activePalette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = mode.label,
                    color = ui.onPanel,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }

    Text(
        text = settings.rendererMode.subtitle,
        color = ui.onPanelMuted,
        fontSize = 12.sp,
    )

    SheetDivider()

    // ---------------------------------------------------------------- Gradient library

    SheetSectionLabel(
        text = "GRADIENT PALETTE",
        trailing = "${PaletteLibrary.presets.size} gradients",
    )

    val categoryListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (categories.indexOf(category) - 1).coerceAtLeast(0),
    )
    LazyRow(
        state = categoryListState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(categories, key = { it.name }) { cat ->
            SheetChip(
                label = cat.label,
                selected = category == cat,
                onClick = {
                    category = cat
                    editing = false
                },
            )
        }
    }
    // Keep the active collection's chip in view when an action switches collection
    LaunchedEffect(category) {
        val index = categories.indexOf(category)
        if (index >= 0 && categoryListState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            categoryListState.animateScrollToItem((index - 1).coerceAtLeast(0))
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SheetActionButton(
            label = "Shuffle",
            icon = Icons.Rounded.Shuffle,
            onClick = {
                // Any built-in gradient except the one already showing (and the album placeholder)
                val pool = PaletteLibrary.presets.filter {
                    it.id != PaletteLibrary.ALBUM_ID && it.id != currentSettings.selectedPalettePresetId
                }
                val pick = pool.random()
                category = pick.category
                editing = false
                onUpdateSettings(currentSettings.copy(selectedPalettePresetId = pick.id))
            },
            modifier = Modifier.weight(1f),
        )
        SheetActionButton(
            label = "Generate",
            icon = Icons.Rounded.Casino,
            onClick = {
                val generated = PaletteGenerator.generate()
                category = PaletteCategory.CUSTOM
                onUpdateSettings(CustomPalettes.putDraft(currentSettings, generated.name, generated.colors))
            },
            modifier = Modifier.weight(1f),
        )
        SheetActionButton(
            label = "Edit",
            icon = Icons.Rounded.Edit,
            onClick = {
                if (!PaletteLibrary.isCustomId(selectedId)) {
                    // Built-in gradients stay untouched: edit a copy in the draft slot
                    val sourceName = if (selectedId == PaletteLibrary.ALBUM_ID) "Album Art" else selectedPreset?.name ?: "Custom"
                    onUpdateSettings(CustomPalettes.putDraft(currentSettings, "$sourceName Remix", selectedBaseColors))
                }
                category = PaletteCategory.CUSTOM
                editCorner = 0
                editing = true
            },
            modifier = Modifier.weight(1f),
        )
    }

    val gridItems = if (category == PaletteCategory.CUSTOM) {
        settings.customPalettes
    } else {
        PaletteLibrary.inCategory(category)
    }

    val onSelectPreset: (PalettePreset) -> Unit = remember(onUpdateSettings) {
        { preset ->
            editing = false
            onUpdateSettings(currentSettings.copy(selectedPalettePresetId = preset.id))
        }
    }

    if (gridItems.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ui.panelCard)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "No gradients of your own yet",
                color = ui.onPanel,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Generate makes a new one. Edit turns the current gradient into a copy you can change.",
                color = ui.onPanelMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            gridItems.chunked(GRID_COLUMNS).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { preset ->
                        PalettePresetCard(
                            preset = preset,
                            previewColors = if (preset.id == PaletteLibrary.ALBUM_ID) extractedPalette else preset.colors,
                            selected = preset.id == selectedId,
                            onSelect = onSelectPreset,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(GRID_COLUMNS - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- Active colors / editor

    val editingPreset = selectedPreset?.takeIf { editing && PaletteLibrary.isCustomId(it.id) }
    if (editingPreset != null) {
        PaletteEditor(
            preset = editingPreset,
            corner = editCorner,
            onCornerChange = { editCorner = it },
            onColorsChange = { colors ->
                onUpdateSettings(CustomPalettes.updateColors(currentSettings, editingPreset.id, colors))
            },
            onSave = {
                onUpdateSettings(CustomPalettes.saveDraft(currentSettings, System.currentTimeMillis()))
            },
            onDelete = {
                editing = false
                onUpdateSettings(CustomPalettes.delete(currentSettings, editingPreset.id))
            },
            onClose = { editing = false },
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            selectedBaseColors.toIntList().forEach { argb ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ui.panelCard)
                        .border(1.dp, ui.panelBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(Color(argb), CircleShape)
                            .border(0.5.dp, ui.onPanel.copy(alpha = 0.27f), CircleShape),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "#${hexOf(argb)}",
                        color = ui.onPanel.copy(alpha = 0.85f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
        if (CustomPalettes.draftOf(settings)?.id == selectedId) {
            SheetActionButton(
                label = "Save to My Gradients",
                icon = Icons.Rounded.Save,
                onClick = {
                    onUpdateSettings(CustomPalettes.saveDraft(currentSettings, System.currentTimeMillis()))
                },
                modifier = Modifier.fillMaxWidth(),
                tint = ui.accent,
            )
        }
    }

    SheetDivider()

    // ---------------------------------------------------------------- Tuning

    SheetSectionLabel(text = "TUNING")

    SettingSliderRow(
        title = "Brightness",
        valueText = "${(settings.paletteBrightness * 100).roundToInt()}%",
        value = settings.paletteBrightness,
        range = 0.5f..1.5f,
        onValueChange = { onUpdateSettings(settings.copy(paletteBrightness = it)) },
    )
    SettingSliderRow(
        title = "Saturation",
        valueText = "${(settings.paletteSaturation * 100).roundToInt()}%",
        value = settings.paletteSaturation,
        range = 0f..1.6f,
        onValueChange = { onUpdateSettings(settings.copy(paletteSaturation = it)) },
    )
    if (settings.paletteBrightness != 1f || settings.paletteSaturation != 1f) {
        SheetActionButton(
            label = "Reset brightness & saturation",
            icon = Icons.Rounded.RestartAlt,
            onClick = { onUpdateSettings(settings.copy(paletteBrightness = 1f, paletteSaturation = 1f)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    SettingSliderRow(
        title = "Flow Speed",
        valueText = String.format(Locale.US, "%.2fx", settings.flowSpeed),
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
private fun PalettePresetCard(
    preset: PalettePreset,
    previewColors: PaletteColors,
    selected: Boolean,
    onSelect: (PalettePreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui = LocalLyricUiColors.current
    val isDraft = preset.id == PaletteLibrary.DRAFT_ID
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ui.panelCardSelected else ui.panelCard)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) ui.onPanel else ui.panelBorder,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(role = Role.RadioButton) { onSelect(preset) }
            .semantics { this.selected = selected }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(8.dp))
                .paletteCorners(previewColors),
            contentAlignment = Alignment.Center,
        ) {
            if (isDraft) {
                // The draft says what it is instead of showing the check; the border marks selection
                Text(
                    text = "UNSAVED",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier
                        .background(Color(0x99000000), RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            } else if (selected) {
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
        Spacer(Modifier.height(6.dp))
        Text(
            text = preset.name,
            color = ui.onPanel,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class Hsv(val hue: Float, val saturation: Float, val value: Float) {
    fun toArgb(): Int = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))

    companion object {
        fun of(argb: Int): Hsv {
            val out = FloatArray(3)
            AndroidColor.colorToHSV(argb, out)
            return Hsv(out[0], out[1], out[2])
        }
    }
}

/**
 * 4-corner editor for one of the user's gradients. Every change is applied live, so the real
 * background behind the sheet is the preview.
 */
@Composable
private fun PaletteEditor(
    preset: PalettePreset,
    corner: Int,
    onCornerChange: (Int) -> Unit,
    onColorsChange: (PaletteColors) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    val ui = LocalLyricUiColors.current
    val focusManager = LocalFocusManager.current
    val isDraft = preset.id == PaletteLibrary.DRAFT_ID
    val cornerColors = preset.colors.toIntList()
    val currentArgb = cornerColors[corner]

    // Sliders keep their own HSV so hue survives passing through black or grey;
    // they only re-sync when the color changes from outside (corner switch, hex input).
    var hsv by remember(preset.id, corner) { mutableStateOf(Hsv.of(currentArgb)) }
    LaunchedEffect(currentArgb) {
        if (hsv.toArgb() != currentArgb) hsv = Hsv.of(currentArgb)
    }
    var hexText by remember(preset.id, corner, currentArgb) { mutableStateOf(hexOf(currentArgb)) }

    fun applyHsv(next: Hsv) {
        hsv = next
        onColorsChange(preset.colors.withCorner(corner, next.toArgb()))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ui.panelCard)
            .border(1.dp, ui.panelBorder, RoundedCornerShape(14.dp))
            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.name,
                    color = ui.onPanel,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isDraft) "Unsaved draft · changes show live" else "Saved · changes show live",
                    color = ui.onPanelMuted,
                    fontSize = 12.sp,
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close editor", tint = ui.onPanelMuted)
            }
        }

        Column(
            modifier = Modifier.padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Corner picker laid out like the gradient itself
            for (rowStart in 0..2 step 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (index in rowStart..rowStart + 1) {
                        val selected = index == corner
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) ui.panelCardSelected else ui.panelGroup)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) ui.accent else ui.panelBorder,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable(role = Role.RadioButton) {
                                    focusManager.clearFocus()
                                    onCornerChange(index)
                                }
                                .semantics { this.selected = selected }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .background(Color(cornerColors[index]), CircleShape)
                                    .border(1.dp, ui.onPanel.copy(alpha = 0.25f), CircleShape),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = cornerLabels[index],
                                color = ui.onPanel,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            EditorSlider(
                label = "Hue",
                valueText = "${hsv.hue.roundToInt()}°",
                value = hsv.hue,
                range = 0f..360f,
                onValueChange = { applyHsv(hsv.copy(hue = it)) },
            )
            EditorSlider(
                label = "Saturation",
                valueText = "${(hsv.saturation * 100).roundToInt()}%",
                value = hsv.saturation,
                range = 0f..1f,
                onValueChange = { applyHsv(hsv.copy(saturation = it)) },
            )
            EditorSlider(
                label = "Brightness",
                valueText = "${(hsv.value * 100).roundToInt()}%",
                value = hsv.value,
                range = 0f..1f,
                onValueChange = { applyHsv(hsv.copy(value = it)) },
            )

            OutlinedTextField(
                value = hexText,
                onValueChange = { raw ->
                    val cleaned = raw.uppercase(Locale.US).filter { it in "0123456789ABCDEF" }.take(6)
                    hexText = cleaned
                    if (cleaned.length == 6) {
                        val argb = cleaned.toInt(16) or 0xFF000000.toInt()
                        if (argb != currentArgb) onColorsChange(preset.colors.withCorner(corner, argb))
                    }
                },
                label = { Text("Hex for ${cornerLabels[corner].lowercase(Locale.US)}") },
                prefix = { Text("#", color = ui.onPanelMuted) },
                singleLine = true,
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 15.sp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ui.accent,
                    unfocusedBorderColor = ui.panelBorder,
                    focusedContainerColor = ui.panelInput,
                    unfocusedContainerColor = ui.panelInput,
                    focusedTextColor = ui.onPanel,
                    unfocusedTextColor = ui.onPanel,
                    focusedLabelColor = ui.accent,
                    unfocusedLabelColor = ui.onPanelMuted,
                    cursorColor = ui.accent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isDraft) {
                    SheetActionButton(
                        label = "Save",
                        icon = Icons.Rounded.Save,
                        onClick = {
                            focusManager.clearFocus()
                            onSave()
                        },
                        modifier = Modifier.weight(1f),
                        tint = ui.accent,
                    )
                }
                SheetActionButton(
                    label = if (isDraft) "Discard" else "Delete",
                    icon = Icons.Rounded.DeleteOutline,
                    onClick = {
                        focusManager.clearFocus()
                        onDelete()
                    },
                    modifier = Modifier.weight(1f),
                    tint = ui.danger,
                )
            }
        }
    }
}

@Composable
private fun EditorSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val ui = LocalLyricUiColors.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, color = ui.onPanel, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(text = valueText, color = ui.onPanelMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ui.accent,
                activeTrackColor = ui.accent,
                inactiveTrackColor = ui.onPanel.copy(alpha = 0.18f),
            ),
            modifier = Modifier.height(36.dp),
        )
    }
}
