package com.agon.app.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agon.app.graphics.AmllBackgroundView
import com.agon.app.ui.components.DitherScrim
import com.agon.app.ui.components.LyricPlayer
import com.agon.app.ui.components.SettingsAndLyricsSheet
import com.agon.app.ui.components.paletteCorners
import com.agon.app.ui.theme.LocalLyricUiColors
import com.agon.app.ui.theme.LyricUiColorResolver
import com.agon.app.viewmodel.LyricsUiState
import com.agon.app.viewmodel.LyricsViewModel

/**
 * Pure fullscreen lyrics-only UI matching AMLL vertical.module.css:
 * - Full-bleed OkLab fluid GLSL background (Isolation / Titanium / Mesh + extra gradient styles)
 * - Stochastic dithered bottom scrim
 * - Centered top ControlThumb pill (#ffffff2d)
 * - Compact frosted header (small album cover + title/artist + controls)
 * - Full-bleed spring-physics LyricPlayer stage
 * - Ultra-minimal collapsible playback scrubber bar
 *
 * All colors come from [LocalLyricUiColors], resolved here from the user's accent / lyric color /
 * panel tone choices and the live background palette.
 */
@Composable
fun LyricsScreen(
    viewModel: LyricsViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Resolve the UI colors once per settings / palette change. Stage colors ease over roughly
    // the same time the background takes to cross-fade, so lyrics never flash against it.
    val targetColors = remember(uiState.settings, uiState.activePalette) {
        LyricUiColorResolver.resolve(uiState.settings, uiState.activePalette)
    }
    val lyricColor by animateColorAsState(targetColors.lyric, tween(900), label = "lyricColor")
    val chromeColor by animateColorAsState(targetColors.chrome, tween(900), label = "chromeColor")
    val playerAccent by animateColorAsState(targetColors.playerAccent, tween(500), label = "playerAccent")
    val accentColor by animateColorAsState(targetColors.accent, tween(300), label = "accent")
    val ui = targetColors.copy(
        lyric = lyricColor,
        chrome = chromeColor,
        playerAccent = playerAccent,
        accent = accentColor,
    )

    // Status / navigation bar icons follow the background: dark icons over light gradients
    val view = LocalView.current
    val lightBackground = targetColors.isLightBackground
    LaunchedEffect(lightBackground) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = lightBackground
            isAppearanceLightNavigationBars = lightBackground
        }
    }

    // Material components (text selection handles, ripples) pick up the accent too
    val baseScheme = MaterialTheme.colorScheme
    val accentScheme = remember(baseScheme, ui.accent, ui.onAccent) {
        baseScheme.copy(primary = ui.accent, onPrimary = ui.onAccent)
    }

    CompositionLocalProvider(LocalLyricUiColors provides ui) {
        MaterialTheme(colorScheme = accentScheme) {
            LyricsScreenContent(viewModel = viewModel, uiState = uiState, modifier = modifier)
        }
    }
}

