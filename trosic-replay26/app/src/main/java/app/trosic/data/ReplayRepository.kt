package app.trosic.data

/** Where the film gets its content. Implement this to show real listening history. */
fun interface ReplayRepository {
    fun load(): ReplayData
}

/** The bundled demo year; runs completely offline. */
class DemoReplayRepository : ReplayRepository {
    override fun load() = ReplayData(
        brand = "Trosic",
        title = "Replay 26",
        year = 2026,
        minutes = 48_213,
        biggestDay = BiggestDay(month = 8, day = 14),
        biggestDayMinutes = 612,
        peakHour = 23,
        hours = listOf(78, 56, 36, 20, 12, 10, 18, 40, 52, 46, 40, 42, 55, 50, 44, 46, 55, 66, 70, 72, 78, 86, 94, 100),
        genres = listOf(
            Genre("Indie Pop", 34, "#ff4d6d"), Genre("Afrobeats", 24, "#2f5bff"),
            Genre("Electronic", 18, "#ffc400"), Genre("R&B", 14, "#00b978"), Genre("Amapiano", 10, "#1c1b2e"),
        ),
        artists = listOf(
            Artist("mara", "Mara Vale", "#ed2c1b"), Artist("kofi", "Kofi Lumen", "#08a69d"),
            Artist("ferries", "The Night Ferries", "#2852df"), Artist("aya", "Aya Sol", "#f5c400"),
            Artist("juno", "Juno Park", "#09a85b"),
        ),
        songs = listOf(
            Song("Glass Hours", "Kofi Lumen", 212, "glass"), Song("Neon Tide", "Mara Vale", 188, "wave"),
            Song("Monsoon", "Aya Sol", 171, "monsoon"), Song("Ember", "The Night Ferries", 154, "ember"),
            Song("Velvet", "Juno Park", 139, "velvet"),
        ),
        months = listOf(
            Month("JAN", "January", "Neon Tide", "#ae0036"), Month("FEB", "February", "Glass Hours", "#08a69d"),
            Month("MAR", "March", "Ember", "#ed6508"), Month("APR", "April", "Low Orbit", "#2a1a63"),
            Month("MAY", "May", "Salt & Sun", "#f5c400"), Month("JUN", "June", "Velvet", "#710044"),
            Month("JUL", "July", "Monsoon", "#329bd4"), Month("AUG", "August", "Paper Moon", "#eee9dc"),
            Month("SEP", "September", "Wildfire", "#e82916"), Month("OCT", "October", "Jade", "#54b900"),
            Month("NOV", "November", "Afterglow", "#df5e91"), Month("DEC", "December", "Static", "#12131c"),
        ),
        totals = Totals(songs = 1284, albums = 476, artists = 312),
        topArtistMinutes = 6904,
        listenerType = "Night owl",
        topAlbum = "Low Orbit",
        callToAction = "Drop your #1 artist below",
    )
}
