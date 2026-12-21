package com.agon.app.data

/**
 * Every UI colour choice in one place:
 * - accents (switches, sliders, buttons, selection, optional player tint)
 * - lyric colours (the text itself)
 * - panel tones (the settings sheet surfaces)
 * - one-tap looks that set gradient + accent + panel together
 *
 * Options are stored by id in [LyricSettings]. Unknown ids fall back to the defaults, so
 * entries can be added freely but ids must not be renamed.
 */
data class AccentOption(
    val id: String,
    val name: String,
    val argb: Int,
)

data class LyricColorOption(
    val id: String,
    val name: String,
    val argb: Int,
)

data class PanelToneOption(
    val id: String,
    val name: String,
    val argb: Int,
)

data class ThemePack(
    val id: String,
    val name: String,
    val paletteId: String,
    val accentId: String,
    val panelToneId: String,
    val lyricColorId: String = UiColorLibrary.AUTO_ID,
    val tintPlayerControls: Boolean = true,
)

data class ColorGroup<T>(
    val label: String,
    val options: List<T>,
)

object UiColorLibrary {

    /** Accent / panel: derive from the live background. Lyric colour: pick white or ink by contrast. */
    const val AUTO_ID = "auto"

    /** Lyric colour only: a near-white (or near-black) tint carrying the background's hue. */
    const val TINT_ID = "tint"

    const val DEFAULT_ACCENT_ID = "amll_coral"
    const val DEFAULT_LYRIC_COLOR_ID = AUTO_ID
    const val DEFAULT_PANEL_TONE_ID = "graphite"

    private fun opaque(rgb: Int): Int = rgb or 0xFF000000.toInt()

    private fun accent(id: String, name: String, rgb: Int) = AccentOption(id, name, opaque(rgb))
    private fun lyric(id: String, name: String, rgb: Int) = LyricColorOption(id, name, opaque(rgb))
    private fun panel(id: String, name: String, rgb: Int) = PanelToneOption(id, name, opaque(rgb))

    // ------------------------------------------------------------------ Accents

