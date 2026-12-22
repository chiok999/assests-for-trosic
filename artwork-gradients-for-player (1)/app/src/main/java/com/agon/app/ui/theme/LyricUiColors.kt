package com.agon.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.agon.app.data.BackgroundRendererMode
import com.agon.app.data.LyricSettings
import com.agon.app.data.PaletteColors
import com.agon.app.data.UiColorLibrary
import com.agon.app.graphics.AmllColorUtilities

/**
 * Every colour the UI draws with, resolved once from the user's choices
 * (accent / lyric colour / panel tone) and the live background palette.
 *
 * Two surfaces are themed independently:
 * - the stage: lyrics and player chrome sitting directly on the gradient
 * - the panel: the settings sheet and everything inside it
 */
@Immutable
data class LyricUiColors(
    // Stage
    val isLightBackground: Boolean,
    val lyric: Color,
    val chrome: Color,
    val playerAccent: Color,
    val onPlayerAccent: Color,
    val tintsPlayer: Boolean,
    // Accent
    val accent: Color,
    val onAccent: Color,
    // Panel
    val isLightPanel: Boolean,
    val panel: Color,
    val panelContainer: Color,
    val panelCard: Color,
    val panelCardSelected: Color,
    val panelGroup: Color,
    val panelRaised: Color,
    val panelInput: Color,
    val panelDisabled: Color,
    val panelBorder: Color,
    val panelBorderStrong: Color,
    val onPanel: Color,
    val onPanelMuted: Color,
    val panelHandle: Color,
    val success: Color,
    val danger: Color,
)

private val InkOnLight = Color(0xFF14161A)
private val MutedOnLight = Color(0xFF5F6570)

/** The original AMLL look: white lyrics, coral accent, graphite sheet. */
val DefaultLyricUiColors = LyricUiColors(
    isLightBackground = false,
    lyric = AmllLyricWhite,
    chrome = AmllLyricWhite,
    playerAccent = AmllLyricWhite,
    onPlayerAccent = InkOnLight,
    tintsPlayer = false,
    accent = AmllPrimary,
    onAccent = Color.White,
    isLightPanel = false,
    panel = Color(0xFF151519),
    panelContainer = Color(0xF2151519),
    panelCard = AmllCardDark,
    panelCardSelected = Color(0xFF2B2B36),
    panelGroup = Color(0xFF222228),
    panelRaised = Color(0xFF34343E),
    panelInput = Color(0xFF1A1A20),
    panelDisabled = Color(0xFF32323A),
    panelBorder = AmllBorderSubtle,
    panelBorderStrong = Color(0x55FFFFFF),
    onPanel = Color.White,
    onPanelMuted = AmllMutedForeground,
    panelHandle = AmllControlThumbBg,
    success = Color(0xFFB8E2C8),
    danger = Color(0xFFFF8A80),
)

val LocalLyricUiColors = compositionLocalOf { DefaultLyricUiColors }

object LyricUiColorResolver {

    /** Lyrics flip to ink once white would drop under 3:1 (WCAG large text) on the gradient. */
    private const val LIGHT_BACKGROUND_LUMINANCE = 0.30f

    /**
     * How bright each gradient style actually renders compared with the plain palette average.
     * Measured by rendering every shader with light and dark palettes: Titanium tone-maps hard,
     * Mesh applies a vignette, and the dark-sky styles sit on a darkened version of the deepest stop.
     */
    private fun luminanceGain(mode: BackgroundRendererMode): Float = when (mode) {
        BackgroundRendererMode.TITANIUM -> 0.10f
        BackgroundRendererMode.MESH -> 0.68f
        BackgroundRendererMode.HALO -> 1.20f
        BackgroundRendererMode.SILK -> 1.10f
        BackgroundRendererMode.AURORA -> 0.65f
        BackgroundRendererMode.ORBS -> 0.55f
        BackgroundRendererMode.NEBULA -> 0.42f
        else -> 1.0f
    }

    /** Approximate on-screen luminance of the background behind the lyrics (0..1). */
    fun backgroundLuminance(palette: PaletteColors, mode: BackgroundRendererMode): Float =
        (AmllColorUtilities.meanLuminance(palette) * luminanceGain(mode)).coerceIn(0f, 1f)

    /** A flat colour with the same luminance as the rendered background, for contrast checks. */
    fun backgroundProxy(palette: PaletteColors, mode: BackgroundRendererMode): Int {
        val y = backgroundLuminance(palette, mode)
        // OkLab lightness of a grey is the cube root of its luminance
        return AmllColorUtilities.okLabToArgb(Math.cbrt(y.toDouble()).toFloat(), 0f, 0f)
    }

