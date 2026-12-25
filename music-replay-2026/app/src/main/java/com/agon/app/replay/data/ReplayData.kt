package com.agon.app.replay.data

import java.util.Locale

/**
 * Replay data, kept strictly separate from presentation.
 *
 * Every value below is ported from `src/engine/data.ts` of the reference project
 * (plus the literals that the reference hard-codes inside its scene modules, lifted
 * here so the renderer never owns a statistic).
 *
 * INTEGRATION POINT: build a [ReplayStats] from a real listening history and hand it
 * to [Replay.use]. Nothing in the engine reads anything else. No backend, analytics or
 * music service is contacted by this app.
 */
data class Chapter(
    val t: Float,
    val name: String,
    val hero: Float,
    val description: String,
)

data class Artist(val rank: Int, val name: String, val bg: String, val key: String, val minutes: Int)

data class Song(val title: String, val artist: String, val plays: Int, val cover: String, val color: String)

data class Genre(val name: String, val pct: Int, val color: String)

data class Total(val value: Int, val label: String)

data class ReplayStats(
    val year: String,
    val duration: Float,
    val minutes: Int,
    val days: Int,
    val daysInYear: Int,
    val chapters: List<Chapter>,
    val artists: List<Artist>,
    val songs: List<Song>,
    val genres: List<Genre>,
    val months: List<String>,
    val onRepeat: List<Int>,
    val totals: List<Total>,
    val covers: List<String>,
    /** Scene 2 copy. */
    val minutesHeadline: String,
    val minutesFooterShort: String,
    val minutesFooterTail: String,
    /** Scene 3. */
    val biggestDay: String,
    val biggestDayMinutes: Int,
    val dailyAverageMinutes: Int,
    /** Scene 4: 24 listening weights, one per hour, and the peak hour index. */
    val hourHistogram: List<Int>,
    val peakHour: Int,
    val peakHourLabel: String,
    /** Scene 7 / 9. */
    val topArtistMinutes: Int,
    val topSongPlays: Int,
    /** Scene 13 poster. */
    val topAlbum: String,
    val brand: String,
    val edition: String,
) {
    val topArtist: Artist get() = artists.first()
    val topSong: Song get() = songs.first()
    val topGenre: String get() = genres.first().name

    fun chapterIndex(t: Float): Int {
        var i = 0
        while (i + 1 < chapters.size && chapters[i + 1].t <= t) i++
        return i
    }

    fun cover(i: Int): String {
        val n = covers.size
        return covers[((i % n) + n) % n]
    }
}

/** The 72.072 s sample replay shipped with the reference, year forced to 2026. */
val SAMPLE_REPLAY = ReplayStats(
    year = "2026",
    duration = 72.072f,
    minutes = 48213,
    days = 54,
    daysInYear = 365,
    chapters = listOf(
        Chapter(0f, "2026 Mosaic", 3.55f, "Album covers assemble into 2026. You pressed play on 54 days."),
        Chapter(5f, "48,213 Minutes", 8.55f, "48,213 minutes, or 33 and a half days of music."),
        Chapter(10.2f, "14 August", 13.55f, "Your biggest day: 612 minutes, compared with an average of 132."),
        Chapter(15.7f, "Follow the Sun", 20.25f, "Your listening peaked at 11 PM."),
        Chapter(21.2f, "Genre Spheres", 24.55f, "Indie Pop, Afrobeats, Electronic, R&B and Amapiano."),
        Chapter(26.5f, "Top 5 Artists", 31.7f, "Juno Park, Aya Sol, The Night Ferries and Kofi Lumen count down to your number one."),
        Chapter(32.5f, "#1 Mara Vale", 36.45f, "Mara Vale, your top artist with 6,904 minutes."),
        Chapter(37.9f, "Mystery Drop", 41.25f, "The mystery sleeve spins to reveal your most-played song."),
        Chapter(42.9f, "Glass Hours", 46.85f, "Glass Hours by Kofi Lumen, played 212 times."),
        Chapter(48.7f, "Top 5 Songs", 52.65f, "Glass Hours, Neon Tide, Monsoon, Ember and Velvet."),
        Chapter(54.5f, "12 Months", 60f, "Your most played songs from January through December."),
        Chapter(60.7f, "Year in Totals", 64.45f, "1,284 songs. 356 albums. 54 days you pressed play."),
        Chapter(65.5f, "2026 Poster", 71f, "Your 2026 in sound. Save a poster of your top artists, songs and listening stats."),
    ),
    artists = listOf(
        Artist(1, "Mara Vale", "#fa492c", "mara", 6904),
        Artist(2, "Kofi Lumen", "#33d0aa", "kofi", 3976),
        Artist(3, "The Night Ferries", "#333add", "ferries", 2418),
        Artist(4, "Aya Sol", "#ffd635", "aya", 1632),
        Artist(5, "Juno Park", "#51cc76", "juno", 1204),
    ),
    songs = listOf(
        Song("Glass Hours", "Kofi Lumen", 212, "glass", "#24b79e"),
        Song("Neon Tide", "Mara Vale", 188, "neon", "#ed4981"),
        Song("Monsoon", "Aya Sol", 171, "monsoon", "#4b70f3"),
        Song("Ember", "The Night Ferries", 154, "ember", "#f85f2c"),
        Song("Velvet", "Juno Park", 139, "velvet", "#9577d0"),
    ),
    genres = listOf(
        Genre("Indie Pop", 34, "#ff392c"),
        Genre("Afrobeats", 24, "#3e48fb"),
        Genre("Electronic", 18, "#ffce1e"),
        Genre("R&B", 14, "#18b67f"),
        Genre("Amapiano", 10, "#35294c"),
    ),
    months = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"),
    onRepeat = listOf(1, 4, 3, 0, 4, 1, 2, 0, 2, 3, 4, 0),
    totals = listOf(
        Total(1284, "different songs"),
        Total(356, "albums"),
        Total(54, "days you pressed play"),
    ),
    covers = listOf("glass", "neon", "monsoon", "ember", "velvet", "orbit"),
    minutesHeadline = "One minute led to another",
    minutesFooterShort = "33\u00BD days",
    minutesFooterTail = "without a pause",
    biggestDay = "14 August",
    biggestDayMinutes = 612,
    dailyAverageMinutes = 132,
    hourHistogram = listOf(12, 9, 7, 5, 4, 3, 4, 6, 8, 10, 9, 11, 10, 12, 13, 11, 10, 13, 15, 17, 19, 21, 23, 28),
    peakHour = 23,
    peakHourLabel = "11 PM",
    topArtistMinutes = 6904,
    topSongPlays = 212,
    topAlbum = "Low Orbit",
    brand = "BitChord",
    edition = "REPLAY 2026",
)

/** Active dataset. Swap with [use] once real listening statistics are available. */
object Replay {
    var stats: ReplayStats = SAMPLE_REPLAY
        private set

    fun use(next: ReplayStats) {
        stats = next
    }
}

fun pad(n: Int): String = n.toString().padStart(2, '0')

fun clock(t: Float): String {
    val whole = t.toInt()
    return "${whole / 60}:${pad(whole % 60)}"
}

fun count(n: Float): String = String.format(Locale.US, "%,d", Math.round(n))

fun count(n: Int): String = String.format(Locale.US, "%,d", n)
