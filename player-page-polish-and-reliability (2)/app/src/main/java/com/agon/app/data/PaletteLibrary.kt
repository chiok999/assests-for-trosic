package com.agon.app.data

/**
 * Built-in gradient presets. Every preset is a 4-corner palette that feeds the same OkLab
 * background pipeline. The first entry is the exact AMLL Isolation default, which also serves as
 * the player's default palette whenever artwork is missing or unavailable.
 */
object PaletteLibrary {

    const val ALBUM_ID = "album"
    const val DEFAULT_ID = "amll_isolation_default"

    private fun opaque(rgb: Int): Int = rgb or 0xFF000000.toInt()

    private fun preset(id: String, name: String, c0: Int, c1: Int, c2: Int, c3: Int, category: PaletteCategory) =
        PalettePreset(
            id = id,
            name = name,
            colors = PaletteColors(opaque(c0), opaque(c1), opaque(c2), opaque(c3)),
            category = category,
        )

    val presets: List<PalettePreset> = listOf(
        preset(ALBUM_ID, "Album Art (Auto)", 0x17171C, 0x212129, 0x121217, 0x1C1C21, PaletteCategory.ESSENTIALS),
        preset(DEFAULT_ID, "Isolation Default", 0x17171C, 0x212129, 0x121217, 0x1C1C21, PaletteCategory.ESSENTIALS),
        preset("amll_titanium_default", "Titanium Default", 0x212126, 0x1A1A1F, 0x2B2B30, 0x1C1C21, PaletteCategory.ESSENTIALS),
        preset("coral_stage", "Coral Stage", 0x5A1A22, 0x2A1220, 0x8A2A2E, 0x160C14, PaletteCategory.ESSENTIALS),
        preset("velvet_violet", "Velvet Violet", 0x3E1E68, 0x1B2B6E, 0x6B215A, 0x0E3B5C, PaletteCategory.NIGHT),
        preset("rose_midnight", "Rose Midnight", 0x611C35, 0x2E1437, 0x8C2F4C, 0x1A0F24, PaletteCategory.NIGHT),
        preset("ocean_drift", "Ocean Drift", 0x0B4F6C, 0x173753, 0x1D7874, 0x0A1D2E, PaletteCategory.NIGHT),
        preset("ember_dusk", "Ember Dusk", 0x7D2E1B, 0x3D1328, 0xB05626, 0x1F0C18, PaletteCategory.NIGHT),
        preset("graphite", "Graphite", 0x1F1F24, 0x2B2B33, 0x141417, 0x26262E, PaletteCategory.MONO),
        preset("true_black", "True Black", 0x000000, 0x0A0A0A, 0x000000, 0x050505, PaletteCategory.MONO),
    )

    private val byId: Map<String, PalettePreset> = presets.associateBy { it.id }

    fun find(id: String): PalettePreset? = byId[id]

    /** The default palette used whenever artwork is missing, loading for the first time or unavailable. */
    val defaultColors: PaletteColors
        get() = checkNotNull(find(DEFAULT_ID)).colors
}