@Composable
private fun LyricsScreenContent(
    viewModel: LyricsViewModel,
    uiState: LyricsUiState,
    modifier: Modifier = Modifier,
) {
    val ui = LocalLyricUiColors.current
    val context = LocalContext.current
    var showSheet by remember { mutableStateOf(false) }
    var showChrome by remember { mutableStateOf(true) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(0f) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { content ->
                viewModel.importLyricsText(content, sourceLabel = "File")
            }
        }
    }

    // High-precision monotonic playback clock driven by display refresh frames
    LaunchedEffect(uiState.isPlaying, uiState.currentTrack.id) {
        if (!uiState.isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val deltaMs = ((now - lastNanos) / 1_000_000L).coerceIn(0L, 100L)
                lastNanos = now
                if (!isScrubbing) {
                    viewModel.advancePlayback(deltaMs)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A)),
    ) {
        // 1. Live GLSL background shader (AMLL Isolation / Titanium / Mesh + extra styles)
        AmllBackgroundView(
            palette = uiState.activePalette,
            // Track + preset identify the composition; tuning the same palette only cross-fades
            compositionKey = "${uiState.currentTrack.id}|${uiState.settings.selectedPalettePresetId}",
            settings = uiState.settings,
            hasLyric = true,
            isPlaying = uiState.isPlaying,
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Exact AMLL stochastic dithered bottom scrim (dither-scrim.tsx)
        DitherScrim(modifier = Modifier.fillMaxSize())

        // 3. Foreground lyrics-only vertical layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Centered AMLL ControlThumb handle (#ffffff2d, rounded 4dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showSheet = true },
                    )
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ui.chrome.copy(alpha = 0.18f)),
                )
            }

            // Compact AMLL header matching vertical.module.css phonySmallCover + smallControls
            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val coverRes = uiState.currentTrack.coverResId
                    if (coverRes != null) {
                        Image(
                            painter = painterResource(coverRes),
                            contentDescription = uiState.currentTrack.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .shadow(12.dp, RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showSheet = true },
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .paletteCorners(uiState.activePalette)
                                .background(ui.chrome.copy(alpha = 0.10f))
                                .clickable { showSheet = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = null,
                                tint = ui.chrome,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { showSheet = true },
                            ),
                    ) {
                        Text(
                            text = uiState.currentTrack.title,
                            color = ui.chrome,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = uiState.currentTrack.artist,
                            color = ui.chrome.copy(alpha = 0.60f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    IconButton(
                        onClick = { showSheet = true },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(ui.chrome.copy(alpha = 0.13f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Lyrics, Background & Color Settings",
                            tint = ui.chrome.copy(alpha = 0.90f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            // Main AMLL Lyrics Stage
            LyricPlayer(
                groups = uiState.lyricGroups,
                creditLine = uiState.currentTrack.creditLine,
                currentTimeMs = uiState.currentTimeMs,
                isPlaying = uiState.isPlaying,
                settings = uiState.settings,
                onSeek = { viewModel.seekTo(it) },
                onBackgroundTap = { showChrome = !showChrome },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )

            // Ultra-minimal translucent bottom playback scrubber
            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                val duration = uiState.currentTrack.durationMs.coerceAtLeast(1L)
                val displayProgress = if (isScrubbing) {
                    scrubProgress
                } else {
                    (uiState.currentTimeMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                }
                val displayMs = (displayProgress * duration).toLong()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 4.dp, bottom = 12.dp),
                ) {
                    Slider(
                        value = displayProgress,
                        onValueChange = {
                            isScrubbing = true
                            scrubProgress = it
                        },
                        onValueChangeFinished = {
                            viewModel.seekTo((scrubProgress * duration).toLong())
                            isScrubbing = false
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = ui.playerAccent.copy(alpha = if (ui.tintsPlayer) 1f else 0.95f),
                            activeTrackColor = ui.playerAccent.copy(alpha = if (ui.tintsPlayer) 1f else 0.85f),
                            inactiveTrackColor = ui.chrome.copy(alpha = 0.18f),
                        ),
                        modifier = Modifier.height(24.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatTime(displayMs),
                            color = ui.chrome.copy(alpha = 0.45f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "-${formatTime((duration - displayMs).coerceAtLeast(0L))}",
                            color = ui.chrome.copy(alpha = 0.45f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { viewModel.previousTrack() }) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous track",
                                tint = ui.chrome.copy(alpha = 0.85f),
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Spacer(Modifier.width(18.dp))
                        IconButton(
                            onClick = { viewModel.togglePlayPause() },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(if (ui.tintsPlayer) ui.playerAccent else ui.chrome.copy(alpha = 0.15f)),
                        ) {
                            Icon(
                                imageVector = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                                tint = if (ui.tintsPlayer) ui.onPlayerAccent else ui.chrome,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Spacer(Modifier.width(18.dp))
                        IconButton(onClick = { viewModel.nextTrack() }) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next track",
                                tint = ui.chrome.copy(alpha = 0.85f),
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSheet) {
        SettingsAndLyricsSheet(
            tracks = uiState.tracks,
            currentTrack = uiState.currentTrack,
            extractedPalette = uiState.extractedPalette,
            activePalette = uiState.activePalette,
            settings = uiState.settings,
            importStatusMessage = uiState.importStatusMessage,
            onSelectTrack = { viewModel.selectTrack(it) },
            onImportLyricsText = { viewModel.importLyricsText(it, sourceLabel = "Pasted") },
            onOpenLyricsFile = { filePicker.launch(arrayOf("text/*", "application/xml", "*/*")) },
            onUpdateSettings = { viewModel.updateSettings(it) },
            onDismiss = {
                viewModel.clearImportStatus()
                showSheet = false
            },
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return String.format("%d:%02d", mins, secs)
}