    val accentGroups: List<ColorGroup<AccentOption>> = listOf(
        ColorGroup(
            "Signature",
            listOf(
                // Swatch colour for "auto" is a placeholder; the UI shows the live derived accent
                accent(AUTO_ID, "Match Background", 0xE03E42),
                accent("amll_coral", "AMLL Coral", 0xE03E42),
                accent("white", "White", 0xFFFFFF),
                accent("silver", "Silver", 0xC7CCD6),
            ),
        ),
        ColorGroup(
            "Trosic",
            listOf(
                accent("trosic_midnight", "Midnight Cyan", 0x00C4FF),
                accent("trosic_electric", "Electric Violet", 0xA238FF),
                accent("trosic_ocean", "Ocean Aqua", 0x14D1E3),
                accent("trosic_emerald", "Emerald", 0x14B866),
                accent("trosic_gold", "Gold", 0xD9A938),
                accent("trosic_crimson", "Crimson", 0xE01B2C),
                accent("trosic_sunset", "Sunset", 0xFF673D),
                accent("trosic_neon_pink", "Neon Pink", 0xFF1E8A),
                accent("trosic_acid_lime", "Acid Lime", 0xC7F000),
                accent("trosic_pearl", "Pearl", 0xEEF0F4),
                accent("trosic_ink", "Pearl Ink", 0x1C1F26),
            ),
        ),
        ColorGroup(
            "Vivid",
            listOf(
                accent("red", "Red", 0xFF453A),
                accent("flame", "Flame", 0xFF5A1F),
                accent("orange", "Orange", 0xFF9F0A),
                accent("amber", "Amber", 0xFBBF24),
                accent("yellow", "Yellow", 0xFFD60A),
                accent("lemon", "Lemon", 0xF5E642),
                accent("lime", "Lime", 0xA3E635),
                accent("green", "Green", 0x30D158),
                accent("spring", "Spring", 0x1ED760),
                accent("jade", "Jade", 0x00A86B),
                accent("turquoise", "Turquoise", 0x2DD4BF),
                accent("mint", "Mint", 0x63E6E2),
                accent("teal", "Teal", 0x40C8E0),
                accent("cyan", "Cyan", 0x64D2FF),
                accent("sky", "Sky", 0x38BDF8),
                accent("blue", "Blue", 0x0A84FF),
                accent("cobalt", "Cobalt", 0x2F5BEA),
                accent("indigo", "Indigo", 0x5E5CE6),
                accent("grape", "Grape", 0x7C3AED),
                accent("violet", "Violet", 0x8B5CF6),
                accent("plum", "Plum", 0x9D4EDD),
                accent("purple", "Purple", 0xBF5AF2),
                accent("fuchsia", "Fuchsia", 0xE879F9),
                accent("pink", "Pink", 0xFF375F),
                accent("ruby", "Ruby", 0xD1264A),
                accent("wine", "Wine", 0xA32A4A),
            ),
        ),
        ColorGroup(
            "Soft",
            listOf(
                accent("rose", "Rose", 0xFB7185),
                accent("blush", "Blush", 0xF9A8D4),
                accent("peach", "Peach", 0xFFB38A),
                accent("tangerine", "Tangerine", 0xFB923C),
                accent("butter", "Butter", 0xFFE58F),
                accent("seafoam", "Seafoam", 0x7EE8C7),
                accent("ice", "Ice", 0xBEE9FF),
                accent("periwinkle", "Periwinkle", 0x93A5FF),
                accent("lavender", "Lavender", 0xB4A7F5),
                accent("sand", "Sand", 0xD6C3A1),
                accent("brown", "Brown", 0xAC8E68),
                accent("copper", "Copper", 0xC87533),
                accent("moss", "Moss", 0x8A9A5B),
                accent("steel", "Steel", 0x7B8CA3),
            ),
        ),
        ColorGroup(
            "Dev Themes",
            listOf(
                accent("nord_frost", "Nord Frost", 0x88C0D0),
                accent("dracula_purple", "Dracula Purple", 0xBD93F9),
                accent("solarized_cyan", "Solarized Cyan", 0x2AA198),
                accent("gruvbox_orange", "Gruvbox Orange", 0xFE8019),
                accent("tokyo_blue", "Tokyo Blue", 0x7AA2F7),
                accent("catppuccin_mauve", "Catppuccin Mauve", 0xCBA6F7),
                accent("rose_pine_rose", "Rose Pine", 0xEBBCBA),
                accent("one_dark_blue", "One Dark Blue", 0x61AFEF),
                accent("monokai_pink", "Monokai Pink", 0xF92672),
                accent("synthwave_pink", "Synthwave Pink", 0xFF7EDB),
            ),
        ),
    )

    val accents: List<AccentOption> = accentGroups.flatMap { it.options }

    // ------------------------------------------------------------------ Lyric colours

