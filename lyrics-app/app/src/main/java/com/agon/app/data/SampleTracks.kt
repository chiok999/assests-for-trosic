package com.agon.app.data

import com.agon.app.R

/**
 * Curated built-in lyric tracks showcasing every AMLL feature:
 * - Intro & mid-song interlude dots
 * - Word-by-word karaoke sweep & held-word emphasis glow
 * - Duet left/right alignment
 * - Background vocal sliding echoes
 * - Translation & romanization sub-lines
 * - Exact AMLL neutral dark default palette & album-derived OkLab palettes
 */
object SampleTracks {

    // Exact AMLL default neutral dark palette presets from the repository
    val palettePresets: List<PalettePreset> = listOf(
        PalettePreset(
            id = "album",
            name = "Album Art (Auto)",
            colors = PaletteColors(0xFF17171C.toInt(), 0xFF212129.toInt(), 0xFF121217.toInt(), 0xFF1C1C21.toInt()),
        ),
        PalettePreset(
            id = "amll_isolation_default",
            name = "Isolation Default",
            colors = PaletteColors(0xFF17171C.toInt(), 0xFF212129.toInt(), 0xFF121217.toInt(), 0xFF1C1C21.toInt()),
        ),
        PalettePreset(
            id = "amll_titanium_default",
            name = "Titanium Default",
            colors = PaletteColors(0xFF212126.toInt(), 0xFF1A1A1F.toInt(), 0xFF2B2B30.toInt(), 0xFF1C1C21.toInt()),
        ),
        PalettePreset(
            id = "velvet_violet",
            name = "Velvet Violet",
            colors = PaletteColors(0xFF3E1E68.toInt(), 0xFF1B2B6E.toInt(), 0xFF6B215A.toInt(), 0xFF0E3B5C.toInt()),
        ),
        PalettePreset(
            id = "ember_dusk",
            name = "Ember Dusk",
            colors = PaletteColors(0xFF7D2E1B.toInt(), 0xFF3D1328.toInt(), 0xFFB05626.toInt(), 0xFF1F0C18.toInt()),
        ),
        PalettePreset(
            id = "ocean_drift",
            name = "Ocean Drift",
            colors = PaletteColors(0xFF0B4F6C.toInt(), 0xFF173753.toInt(), 0xFF1D7874.toInt(), 0xFF0A1D2E.toInt()),
        ),
        PalettePreset(
            id = "rose_midnight",
            name = "Rose Midnight",
            colors = PaletteColors(0xFF611C35.toInt(), 0xFF2E1437.toInt(), 0xFF8C2F4C.toInt(), 0xFF1A0F24.toInt()),
        ),
    )

    private fun line(
        startMs: Long,
        tokens: List<Pair<String, Long>>,
        translation: String = "",
        roman: String = "",
        isBg: Boolean = false,
        isDuet: Boolean = false,
    ): LyricLine {
        var cursor = startMs
        val words = tokens.map { (text, dur) ->
            val w = LyricWord(cursor, cursor + dur, text)
            cursor += dur
            w
        }
        return LyricLine(
            words = words,
            translatedLyric = translation,
            romanLyric = roman,
            startTime = startMs,
            endTime = cursor,
            isBG = isBg,
            isDuet = isDuet,
        )
    }

