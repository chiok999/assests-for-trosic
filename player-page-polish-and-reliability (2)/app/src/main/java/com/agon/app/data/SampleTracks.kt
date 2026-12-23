package com.agon.app.data

import com.agon.app.R

/**
 * Built-in demo tracks. Four carry artwork + a waveform; "Paper Lanterns" deliberately has no
 * artwork and no waveform so the palette-backed placeholder and the line seek fallback are visible.
 */
object SampleTracks {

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
            val word = LyricWord(cursor, cursor + dur, text)
            cursor += dur
            word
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
            creditLine = "Lyrics & Arrangement · Trosic Demo Studio",
            coverResId = R.drawable.cover_neon_rain,
            fallbackPalette = PaletteColors(0xFF3A1D69.toInt(), 0xFF182A6B.toInt(), 0xFF752058.toInt(), 0xFF0E3E5E.toInt()),
            lines = listOf(
                line(4_500L, listOf("City " to 480, "lights " to 520, "begin " to 460, "to " to 220, "melt " to 650, "away" to 1180),
                    translation = "Soft violet reflections drift across the glass"),
                line(8_400L, listOf("Through " to 380, "the " to 210, "quiet " to 560, "hum " to 500, "of " to 220, "midnight " to 680, "rain" to 1250)),
                line(9_800L, listOf("(falling " to 420, "soft, " to 520, "falling " to 440, "slow)" to 920), isBg = true),
                line(12_800L, listOf("Every " to 420, "shadow " to 580, "turns " to 420, "to " to 220, "electric " to 720, "blue" to 1350), isDuet = true),
                line(16_900L, listOf("Tracing " to 560, "every " to 420, "promise " to 620, "back " to 380, "to " to 220, "you" to 1450), isDuet = true),
                line(25_800L, listOf("Hold " to 620, "my " to 300, "breath " to 680, "inside " to 600, "the " to 240, "silver " to 640, "glow" to 1500),
                    translation = "Time slows down beneath the neon sky"),
                line(27_200L, listOf("(don't " to 380, "let " to 320, "go, " to 580, "don't " to 360, "let " to 340, "go)" to 1120), isBg = true),
                line(30_600L, listOf("Hear " to 440, "the " to 220, "echo " to 600, "rising " to 620, "from " to 300, "below" to 1380)),
                line(34_600L, listOf("Two " to 460, "hearts " to 580, "beating " to 580, "in " to 260, "a " to 200, "distant " to 640, "key" to 1420), isDuet = true),
                line(39_100L, listOf("Floating " to 680, "weightless " to 740, "till " to 340, "we " to 280, "are " to 320, "free" to 1800),
                    translation = "Every frequency dissolves into light"),
                line(44_200L, listOf("Let " to 420, "the " to 240, "streetlights " to 760, "paint " to 480, "our " to 280, "silhouettes" to 1480)),
                line(52_800L, listOf("When " to 420, "the " to 240, "morning " to 640, "finds " to 480, "the " to 240, "open " to 580, "sky" to 1450)),
                line(57_300L, listOf("We'll " to 520, "remember " to 840, "how " to 380, "the " to 240, "colors " to 720, "shine" to 2100),
                    translation = "Fading softly into dawn"),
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
                line(4_000L, listOf("静" to 460, "か" to 380, "な" to 340, "夜" to 620, "の" to 280, "窓" to 600, "辺" to 580, "で" to 880),
                    translation = "Beside the window of a quiet night", roman = "Shizuka na yoru no madobe de"),
                line(8_200L, listOf("Glass " to 520, "holds " to 380, "the " to 220, "city " to 620, "in " to 240, "its " to 300, "hands" to 1300),
                    translation = "The skyline trembles in the pane"),
                line(12_600L, listOf("Every " to 420, "reflection " to 760, "slows " to 520, "the " to 240, "hour" to 1500)),
                line(17_000L, listOf("Falling " to 540, "silver, " to 620, "falling " to 520, "still" to 1400), isBg = true),
                line(21_500L, listOf("静" to 420, "寂" to 520, "の" to 280, "中" to 560, "で" to 360, "息" to 520, "を" to 260, "す" to 340, "る" to 900),
                    translation = "Breathing inside the stillness", roman = "Seijaku no naka de iki o suru", isDuet = true),
                line(28_400L, listOf("Hold " to 520, "the " to 220, "moment " to 680, "like " to 340, "a " to 200, "fragile " to 620, "line" to 1450),
                    translation = "Nothing here can break"),
                line(33_000L, listOf("Midnight " to 640, "glass, " to 520, "midnight " to 620, "glass" to 1400), isDuet = true),
                line(38_500L, listOf("Show " to 420, "me " to 280, "the " to 220, "colors " to 620, "that " to 320, "remain" to 1600),
                    translation = "After all the lights have gone"),
                line(44_000L, listOf("Quiet " to 560, "as " to 240, "the " to 220, "first " to 420, "snow" to 1700)),
                line(49_000L, listOf("We " to 380, "are " to 280, "still " to 520, "here" to 2400),
                    translation = "The night keeps us"),
            ),
        ),
        LyricTrack(
            id = "ember_horizon",
            title = "Ember Horizon",
            artist = "Sola Vane",
            album = "Golden Static",
            durationMs = 74_000L,
            creditLine = "Words & Arrangement · Fireside Sessions",
            coverResId = R.drawable.cover_ember_horizon,
            fallbackPalette = PaletteColors(0xFF7D2E1B.toInt(), 0xFF3D1328.toInt(), 0xFFB05626.toInt(), 0xFF1F0C18.toInt()),
            lines = listOf(
                line(5_000L, listOf("We " to 380, "drove " to 560, "until " to 480, "the " to 220, "road " to 520, "ran " to 320, "out" to 1300),
                    translation = "Chasing the last light of the day"),
                line(9_800L, listOf("Saw " to 420, "the " to 220, "sky " to 520, "turn " to 420, "to " to 220, "amber " to 680, "and " to 300, "gold" to 1400)),
                line(14_600L, listOf("Every " to 420, "mile " to 520, "a " to 200, "spark " to 560, "we " to 280, "left " to 420, "behind" to 1400), isDuet = true),
                line(20_200L, listOf("Burn " to 520, "slow, " to 480, "ember " to 620, "horizon" to 1700),
                    translation = "Hold the fire a little longer"),
                line(24_000L, listOf("(burn " to 420, "slow, " to 520, "burn " to 420, "slow)" to 1100), isBg = true),
                line(29_500L, listOf("The " to 280, "hills " to 520, "were " to 300, "silhouettes " to 820, "against " to 560, "the " to 220, "glow" to 1500)),
                line(35_000L, listOf("And " to 280, "the " to 220, "wind " to 520, "carried " to 620, "every " to 420, "word " to 420, "we " to 280, "never " to 520, "said" to 1500),
                    translation = "Some things only the dusk can hear"),
                line(42_000L, listOf("Ember " to 620, "horizon, " to 720, "take " to 380, "me " to 280, "home" to 1800), isDuet = true),
                line(47_500L, listOf("Static " to 560, "on " to 240, "the " to 220, "radio " to 680, "like " to 340, "a " to 200, "heartbeat" to 1500)),
                line(53_000L, listOf("Keep " to 420, "the " to 220, "engine " to 620, "running " to 640, "till " to 340, "the " to 220, "morning" to 1600),
                    translation = "We are not done yet"),
                line(59_500L, listOf("Every " to 420, "mile " to 520, "a " to 200, "spark " to 560, "we " to 280, "left " to 420, "behind" to 1400), isDuet = true),
                line(64_500L, listOf("Burn " to 520, "slow, " to 480, "ember " to 620, "horizon" to 2600),
                    translation = "Fade into the dark"),
            ),
        ),
        LyricTrack(
            id = "pacific_drift",
            title = "Pacific Drift",
            artist = "Nami & The Tides",
            album = "Saltwater Rooms",
            durationMs = 64_000L,
            creditLine = "Words & Melody · Coastal Sessions",
            coverResId = R.drawable.cover_pacific_drift,
            fallbackPalette = PaletteColors(0xFF0B4F6C.toInt(), 0xFF173753.toInt(), 0xFF1D7874.toInt(), 0xFF0A1D2E.toInt()),
            lines = listOf(
                line(4_200L, listOf("Salt " to 460, "on " to 240, "the " to 220, "window, " to 680, "morning " to 640, "fog" to 1400),
                    translation = "The harbor wakes up slowly"),
                line(8_800L, listOf("Rows " to 420, "of " to 240, "boats " to 520, "like " to 320, "sleeping " to 640, "birds" to 1400)),
                line(13_400L, listOf("We " to 360, "drift " to 620, "where " to 380, "the " to 220, "tide " to 520, "takes " to 420, "us" to 1500), isDuet = true),
                line(18_600L, listOf("(slow " to 520, "water, " to 620, "slow " to 520, "water)" to 1300), isBg = true),
                line(23_000L, listOf("Pacific " to 640, "drift, " to 560, "carry " to 520, "me " to 280, "away" to 1700),
                    translation = "No map, no clock, no shore"),
                line(28_500L, listOf("Every " to 420, "wave " to 520, "a " to 200, "quiet " to 560, "breath " to 520, "we " to 280, "borrow" to 1500)),
                line(34_000L, listOf("Blue " to 520, "on " to 240, "blue " to 520, "on " to 240, "blue " to 520, "forever" to 1900),
                    translation = "The horizon keeps its promise"),
                line(40_000L, listOf("Leave " to 420, "the " to 220, "lights " to 520, "behind " to 620, "the " to 240, "harbor " to 620, "wall" to 1500), isDuet = true),
                line(46_000L, listOf("Pacific " to 640, "drift, " to 560, "carry " to 520, "me " to 280, "home" to 2000),
                    translation = "Where the water meets the sky"),
                line(52_000L, listOf("Salt " to 460, "on " to 240, "the " to 220, "window, " to 680, "evening " to 640, "falls" to 3200)),
            ),
        ),
        LyricTrack(
            id = "paper_lanterns",
            title = "Paper Lanterns",
            artist = "Miro Hale",
            album = "Field Notes",
            durationMs = 52_000L,
            creditLine = "Words & Melody · Home Recordings",
            coverResId = null,
            fallbackPalette = PaletteColors(0xFF2A2233.toInt(), 0xFF3A2C4A.toInt(), 0xFF1C1624.toInt(), 0xFF2E2438.toInt()),
            lines = listOf(
                line(3_800L, listOf("Paper " to 560, "lanterns " to 700, "in " to 240, "the " to 220, "yard" to 1500),
                    translation = "A small light for every worry"),
                line(8_400L, listOf("Every " to 420, "one " to 380, "a " to 200, "wish " to 520, "we " to 280, "never " to 520, "said" to 1400)),
                line(13_200L, listOf("Let " to 380, "them " to 320, "rise " to 560, "above " to 520, "the " to 240, "rooftops" to 1600), isDuet = true),
                line(18_600L, listOf("(soft " to 520, "as " to 240, "smoke, " to 620, "soft " to 520, "as " to 240, "snow)" to 1300), isBg = true),
                line(23_400L, listOf("Paper " to 560, "lanterns, " to 700, "carry " to 520, "it " to 220, "all" to 1800),
                    translation = "Nothing stays heavy forever"),
                line(29_000L, listOf("When " to 420, "the " to 240, "morning " to 640, "comes " to 480, "we'll " to 420, "fold " to 420, "them " to 320, "up" to 1400)),
                line(35_000L, listOf("Keep " to 420, "one " to 320, "for " to 240, "the " to 220, "next " to 420, "year" to 2200),
                    translation = "A promise in a drawer"),
                line(41_000L, listOf("Paper " to 560, "lanterns " to 700, "in " to 240, "the " to 220, "yard" to 5000)),
            ),
        ),
    )
}
