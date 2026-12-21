package com.agon.app.data

import androidx.annotation.DrawableRes

/**
 * Mirrors AMLL packages/core/src/interfaces.ts LyricWordBase & LyricWord
 */
data class LyricWord(
    val startTime: Long,
    val endTime: Long,
    val word: String,
    val romanWord: String? = null,
)

/**
 * Mirrors AMLL packages/core/src/interfaces.ts LyricLine
 */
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

/**
 * A lyric group pairs a main line with an optional background vocal line,
 * mirroring AMLL LyricLineGroupBase.
 */
data class LyricGroup(
    val index: Int,
    val mainLine: LyricLine,
    val bgLine: LyricLine? = null,
) {
    val isBgFirst: Boolean
        get() {
            val bg = bgLine ?: return false
            val bgStart = bg.words.firstOrNull()?.startTime ?: bg.startTime
            val mainStart = mainLine.words.firstOrNull()?.startTime ?: mainLine.startTime
            return bgStart < mainStart
        }

    val startTime: Long
        get() {
            val bg = bgLine
            return if (bg != null) minOf(mainLine.startTime, bg.startTime) else mainLine.startTime
        }

    val endTime: Long
        get() {
            val bg = bgLine
            return if (bg != null) maxOf(mainLine.endTime, bg.endTime) else mainLine.endTime
        }
}

/**
 * Gradient styles. The first three are the AMLL ports; the rest are extra styles that share
 * the same 4-colour OkLab palette pipeline (see graphics/ExtraBackgroundShaders.kt).
 *
 * Persisted by enum name, so entries can be added freely but must not be renamed.
 */
enum class BackgroundRendererMode(val label: String, val subtitle: String) {
    ISOLATION("Isolation", "OkLab 4-corner fluid warp"),
    TITANIUM("Titanium", "Metallic sand & light crest"),
    MESH("Mesh", "Organic swirling vignette"),
    LINEAR("Linear", "Classic four-stop gradient on a swaying axis"),
    HALO("Halo", "Radial glow, brightest tone at a drifting core"),
    PRISM("Prism", "Conic sweep turning around a soft centre"),
    AURORA("Aurora", "Northern-light curtains over a deep sky"),
    SILK("Silk", "Folded satin ribbons with a gentle sheen"),
    LIQUID("Liquid", "Marbled domain-warped colour flow"),
    ORBS("Orbs", "Soft bokeh discs drifting upward"),
    NEBULA("Nebula", "Deep-space clouds with faint stars"),
    TIDES("Tides", "Layered soft-edged wave bands"),
}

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
    TROSIC("Trosic"),
    NIGHT("Night"),
    SUNSET("Sunset"),
    OCEAN("Ocean"),
    FOREST("Forest"),
    NEON("Neon"),
    AURORA("Aurora"),
    JEWEL("Jewel"),
    EARTH("Earth"),
    SKY("Sky"),
    GENRE("Genres"),
    DEV("Dev Themes"),
    PASTEL("Pastel"),
    LIGHT("Light"),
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
    @DrawableRes val coverResId: Int? = null,
    val fallbackPalette: PaletteColors,
    val lines: List<LyricLine>,
    val isCustom: Boolean = false,
)

data class LyricSettings(
    val rendererMode: BackgroundRendererMode = BackgroundRendererMode.ISOLATION,
    val useCustomPalette: Boolean = false,
    val selectedPalettePresetId: String = "album",
    val enableLightWave: Boolean = false,
    val enableDithering: Boolean = true,
    val titaniumGrain: Float = 0.70f,
    val titaniumSparkle: Float = 0.75f,
    val titaniumSheen: Float = 0.50f,
    val titaniumMetalness: Float = 0.35f,
    val flowSpeed: Float = 1.0f,
    val enableBlur: Boolean = true,
    val enableScale: Boolean = true,
    val enableSpring: Boolean = true,
    val showTranslation: Boolean = true,
    val showRomanization: Boolean = true,
    val hidePassedLines: Boolean = false,
    val alwaysPostpositionBg: Boolean = false,
    val wordFadeWidth: Float = 0.5f,
    val alignPosition: Float = 0.35f,
    val fontSizeSp: Float = 32f,
    // Background gradient tuning, applied on top of whichever palette is active
    val paletteBrightness: Float = 1.0f,
    val paletteSaturation: Float = 1.0f,
    // User-made gradients (saved + generated), newest first
    val customPalettes: List<PalettePreset> = emptyList(),
    // UI colours (ids resolve through data/UiColorLibrary.kt)
    val uiAccentId: String = UiColorLibrary.DEFAULT_ACCENT_ID,
    val lyricColorId: String = UiColorLibrary.DEFAULT_LYRIC_COLOR_ID,
    val panelToneId: String = UiColorLibrary.DEFAULT_PANEL_TONE_ID,
    val tintPlayerControls: Boolean = false,
)