    val lyricColorGroups: List<ColorGroup<LyricColorOption>> = listOf(
        ColorGroup(
            "Adaptive",
            listOf(
                // Swatch colours for the two adaptive entries are placeholders; the UI shows live values
                lyric(AUTO_ID, "Auto Contrast", 0xFFFFFF),
                lyric(TINT_ID, "Background Tint", 0xFFFFFF),
            ),
        ),
        ColorGroup(
            "Light",
            listOf(
                lyric("white", "Pure White", 0xFFFFFF),
                lyric("warm_white", "Warm White", 0xFFF6E8),
                lyric("cream", "Cream", 0xFFEFD0),
                lyric("champagne", "Champagne", 0xF5DFB8),
                lyric("gold", "Gold", 0xFFD98A),
                lyric("lemon", "Lemon", 0xFFF5B0),
                lyric("peach", "Peach", 0xFFD6BF),
                lyric("coral", "Coral", 0xFFB3A6),
                lyric("blush", "Blush", 0xFFD0DC),
                lyric("rose", "Rose", 0xFFB8CC),
                lyric("lilac", "Lilac", 0xE8D4FF),
                lyric("lavender", "Lavender", 0xD4D0FF),
                lyric("ice", "Ice", 0xDCEEFF),
                lyric("sky", "Sky", 0xBFE3FF),
                lyric("aqua", "Aqua", 0xBFF5F5),
                lyric("mint", "Mint", 0xC8F7DC),
                lyric("lime", "Lime", 0xE4F7B0),
                lyric("silver", "Silver", 0xD9DDE3),
            ),
        ),
        ColorGroup(
            "Ink",
            listOf(
                lyric("ink", "Ink", 0x16181D),
                lyric("charcoal", "Charcoal", 0x2B2E36),
                lyric("navy_ink", "Navy", 0x14213D),
                lyric("plum_ink", "Plum", 0x2E1437),
                lyric("forest_ink", "Forest", 0x12301F),
                lyric("espresso_ink", "Espresso", 0x33201A),
            ),
        ),
    )

    val lyricColors: List<LyricColorOption> = lyricColorGroups.flatMap { it.options }

    // ------------------------------------------------------------------ Panel tones

    val panelToneGroups: List<ColorGroup<PanelToneOption>> = listOf(
        ColorGroup(
            "Signature",
            listOf(
                // Swatch colour for "auto" is a placeholder; the UI shows the live derived tone
                panel(AUTO_ID, "Match Background", 0x151519),
                panel("graphite", "Graphite", 0x151519),
                panel("true_black", "True Black", 0x000000),
            ),
        ),
        ColorGroup(
            "Trosic",
            listOf(
                panel("trosic_midnight", "Midnight", 0x0C1F3F),
                panel("trosic_electric", "Electric", 0x18151D),
                panel("trosic_ocean", "Ocean", 0x0D2633),
                panel("trosic_emerald", "Emerald", 0x112219),
                panel("trosic_gold", "Carbon", 0x1C1D20),
                panel("trosic_crimson", "Crimson", 0x241115),
                panel("trosic_sunset", "Slate", 0x17202B),
                panel("trosic_neon_pink", "Plum", 0x21121E),
                panel("trosic_acid_lime", "Steel", 0x1A2026),
                panel("trosic_pearl", "Pearl", 0xEEF0F4),
            ),
        ),
        ColorGroup(
            "Dark",
            listOf(
                panel("navy", "Navy", 0x0A1428),
                panel("indigo", "Indigo", 0x14142B),
                panel("wine", "Wine", 0x2A0F1C),
                panel("espresso", "Espresso", 0x1F1612),
                panel("forest", "Forest", 0x0F1F17),
                panel("nord", "Nord", 0x2E3440),
                panel("dracula", "Dracula", 0x282A36),
                panel("solarized", "Solarized", 0x002B36),
                panel("gruvbox", "Gruvbox", 0x282828),
                panel("tokyo", "Tokyo Night", 0x1A1B26),
                panel("catppuccin", "Catppuccin", 0x1E1E2E),
                panel("rose_pine", "Rose Pine", 0x191724),
                panel("one_dark", "One Dark", 0x282C34),
                panel("monokai", "Monokai", 0x272822),
                panel("synthwave", "Synthwave", 0x262335),
            ),
        ),
        ColorGroup(
            "Light",
            listOf(
                panel("white", "White", 0xFFFFFF),
                panel("fog", "Fog", 0xE6EAF0),
                panel("paper", "Paper", 0xF5F0E6),
                panel("sand", "Sand", 0xEDE6DA),
            ),
        ),
    )

    val panelTones: List<PanelToneOption> = panelToneGroups.flatMap { it.options }

    // ------------------------------------------------------------------ One-tap looks