    fun resolve(settings: LyricSettings, palette: PaletteColors): LyricUiColors {
        val isLightBackground =
            backgroundLuminance(palette, settings.rendererMode) > LIGHT_BACKGROUND_LUMINANCE
        val chrome = if (isLightBackground) InkOnLight else Color.White

        // Hue source for everything "matched to the background"
        val keyLch = AmllColorUtilities.argbToOkLch(AmllColorUtilities.mostChromatic(palette))
        val keyChroma = keyLch[1]
        val keyHue = keyLch[2]

        // ---- Panel
        val panelBaseArgb = if (settings.panelToneId == UiColorLibrary.AUTO_ID) {
            AmllColorUtilities.okLchToArgb(0.185f, keyChroma.coerceAtMost(0.035f), keyHue)
        } else {
            UiColorLibrary.panelTone(settings.panelToneId).argb
        }
        val panelBase = Color(panelBaseArgb)
        val isLightPanel = AmllColorUtilities.relativeLuminance(panelBaseArgb) > 0.40f
        val isGraphite = settings.panelToneId == UiColorLibrary.DEFAULT_PANEL_TONE_ID ||
            UiColorLibrary.panelTones.none { it.id == settings.panelToneId }

        // ---- Accent
        val rawAccentArgb = if (settings.uiAccentId == UiColorLibrary.AUTO_ID) {
            AmllColorUtilities.okLchToArgb(
                if (isLightPanel) 0.52f else 0.74f,
                keyChroma.coerceIn(0.11f, 0.20f),
                keyHue,
            )
        } else {
            UiColorLibrary.accent(settings.uiAccentId).argb
        }
        val accentArgb = ensureVisible(rawAccentArgb, panelBaseArgb, isLightPanel)
        val accent = Color(accentArgb)
        val onAccent = contentColorOn(accentArgb)

        // ---- Lyric colour
        val lyric = when (settings.lyricColorId) {
            UiColorLibrary.AUTO_ID -> chrome
            UiColorLibrary.TINT_ID -> Color(
                if (isLightBackground) {
                    AmllColorUtilities.okLchToArgb(0.26f, keyChroma.coerceIn(0.03f, 0.07f), keyHue)
                } else {
                    AmllColorUtilities.okLchToArgb(0.94f, keyChroma.coerceIn(0.03f, 0.055f), keyHue)
                },
            )
            else -> Color(UiColorLibrary.lyricColor(settings.lyricColorId).argb)
        }

        // ---- Player chrome tint: keep the accent readable on the gradient itself
        val playerAccent: Color
        val onPlayerAccent: Color
        if (settings.tintPlayerControls) {
            val stageAccentArgb = ensureVisible(
                rawAccentArgb,
                backgroundProxy(palette, settings.rendererMode),
                isLightBackground,
            )
            playerAccent = Color(stageAccentArgb)
            onPlayerAccent = contentColorOn(stageAccentArgb)
        } else {
            playerAccent = chrome
            onPlayerAccent = if (isLightBackground) Color.White else InkOnLight
        }

        val base = DefaultLyricUiColors.copy(
            isLightBackground = isLightBackground,
            lyric = lyric,
            chrome = chrome,
            playerAccent = playerAccent,
            onPlayerAccent = onPlayerAccent,
            tintsPlayer = settings.tintPlayerControls,
            accent = accent,
            onAccent = onAccent,
        )

        return when {
            // Graphite keeps the exact original sheet colours
            isGraphite -> base
            isLightPanel -> base.copy(
                isLightPanel = true,
                panel = panelBase,
                panelContainer = panelBase.copy(alpha = 0.96f),
                panelCard = lerp(panelBase, Color.White, 0.72f),
                panelCardSelected = lerp(panelBase, Color.Black, 0.10f),
                panelGroup = lerp(panelBase, Color.Black, 0.07f),
                panelRaised = lerp(panelBase, Color.White, 0.90f),
                panelInput = lerp(panelBase, Color.White, 0.55f),
                panelDisabled = lerp(panelBase, Color.Black, 0.10f),
                panelBorder = Color.Black.copy(alpha = 0.10f),
                panelBorderStrong = Color.Black.copy(alpha = 0.34f),
                onPanel = InkOnLight,
                onPanelMuted = MutedOnLight,
                panelHandle = Color.Black.copy(alpha = 0.20f),
                success = Color(0xFF1B7A46),
                danger = Color(0xFFC62828),
            )
            else -> base.copy(
                isLightPanel = false,
                panel = panelBase,
                panelContainer = panelBase.copy(alpha = 0.95f),
                panelCard = lerp(panelBase, Color.White, 0.045f),
                panelCardSelected = lerp(panelBase, Color.White, 0.125f),
                panelGroup = lerp(panelBase, Color.White, 0.075f),
                panelRaised = lerp(panelBase, Color.White, 0.165f),
                panelInput = lerp(panelBase, Color.White, 0.035f),
                panelDisabled = lerp(panelBase, Color.White, 0.14f),
                // Secondary text follows the tone so it stays readable on lighter dark panels
                onPanelMuted = lerp(lerp(panelBase, Color.White, 0.045f), Color.White, 0.66f),
            )
        }
    }

    /** White on a filled accent wherever it reaches 3:1, ink otherwise. */
    private fun contentColorOn(fillArgb: Int): Color =
        if (AmllColorUtilities.contrastRatio(0xFFFFFFFF.toInt(), fillArgb) >= 3f) Color.White else InkOnLight

    /**
     * Nudges OkLab lightness until [argb] stands out from [against] (>= 2.2:1), keeping hue and
     * chroma. Stops a near-black accent vanishing on a dark sheet or a pale one on a light sheet.
     */
    private fun ensureVisible(argb: Int, against: Int, againstIsLight: Boolean): Int {
        if (AmllColorUtilities.contrastRatio(argb, against) >= 2.2f) return argb
        val lab = AmllColorUtilities.argbToOkLab(argb)
        var lightness = lab[0]
        var candidate = argb
        repeat(16) {
            lightness = (lightness + if (againstIsLight) -0.05f else 0.05f).coerceIn(0.05f, 0.97f)
            candidate = AmllColorUtilities.okLabToArgb(lightness, lab[1], lab[2])
            if (AmllColorUtilities.contrastRatio(candidate, against) >= 2.2f) return candidate
        }
        return candidate
    }

    /** Contrast of the resolved lyric colour against the rendered background (1..21). */
    fun lyricContrast(colors: LyricUiColors, settings: LyricSettings, palette: PaletteColors): Float =
        AmllColorUtilities.contrastRatio(
            colors.lyric.toArgb(),
            backgroundProxy(palette, settings.rendererMode),
        )
}