    val tracks: List<LyricTrack> = listOf(
        LyricTrack(
            id = "neon_rain",
            title = "Neon Rain",
            artist = "Lumen & Kiro",
            album = "Afterglow Frequencies",
            durationMs = 68_000L,
            creditLine = "Lyrics & Arrangement · AMLL Demo Studio",
            coverResId = R.drawable.cover_neon_rain,
            fallbackPalette = PaletteColors(0xFF3A1D69.toInt(), 0xFF182A6B.toInt(), 0xFF752058.toInt(), 0xFF0E3E5E.toInt()),
            lines = listOf(
                // 4.5s intro interlude triggers breathing dots!
                line(
                    4_500L,
                    listOf("City " to 480, "lights " to 520, "begin " to 460, "to " to 220, "melt " to 650, "away" to 1180),
                    translation = "Soft violet reflections drift across the glass",
                ),
                line(
                    8_400L,
                    listOf("Through " to 380, "the " to 210, "quiet " to 560, "hum " to 500, "of " to 220, "midnight " to 680, "rain" to 1250),
                ),
                line(
                    9_800L,
                    listOf("(falling " to 420, "soft, " to 520, "falling " to 440, "slow)" to 920),
                    isBg = true,
                ),
                line(
                    12_800L,
                    listOf("Every " to 420, "shadow " to 580, "turns " to 420, "to " to 220, "electric " to 720, "blue" to 1350),
                    isDuet = true,
                ),
                line(
                    16_900L,
                    listOf("Tracing " to 560, "every " to 420, "promise " to 620, "back " to 380, "to " to 220, "you" to 1450),
                    isDuet = true,
                ),
                // Mid-song 5.2s interlude for breathing dots
                line(
                    25_800L,
                    listOf("Hold " to 620, "my " to 300, "breath " to 680, "inside " to 600, "the " to 240, "silver " to 640, "glow" to 1500),
                    translation = "Time slows down beneath the neon sky",
                ),
                line(
                    27_200L,
                    listOf("(don't " to 380, "let " to 320, "go, " to 580, "don't " to 360, "let " to 340, "go)" to 1120),
                    isBg = true,
                ),
                line(
                    30_600L,
                    listOf("Hear " to 440, "the " to 220, "echo " to 600, "rising " to 620, "from " to 300, "below" to 1380),
                ),
                line(
                    34_600L,
                    listOf("Two " to 460, "hearts " to 580, "beating " to 580, "in " to 260, "a " to 200, "distant " to 640, "key" to 1420),
                    isDuet = true,
                ),
                line(
                    39_100L,
                    listOf("Floating " to 680, "weightless " to 740, "till " to 340, "we " to 280, "are " to 320, "free" to 1800),
                    translation = "Every frequency dissolves into light",
                ),
                line(
                    41_100L,
                    listOf("(we " to 360, "are " to 340, "free)" to 1150),
                    isBg = true,
                ),
                line(
                    44_200L,
                    listOf("Let " to 420, "the " to 240, "streetlights " to 760, "paint " to 480, "our " to 280, "silhouettes" to 1480),
                ),
                line(
                    48_500L,
                    listOf("No " to 460, "tomorrow, " to 820, "only " to 520, "what " to 340, "is " to 280, "left" to 1380),
                    isDuet = true,
                ),
                line(
                    52_800L,
                    listOf("When " to 420, "the " to 240, "morning " to 640, "finds " to 480, "the " to 240, "open " to 580, "sky" to 1450),
                ),
                line(
                    57_300L,
                    listOf("We'll " to 520, "remember " to 840, "how " to 380, "the " to 240, "colors " to 720, "shine" to 2100),
                    translation = "Fading softly into dawn",
                ),
            ),
        ),
        LyricTrack(
            id = "midnight_glass",
            title = "Midnight Glass",
            artist = "Aoi Takahashi",
            album = "Quiet Reflections",
            durationMs = 60_000L,
            creditLine = "Words & Melody · Bilingual Showcase",
            coverResId = R.drawable.cover_midnight_glass,
            fallbackPalette = PaletteColors(0xFF17171C.toInt(), 0xFF212129.toInt(), 0xFF121217.toInt(), 0xFF1C1C21.toInt()),
            lines = listOf(
                line(
                    4_000L,
                    listOf("静" to 460, "か" to 380, "な" to 340, "夜" to 620, "の" to 280, "窓" to 600, "辺" to 580, "で" to 880),
                    translation = "Beside the window of a quiet night",
                    roman = "Shizuka na yoru no madobe de",
                ),
                line(
                    8_600L,
                    listOf("透" to 440, "き" to 360, "通" to 540, "る" to 320, "風" to 640, "を" to 280, "聴" to 580, "い" to 360, "た" to 1120),
                    translation = "I listened to the transparent breeze",
                    roman = "Sukitōru kaze o kiita",
                ),
                line(
                    13_600L,
                    listOf("遠" to 460, "く" to 340, "揺" to 560, "れ" to 360, "る" to 300, "銀" to 580, "色" to 580, "の" to 280, "月" to 1240),
                    translation = "A silver moon swaying far away",
                    roman = "Tōku yureru gin'iro no tsuki",
                ),
                line(
                    15_000L,
                    listOf("(そっ" to 420, "と " to 280, "溶" to 520, "け" to 360, "て)" to 880),
                    isBg = true,
                ),
                line(
                    18_800L,
                    listOf("君" to 480, "の" to 260, "声" to 680, "だ" to 360, "け" to 340, "残" to 620, "っ" to 240, "て" to 360, "る" to 1280),
                    translation = "Only your voice remains here",
                    roman = "Kimi no koe dake nokotteru",
                    isDuet = true,
                ),
                line(
                    24_200L,
                    listOf("指" to 440, "先" to 580, "で" to 280, "な" to 360, "ぞ" to 360, "る" to 300, "軌" to 640, "跡" to 1260),
                    translation = "Tracing orbits with my fingertips",
                    roman = "Yubisaki de nazoru kiseki",
                ),
                line(
                    33_200L,
                    listOf("光" to 540, "が" to 280, "満" to 580, "ち" to 360, "て" to 320, "ゆ" to 440, "く" to 1460),
                    translation = "The light begins to overflow",
                    roman = "Hikari ga michite yuku",
                ),
                line(
                    37_800L,
                    listOf("時" to 480, "を" to 260, "越" to 620, "え" to 380, "て " to 300, "ま" to 420, "た" to 380, "会" to 620, "お" to 380, "う" to 1320),
                    translation = "Across time, let us meet again",
                    roman = "Toki o koete mata aō",
                    isDuet = true,
                ),
                line(
                    43_600L,
                    listOf("淡" to 480, "い" to 340, "朝" to 640, "焼" to 600, "け" to 360, "の" to 280, "中" to 1420),
                    translation = "Inside the pale morning glow",
                    roman = "Awai asayake no naka",
                ),
                line(
                    48_600L,
                    listOf("新" to 460, "し" to 320, "い" to 320, "夢" to 680, "が" to 280, "始" to 620, "ま" to 440, "る" to 1800),
                    translation = "A brand new dream begins",
                    roman = "Atarashii yume ga hajimaru",
                ),
            ),
        ),
        LyricTrack(
            id = "ember_horizon",
            title = "Ember Horizon",
            artist = "Mara Solis",
            album = "Warm Static",
            durationMs = 56_000L,
            creditLine = "Produced for Titanium Shader Showcase",
            coverResId = R.drawable.cover_ember_horizon,
            fallbackPalette = PaletteColors(0xFF82301C.toInt(), 0xFF3E1528.toInt(), 0xFFB85C28.toInt(), 0xFF210E1A.toInt()),
            lines = listOf(
                line(3_800L, listOf("Amber " to 580, "lines " to 540, "along " to 480, "the " to 220, "quiet " to 560, "shore" to 1380)),
                line(8_100L, listOf("Waves " to 560, "repeat " to 600, "the " to 240, "songs " to 540, "we " to 280, "sang " to 580, "before" to 1320)),
                line(12_800L, listOf("Hold " to 520, "this " to 360, "warmth " to 680, "before " to 540, "it " to 240, "turns " to 480, "to " to 240, "smoke" to 1450)),
                line(14_200L, listOf("(soft " to 400, "and " to 280, "golden)" to 1050), isBg = true),
                line(18_100L, listOf("Every " to 460, "spark " to 580, "remembers " to 820, "what " to 340, "we " to 280, "spoke" to 1460), isDuet = true),
                line(23_100L, listOf("Let " to 420, "the " to 220, "evening " to 720, "settle " to 600, "in " to 340, "your " to 320, "eyes" to 1580)),
                line(28_300L, listOf("Watch " to 520, "the " to 240, "crimson " to 740, "climb " to 560, "across " to 580, "the " to 240, "skies" to 1620)),
                line(33_800L, listOf("Even " to 480, "when " to 320, "the " to 240, "final " to 600, "embers " to 680, "fade" to 1480), isDuet = true),
                line(38_600L, listOf("We " to 400, "are " to 320, "still " to 460, "the " to 240, "light " to 680, "that " to 320, "never " to 600, "strayed" to 1800)),
                line(44_600L, listOf("Stay " to 720, "until " to 620, "the " to 280, "horizon " to 940, "turns " to 560, "to " to 260, "day" to 2200)),
            ),
        ),
        LyricTrack(
            id = "pacific_drift",
            title = "Pacific Drift",
            artist = "Northbound Collective",
            album = "Tidal Glass",
            durationMs = 54_000L,
            creditLine = "Ambient Duet Session · Ocean Palette",
            coverResId = R.drawable.cover_pacific_drift,
            fallbackPalette = PaletteColors(0xFF0C5270.toInt(), 0xFF163854.toInt(), 0xFF1E7E78.toInt(), 0xFF091D2E.toInt()),
            lines = listOf(
                line(3_500L, listOf("Salt " to 520, "air " to 480, "drifting " to 680, "over " to 480, "deep " to 540, "blue " to 520, "tide" to 1350)),
                line(8_000L, listOf("Lanterns " to 740, "blink " to 480, "along " to 480, "the " to 240, "harbor " to 640, "side" to 1300)),
                line(12_500L, listOf("Leave " to 480, "your " to 320, "hurry " to 620, "on " to 280, "the " to 220, "distant " to 640, "pier" to 1400), isDuet = true),
                line(17_200L, listOf("All " to 420, "we " to 280, "need " to 560, "is " to 260, "slow " to 620, "and " to 260, "crystal " to 680, "clear" to 1480), isDuet = true),
                line(25_200L, listOf("Breathe " to 680, "in " to 320, "circles " to 720, "with " to 320, "the " to 240, "moving " to 600, "sea" to 1520)),
                line(26_600L, listOf("(quiet " to 460, "and " to 260, "serene)" to 1120), isBg = true),
                line(30_400L, listOf("Silver " to 620, "ripples " to 680, "reaching " to 640, "out " to 320, "to " to 240, "me" to 1460)),
                line(35_200L, listOf("Let " to 400, "the " to 240, "compass " to 720, "rest " to 540, "beneath " to 600, "the " to 240, "stars" to 1580), isDuet = true),
                line(40_400L, listOf("No " to 480, "more " to 420, "distance, " to 860, "only " to 520, "where " to 380, "we " to 300, "are" to 2100)),
            ),
        ),
    )
}