    val themePacks: List<ThemePack> = listOf(
        // The original look: also the way back to defaults
        ThemePack(
            id = "amll_classic",
            name = "AMLL Classic",
            paletteId = PaletteLibrary.ALBUM_ID,
            accentId = DEFAULT_ACCENT_ID,
            panelToneId = DEFAULT_PANEL_TONE_ID,
            tintPlayerControls = false,
        ),
        ThemePack("trosic_midnight", "Midnight", "trosic_midnight", "trosic_midnight", "trosic_midnight"),
        ThemePack("trosic_electric", "Electric", "trosic_electric", "trosic_electric", "trosic_electric"),
        ThemePack("trosic_ocean", "Ocean", "trosic_ocean", "trosic_ocean", "trosic_ocean"),
        ThemePack("trosic_emerald", "Emerald", "trosic_emerald", "trosic_emerald", "trosic_emerald"),
        ThemePack("trosic_gold", "Gold", "trosic_gold", "trosic_gold", "trosic_gold"),
        ThemePack("trosic_crimson", "Crimson", "trosic_crimson", "trosic_crimson", "trosic_crimson"),
        ThemePack("trosic_sunset", "Sunset", "trosic_sunset", "trosic_sunset", "trosic_sunset"),
        ThemePack("trosic_neon_pink", "Neon Pink", "trosic_neon_pink", "trosic_neon_pink", "trosic_neon_pink"),
        ThemePack("trosic_acid_lime", "Acid Lime", "trosic_acid_lime", "trosic_acid_lime", "trosic_acid_lime"),
        ThemePack("trosic_pearl", "Pearl", "trosic_pearl", "trosic_ink", "trosic_pearl"),
        ThemePack("nord", "Nord", "nord", "nord_frost", "nord"),
        ThemePack("dracula", "Dracula", "dracula", "dracula_purple", "dracula"),
        ThemePack("solarized", "Solarized", "solarized_dark", "solarized_cyan", "solarized"),
        ThemePack("gruvbox", "Gruvbox", "gruvbox", "gruvbox_orange", "gruvbox"),
        ThemePack("tokyo_night", "Tokyo Night", "tokyo_night", "tokyo_blue", "tokyo"),
        ThemePack("catppuccin", "Catppuccin", "catppuccin", "catppuccin_mauve", "catppuccin"),
        ThemePack("rose_pine", "Rose Pine", "rose_pine", "rose_pine_rose", "rose_pine"),
        ThemePack("one_dark", "One Dark", "one_dark", "one_dark_blue", "one_dark"),
        ThemePack("monokai", "Monokai", "monokai", "monokai_pink", "monokai"),
        ThemePack("synthwave", "Synthwave", "synthwave_84", "synthwave_pink", "synthwave"),
        ThemePack("vapor", "Vapor", "vaporwave", "fuchsia", "indigo"),
        ThemePack("deep_sea", "Deep Sea", "abyss", "turquoise", "navy"),
        ThemePack("golden_hour", "Golden Hour", "golden_hour", "amber", "espresso"),
        ThemePack("evergreen", "Evergreen", "evergreen", "spring", "forest"),
        ThemePack("velvet", "Velvet", "rnb_velvet", "rose", "wine"),
        ThemePack("oled", "OLED", "true_black", "white", "true_black"),
        ThemePack("paper", "Paper", "paper", "copper", "paper"),
    )

    fun accent(id: String): AccentOption =
        accents.firstOrNull { it.id == id } ?: accents.first { it.id == DEFAULT_ACCENT_ID }

    fun lyricColor(id: String): LyricColorOption =
        lyricColors.firstOrNull { it.id == id } ?: lyricColors.first { it.id == DEFAULT_LYRIC_COLOR_ID }

    fun panelTone(id: String): PanelToneOption =
        panelTones.firstOrNull { it.id == id } ?: panelTones.first { it.id == DEFAULT_PANEL_TONE_ID }
}
