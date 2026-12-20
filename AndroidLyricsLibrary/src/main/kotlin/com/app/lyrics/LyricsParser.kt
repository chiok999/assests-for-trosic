// SPDX-License-Identifier: AGPL-3.0-only
// Added/modified 2026-12-20; see NOTICE.md and LICENSE.
package com.app.lyrics

enum class LyricsFormat { LRC, YRC, TTML }
object LyricsParser {
    fun parse(source: String, format: LyricsFormat): List<LyricLine> = when (format) {
        LyricsFormat.LRC -> LrcParser.parse(source)
        LyricsFormat.YRC -> YrcParser.parse(source)
        LyricsFormat.TTML -> TtmlParser.parse(source)
    }
}
