package com.agon.app.data

import androidx.annotation.DrawableRes

/** A single timed word inside a lyric line. */
data class LyricWord(
    val startTime: Long,
    val endTime: Long,
    val word: String,
    val romanWord: String? = null,
)

/** A timed lyric line with optional translation / romanization and duet / background flags. */
data class LyricLine(
    val words: List<LyricWord>,
    val translatedLyric: String = "",
    val romanLyric: String = "",
    val startTime: Long,
    val endTime: Long,
    val isBG: Boolean = false,
    val isDuet: Boolean = false,
) {
    val fullText: String
        get() = words.joinToString(separator = "") { it.word }
}

/** Pairs a main lyric line with an optional background vocal line. */
data class LyricGroup(
    val index: Int,
    val mainLine: LyricLine,
    val bgLine: LyricLine? = null,
) {
    val startTime: Long
        get() = bgLine?.let { minOf(mainLine.startTime, it.startTime) } ?: mainLine.startTime

    val endTime: Long
        get() = bgLine?.let { maxOf(mainLine.endTime, it.endTime) } ?: mainLine.endTime
}

/**
 * A 4-corner gradient palette: c0 = top-left, c1 = top-right, c2 = bottom-left, c3 = bottom-right.
 * Every corner is an opaque ARGB colour.
 */
data class PaletteColors(
    val c0: Int,
    val c1: Int,
    val c2: Int,
    val c3: Int,
) {
    fun toIntList(): List<Int> = listOf(c0, c1, c2, c3)

    fun withCorner(index: Int, argb: Int): PaletteColors = when (index) {
        0 -> copy(c0 = argb)
        1 -> copy(c1 = argb)
        2 -> copy(c2 = argb)
        else -> copy(c3 = argb)
    }
}

enum class PaletteCategory(val label: String) {
    ESSENTIALS("Essentials"),
    NIGHT("Night"),
    MONO("Mono"),
    CUSTOM("My Gradients"),
}

data class PalettePreset(
    val id: String,
    val name: String,
    val colors: PaletteColors,
    val category: PaletteCategory = PaletteCategory.ESSENTIALS,
)

data class LyricTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val creditLine: String,
    @param:DrawableRes val coverResId: Int? = null,
    val fallbackPalette: PaletteColors,
    val lines: List<LyricLine>,
    val isCustom: Boolean = false,
)

/** Player-only preferences. Never written to the lyrics settings store. */
data class PlayerSettings(
    val highContrast: Boolean = false,
    val staticBackground: Boolean = false,
    val haptics: Boolean = true,
)
