package app.trosic.data

import java.time.LocalDate
import java.time.Month

/** The real Trosic app only offers Replay in December. */
fun replayYearShown(today: LocalDate): Int? = today.year.takeIf { today.month == Month.DECEMBER }

/** The standalone demo ignores the gate and launches straight into the film. */
const val DEMO_BYPASSES_GATE = true
